package com.awasigogera.business

import android.widget.*
import android.view.View
import android.text.*
import com.awasigogera.business.Kind.*

fun EditText.changed(action:()->Unit) {
    addTextChangedListener(object:TextWatcher {
        override fun afterTextChanged(s:Editable?)=action()
        override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int) {}
        override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int) {}
    })
}
fun MainActivity.customerStart() {
    with(body) {
        label("Find Existing Customer",24)
        val search=field("Search customer by name or phone")
        val results=box()
        btn("Create New Customer",true) { form(Entry(Customer)) }
        fun draw() {
            results.removeAllViews()
            val query=search.text.toString().trim()
            val matches=book.of(Customer).filter {
                query.isBlank() || it.name.contains(query,true) || it.phone.contains(query,true)
            }
            if(matches.isEmpty()) results.label("No matching customers")
            matches.take(100).forEach { customer ->
                results.btn(customer.name+"  ·  "+customer.phone) {
                    form(Entry(Sale,party=customer.id))
                }
            }
        }
        search.changed(::draw)
        draw()
    }
}
fun MainActivity.form(original:Entry,created:((Entry)->Unit)?=null) {
    work({ store.reveal(original) }) { e ->
        val panel=Box(this).apply { orientation=LinearLayout.VERTICAL }
        go { body.add(panel) }
        with(panel) {
            val k=e.kind
            val sale=k==Sale
            val stock=k==Stock
            val product=sale || stock
            val payment=k==Payment || k==Receipt
            val profile=k==Customer || k==Vendor
            label((if(e.id==0L) "New " else "Edit ")+(if(stock) "Stock / Purchase" else k.name),24)
            var party=e.party
            var vendor=e.vendor
            var source=e.stock
            var manual=source==0L
            val mode=if(sale) box(true) else null
            val day=if(!profile) calendar(if(sale) "Purchase Date *" else "Date *",e.date) else null
            val account=if(product) btn("") {} else null
            fun accountLabel() {
                account?.text=(if(sale) "Customer *" else "Vendor")+"  ·  "+(book[party]?.name?:"Select")
            }
            fun pick(kind:Kind,accept:(Long)->Unit) {
                val list=book.of(kind)
                choose(kind.name,listOf("None")+list.map { it.name+"  "+it.phone }) {
                    accept(list.getOrNull(it-1)?.id?:0)
                }
            }
            val customerSearchBox=if(sale) box() else null
            val customerSearch=customerSearchBox?.field("Search customer by name or phone")
            val customerResults=customerSearchBox?.box()
            customerSearchBox?.visibility=View.GONE
            fun drawCustomerMatches() {
                val results=customerResults ?: return
                results.removeAllViews()
                val query=customerSearch?.text?.toString()?.trim().orEmpty()
                val matches=book.of(Customer).filter {
                    query.isBlank() || it.name.contains(query,true) || it.phone.contains(query,true)
                }
                if(matches.isEmpty()) results.label("No matching customers")
                matches.take(100).forEach { customer ->
                    results.btn(customer.name+"  ·  "+customer.phone) {
                        party=customer.id
                        accountLabel()
                        customerSearchBox?.visibility=View.GONE
                    }
                }
            }
            fun openCustomerSearch() {
                customerSearchBox?.visibility=View.VISIBLE
                drawCustomerMatches()
                customerSearch?.requestFocus()
            }
            customerSearch?.changed(::drawCustomerMatches)
            account?.setOnClickListener {
                if(sale) openCustomerSearch()
                else pick(Vendor) { party=it; accountLabel() }
            }
            accountLabel()
            if(product) btn(if(sale) "Search / New Customer" else "+ New Vendor") {
                if(sale) openCustomerSearch()
                else form(Entry(Vendor)) { party=it.id; accountLabel() }
            }
            customerSearchBox?.btn("+ Create New Customer") {
                form(Entry(Customer)) {
                    party=it.id
                    accountLabel()
                    customerSearchBox?.visibility=View.GONE
                }
            }
            if(payment) label("For ${book[e.bill]?.code}  ·  ${book[book[e.bill]?.party?:0]?.name}",18)
            val stockBox=if(sale) box() else null
            val name=if(payment) null else field(when {
                profile->"Name *"
                product->"App / Software *"
                else->"Category *"
            },e.name)
            val address=if(k==Customer) field("Address",e.address) else null
            val phone=if(profile) field("Phone / Contact",e.phone,3) else null
            val qty=if(stock) field("Quantity *",e.qty.toString(),2) else null
            val login=if(product) field("Username / User ID",e.login,145) else null
            val password=if(product) field("Password",e.secret,129) else null
            if(password!=null) {
                val eye=CheckBox(this@form).apply {
                    text="Show password"; minimumHeight=dp(48)
                    setOnCheckedChangeListener { _,checked-> password.inputType=if(checked) 145 else 129 }
                }
                add(eye)
            }
            val vendorButton=if(sale) btn("Vendor  ·  "+(book[vendor]?.name?:"Select")) {} else null
            vendorButton?.setOnClickListener {
                pick(Vendor) { vendor=it; vendorButton.text="Vendor  ·  "+(book[it]?.name?:"Select") }
            }
            val ref=if(!profile) field(if(product) "Purchase Ref" else "Reference",e.ref) else null
            fun amount(title:String,n:Long)=field(title,if(n==0L && e.id==0L) "" else decimal(n),8194)
            val cost=if(product) amount(if(stock) "Unit Cost *" else "Cost",e.cost) else null
            val price=if(!profile) amount(if(sale) "Purchase Price *" else if(stock) "Suggested Sale Price" else "Amount *",e.price) else null
            val paid=if(product && !sale) amount("Paid at entry",e.paid) else null
            val pendingPayment=if(sale) amount("Pending Payment",if(e.id==0L) 0L else book.due(e)) else null
            fun EditText?.value()=this?.text?.toString()?.trim().orEmpty()
            fun EditText?.number()=cents(value().ifBlank { "0" })
            if(product) {
                val summary=label("",18)
                fun compute() {
                    summary.text=runCatching {
                        val total=if(stock) Math.multiplyExact(cost.number(),qty.value().toLong()) else price.number()
                        val receipts=if(sale && e.id!=0L) book.rows.filter { it.bill==e.id }.sumOf { it.price } else 0L
                        val due=if(sale) {
                            if(pendingPayment.value().isBlank()) total-e.paid-receipts else pendingPayment.number()
                        } else total-paid.number()-receipts
                        (if(stock) "Purchase "+money(total) else "Profit "+money(total-cost.number()))+
                            "   ·   Due "+money(due)
                    }.getOrDefault("Check amounts")
                }
                listOfNotNull(qty,cost,price,paid,pendingPayment).forEach { it.changed(::compute) }
                compute()
            }
            val start=if(product) calendar("Activation Date",e.start) else null
            val expiry=if(product) calendar("Expiry Date • required for timed licenses",e.expiry) else null
            val timed=if(product) CheckBox(this@form).also {
                it.text="Time-limited license"; it.isChecked=e.expiry!=""
                it.minimumHeight=dp(48); add(it)
            } else null
            val method=if(!profile) field("Payment Method *",e.method) else null
            val notes=field("Notes",e.notes,131073)
            if(sale) {
                val select=stockBox!!.btn("") {}
                fun update() {
                    stockBox.visibility=if(manual) View.GONE else View.VISIBLE
                    select.text="Available Stock *  ·  "+(book[source]?.let { it.code+" "+it.name }?:"Select")
                    mode!!.getChildAt(0).isEnabled=manual
                    mode.getChildAt(1).isEnabled=!manual
                }
                fun use(s:Entry) {
                    work({ store.reveal(s) }) { item ->
                        source=item.id
                        name?.setText(item.name); login?.setText(item.login); password?.setText(item.secret)
                        vendor=item.party; vendorButton?.text="Vendor  ·  "+(book[vendor]?.name?:"None")
                        ref?.setText(item.ref); cost?.setText(decimal(item.cost)); price?.setText(decimal(item.price))
                        start?.tag=item.start; start?.text=date(item.start)
                        expiry?.tag=item.expiry; expiry?.text=date(item.expiry); timed?.isChecked=item.expiry!=""
                        update()
                    }
                }
                select.setOnClickListener {
                    val available=book.of(Stock).filter { book.left(it)>0 && !it.expired }
                    if(available.isEmpty()) toast("No available stock")
                    else choose("Available stock",available.map { it.code+" • "+it.name+" × "+book.left(it) }) { use(available[it]) }
                }
                stockBox.btn("+ New Stock") { form(Entry(Stock)) { use(it) } }
                mode!!.btn("From Stock") { manual=false; update() }
                mode.btn("Manual") { manual=true; update() }
                update()
            }
            fun save(pdf:Boolean) {
                val record=try {
                    require(day==null || day.tag!="") { "Select date" }
                    require(!sale || manual || source!=0L) { "Select stock" }
                    require(!sale || price.value()!="") { "Enter sale price" }
                    require(!stock || cost.value()!="") { "Enter cost" }
                    require(timed?.isChecked!=true || expiry?.tag!="") { "Choose expiry" }
                    require(manual || book[source]?.expiry.isNullOrEmpty() || expiry?.tag!="") { "Stock requires expiry" }
                    val count=if(stock) requireNotNull(qty.value().toIntOrNull()) { "Enter quantity" } else 1
                    require(count in 1..100000) { "Check quantity" }
                    val receipts=if(sale && e.id!=0L) book.rows.filter { it.bill==e.id }.sumOf { it.price } else 0L
                    val pendingDue=if(sale) {
                        if(pendingPayment.value().isBlank()) price.number()-e.paid-receipts else pendingPayment.number()
                    } else 0L
                    require(!sale || pendingDue in 0L..(price.number()-receipts)) {
                        "Pending payment cannot exceed the remaining purchase price"
                    }
                    e.copy(name=name.value(),phone=phone.value(),address=address.value(),party=party,vendor=vendor,stock=if(manual) 0 else source,
                        date=day?.tag?.toString()?:e.date,qty=count,cost=cost.number(),price=price.number(),
                        paid=if(sale) price.number()-pendingDue-receipts
                            else if(stock && party==0L && paid.value()=="") cost.number()*count else paid.number(),
                        start=start?.tag?.toString().orEmpty(),expiry=expiry?.tag?.toString().orEmpty(),
                        ref=ref.value(),method=method?.text?.toString()?.trim()?:"Cash",notes=notes.value(),
                        login=login.value(),secret=password?.text?.toString().orEmpty())
                } catch(ex:IllegalArgumentException) { toast(ex.message?:"Check fields"); return }
                work({ store.write(record) }) { id ->
                    stack.removeAt(stack.lastIndex)
                    panel.removeAllViews()
                    toast("Saved")
                    refresh {
                        val row=book[id]!!
                        if(created!=null) { render(); created(row) }
                        else {
                            if(e.id!=0L && stack.size>1) stack.removeAt(stack.lastIndex)
                            go { detail(id) }
                            if(pdf) output(row.code,listOf(row),"PDF")
                        }
                    }
                }
            }
            btn("Save "+k.name,true) { save(false) }
            if(sale) btn("Save & PDF") { save(true) }
            btn("Cancel") { onBackPressed() }
        }
    }
}
