package com.awasigogera.business

import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.*
import android.os.CancellationSignal
import java.util.concurrent.Executor

private fun MainActivity.google() {
    val option=GetGoogleIdOption.Builder().setFilterByAuthorizedAccounts(false)
        .setServerClientId(BuildConfig.WEB_CLIENT_ID).setAutoSelectEnabled(false).build()
    val request=GetCredentialRequest.Builder().addCredentialOption(option).build()
    CredentialManager.create(this).getCredentialAsync(this,request,CancellationSignal(),
        Executor { runOnUiThread(it) },object:CredentialManagerCallback<GetCredentialResponse,GetCredentialException> {
            override fun onError(e:GetCredentialException) { toast("Google sign-in unavailable or cancelled") }
            override fun onResult(result:GetCredentialResponse) {
                val token=runCatching { GoogleIdTokenCredential.createFrom(result.credential.data).idToken }.getOrNull()
                if(token==null) toast("Google identity required")
                else work({ cloud.login(token) }) { enter(it,it.email) }
            }
        })
}
fun MainActivity.loginPage() {
    with(body) {
        label("Business Manager Pro",26)
        label("Private business workspace",19)
        label("Only approved Google accounts can sign in. Login and business activity are recorded for security.")
        if(cloud.configured) btn("Sign in with Google",true) { google() }
        else label("Owner setup required. Configure Firebase and Google sign-in before use.")
        btn("Privacy Policy") { go { privacy() } }
        btn("About App") { go { about() } }
    }
}
fun MainActivity.privacy() {
    body.label("Privacy Policy",24)
    body.label("Google verifies your identity. We do not collect your Gmail password. Account email, role, business contacts, addresses, inventory, sales, payments and work activity are used for account access, records and audit. Approved data can sync to the business Firebase project. License credentials remain local. Do not enter secrets in notes. Employees see their own workspace. Authorized administrators can review and edit business records. Login and change history are retained for business security until removed by the owner. Ask your administrator to deactivate your account or request removal. Logout locks local records and clears the session. No tracking of personal email, location or contacts.")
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
        btn("Employee Login / Account") {
            go {
                body.label(u.email,19)
                body.label(if(u.admin) "Administrator" else "Employee")
                body.btn("Logout") {
                    confirm("Sign out and lock this device?") {
                        work({ try { if(cloud.online) cloud.audit(u,"logout") } catch(_:Exception) { } finally { cloud.clear() } }) { locked() }
                    }
                }
            }
        }
        if(u.admin) btn("Admin Panel",true) { adminPanel() }
        if(owner!=u.email) btn("Return to my workspace") { enter(u,u.email) }
        btn("Language") {
            choose("Date display language",listOf("English","اردو")) {
                getSharedPreferences("display",0).edit().putString("locale",if(it==0) "en" else "ur").apply()
                toast("Date display updated")
            }
        }
        btn("Privacy Policy") { go { privacy() } }
        btn("About App") { go { about() } }
    }
}
fun MainActivity.synchronize(accept:Boolean=false) {
    val u=user?:return
    syncStatus="Failed"
    work({
        val verified=cloud.resume()?:throw Denied()
        if(verified.email!=u.email || verified.admin!=u.admin && cloud.online) throw Denied()
        if(cloud.online) cloud.sync(verified,owner,store,accept)
    }) { refresh() }
}
fun MainActivity.resolveConflict() {
    confirm("Another device changed this ledger. Keep local records by cancelling. Replace with the server version and keep a local recovery copy?") {
        synchronize(true)
    }
}
fun MainActivity.adminPanel() {
    val u=user?.takeIf { it.admin && cloud.online }?:return
    work({ cloud.members() to cloud.overview() }) { (list,overview)->
        go {
            with(body) {
                label("Admin Panel",24)
                val employees=list.filterNot { it.admin }
                label("Synced customers "+overview.values.sumOf { it.first }+" • Sales "+overview.values.sumOf { it.second })
                label("Employees ${employees.size} • Active ${employees.count { it.active }} • Disabled ${employees.count { !it.active }}")
                btn("Approve employee",true) {
                    go {
                        val name=body.field("Display name *")
                        val email=body.field("Google email *","",33)
                        body.btn("Approve",true) {
                            val address=email.text.toString().trim().lowercase()
                            if(name.text.isBlank() || list.any { it.email==address }) toast("Check name and email")
                            else work({ cloud.change(u,Cloud.Member(address,name.text.toString(),false,true,System.currentTimeMillis()),"approve") }) {
                                toast("Approved"); root { menu() }; adminPanel()
                            }
                        }
                    }
                }
                btn("Audit history") { work({ cloud.history() }) { events->go { body.label("Audit",22); events.forEach { body.label(it) } } } }
                for(m in list) box(card=true).apply {
                    label(m.name+" • "+m.email,18)
                    label("Customers "+(overview[m.email]?.first?:0)+" • Sales "+(overview[m.email]?.second?:0))
                    label((if(m.admin) "Admin" else "Employee")+" • "+(if(m.active) "Active" else "Disabled")+" • "+java.util.Date(m.created))
                    btn("Open customers & accounts") { enter(u,m.email) }
                    if(m.email!=u.email) {
                        fun change(next:Cloud.Member,action:String) {
                            confirm(action+" • "+m.email+"?") {
                                work({ cloud.change(u,next,action) }) { toast("Updated"); root { menu() }; adminPanel() }
                            }
                        }
                        val status=if(m.active) "Deactivate" else "Activate"
                        btn(status) { change(m.copy(active=!m.active),status) }
                        val role=if(m.admin) "Make employee" else "Make admin"
                        btn(role) { change(m.copy(admin=!m.admin),role) }
                    }
                }
            }
        }
    }
}
