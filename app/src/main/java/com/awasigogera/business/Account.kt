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
            label("Private workspace • Employees need approval. Authorized Admins can review synchronized business records.")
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
    val verify=!change && !login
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
            "reset"->"Reset Password"
            else->"Employee Login"
        },24)
        label("Use your Business Manager Pro password. Never enter a Gmail password.")
        val email=field("Email *",address,33).apply { isEnabled=!change }
        fun normalized()=email.text.toString().trim().lowercase()
        val name=if(setup||mode=="signup")field("Display name *") else null
        var googleToken:String?=null
        if(mode=="signup")label("Your authorized Admin can view synchronized business records, including customer names, phone numbers and addresses.")
        if(verify)btn("Verify with Google") {
            val e=normalized()
            if(!e.endsWith("@gmail.com")||!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) toast("Enter your Gmail address")
            else work({ cloud.googleClientId() }) { clientId->
                val options=com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
                    com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail().requestIdToken(clientId).setAccountName(e).build()
                val client=com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(this@auth,options)
                client.signOut().addOnCompleteListener(this@auth) {
                    googleVerification={ token->googleToken=token; toast("Google verification received") }
                    try { startActivityForResult(client.signInIntent,53) }
                    catch(_:android.content.ActivityNotFoundException) {
                        googleVerification=null
                        toast("Google verification unavailable")
                    }
                }
            }
        }
        val current=if(change)field("Current app password *","",129).apply { protect() } else null
        if(!login && !setup)label("Use 15–128 characters with at least 7 different characters.")
        val pass=field(if(setup) "Temporary app password *" else if(login) "App password *" else "New app password *","",129).apply { protect() }
        val repeat=if(!login)field("Confirm app password *","",129).apply { protect() } else null
        btn(when {login->"Log In";setup->"Verify and set up";change->"Change password";else->"Verify and submit"},true) {
            val e=normalized()
            val display=name?.text?.toString()?.trim().orEmpty()
            val verification=googleToken
            var pendingApproval=false
            val input=pass.secretChars()
            val other=repeat?.secretChars()
            val prev=current?.secretChars()
            val error=when{
                !android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()->"Check email"
                name!=null && display.length !in 2..100->"Check name"
                verify && verification==null->"Verify your Google account"
                input.isEmpty() || input.size>128->"Check app password"
                !login && !setup && !strong(input)->"Choose a stronger password"
                setup && input.size<10->"Temporary password needs at least 10 characters"
                other!=null && !input.contentEquals(other)->"Passwords do not match"
                prev!=null && (prev.isEmpty()||prev.contentEquals(input))->"Enter current and different new passwords"
                else->null
            }
            other?.fill(' ')
            if(error!=null) { input.fill(' ');prev?.fill(' ');toast(error);return@btn }
            listOfNotNull(pass,repeat,current).forEach { it.text.clear() }
            work({
                try {
                    when {
                        login->cloud.login(e,input,admin)
                        change->{cloud.changePassword(e,requireNotNull(prev),input);null}
                        else->{pendingApproval=cloud.register(e,display,requireNotNull(verification),input,mode);null}
                    }
                } finally {input.fill(' ');prev?.fill(' ')}
            }) { identity->
                when {
                    identity!=null && identity.change->forceChange(identity)
                    identity!=null->enter(identity,e)
                    else->{
                        locked()
                        toast(when {change->"Password changed. Sign in again.";setup->"Use Admin Login and change your temporary password.";mode=="signup"->if(pendingApproval) "Account pending owner approval." else "Account ready. Log in to your workspace.";else->"Sign in with your updated password."})
                        if(setup) go { auth("admin",e) }
                    }
                }
            }
        }
        if(login) btn("Forgot password?") { go { auth("reset") } }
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
    body.label("Your email is verified to manage access. Business contacts, addresses, financial entries and account activity are stored locally and synchronized with the business Cloudflare Worker and D1 database. Employees can manage their own workspace. Authorized administrators can read synchronized employee business records, including names, phone numbers, addresses and financial entries. Private Google files and email stay with their owners. Audit entries are retained for business security. Ask the owner to deactivate access or review retention. Device logout locks local data without deleting it. License credentials stay on the device. Do not enter passwords in notes. No monitoring of personal email, contacts or location.")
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
        val verified=cloud.resume()?:throw Denied()
        if(verified.email!=u.email || verified.change || verified.admin!=u.admin && cloud.online ||
            !verified.admin && owner!=verified.email) throw Denied()
        if(cloud.online) cloud.sync(verified,owner,store,accept)
    }) { refresh() }
}
fun MainActivity.resolveConflict() {
    confirm("Another version exists. Cancel to keep unsent records. Replace with the server version and keep a local recovery copy?") { synchronize(true) }
}
