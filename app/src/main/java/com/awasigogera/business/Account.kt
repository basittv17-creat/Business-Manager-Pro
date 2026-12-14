package com.awasigogera.business

import android.widget.EditText
import android.view.View
import android.widget.PopupMenu

fun MainActivity.overflow(anchor:View) {
    val menu=PopupMenu(this,anchor)
    listOf("Language","Privacy Policy","About","Admin").forEach { menu.menu.add(it) }
    menu.setOnMenuItemClickListener {
        when(it.title.toString()){
            "Language"->language()
            "Privacy Policy"->go { privacy() }
            "About"->go { about() }
            "Admin"->when {
                user==null->go { auth("admin") }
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
            label("Private workspace • Employees need approval. Account and business activity are recorded.")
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
        if(verify)btn("Send verification code") {
            val e=normalized()
            if(!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) toast("Check email")
            else work({ cloud.code(e,mode) }) {
                toast("If this address can use this option, a code will arrive by email. The code expires in 10 minutes.")
            }
        }
        val otp=if(verify)field("Email verification code *","",129).apply { protect() } else null
        val current=if(change)field("Current app password *","",129).apply { protect() } else null
        if(!login && !setup)label("Use 15–128 characters with at least 7 different characters.")
        val pass=field(if(setup) "Temporary app password *" else if(login) "App password *" else "New app password *","",129).apply { protect() }
        val repeat=if(!login)field("Confirm app password *","",129).apply { protect() } else null
        btn(when {login->"Log In";setup->"Verify and set up";change->"Change password";else->"Verify and submit"},true) {
            val e=normalized()
            val display=name?.text?.toString()?.trim().orEmpty()
            val code=otp?.text?.toString()?.trim().orEmpty()
            val input=pass.secretChars()
            val other=repeat?.secretChars()
            val prev=current?.secretChars()
            val error=when{
                !android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()->"Check email"
                name!=null && display.length !in 2..100->"Check name"
                verify && code.length!=24->"Enter the verification code"
                input.isEmpty() || input.size>128->"Check app password"
                !login && !setup && !strong(input)->"Choose a stronger password"
                setup && input.size<10->"Temporary password needs at least 10 characters"
                other!=null && !input.contentEquals(other)->"Passwords do not match"
                prev!=null && (prev.isEmpty()||prev.contentEquals(input))->"Enter current and different new passwords"
                else->null
            }
            other?.fill(' ')
            if(error!=null) { input.fill(' ');prev?.fill(' ');toast(error);return@btn }
            listOfNotNull(pass,repeat,current,otp).forEach { it.text.clear() }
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
                        toast(when {change->"Password changed. Sign in again.";setup->"Use Admin Login and change your temporary password.";mode=="signup"->"Request submitted. Approval may be required.";else->"Sign in with your updated password."})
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
    body.label("Your email is verified to manage access. Business contacts, addresses, financial entries and account activity are stored locally and synchronized with the business Cloudflare Worker and D1 database. Employees see their workspace. Administrators can inspect and edit authorized accounts and records. Audit entries are retained for business security. Ask the owner to deactivate access or review retention. Device logout locks local data without deleting it. License credentials stay on the device. Do not enter passwords in notes. No monitoring of personal email, contacts or location.")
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
        if(owner!=u.email) btn("Return to my workspace") { enter(u,u.email) }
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
fun MainActivity.adminPanel() {
    val u=user?.takeIf { it.admin && cloud.online }?:run { toast("Online Admin login required");return }
    work({ cloud.members() }) { list->
        go {
            with(body) {
                label("Admin Panel",24)
                val staff=list.filter { it.getString("role")=="EMPLOYEE" }
                label("Customers "+list.sumOf { it.getLong("customers") }+" • Sales "+list.sumOf { it.getLong("sales") })
                label("Employees ${staff.size} • Active ${staff.count { it.getString("status")=="ACTIVE" }} • Disabled ${staff.count { it.getString("status")=="DISABLED" }}")
                btn("Invite employee",true) {
                    go {
                        val email=body.field("Employee email *","",33)
                        body.btn("Send invitation",true) {
                            val e=email.text.toString().trim().lowercase()
                            work({ cloud.invite(e) }) { toast("Invitation sent");onBackPressed() }
                        }
                    }
                }
                btn("Audit history") { work({ cloud.history() }) { events->go { body.label("Audit",22); events.forEach { body.label(it) } } } }
                for(m in list) box(card=true).apply {
                    val email=m.getString("email")
                    val status=m.getString("status")
                    label(m.getString("display_name")+" • "+email,18)
                    label("Customers "+m.getLong("customers")+" • Sales "+m.getLong("sales")+" • Records "+m.getLong("records"))
                    label(m.getString("role")+" • "+status+" • "+m.getString("created_at"))
                    btn("Open customers & accounts") { enter(u,email) }
                    if(m.getString("role")=="EMPLOYEE") {
                        val action=when(status){"PENDING"->"Approve";"DISABLED"->"Activate";else->"Deactivate"}
                        btn(action) {
                            confirm("$action • $email?") {
                                work({ cloud.status(email,if(status=="ACTIVE") "DISABLED" else "ACTIVE") }) {
                                    toast("Updated"); root { menu() }; adminPanel()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
