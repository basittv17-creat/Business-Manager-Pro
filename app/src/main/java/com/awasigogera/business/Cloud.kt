package com.awasigogera.business

import android.content.Context
import android.net.Uri
import org.json.*
import java.net.*
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

internal data class Identity(val email:String,val admin:Boolean,val until:Long)
internal class Denied:Exception()
internal class Quota:Exception()
internal class Conflict:Exception()
internal class Cloud(context:Context) {
    private val prefs=context.getSharedPreferences("session",0)
    private val vault=Vault()
    private val project=BuildConfig.PROJECT_ID
    private val key=BuildConfig.FIREBASE_API_KEY
    val configured=project.isNotBlank() && key.isNotBlank() && BuildConfig.WEB_CLIENT_ID.isNotBlank()
    private val db="projects/$project/databases/(default)/documents"
    private val base="https://firestore.googleapis.com/v1/$db"
    private var token=""
    var online=false
        private set
    private fun request(url:String,body:String?=null,form:Boolean=false):JSONObject {
        val http=URL(url).openConnection() as HttpsURLConnection
        try {
            http.connectTimeout=12000
            http.readTimeout=18000
            http.instanceFollowRedirects=false
            if(url.startsWith(base)) http.setRequestProperty("Authorization","Bearer $token")
            if(body!=null) {
                http.doOutput=true
                http.setRequestProperty("Content-Type",if(form) "application/x-www-form-urlencoded" else "application/json")
                http.outputStream.use { it.write(body.toByteArray()) }
            }
            return when(http.responseCode) {
                200 -> JSONObject(http.inputStream.bufferedReader().use { it.readText() })
                404 -> JSONObject()
                409,412 -> throw Conflict()
                429 -> throw Quota()
                400,401,403 -> throw Denied()
                else -> throw java.io.IOException()
            }
        } finally { http.disconnect() }
    }
    private fun get(path:String)=request("$base/$path").optJSONObject("fields")
    private fun JSONObject.str(k:String)=optJSONObject(k)?.optString("stringValue").orEmpty()
    private fun JSONObject.num(k:String)=optJSONObject(k)?.optLong("integerValue")?:0L
    private fun JSONObject.flag(k:String)=optJSONObject(k)?.optBoolean("booleanValue")==true
    private fun fields(map:Map<String,Any>):JSONObject {
        val result=JSONObject()
        for((k,v) in map) result.put(k,when(v) {
            is Boolean->JSONObject().put("booleanValue",v)
            is Number->JSONObject().put("integerValue",v.toString())
            else->JSONObject().put("stringValue",v)
        })
        return result
    }
    fun sessionId()=prefs.getString("sessionId","").orEmpty()
    fun clear() {
        token=""
        online=false
        prefs.edit().clear().commit()
    }
    private fun approve(email:String,refresh:String):Identity {
        val profile=get("members/"+Uri.encode(email))?:throw Denied()
        if(!profile.flag("active") || profile.str("email")!=email || profile.str("role") !in listOf("ADMIN","EMPLOYEE")) throw Denied()
        val user=Identity(email,profile.str("role")=="ADMIN",System.currentTimeMillis()+3600000)
        val json=JSONObject().put("email",email).put("refresh",refresh).put("until",user.until).put("project",project)
        check(prefs.edit().putString("session",vault.seal(json.toString())).commit())
        online=true
        return user
    }
    fun login(googleToken:String):Identity {
        clear()
        val body=JSONObject().put("postBody","id_token="+Uri.encode(googleToken)+"&providerId=google.com")
            .put("requestUri","http://localhost").put("returnSecureToken",true)
        val result=request("https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=$key",body.toString())
        token=result.getString("idToken")
        val user=approve(result.getString("email"),result.getString("refreshToken"))
        check(prefs.edit().putString("sessionId",UUID.randomUUID().toString()).commit())
        audit(user,"login")
        return user
    }
    fun resume():Identity? {
        online=false
        val session=JSONObject(vault.open(prefs.getString("session",null)?:return null))
        if(session.getString("project")!=project) { clear(); return null }
        val email=session.getString("email")
        try {
            val result=request("https://securetoken.googleapis.com/v1/token?key=$key",
                "grant_type=refresh_token&refresh_token="+Uri.encode(session.getString("refresh")),true)
            token=result.getString("id_token")
            return approve(email,result.getString("refresh_token"))
        } catch(_:Denied) { clear(); return null }
        catch(_:java.io.IOException) {
            val until=session.getLong("until")
            return if(until-System.currentTimeMillis() in 1L..3600000L) Identity(email,false,until) else null
        }
    }
    private fun write(path:String,data:JSONObject)=JSONObject().put("update",JSONObject().put("name","$db/$path").put("fields",data))
    private fun commit(user:Identity,kind:String,target:String,action:String,path:String?=null,data:JSONObject?=null) {
        val event=UUID.randomUUID().toString()
        val log=write("audit/$event",fields(mapOf("actor" to user.email,"kind" to kind,"target" to target,"action" to action)))
            .put("updateTransforms",JSONArray().put(JSONObject().put("fieldPath","at").put("setToServerValue","REQUEST_TIME")))
        val writes=JSONArray().put(log)
        if(data!=null) writes.put(write(requireNotNull(path),data.put("event",JSONObject().put("stringValue",event))))
        request("$base:commit",JSONObject().put("writes",writes).toString())
    }
    fun audit(user:Identity,action:String)=commit(user,"session",user.email,action)
    data class Member(val email:String,val name:String,val admin:Boolean,val active:Boolean,val created:Long)
    fun change(user:Identity,m:Member,action:String) {
        require(user.admin && user.email!=m.email && android.util.Patterns.EMAIL_ADDRESS.matcher(m.email).matches())
        commit(user,"member",m.email,action,"members/"+m.email,fields(mapOf("email" to m.email,
            "name" to m.name,"active" to m.active,"role" to if(m.admin) "ADMIN" else "EMPLOYEE","created" to m.created)))
    }
    private fun all(collection:String):List<JSONObject> {
        var next=""
        val list=mutableListOf<JSONObject>()
        do {
            val page=request("$base/$collection?pageSize=100&pageToken="+Uri.encode(next))
            val docs=page.optJSONArray("documents")?:break
            for(i in 0 until docs.length()) list.add(docs.getJSONObject(i).getJSONObject("fields"))
            next=page.optString("nextPageToken")
        } while(next!="")
        return list
    }
    fun overview()=all("ledgers").associate { it.str("owner") to (it.num("customers") to it.num("sales")) }
    fun members()=all("members").map { Member(it.str("email"),it.str("name"),it.str("role")=="ADMIN",it.flag("active"),it.num("created")) }
    fun history()=all("audit").map { it.getJSONObject("at").getString("timestamp")+" • "+it.str("actor")+" • "+it.str("action")+" • "+it.str("target") }.sortedDescending()
    fun sync(user:Identity,owner:String,store:Store,acceptRemote:Boolean=false) {
        require(online && (owner==user.email || user.admin))
        val remote=get("ledgers/"+Uri.encode(owner))
        val version=remote?.num("version")?:0L
        val (local,pending)=store.state()
        if(version!=local) {
            if(remote==null || (pending && !acceptRemote)) throw Conflict()
            store.receive(remote.str("data"),version)
        } else if(pending) {
            val data=store.payload()
            if(data.toByteArray().size>750000) throw Quota()
            val b=store.book()
            commit(user,"ledger",owner,"sync $local → ${local+1}","ledgers/$owner",
                fields(mapOf("owner" to owner,"actor" to user.email,"version" to local+1,"data" to data,
                    "customers" to b.of(Kind.Customer).size,"sales" to b.of(Kind.Sale).size)))
            store.synced(local+1)
        }
    }
}
