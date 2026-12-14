package com.awasigogera.business

import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity as GoogleIdentity
import com.google.android.gms.common.api.Scope
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.*

fun MainActivity.authorizeExport(sheet:Boolean) {
    val u=user?.takeIf { it.email==owner }?:return
    confirm("Export $owner to ${u.email}? This creates a new private "+(if(sheet) "spreadsheet." else "Drive JSON export.")+" No credentials are included.") {
        sheetRequested=sheet
        val request=AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.file"),Scope("https://www.googleapis.com/auth/userinfo.email"))).build()
        GoogleIdentity.getAuthorizationClient(this).authorize(request).addOnSuccessListener(this) {
            if(it.hasResolution()) {
                try { startIntentSenderForResult(requireNotNull(it.pendingIntent).intentSender,52,null,0,0,0) }
                catch(_:Exception) { toast("Google authorization unavailable") }
            } else sendReport(it.accessToken)
        }.addOnFailureListener(this) { toast("Export authorization declined") }
    }
}
fun MainActivity.googleResult(intent:Intent) {
    runCatching { GoogleIdentity.getAuthorizationClient(this).getAuthorizationResultFromIntent(intent) }
        .onSuccess { sendReport(it.accessToken) }.onFailure { toast("Export cancelled") }
}
private fun MainActivity.sendReport(token:String?) {
    val u=user?.takeIf { it.email==owner }?:return
    if(token==null) return
    val sheet=sheetRequested
    val rows=book.rows
    val scope=owner
    work({
        fun api(url:String,body:String?=null,mime:String="application/json"):JSONObject {
            val http=URL(url).openConnection() as HttpsURLConnection
            try {
                http.connectTimeout=10000; http.readTimeout=20000; http.instanceFollowRedirects=false
                http.setRequestProperty("Authorization","Bearer $token")
                if(body!=null) {
                    http.doOutput=true
                    http.setRequestProperty("Content-Type",mime)
                    http.outputStream.use { it.write(body.toByteArray()) }
                }
                if(http.responseCode==429) throw Quota()
                check(http.responseCode in 200..299)
                return JSONObject(http.inputStream.bufferedReader().use { it.readText() })
            } finally { http.disconnect() }
        }
        val verified=cloud.resume()
        require(verified?.email==u.email && cloud.online && !verified.change)
        val account=api("https://www.googleapis.com/oauth2/v3/userinfo")
        require(account.getBoolean("email_verified") && account.getString("email").equals(u.email,ignoreCase=true)) {
            "Authorize the same Gmail address used by this workspace"
        }
        cloud.exportAudit(scope,sheet)
        val name="Business Manager Pro "+today()
        if(sheet) {
            val tabs=JSONArray()
            val groups=linkedMapOf(
                "Customers" to setOf(Kind.Customer),"Vendors" to setOf(Kind.Vendor),
                "Stock" to setOf(Kind.Stock),"Sales" to setOf(Kind.Sale),"Expenses" to setOf(Kind.Expense),
                "Purchases" to setOf(Kind.Stock),"Transactions" to setOf(Kind.Receipt,Kind.Payment)
            )
            fun row(columns:List<String>):JSONObject {
                val values=JSONArray()
                for(cell in columns) values.put(JSONObject().put("userEnteredValue",JSONObject().put("stringValue",cell)))
                return JSONObject().put("values",values)
            }
            for((title,kinds) in groups) {
                val grid=JSONArray().put(row(listOf("ID","Type","Name","Date","Amount","Initial paid","Account ID","Reference","Phone","Address")))
                rows.filter { it.kind in kinds }.forEach {
                    grid.put(row(listOf(it.code,it.kind.name,it.name,it.date,decimal(it.total),
                        decimal(it.paid),it.party.toString(),it.ref,it.phone,it.address)))
                }
                tabs.put(JSONObject().put("properties",JSONObject().put("title",title))
                    .put("data",JSONArray().put(JSONObject().put("rowData",grid))))
            }
            val document=JSONObject().put("properties",JSONObject().put("title",name)).put("sheets",tabs)
            require(document.toString().toByteArray().size<=1900000) { "Export exceeds size limit" }
            api("https://sheets.googleapis.com/v4/spreadsheets",document.toString())
        } else {
            val boundary=java.util.UUID.randomUUID().toString()
            val meta=JSONObject().put("name","$name.json")
            val body="--$boundary\r\nContent-Type: application/json\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/json\r\n\r\n${store.payload()}\r\n--$boundary--\r\n"
            require(body.toByteArray().size<=4900000) { "Export exceeds size limit" }
            api("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart",body,"multipart/related; boundary=$boundary")
        }
    }) { toast("Snapshot saved in your Google account") }
}
