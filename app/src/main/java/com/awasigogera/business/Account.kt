package com.awasigogera.business

import android.widget.EditText
import android.view.View
import android.view.autofill.AutofillManager
import android.widget.PopupMenu

fun MainActivity.overflow(anchor:View) {
    val menu=PopupMenu(this,anchor)
    listOf("Privacy Policy","App Language","About").forEach { menu.menu.add(it) }
    // Employees get their remaining business tools and account controls here;
    // the primary employee workspace stays limited to three actions.
    if(user?.admin==false) menu.menu.add("More Tools")
    if(user!=null) menu.menu.add("My Account")
    // Keep owner access inside the top overflow; never expose it in the employee workspace.
    if(user==null || user?.admin==true) menu.menu.add("Admin")
    menu.setOnMenuItemClickListener {
        when(it.title.toString()){
            "App Language"->language()
            "Privacy Policy"->go { privacy() }
            "About"->go { about() }
            "More Tools"->go { menu() }
            "My Account"->go {
                body.label("My Account",24)
                accountMenu()
            }
            "Admin"->when {
                user==null->go {
                    body.label("Admin access",24)
                    body.btn("Admin Login",true) { go { auth("admin","basittv01@gmail.com") } }
                }
                user?.admin==true && cloud.online->go {
                    body.label("Admin access",24)
                    body.btn("Admin Panel",true) { adminPanel() }
                    body.btn("Employee access setup") { employeeAccessSetup() }
                }
                user?.admin==true->toast("Connect to the internet to open Admin tools")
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
            label("Private workspace • Employees create their own accounts. Authorized Admins can review synchronized business records.")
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
private fun EditText.allowPasswordManager(vararg hints:String) {
    importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_YES
    setAutofillHints(*hints)
}
private fun MainActivity.commitPasswordManagerSave() {
    getSystemService(AutofillManager::class.java)?.commit()
}
internal fun validNewPassword(chars:CharArray)=chars.size in 6..128 && chars.none { it.isISOControl() } && chars.any { !it.isWhitespace() }
private fun MainActivity.auth(mode:String,address:String="") {
    val admin=mode=="admin"
    val login=admin||mode=="login"
    val bootstrap=mode=="bootstrap"
    val change=mode=="change"
    val signup=mode=="signup"
    with(body) {
        if(mode=="login"||mode=="signup"||mode=="admin"||bootstrap) box(true).apply {
            label("Business Manager Pro",18).layoutParams=android.widget.LinearLayout.LayoutParams(0,-2,4f)
            lateinit var more:android.widget.Button
            more=btn("⋮") { overflow(more) }
            more.contentDescription="More"
        }
        label(when(mode) {
            "admin"->"Admin Login"
            "bootstrap"->"First-time Admin Setup"
            "signup"->"Sign Up"
            "change"->"Change Password"
            else->"Employee Login"
        },24)
        label("Use your Business Manager Pro password. Never enter a Gmail password.")
        label("If Google Password Manager is enabled on this phone, it can offer to save and autofill this app login.")
        val email=field("Email *",address,33).apply {
            if(!bootstrap) allowPasswordManager(View.AUTOFILL_HINT_USERNAME,View.AUTOFILL_HINT_EMAIL_ADDRESS)
            isEnabled=!bootstrap
            if(change) {
                keyListener=null
                isFocusable=false
                isFocusableInTouchMode=false
                isCursorVisible=false
            }
        }
        val bootstrapCode=if(bootstrap)field("One-time setup code *","",129).apply { protect() } else null
        fun normalized()=email.text.toString().trim().lowercase()
        val name=if(signup)field("Display name *") else null
        if(mode=="signup")label("Your authorized Admin can view synchronized business records, including customer names, phone numbers and addresses. Your email is an app login identifier, not a verified Google account.")
        val current=if(change)field("Current app password *","",129).apply {
            protect()
            allowPasswordManager(View.AUTOFILL_HINT_PASSWORD)
        } else null
        if(bootstrap)label("Enter the one-time setup code provided for your Admin account. Use a temporary app password of 6–128 characters; change it immediately after setup.")
        else if(!login)label("Use 6–128 characters. A longer, unique password is recommended, especially for Admin.")
        val pass=field(if(bootstrap) "Temporary app password *" else if(login) "App password *" else "New app password *","",129).apply {
            protect()
            when {
                login->allowPasswordManager(View.AUTOFILL_HINT_PASSWORD)
                !bootstrap->allowPasswordManager("newPassword")
            }
        }
        val repeat=if(!login)field("Confirm app password *","",129).apply { protect() } else null
        btn(when {login->"Log In";bootstrap->"Create Admin";change->"Change password";else->"Create account"},true) {
            val e=normalized()
            val display=name?.text?.toString()?.trim().orEmpty()
            val setupCode=bootstrapCode?.text?.toString()?.trim()?.lowercase().orEmpty()
            val input=pass.secretChars()
            val other=repeat?.secretChars()
            val prev=current?.secretChars()
            val error=when{
                !android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()->"Check email"
                name!=null && display.length !in 2..100->"Check name"
                input.isEmpty() || input.size>128->"Check app password"
                !login && !validNewPassword(input)->"Use 6–128 characters for your app password"
                bootstrap && !setupCode.matches(Regex("[0-9a-f]{64}"))->"Enter the one-time Admin setup code"
                other!=null && !input.contentEquals(other)->"Passwords do not match"
                prev!=null && (prev.isEmpty()||prev.contentEquals(input))->"Enter current and different new passwords"
                else->null
            }
            other?.fill(' ')
            if(error!=null) { input.fill(' ');prev?.fill(' ');toast(error);return@btn }
            work({
                try {
                    when {
                        login->cloud.login(e,input,admin)
                        bootstrap->cloud.bootstrapAdmin(e,setupCode,input)
                        change->{cloud.changePassword(e,requireNotNull(prev),input);null}
                        else->{val loginPassword=input.copyOf();try{cloud.register(e,display,input);cloud.login(e,loginPassword,false)}finally{loginPassword.fill(' ')}}
                    }
                } finally {input.fill(' ');prev?.fill(' ')}
            }) { identity->
                val saveCredentials=(identity!=null && !identity.change && !bootstrap) || (change && identity==null)
                if(saveCredentials) commitPasswordManagerSave()
                listOfNotNull(pass,repeat,current,bootstrapCode).forEach { it.text.clear() }
                when {
                    identity!=null && identity.change->forceChange(identity)
                    identity!=null->enter(identity,e)
                    else->{
                        locked()
                        toast(when {change->"Password changed. Sign in again.";mode=="signup"->"Account ready. Log in to your workspace.";else->"Sign in with your updated password."})
                    }
                }
            }
        }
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
    body.label("Your email identifies your private app account. Employee registration is immediate; employee mailbox ownership is not independently verified. Do not register with someone else's email. Business contacts, addresses, financial entries and account activity are stored locally and synchronized with the business Cloudflare Worker and D1 database. Employees can manage their own workspace. Authorized administrators can read synchronized employee business records, including names, phone numbers, addresses and financial entries. The app does not access Google accounts, private email or personal files. Audit entries are retained for business security. Ask the owner to deactivate access or review retention. Device logout locks local data without deleting it. Synchronized business records are restored on a new device after login. Unsynced offline changes and local license credentials cannot be restored from the server. Do not enter passwords in notes. No monitoring of personal email, contacts or location.")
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
        btn("Language") { language() }
        btn("Privacy Policy") { go { privacy() } }
        btn("About App") { go { about() } }
    }
}
fun MainActivity.synchronize(accept:Boolean=false) {
    val u=user?:return
    if(busy)return
    syncStatus="Syncing"
    updateSyncIndicator(syncPending)
    work({
        val verified=cloud.resume()
        if(verified!=null && !verified.change && verified.email==u.email &&
            verified.email==owner && verified.admin==u.admin && cloud.online) {
            runCatching { cloud.reportSyncStatus(owner,store) }
            try {
                cloud.sync(verified,owner,store,accept)
            } catch(e:Exception) {
                runCatching { if(cloud.online) cloud.reportSyncStatus(owner,store) }
                if(e is java.io.IOException || e is Quota || e is Unavailable) enqueuePending(false)
                throw e
            }
            syncFailed=false
            runCatching { cloud.reportSyncStatus(owner,store) }
        } else if(verified!=null && !cloud.online) enqueuePending(false)
        verified
    }) { if(applySession(it)) refresh() }
}
fun MainActivity.resolveConflict() {
    confirm("Another version exists. Cancel to keep unsent records. Replace with the server version and keep a local recovery copy?") { synchronize(true) }
}
