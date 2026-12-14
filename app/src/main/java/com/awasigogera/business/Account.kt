package com.awasigogera.business

import android.widget.EditText
import android.view.View
import android.widget.PopupMenu

fun MainActivity.overflow(anchor:View) {
    val menu=PopupMenu(this,anchor)
    listOf("Privacy Policy","App Language","About","Admin").forEach { menu.menu.add(it) }
    menu.setOnMenuItemClickListener {
        when(it.title.toString()){
            "App Language"->language()
            "Privacy Policy"->go { privacy() }
            "About"->go { about() }
            "Admin"->when {
                user==null->go { body.label("Admin",24); body.btn("Login",true) { go { auth("admin") } } }
                user?.admin==true && cloud.online->adminPanel()
                else->toast("Sign out before switching accounts")
            }
        }
        true
    }
    menu.show()
}
fun MainActivity.loginPage() {
    with(body) {
        box(true).apply {
            label("Business Manager Pro",20).layoutParams=android.widget.LinearLayout.LayoutParams(0,-2,4f)
            lateinit var more:android.widget.Button
            more=btn("⋮") { overflow(more) }
            more.contentDescription="More"
        }
        box(card=true).apply {
            label("Welcome",26)
            label("Private workspace • Employees join with a company code. Authorized Admins can review synchronized business records.")
            btn("Sign Up",true) { go { auth("signup") } }
            btn("Log In") { go { auth("login") } }
        }
        btn("Privacy Policy") { go { privacy() } }
    }
}
private fun EditText.secretChars()=CharArray(length()).also { text.getChars(0,length(),it,0) }
private fun EditText.protect() {
    isSaveEnabled=false
    importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    setTextIsSelectable(false)
}
internal fun strong(chars:CharArray)=chars.size in 15..128 && chars.toSet().size>=7 && chars.none { it.isISOControl() }
private fun MainActivity.auth(mode:String,address:String="") {
    val admin=mode=="admin"
    val login=admin||mode=="login"
    val change=mode=="change"
    val enrollment=!change && !login
    val setup=mode=="bootstrap"
    with(body) {
        if(mode=="login"||mode=="signup"||mode=="admin") box(true).apply {
            label("Business Manager Pro",18).layoutParams=android.widget.LinearLayout.LayoutParams(0,-2,4f)
            lateinit var more:android.widget.Button
            more=btn("⋮") { overflow(more) }
            more.contentDescription="More"
        }
        label(when(mode) {
            "admin"->"Admin Login"
            "signup"->"Sign Up"
            "bootstrap"->"One-time Admin Setup"
            "change"->"Change Password"
            else->"Employee Login"
        },24)
        label("Use your Business Manager Pro password. Never enter a Gmail password.")
        val email=field("Email *",address,33).apply { isEnabled=!change }
        fun normalized()=email.text.toString().trim().lowercase()
        val name=if(setup||mode=="signup")field("Display name *") else null
        if(mode=="signup")label("Your authorized Admin can view synchronized business records, including customer names, phone numbers and addresses. Your email is an app login identifier, not a verified Google account.")
        val access=if(enrollment)field(if(setup) "Private Admin verification code *" else "Company registration code *","",129).apply { protect() } else null
        if(setup)label("Enter the one-time code delivered privately to the owner's approved mailbox.")
        else if(enrollment)label("Use the company code provided by your employer. No separate approval is needed.")
        val current=if(change)field("Current app password *","",129).apply { protect() } else null
        if(!login && !setup)label("Use 15–128 characters with at least 7 different characters.")
        val pass=field(if(setup) "Temporary app password *" else if(login) "App password *" else "New app password *","",129).apply { protect() }
        val repeat=if(!login)field("Confirm app password *","",129).apply { protect() } else null
        btn(when {login->"Log In";setup->"Verify and set up";change->"Change password";else->"Create account"},true) {
            val e=normalized()
            val display=name?.text?.toString()?.trim().orEmpty()
            val code=access?.text?.toString()?.trim()?.lowercase().orEmpty()
            val input=pass.secretChars()
            val other=repeat?.secretChars()
            val prev=current?.secretChars()
            val error=when{
                !android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()->"Check email"
                name!=null && display.length !in 2..100->"Check name"
                enrollment && !code.matches(Regex("[0-9a-f]{32}"))->"Enter your private registration code"
                input.isEmpty() || input.size>128->"Check app password"
                !login && !setup && !strong(input)->"Choose a stronger password"
                setup && input.size<10->"Temporary password needs at least 10 characters"
                other!=null && !input.contentEquals(other)->"Passwords do not match"
                prev!=null && (prev.isEmpty()||prev.contentEquals(input))->"Enter current and different new passwords"
                else->null
            }
            other?.fill(' ')
            if(error!=null) { input.fill(' ');prev?.fill(' ');toast(error);return@btn }
            listOfNotNull(pass,repeat,current,access).forEach { it.text.clear() }
            work({
                try {
                    when {
                        login->cloud.login(e,input,admin)
                        change->{cloud.changePassword(e,requireNotNull(prev),input);null}
                        else->{cloud.register(e,display,code,input,mode);null}
                    }
                } finally {input.fill(' ');prev?.fill(' ')}
            }) { identity->
                when {
                    identity!=null && identity.change->forceChange(identity)
                    identity!=null->enter(identity,e)
                    else->{
                        locked()
                        toast(when {change->"Password changed. Sign in again.";setup->"Use Admin Login and change your temporary password.";mode=="signup"->"Account ready. Log in to your workspace.";else->"Sign in with your updated password."})
                        if(setup) go { auth("admin",e) }
                    }
                }
            }
        }
        if(admin)btn("First Admin setup") { go { auth("bootstrap") } }
        if(change)btn("Logout") { signOut() }
    }
}
internal fun MainActivity.forceChange(identity:Identity) {
    locked()
    root { auth("change",identity.email) }
}
private fun MainActivity.signOut() {
    work({ cloud.logout() }) { remote->
        locked()
        toast(if(remote) "Signed out" else "Device locked. Server logout could not be confirmed.")
    }
}
fun MainActivity.language() {
    choose("Date display language",listOf("English","اردو")) {
        getSharedPreferences("display",0).edit().putString("locale",if(it==0) "en" else "ur").apply()
        render()
    }
}
fun MainActivity.privacy() {
    body.label("Privacy Policy",24)
    body.label("Your email identifies your private app account. Employee registration uses a company code; employee mailbox ownership is not independently verified. Business contacts, addresses, financial entries and account activity are stored locally and synchronized with the business Cloudflare Worker and D1 database. Employees can manage their own workspace. Authorized administrators can read synchronized employee business records, including names, phone numbers, addresses and financial entries. The app does not access Google accounts, private email or personal files. Audit entries are retained for business security. Ask the owner to deactivate access or review retention. Device logout locks local data without deleting it. License credentials stay on the device. Do not enter passwords in notes. No monitoring of personal email, contacts or location.")
}
fun MainActivity.about() {
    body.label("Business Manager Pro",24)
    body.label("Version 1.0.0 • Private Android edition\ncom.awasigogera.business")
}
fun MainActivity.accountMenu() {
    val u=user?:return
    with(body) {
        label(owner+" • "+syncStatus)
        btn("Sync now") { synchronize() }
        btn("Account • "+u.email) {
            go {
                body.label(u.email,19)
                body.label(if(u.admin) "Administrator" else "Employee")
                body.btn("Change password") { go { auth("change",u.email) } }
                body.btn("Logout") { confirm("Sign out and lock this device?") { signOut() } }
            }
        }
        if(u.admin) btn("Admin Panel",true) { adminPanel() }
        if(u.admin) btn("Employee access setup") { employeeAccessSetup() }
        btn("Language") { language() }
        btn("Privacy Policy") { go { privacy() } }
        btn("About App") { go { about() } }
    }
}
fun MainActivity.synchronize(accept:Boolean=false) {
    val u=user?:return
    if(busy)return
    syncStatus="Failed"
    work({
        val verified=cloud.resume()
        if(verified!=null && !verified.change && verified.email==u.email &&
            verified.email==owner && verified.admin==u.admin && cloud.online)
            cloud.sync(verified,owner,store,accept)
        verified
    }) { if(applySession(it)) refresh() }
}
fun MainActivity.resolveConflict() {
    confirm("Another version exists. Cancel to keep unsent records. Replace with the server version and keep a local recovery copy?") { synchronize(true) }
}
