package com.awasigogera.business

import android.content.*
import org.json.*
import android.database.sqlite.*
import android.security.keystore.*
import android.util.Base64
import java.io.*
import java.security.KeyStore
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec

internal class Vault(private val testKey:SecretKey?=null) {
    private val key by lazy {
        testKey?.let { return@lazy it }
        val vault=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        vault.getKey("business",null) as? SecretKey ?: KeyGenerator.getInstance("AES","AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder("business",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
            generateKey()
        }
    }
    fun crypt(data:ByteArray,seal:Boolean,context:String):ByteArray {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        if(seal) c.init(Cipher.ENCRYPT_MODE,key)
        else c.init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,data,0,12))
        c.updateAAD(context.toByteArray())
        return if(seal) c.iv+c.doFinal(data) else c.doFinal(data,12,data.size-12)
    }
    fun seal(raw:String)=if(raw=="") "" else Base64.encodeToString(crypt(raw.toByteArray(),true,"field"),Base64.NO_WRAP)
    fun open(raw:String)=if(raw=="") "" else String(crypt(Base64.decode(raw,0),false,"field"),Charsets.UTF_8)
}

internal class Store(private val ctx:Context,private val vault:Vault=Vault(),
    private val owner:String="",private val actor:String=owner):SQLiteOpenHelper(ctx,dbName(owner),null,2) {
    companion object {
        fun dbName(scope:String):String {
            if(scope=="") return "ledger.db"
            val digest=java.security.MessageDigest.getInstance("SHA-256").digest(scope.toByteArray())
            return "ledger-"+digest.joinToString("") { "%02x".format(it) }+".db"
        }
    }
    override fun onConfigure(db:SQLiteDatabase) { db.setForeignKeyConstraintsEnabled(true) }
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("""CREATE TABLE entries(
            id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL,
            name TEXT NOT NULL, phone TEXT NOT NULL, date TEXT NOT NULL,
            party INTEGER REFERENCES entries(id), stock INTEGER REFERENCES entries(id), bill INTEGER REFERENCES entries(id),
            qty INTEGER NOT NULL CHECK(qty>0), cost INTEGER NOT NULL CHECK(cost>=0),
            price INTEGER NOT NULL CHECK(price>=0), paid INTEGER NOT NULL CHECK(paid>=0),
            start TEXT NOT NULL, expiry TEXT NOT NULL, method TEXT NOT NULL, ref TEXT NOT NULL,
            notes TEXT NOT NULL, login TEXT NOT NULL, secret TEXT NOT NULL, vendor INTEGER REFERENCES entries(id),
            created INTEGER NOT NULL DEFAULT (strftime('%s','now')), updated INTEGER NOT NULL)""")
        for(col in listOf("kind","date","party","stock","bill","vendor","expiry"))
            db.execSQL("CREATE INDEX ix_$col ON entries($col)")
        db.execSQL("CREATE TABLE settings(id INTEGER PRIMARY KEY CHECK(id=1),currency TEXT NOT NULL,days INTEGER NOT NULL)")
        db.execSQL("INSERT INTO settings VALUES(1,'Rs.',7)")
        migrate(db)
    }
    private fun migrate(db:SQLiteDatabase) {
        db.execSQL("ALTER TABLE entries ADD COLUMN address TEXT NOT NULL DEFAULT ''")
        db.execSQL("""CREATE TABLE changes(
            seq INTEGER PRIMARY KEY AUTOINCREMENT,recordId INTEGER NOT NULL UNIQUE,
            ownerUserId TEXT NOT NULL,createdByUserId TEXT NOT NULL,updatedByUserId TEXT NOT NULL,
            assignedEmployeeId TEXT NOT NULL,version INTEGER NOT NULL,deleted INTEGER NOT NULL,
            pending INTEGER NOT NULL,updatedAt INTEGER NOT NULL)""")
        db.execSQL("CREATE INDEX queue ON changes(pending,seq)")
        db.execSQL("""INSERT INTO changes(recordId,ownerUserId,createdByUserId,updatedByUserId,
            assignedEmployeeId,version,deleted,pending,updatedAt)
            SELECT id,?,?,?, ?,0,0,1,updated FROM entries""",arrayOf<Any>(owner,actor,actor,owner))
        db.execSQL("""CREATE TABLE audit(event TEXT PRIMARY KEY,actor TEXT NOT NULL,
            action TEXT NOT NULL,kind TEXT NOT NULL,recordId INTEGER NOT NULL,at INTEGER NOT NULL)""")
        db.execSQL("CREATE TABLE syncState(id INTEGER PRIMARY KEY,revision INTEGER NOT NULL)")
        db.execSQL("INSERT INTO syncState VALUES(1,0)")
    }
    override fun onUpgrade(db:SQLiteDatabase,old:Int,new:Int) {
        check(old==1 && new==2)
        migrate(db)
    }
    fun settings()=readableDatabase.rawQuery("SELECT currency,days FROM settings",null).use {
        check(it.moveToFirst())
        it.getString(0) to it.getInt(1)
    }
    fun configure(currency:String,days:Int) {
        require(currency.isNotBlank() && currency.length<=8 && days in 0..3650)
        writableDatabase.execSQL("UPDATE settings SET currency=?,days=?",arrayOf<Any>(currency,days))
    }
    fun book():Book {
        val list=mutableListOf<Entry>()
        readableDatabase.rawQuery("SELECT * FROM entries ORDER BY date DESC,id DESC",null).use { c ->
            while(c.moveToNext()) list+=Entry(Kind.valueOf(c.getString(1)),c.getLong(0),c.getString(2),c.getString(3),
                c.getString(4),c.getLong(5),c.getLong(6),c.getLong(7),c.getInt(8),c.getLong(9),c.getLong(10),
                c.getLong(11),c.getString(12),c.getString(13),c.getString(14),c.getString(15),c.getString(16),
                c.getString(17),c.getString(18),c.getLong(19),c.getString(22))
        }
        return Book(list)
    }
    fun reveal(e:Entry)=e.copy(login=vault.open(e.login),secret=vault.open(e.secret))
    fun write(e:Entry,delete:Boolean=false):Long {
        val db=writableDatabase
        db.beginTransaction()
        try {
            val old=book()
            val prev=old[e.id]
            if(e.id!=0L) require(prev?.kind==e.kind)
            if(prev!=null && old.rows.any { it.bill==e.id || it.stock==e.id }) {
                require(!delete && prev.party==e.party) { "Linked history. Keep this record and account." }
            }
            val args=arrayOf(e.id.toString())
            val id=if(delete) {
                check(db.delete("entries","id=?",args)==1)
                e.id
            } else {
                if(e.stock!=0L && e.stock!=prev?.stock) {
                    val s=requireNotNull(old[e.stock])
                    require(!s.expired && old.left(s)>0) { "Stock unavailable" }
                }
                val v=ContentValues().apply {
                    put("address",e.address); put("kind",e.kind.name); put("name",e.name); put("phone",e.phone); put("date",e.date)
                    put("party",e.party.takeIf { it>0 }); put("stock",e.stock.takeIf { it>0 })
                    put("bill",e.bill.takeIf { it>0 }); put("vendor",e.vendor.takeIf { it>0 })
                    put("qty",e.qty); put("cost",e.cost); put("price",e.price); put("paid",e.paid)
                    put("start",e.start); put("expiry",e.expiry); put("method",e.method)
                    put("ref",e.ref); put("notes",e.notes); put("login",vault.seal(e.login))
                    put("secret",vault.seal(e.secret)); put("updated",System.currentTimeMillis()/1000)
                }
                if(prev==null) db.insertOrThrow("entries",null,v)
                else { check(db.update("entries",v,"id=?",args)==1); e.id }
            }
            val now=System.currentTimeMillis()
            db.execSQL("""INSERT OR IGNORE INTO changes(recordId,ownerUserId,createdByUserId,updatedByUserId,
                assignedEmployeeId,version,deleted,pending,updatedAt) VALUES(?,?,?,?,?,0,0,1,?)""",
                arrayOf<Any>(id,owner,actor,actor,owner,now))
            db.execSQL("UPDATE changes SET pending=1,deleted=?,updatedByUserId=?,updatedAt=? WHERE recordId=?",
                arrayOf<Any>(if(delete) 1 else 0,actor,now,id))
            db.execSQL("INSERT INTO audit VALUES(?,?,?,?,?,?)",arrayOf<Any>(
                java.util.UUID.randomUUID().toString(),actor,if(delete) "delete" else if(prev==null) "create" else "edit",e.kind.name,id,now))
            val next=book()
            next.rows.forEach(next::validate)
            db.setTransactionSuccessful()
            return id
        } finally { db.endTransaction() }
    }

    private val file get()=ctx.getDatabasePath(dbName(owner))
    private val safety get()=File(ctx.noBackupFilesDir,dbName(owner)+".before")
    fun backup(out:OutputStream) {
        writableDatabase
        close()
        require(file.length()<32L*1024*1024-128) { "Database exceeds backup limit" }
        val bytes=ByteArrayOutputStream()
        DataOutputStream(bytes).use {
            it.writeUTF("Business Manager Pro 1.0.0")
            it.writeInt(2)
            it.writeLong(System.currentTimeMillis())
            file.inputStream().use { input->input.copyTo(it) }
        }
        out.use { it.write(vault.crypt(bytes.toByteArray(),true,"backup"+owner)) }
    }
    fun previous()=safety.inputStream()
    fun restore(input:InputStream) {
        val bytes=input.use {
            val buf=ByteArray(8192)
            val out=ByteArrayOutputStream()
            while(true) {
                val n=it.read(buf)
                if(n<0) break
                require(out.size()+n<=32*1024*1024) { "Backup exceeds 32 MB" }
                out.write(buf,0,n)
            }
            vault.crypt(out.toByteArray(),false,"backup"+owner)
        }
        val stage=File(file.parentFile,dbName(owner)+".stage")
        try {
            DataInputStream(bytes.inputStream()).use { data ->
                require(data.readUTF()=="Business Manager Pro 1.0.0" && data.readInt()==2 && data.readLong()>0)
                stage.outputStream().use { data.copyTo(it) }
            }
            SQLiteDatabase.openDatabase(stage.path,null,SQLiteDatabase.OPEN_READONLY).use { db ->
                require(db.version==2)
                require(db.rawQuery("PRAGMA integrity_check",null).use { it.moveToFirst() && it.getString(0)=="ok" })
                require(db.rawQuery("PRAGMA foreign_key_check",null).use { !it.moveToFirst() })
            }
            val temp=File(ctx.noBackupFilesDir,dbName(owner)+".temp")
            backup(temp.outputStream())
            check(temp.renameTo(safety))
            val db=writableDatabase
            db.execSQL("ATTACH DATABASE ? AS saved",arrayOf<Any>(stage.path))
            try {
                db.beginTransaction()
                try {
                    db.execSQL("PRAGMA defer_foreign_keys=ON")
                    for(table in listOf("entries","settings","changes","audit","syncState")) {
                        db.execSQL("DELETE FROM $table")
                        db.execSQL("INSERT INTO $table SELECT * FROM saved.$table")
                    }
                    settings()
                    val b=book()
                    b.rows.forEach { b.validate(it); reveal(it) }
                    db.setTransactionSuccessful()
                } finally { db.endTransaction() }
            } finally { db.execSQL("DETACH DATABASE saved") }
        } finally { stage.delete() }
    }
    fun state()=readableDatabase.rawQuery("SELECT revision, EXISTS(SELECT 1 FROM changes WHERE pending=1) FROM syncState",null).use {
        check(it.moveToFirst()); it.getLong(0) to (it.getInt(1)!=0)
    }
    private val shared=listOf("id","kind","name","phone","date","party","stock","bill","qty","cost","price","paid",
        "start","expiry","method","ref","notes","vendor","created","updated","address")
    private val changeKeys=listOf("recordId","ownerUserId","createdByUserId","updatedByUserId","assignedEmployeeId","deleted","updatedAt")
    fun payload():String {
        val result=JSONObject()
        for((table,keys) in listOf("entries" to shared,"changes" to changeKeys)) {
            val rows=JSONArray()
            readableDatabase.rawQuery("SELECT "+keys.joinToString(",")+" FROM "+table,null).use { c->
                while(c.moveToNext()) {
                    val obj=JSONObject()
                    keys.forEachIndexed { i,key-> if(!c.isNull(i)) obj.put(key,c.getString(i)) }
                    rows.put(obj)
                }
            }
            result.put(table,rows)
        }
        return result.toString()
    }
    fun synced(version:Long) {
        val db=writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE changes SET pending=0,version=?",arrayOf<Any>(version))
            db.execSQL("UPDATE syncState SET revision=?",arrayOf<Any>(version))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
    fun receive(data:String,version:Long) {
        val json=JSONObject(data)
        val old=book()
        if(state().second) backup(File(ctx.noBackupFilesDir,dbName(owner)+".before").outputStream())
        val db=writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("PRAGMA defer_foreign_keys=ON")
            for((table,keys) in listOf("entries" to shared,"changes" to changeKeys)) {
                db.delete(table,null,null)
                val rows=json.getJSONArray(table)
                for(i in 0 until rows.length()) {
                    val row=rows.getJSONObject(i)
                    val values=ContentValues()
                    keys.forEach { if(row.has(it)) values.put(it,row.getString(it)) }
                    if(table=="entries") {
                        val prev=old[row.getLong("id")]?.takeIf { it.name==row.getString("name") && it.kind.name==row.getString("kind") }
                        values.put("login",prev?.login.orEmpty()); values.put("secret",prev?.secret.orEmpty())
                    } else {
                        require(row.getString("ownerUserId")==owner)
                        values.put("pending",0); values.put("version",version)
                    }
                    db.insertOrThrow(table,null,values)
                }
            }
            db.execSQL("UPDATE syncState SET revision=?",arrayOf<Any>(version))
            db.execSQL("INSERT INTO sqlite_sequence(name,seq) SELECT 'entries',0 WHERE NOT EXISTS(SELECT 1 FROM sqlite_sequence WHERE name='entries')")
            db.execSQL("UPDATE sqlite_sequence SET seq=max(seq,coalesce((SELECT max(recordId) FROM changes),0)) WHERE name='entries'")
            val updated=book()
            updated.rows.forEach(updated::validate)
            require(db.rawQuery("PRAGMA foreign_key_check",null).use { !it.moveToFirst() })
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
}
