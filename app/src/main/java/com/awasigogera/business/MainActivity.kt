package com.awasigogera.business

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.*
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.concurrent.Executors
import com.awasigogera.business.Kind.*

private object Gold {
    val ink=Color.parseColor("#302817")
    val page=Color.parseColor("#F6F3EB")
    val card=Color.parseColor("#FFFEFC")
    val primary=Color.parseColor("#E5BF55")
    val border=Color.parseColor("#D8C9A3")
    val soft=Color.parseColor("#EDE4CF")
    val alert=Color.parseColor("#C62828")
}
typealias Box=LinearLayout
open class MainActivity:Activity() {
    internal val cloud by lazy { Cloud(applicationContext) }
    internal open fun loginForAuth(email:String,password:CharArray,admin:Boolean)=cloud.login(email,password,admin)
    internal open fun loadAdminOverview():JSONObject {
        if(cloud.resume()?.admin!=true || !cloud.online) throw Unavailable()
        return cloud.adminOverview()
    }
    internal var user:Identity?=null
    internal var owner=""
    lateinit var navigation:Box
    lateinit var toolbar:Box
    lateinit var toolbarTitle:TextView
    lateinit var toolbarSearch:Button
    var syncStatus="Offline"
    internal var syncPending=false
    internal var syncFailed=false
    internal var syncButton:Button?=null
    val handler=android.os.Handler(android.os.Looper.getMainLooper())
    private val lock=Runnable { recreate() }
    private val autoSync=object:Runnable {
        override fun run() {
            if(user?.admin!=false || isFinishing || isDestroyed) return
            if(!busy) synchronize()
            if(user?.admin==false) handler.postDelayed(this,60_000L)
        }
    }
    private fun scheduleAutoSync() {
        handler.removeCallbacks(autoSync)
        if(user?.admin==false) handler.postDelayed(autoSync,60_000L)
    }
    override fun onResume() {
        super.onResume()
        val u=user?:return
        scheduleAutoSync()
        if(u.until<=System.currentTimeMillis()) { recreate(); return }
        if(!busy) work({
            val verified=cloud.resume()
            val pending=verified!=null && !verified.admin && !verified.change && verified.email==u.email &&
                verified.admin==u.admin && ::store.isInitialized && store.state().second
            verified to pending
        }) { (verified,pending)->
            if(applySession(verified)) {
                enqueuePending(pending)
                scheduleAutoSync()
            }
        }
    }
    override fun onPause() {
        handler.removeCallbacks(autoSync)
        super.onPause()
    }
    internal fun applySession(verified:Identity?):Boolean {
        val previous=user ?: return false
        if(verified==null || verified.email!=previous.email || verified.email!=owner) {
            locked()
            return false
        }
        if(verified.change) {
            forceChange(verified)
            return false
        }
        if(verified.admin!=previous.admin) {
            locked()
            return false
        }
        user=verified
        handler.removeCallbacks(lock)
        handler.postDelayed(lock,(verified.until-System.currentTimeMillis()).coerceAtLeast(1L))
        return true
    }
    open fun startSession() {
        locked()
        work({ cloud.resume() }) { if(it?.change==true) forceChange(it) else if(it!=null) enter(it,it.email) }
    }
    fun locked() {
        handler.removeCallbacks(lock)
        handler.removeCallbacks(autoSync)
        user=null
        owner=""
        navigation.visibility=View.GONE; toolbar.visibility=View.GONE
        root { loginPage() }
    }
    internal fun enter(u:Identity,scope:String,onReady:()->Unit={}) {
        require(!u.change && u.email==scope)
        if(::store.isInitialized) {
            val old=store
            executor.execute { old.close() }
        }
        stack.clear()
        body.removeAllViews()
        book=Book(emptyList())
        user=u; owner=scope
        handler.removeCallbacks(lock)
        handler.postDelayed(lock,(u.until-System.currentTimeMillis()).coerceAtLeast(1L))
        store=Store(applicationContext,owner=owner,actor=u.email)
        scheduleAutoSync()
        configureWorkspace(u)
        toolbar.visibility=View.VISIBLE
        refresh {
            root { if(u.admin) adminPanel() else employeeHome() }
            onReady()
            if(!u.admin) {
                if(cloud.online) synchronize() else enqueuePending(false)
            }
        }
    }
    internal fun configureWorkspace(identity:Identity) {
        toolbarTitle.text=if(identity.admin) "ADMIN PANEL" else "EMPLOYEE ACCOUNT"
        toolbarSearch.visibility=if(identity.admin) View.GONE else View.VISIBLE
        syncButton?.visibility=if(identity.admin) View.GONE else View.VISIBLE
        configureNavigation(identity)
        navigation.visibility=View.GONE
    }
    internal fun configureNavigation(identity:Identity) {
        navigation.removeAllViews()
        if(identity.admin) {
            navigation.visibility=View.GONE
            return
        }
        navigation.btn("Dashboard",true) { openEmployeePage { dashboard() } }
        navigation.btn("Create New Account") { createEmployeeAccount() }
        navigation.btn("All Accounts") { openEmployeePage { listing(Kind.Customer,"All Accounts") } }
    }
    internal fun employeeHome() {
        navigation.visibility=View.GONE
        with(body) {
            box(card=true).apply {
                label("Welcome",28)
                label("Your business workspace",16)
                label("Choose an option to continue",14)
            }
            box(card=true).apply {
                label("01  •  Create or find a customer",16)
                btn("Create New Account",true) { createEmployeeAccount() }
            }
            box(card=true).apply {
                label("02  •  Customer accounts & purchase history",16)
                btn("All Accounts") { openEmployeePage { listing(Kind.Customer,"All Accounts") } }
            }
            box(card=true).apply {
                label("03  •  Sales, balances & business reports",16)
                btn("Dashboard") { openEmployeePage { dashboard() } }
            }
            box(card=true).apply {
                label("04  •  Products, vendors & available quantity",16)
                btn("Vendors",true) { openEmployeePage { vendorCatalog() } }
            }
        }
    }
    internal fun openEmployeePage(page:()->Unit) {
        stack.clear()
        stack.add { employeeHome() }
        navigation.visibility=View.VISIBLE
        go(page)
    }
    internal fun createEmployeeAccount() {
        stack.clear()
        stack.add { employeeHome() }
        navigation.visibility=View.VISIBLE
        go { customerStart() }
    }
    internal lateinit var store:Store
    lateinit var book:Book
    lateinit var body:Box
    private lateinit var scroll:ScrollView
    private lateinit var loading:android.widget.ProgressBar
    private val executor=Executors.newSingleThreadExecutor()
    var currency="Rs."
    var days=7
    var busy=false
    var pending:((android.net.Uri)->Unit)?=null
    override fun onActivityResult(request:Int,result:Int,data:Intent?) {
        super.onActivityResult(request,result,data)
        val callback=pending
        pending=null
        if(result==RESULT_OK) data?.data?.let { callback?.invoke(it) }
    }
    val stack=mutableListOf<()->Unit>()
    fun dp(v:Int)=(resources.displayMetrics.density*v).toInt()
    fun money(n:Long)="$currency ${decimal(n)}"
    fun date(s:String)=if(s=="") "—" else LocalDate.parse(s).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(java.util.Locale.forLanguageTag(getSharedPreferences("display",0).getString("locale","en")!!)))
    fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    fun confirm(msg:String,action:()->Unit) {
        AlertDialog.Builder(this).setMessage(msg).setNegativeButton("Cancel",null)
            .setPositiveButton("Confirm") { _,_-> if(!busy) action() }.show()
    }
    fun <T> work(task:()->T,done:(T)->Unit) = workWithFailure(task,null,done)
    internal fun <T> workWithFailure(task:()->T,onFailure:((Throwable)->Unit)?,done:(T)->Unit) {
        if(busy) return
        busy=true
        loading.visibility=View.VISIBLE
        executor.execute {
            val result=runCatching { synchronized(ledgerLock) { task() } }
            runOnUiThread {
                busy=false
                loading.visibility=View.GONE
                if(!isDestroyed) result.fold(done) {
                    if(onFailure!=null) { onFailure(it); return@runOnUiThread }
                    if(it is Unavailable || it is Quota || it is java.io.IOException || it is Conflict) {
                        syncFailed=true
                        syncStatus="Failed"
                        updateSyncIndicator(true)
                    }
                    if(it is Denied) { cloud.clear(); locked() }
                    if(it is Conflict) { resolveConflict(); return@runOnUiThread }
                    toast(when(it) {
                        is Unavailable -> "Service or private registration unavailable"
                        is Quota -> "Free quota or size limit reached. Local changes kept."
                        is Denied -> "Access denied. Sign in again."
                        is IllegalArgumentException -> it.message?:"درست معلومات درج کریں"
                        is android.database.sqlite.SQLiteConstraintException -> "Linked record. Check history."
                        else -> "عمل ناکام ہوا۔ فائل یا اندراج چیک کریں۔"
                    })
                }
            }
        }
    }
    fun refresh(action:()->Unit={ if(stack.isEmpty()) root { dashboard() } else render() }) {
        work({ Triple(store.book(),store.settings(),store.state()) }) {
            syncStatus=when {
                it.third.second -> "Pending"
                !cloud.online -> "Offline"
                syncFailed -> "Failed"
                else -> "Synced"
            }
            updateSyncIndicator(it.third.second)
            book=it.first
            if(it.third.second && user?.admin!=true) enqueuePending()
            currency=it.second.first
            days=it.second.second
            action()
        }
    }
    internal fun updateSyncIndicator(pending:Boolean) {
        syncPending=pending || syncFailed
        val button=syncButton ?: return
        val warning=syncPending
        val fill=if(warning) Gold.alert else Gold.primary
        button.background=android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(Gold.border),shape(fill),null)
        button.setTextColor(if(warning) Color.WHITE else Gold.ink)
        button.contentDescription=when {
            warning -> "Update • Unsynchronized data or sync failure. Tap to synchronize."
            syncStatus=="Offline" -> "Update • Offline. Local data remains saved."
            else -> "Update • $syncStatus"
        }
        button.text="Update"
    }
    fun shape(fill:Int)=GradientDrawable().apply {
        setColor(fill); cornerRadius=dp(18).toFloat(); setStroke(dp(1),Gold.border)
    }
    fun Box.add(v:View,weight:Float=1f) {
        addView(v,LinearLayout.LayoutParams(if(orientation==LinearLayout.HORIZONTAL) 0 else -1,-2,
            if(orientation==LinearLayout.HORIZONTAL) weight else 0f).apply { setMargins(dp(3),dp(4),dp(3),dp(4)) })
    }
    fun Box.box(horizontal:Boolean=false,card:Boolean=false):Box {
        val v=Box(this@MainActivity).apply {
            orientation=if(horizontal) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            if(card) {
                background=shape(Gold.card); elevation=dp(1).toFloat()
                setPadding(dp(14),dp(12),dp(14),dp(12))
            }
        }
        add(v)
        return v
    }
    fun Box.label(s:String,size:Int=15)=TextView(this@MainActivity).also {
        it.text=s; it.textSize=size.toFloat(); it.setTextColor(Gold.ink)
        it.setLineSpacing(dp(2).toFloat(),1f)
        if(size>=18) it.setTypeface(Typeface.DEFAULT,Typeface.BOLD)
        add(it)
    }
    fun Box.btn(s:String,primary:Boolean=false,action:()->Unit)=Button(this@MainActivity).also {
        it.text=s; it.isAllCaps=false; it.textSize=14f; it.setTextColor(Gold.ink)
        if(primary) it.setTypeface(Typeface.DEFAULT,Typeface.BOLD)
        it.minWidth=0; it.minimumWidth=0; it.minimumHeight=dp(48)
        it.background=android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Gold.border),
            shape(if(primary) Gold.primary else Gold.card),null)
        it.setPadding(dp(3),dp(6),dp(3),dp(6))
        it.setOnClickListener { if(!busy && (stack.isNotEmpty() || s=="Update" || s=="Refresh")) action() }
        add(it)
    }
    fun Box.field(title:String,value:String="",type:Int=1)=EditText(this@MainActivity).also {
        label(title,14)
        it.inputType=type; it.setText(value); it.setTextColor(Gold.ink)
        it.background=shape(Gold.card); it.minimumHeight=dp(48)
        it.setPadding(dp(10),dp(8),dp(10),dp(8))
        it.contentDescription=title
        if(android.os.Build.VERSION.SDK_INT>=26) it.importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO
        add(it)
    }
    fun Box.calendar(title:String,value:String):Button {
        label(title,14)
        lateinit var button:Button
        button=btn(date(value)) {
            val d=if(button.tag=="") LocalDate.now() else LocalDate.parse(button.tag.toString())
            DatePickerDialog(this@MainActivity,{ _,y,m,day->
                button.tag=LocalDate.of(y,m+1,day).toString()
                button.text=date(button.tag.toString())
            },d.year,d.monthValue-1,d.dayOfMonth).apply {
                setButton(-3,"Clear") { _:DialogInterface,_:Int-> button.tag=""; button.text="—" }
            }.show()
        }
        button.tag=value
        return button
    }
    fun choose(title:String,items:List<String>,pick:(Int)->Unit) {
        AlertDialog.Builder(this).setTitle(title).setItems(items.toTypedArray()) { _,i->pick(i) }.show()
    }
    fun render() {
        body.removeAllViews(); scroll.scrollTo(0,0)
        stack.last().invoke()
    }
    fun go(page:()->Unit) { stack.add(page); render() }
    fun root(page:()->Unit) { stack.clear(); go(page) }
    override fun onBackPressed() {
        if(busy) return
        if(stack.size>1) { stack.removeAt(stack.lastIndex); render() }
        else if(stack.isNotEmpty()) confirm("Exit Business Manager Pro?") { finish() }
        else finish()
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        // Owner-approved: allow normal Android screenshots and screen recording.
        window.statusBarColor=Gold.ink
        val layout=Box(this).apply {
            orientation=LinearLayout.VERTICAL; fitsSystemWindows=true; setBackgroundColor(Gold.page)
        }
        setContentView(layout)
        toolbar=layout.box(true).apply {
            setBackgroundColor(Gold.soft)
            toolbarTitle=label("Business Manager Pro",18).apply { layoutParams=LinearLayout.LayoutParams(0,-2,2f); setPadding(dp(6),dp(5),0,0) }
            toolbarSearch=btn("Search") { go { listing(null) } }
            syncButton=btn("Update") { synchronize() }.apply {
                contentDescription="Update and synchronize local and Cloudflare data"
            }
            lateinit var more:android.widget.Button
            more=btn("⋮") { overflow(more) }
            more.contentDescription="More"
        }
        loading=android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate=true
            indeterminateTintList=android.content.res.ColorStateList.valueOf(Gold.ink)
            contentDescription="Working"
            visibility=View.GONE
        }
        layout.addView(loading,LinearLayout.LayoutParams(-1,dp(4)))
        scroll=ScrollView(this)
        body=Box(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(10),dp(8),dp(10),dp(16)) }
        scroll.addView(body)
        layout.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        navigation=layout.box(true).apply {
            btn("Dashboard",true) { root { dashboard() } }
            btn("Sale") { form(Entry(Sale)) }
            btn("History") { root { listing(Sale) } }
            btn("Menu") { root { menu() } }
        }
        startSession()
    }
    override fun onDestroy() {
        handler.removeCallbacks(lock)
        handler.removeCallbacks(autoSync)
        if(::store.isInitialized) executor.execute { store.close() }
        executor.shutdown()
        super.onDestroy()
    }
    fun menu():Unit=with(body) {
        label("Main Menu",25)
        accountMenu()
        btn("New Sale",true) { form(Entry(Sale)) }
        box(true).apply {
            btn("♙  Customers") { go { listing(Customer) } }
            btn("♧  Vendors") { go { vendorCatalog() } }
        }
        btn("Vendor Profiles") { go { listing(Vendor,"Vendor Profiles") } }
        box(true).apply {
            btn("▤  Stock") { go { listing(Stock) } }
            btn("≡  Expenses & Purchases") { go { purchases() } }
        }
        box(true).apply {
            btn("▥  Reports") { go { reports() } }
            btn("⚙  Settings") { go { settings() } }
        }
    }
    fun purchases():Unit=with(body) {
        label("Expenses & Purchases",24)
        btn("Expenses") { go { listing(Expense) } }
        btn("Purchases") { go { listing(Stock,title="Purchases") } }
        btn("Vendor payments") { go { listing(Payment) } }
        btn("Customer receipts") { go { listing(Receipt) } }
    }
}
