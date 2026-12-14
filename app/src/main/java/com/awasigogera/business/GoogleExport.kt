package com.awasigogera.business

import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity as GoogleIdentity
import com.google.android.gms.common.api.Scope
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.*

fun MainActivity.authorizeExport(sheet:Boolean) {
    val u=user?.takeIf { it.admin && cloud.online }?:return
    confirm("Export $owner to ${u.email}? This creates a new private "+(if(sheet) "spreadsheet." else "Drive JSON export.")+" No credentials are included.") {
        sheetRequested=sheet
        val request=AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.file"),Scope("email"))).build()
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
    val u=user?.takeIf { it.admin }?:return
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
        require(cloud.resume()?.admin==true && cloud.online)
        require(api("https://www.googleapis.com/oauth2/v3/userinfo").getString("email")==u.email) { "Use the approved admin account" }
        cloud.audit(u,"export "+(if(sheet) "Sheets" else "Drive")+" "+scope)
        val name="Business Manager Pro "+today()
        if(sheet) {
            val data=JSONArray()
            fun row(columns:List<String>) {
                val values=JSONArray()
                for(cell in columns) values.put(JSONObject().put("userEnteredValue",JSONObject().put("stringValue",cell)))
                data.put(JSONObject().put("values",values))
            }
            row(listOf("ID","Type","Name","Date","Amount","Initial paid","Account ID","Reference"))
            rows.forEach { row(listOf(it.code,it.kind.name,it.name,it.date,decimal(it.total),decimal(it.paid),it.party.toString(),it.ref)) }
            val grid=JSONObject().put("rowData",data)
            val document=JSONObject().put("properties",JSONObject().put("title",name))
                .put("sheets",JSONArray().put(JSONObject().put("data",JSONArray().put(grid))))
            require(document.toString().toByteArray().size<=1900000) { "Export exceeds size limit" }
            api("https://sheets.googleapis.com/v4/spreadsheets",document.toString())
        } else {
            val boundary=java.util.UUID.randomUUID().toString()
            val meta=JSONObject().put("name","$name.json")
            val body="--$boundary\r\nContent-Type: application/json\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/json\r\n\r\n${store.payload()}\r\n--$boundary--\r\n"
            require(body.toByteArray().size<=4900000) { "Export exceeds size limit" }
            api("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart",body,"multipart/related; boundary=$boundary")
        }
    }) { toast("Export saved in approved Google account") }
}
