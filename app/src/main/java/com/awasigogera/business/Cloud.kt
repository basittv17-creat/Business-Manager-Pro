package com.awasigogera.business

import android.content.Context
import org.json.*
import java.net.*
import java.util.UUID
import javax.net.ssl.HttpsURLConnection
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.security.NoSuchAlgorithmException
import org.bouncycastle.crypto.PBEParametersGenerator
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator
import org.bouncycastle.crypto.params.KeyParameter

internal data class Identity(val email:String,val admin:Boolean,val until:Long,val change:Boolean=false)
internal class Denied:Exception()
internal class Quota:Exception()
internal class Conflict:Exception()
internal class Unavailable:Exception()

// Android 6/7 do not supply this SecretKeyFactory algorithm. Use the same
// standard PBKDF2-HMAC-SHA256 derivation through the bundled lightweight API,
// without installing a global security provider or changing account proofs.
internal fun legacyPasswordProof(input:CharArray,salt:ByteArray):ByteArray {
    val bytes=PBEParametersGenerator.PKCS5PasswordToUTF8Bytes(input)
    return try {
        val generator=PKCS5S2ParametersGenerator(SHA256Digest())
        generator.init(bytes,salt,600000)
        (generator.generateDerivedMacParameters(256) as KeyParameter).key
    } finally { bytes.fill(0) }
}
internal fun stretch(email:String,input:CharArray):String {
    val salt=("BusinessManagerPro/v1/"+email).toByteArray(Charsets.UTF_8)
    val spec=PBEKeySpec(input,salt,600000,256)
    return try {
        val proof=try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch(_:NoSuchAlgorithmException) { legacyPasswordProof(input,salt) }
        try { proof.joinToString("") { "%02x".format(it) } }
        finally { proof.fill(0) }
    } finally { input.fill(' ');spec.clearPassword() }
}
internal class Cloud(context:Context,private val vault:Vault=Vault(),
    private val exchange:((String,JSONObject,String?)->Pair<Int,JSONObject>)?=null) {
    private val prefs=context.getSharedPreferences("worker-session",0)
    private val base="https://business-manager-pro-api.votingpostermaker.workers.dev"
    var online=false
        private set
    private fun session()=prefs.getString("session",null)?.let { JSONObject(vault.open(it)) }
    fun sessionId()=prefs.getString("id","").orEmpty()
    fun deviceId():String {
        prefs.getString("device",null)?.let { return it }
        val value=UUID.randomUUID().toString()
        check(prefs.edit().putString("device",value).commit())
        return value
    }
    fun clear() {
        online=false
        val device=prefs.getString("device",null)
        val editor=prefs.edit().clear()
        if(device!=null) editor.putString("device",device)
        check(editor.commit())
    }
    private fun request(path:String,data:JSONObject=JSONObject(),authorized:Boolean=true):JSONObject {
        val token=if(authorized)session()?.getString("token")?:throw Denied() else null
        exchange?.let {
            val (status,response)=it(path,data,token)
            if(status!=200) failure(status)
            return response
        }
        val http=URL(base+path).openConnection() as HttpsURLConnection
        try {
            http.connectTimeout=12000; http.readTimeout=18000
            http.instanceFollowRedirects=false
            http.requestMethod="POST"
            http.doOutput=true
            http.setRequestProperty("Content-Type","application/json")
            if(authorized) http.setRequestProperty("Authorization","Bearer "+token)
            val bytes=data.toString().toByteArray()
            http.setFixedLengthStreamingMode(bytes.size)
            http.outputStream.use { it.write(bytes) }
            val status=http.responseCode
            if(status!=200)failure(status)
            return JSONObject(http.inputStream.bufferedReader().use { it.readText() })
        } finally { http.disconnect() }
    }
    private fun failure(status:Int):Nothing {
        when(status) {
                401,403->throw Denied()
                409->throw Conflict()
                429->throw Quota()
                400,413->throw IllegalArgumentException("Check the values, password or code")
                else->throw Unavailable()
        }
    }
    fun bootstrapAdmin(email:String,code:String,password:CharArray):Identity {
        val body=JSONObject().put("email",email).put("name","Owner")
            .put("bootstrapCode",code).put("proof",stretch(email,password))
        return remember(request("/admin/bootstrap",body,false),true)
    }
    fun register(email:String,name:String,password:CharArray):Boolean {
        try {
            return request("/auth/signup",JSONObject().put("email",email).put("name",name)
                .put("proof",stretch(email,password)),false).getBoolean("ok")
        } catch(_:Conflict) {
            throw IllegalArgumentException("Account already exists. Log in with your app password.")
        } catch(_:Denied) {
            throw IllegalArgumentException("This email cannot be used for employee registration.")
        }
    }
    private fun remember(result:JSONObject,fresh:Boolean):Identity {
        val until=System.currentTimeMillis()+1800000
        result.put("until",until).put("renew",System.currentTimeMillis()+480000)
        val editor=prefs.edit().putString("session",vault.seal(result.toString()))
        if(fresh)editor.putString("id",UUID.randomUUID().toString())
        check(editor.commit())
        online=true
        return Identity(result.getString("email"),result.getBoolean("admin"),until,result.getBoolean("change"))
    }
    fun login(email:String,password:CharArray,admin:Boolean):Identity {
        val data=JSONObject().put("email",email).put("proof",stretch(email,password))
        return remember(request(if(admin) "/admin/login" else "/auth/login",data,false),true)
    }
    fun changePassword(email:String,current:CharArray,replacement:CharArray) {
        val body=JSONObject().put("current",stretch(email,current)).put("proof",stretch(email,replacement))
        request("/auth/change",body)
        clear()
    }
    fun logout():Boolean {
        return try {
            val s=session()?:return true
            if(s.getLong("renew")<=System.currentTimeMillis()) resume()
            request("/auth/logout")
            true
        } catch(_:Exception) { false } finally { clear() }
    }
    fun resume():Identity? {
        online=false
        val s=session()?:return null
        try {
            if(s.getLong("renew")<=System.currentTimeMillis()) {
                return remember(request("/auth/refresh",JSONObject().put("refresh",s.getString("refresh")),false),false)
            }
            val profile=request("/me")
            require(profile.getString("email")==s.getString("email"))
            val admin=profile.getBoolean("admin")
            val change=profile.getBoolean("change")
            if(s.getBoolean("admin")!=admin || s.getBoolean("change")!=change) {
                s.put("admin",admin).put("change",change)
                check(prefs.edit().putString("session",vault.seal(s.toString())).commit())
            }
            online=true
            return Identity(s.getString("email"),admin,s.getLong("until"),change)
        } catch(_:Denied) { clear();return null }
        catch(e:Exception) {
            if(e !is java.io.IOException && e !is Quota && e !is Unavailable)throw e
            val until=s.getLong("until")
            if(s.getBoolean("change") ||
                until-System.currentTimeMillis() !in 1L..1800000L)return null
            // Keep a still-valid local Admin session during transient network/Cloudflare outages.
            // Admin-only server data remains unavailable while online=false and is re-authorized by the Worker.
            return Identity(s.getString("email"),s.getBoolean("admin"),until,s.getBoolean("change"))
        }
    }
    private fun pages(path:String,key:String):List<JSONObject> {
        val result=mutableListOf<JSONObject>()
        do {
            val rows=request(path,JSONObject().put("offset",result.size)).getJSONArray(key)
            for(i in 0 until rows.length())result.add(rows.getJSONObject(i))
        }while(rows.length()==100)
        return result
    }
    fun exportAudit(owner:String,sheet:Boolean) {
        request("/export",JSONObject().put("owner",owner).put("format",if(sheet) "sheets" else "drive"))
    }
    fun members()=pages("/admin/overview","employees")
    fun adminOverview():JSONObject {
        val first=request("/admin/overview",JSONObject().put("offset",0))
        val merged=JSONArray()
        var offset=0
        while(true) {
            val page=if(offset==0) first else request("/admin/overview",JSONObject().put("offset",offset))
            val rows=page.getJSONArray("employees")
            for(i in 0 until rows.length()) merged.put(rows.getJSONObject(i))
            if(rows.length()<100) break
            offset+=rows.length()
        }
        first.put("employees",merged)
        return first
    }
    fun records(employee:String,kind:String,search:String,from:String,to:String,offset:Int):JSONObject =
        request("/admin/records",JSONObject().put("employee",employee).put("kind",kind)
            .put("search",search).put("from",from).put("to",to).put("offset",offset))
    fun status(email:String,status:String)=request("/owner/status",JSONObject().put("email",email).put("status",status))
    fun reportSyncStatus(owner:String,store:Store) {
        if(!online || sessionId().isBlank()) return
        val queued=store.pendingCount()
        val pending=if(store.state().second) maxOf(queued,1) else queued
        request("/sync/status",JSONObject().put("owner",owner).put("device",deviceId())
            .put("pendingCount",pending).put("localRevision",store.state().first)
            .put("state",if(pending>0) "PENDING" else "SYNCED"))
    }
    fun sync(user:Identity,owner:String,store:Store,acceptRemote:Boolean=false) {
        check(online && !user.change && user.email==owner)
        if(!acceptRemote)while(true){
            val op=store.next()?:break
            store.acknowledge(op,request("/sync/push",op).getLong("revision"))
        }
        var revision=-1L
        var preferences:JSONObject?=null
        val entries=JSONArray()
        val changes=JSONArray()
        do {
            val response=request("/sync/pull",JSONObject().put("owner",owner).put("offset",changes.length()))
            if(revision!=-1L && revision!=response.getLong("revision")) throw Conflict()
            revision=response.getLong("revision")
            if(!acceptRemote && revision==store.state().first)return
            val rows=response.getJSONArray("rows")
            for(i in 0 until rows.length()){
                val r=rows.getJSONObject(i)
                if(r.getLong("local_id")==0L)preferences=JSONObject(r.getString("payload"))
                else if(r.getInt("deleted")==0)entries.put(JSONObject(r.getString("payload")))
                changes.put(JSONObject().put("recordId",r.getLong("local_id")).put("ownerUserId",owner)
                    .put("assignedEmployeeId",owner).put("createdByUserId",r.getString("creator"))
                    .put("updatedByUserId",r.getString("actor")).put("updatedAt",r.getLong("updated"))
                    .put("deleted",r.getInt("deleted")).put("uuid",r.getString("uuid")).put("version",r.getLong("version")))
            }
        }while(rows.length()==50)
        if(revision<store.state().first && !acceptRemote)throw Conflict()
        store.receive(JSONObject().put("settings",preferences).put("entries",entries).put("changes",changes).toString(),revision)
    }
}
