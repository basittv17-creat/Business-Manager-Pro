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
    private val owner:String="",private val actor:String=owner):SQLiteOpenHelper(ctx,dbName(owner),null,4) {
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
        installQueue(db)
        addTime(db)
    }
    private fun addTime(db:SQLiteDatabase) {
        db.execSQL("ALTER TABLE entries ADD COLUMN purchaseTime TEXT NOT NULL DEFAULT ''")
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
        check(old in 1..3 && new==4)
        if(old==1) migrate(db)
        addTime(db)
        if(old<3) installQueue(db)
    }
    private fun installQueue(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE object_ids(local INTEGER PRIMARY KEY,uuid TEXT NOT NULL UNIQUE)")
        db.execSQL("CREATE TABLE outbox(seq INTEGER PRIMARY KEY AUTOINCREMENT,op TEXT UNIQUE NOT NULL,local INTEGER NOT NULL REFERENCES object_ids(local),data TEXT)")
        db.execSQL("CREATE INDEX queue_local ON outbox(local)")
        seed(db)
    }
    private fun seed(db:SQLiteDatabase) {
        db.execSQL("UPDATE syncState SET revision=0")
        db.execSQL("UPDATE changes SET pending=1,version=0 WHERE deleted=0")
        db.execSQL("UPDATE changes SET pending=0,version=0 WHERE deleted=1")
        db.rawQuery("SELECT id FROM entries ORDER BY id",null).use { c->
            while(c.moveToNext()) queue(db,c.getLong(0),false)
        }
    }
    private fun queue(db:SQLiteDatabase,local:Long,delete:Boolean) {
        db.execSQL("INSERT OR IGNORE INTO object_ids VALUES(?,?)",arrayOf<Any>(local,java.util.UUID.randomUUID().toString()))
        val data=if(delete) null else db.rawQuery("SELECT "+shared.joinToString(",")+" FROM entries WHERE id=?",arrayOf(local.toString())).use { c->
            check(c.moveToFirst())
            JSONObject().apply { shared.forEachIndexed { i,k-> if(!c.isNull(i) && (k!="purchaseTime" || c.getString(i).isNotEmpty())) put(k,c.getString(i)) } }.toString()
        }
        db.insertOrThrow("outbox",null,ContentValues().apply {
            put("local",local); put("op",java.util.UUID.randomUUID().toString()); put("data",data)
        })
    }
    fun next():JSONObject?=readableDatabase.rawQuery("""SELECT o.op,o.local,m.uuid,c.version,s.revision,o.data
        FROM outbox o JOIN object_ids m ON m.local=o.local JOIN changes c ON c.recordId=o.local
        CROSS JOIN syncState s ORDER BY o.seq LIMIT 1""",null).use { c->
        if(!c.moveToFirst()) null else JSONObject().put("owner",owner).put("op",c.getString(0))
            .put("local",c.getLong(1)).put("uuid",c.getString(2)).put("version",c.getLong(3))
            .put("cursor",c.getLong(4)).put("data",if(c.isNull(5)) JSONObject.NULL else JSONObject(c.getString(5)))
    }
    fun acknowledge(operation:JSONObject,revision:Long) {
        val db=writableDatabase
        db.beginTransaction()
        try {
            val id=operation.getLong("local")
            check(revision==operation.getLong("cursor")+1L && state().first==revision-1)
            check(db.delete("outbox","op=?",arrayOf(operation.getString("op")))==1)
            db.execSQL("UPDATE changes SET version=version+1,pending=EXISTS(SELECT 1 FROM outbox WHERE local=?) WHERE recordId=?",arrayOf<Any>(id,id))
            db.execSQL("UPDATE syncState SET revision=?",arrayOf<Any>(revision))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
    fun settings()=readableDatabase.rawQuery("SELECT currency,days FROM settings",null).use {
        check(it.moveToFirst())
        it.getString(0) to it.getInt(1)
    }
    fun configure(currency:String,days:Int) {
        require(currency.isNotBlank() && currency.length<=8 && days in 0..3650)
        val db=writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE settings SET currency=?,days=?",arrayOf<Any>(currency,days))
            val now=System.currentTimeMillis()
            db.execSQL("""INSERT OR IGNORE INTO changes(recordId,ownerUserId,createdByUserId,updatedByUserId,
                assignedEmployeeId,version,deleted,pending,updatedAt) VALUES(0,?,?,?,?,0,0,1,?)""",
                arrayOf<Any>(owner,actor,actor,owner,now))
            db.execSQL("UPDATE changes SET pending=1,updatedByUserId=?,updatedAt=? WHERE recordId=0",arrayOf<Any>(actor,now))
            db.execSQL("INSERT OR IGNORE INTO object_ids VALUES(0,?)",arrayOf<Any>(java.util.UUID.randomUUID().toString()))
            val data=JSONObject().put("kind","Settings").put("currency",currency).put("days",days)
            db.execSQL("INSERT INTO outbox(op,local,data) VALUES(?,0,?)",arrayOf<Any>(java.util.UUID.randomUUID().toString(),data.toString()))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
    fun book():Book {
        val list=mutableListOf<Entry>()
        readableDatabase.rawQuery("SELECT * FROM entries ORDER BY date DESC,id DESC",null).use { c ->
            while(c.moveToNext()) list+=Entry(Kind.valueOf(c.getString(1)),c.getLong(0),c.getString(2),c.getString(3),
                c.getString(4),c.getLong(5),c.getLong(6),c.getLong(7),c.getInt(8),c.getLong(9),c.getLong(10),
                c.getLong(11),c.getString(12),c.getString(13),c.getString(14),c.getString(15),c.getString(16),
                c.getString(17),c.getString(18),c.getLong(19),c.getString(22),c.getString(23))
        }
        return Book(list)
    }
    fun reveal(e:Entry)=e.copy(login=vault.open(e.login),secret=vault.open(e.secret))
    private fun <T> transaction(block:(SQLiteDatabase)->T):T {
        val db=writableDatabase
        db.beginTransaction()
        try {
            val result=block(db)
            db.setTransactionSuccessful()
            return result
        } finally { db.endTransaction() }
    }

    fun write(e:Entry,delete:Boolean=false):Long = transaction { db->writeRecord(db,e,delete) }

    fun writeCustomerSale(customer:Entry,sale:Entry?):Pair<Long,Long?> {
        require(customer.kind==Kind.Customer && (sale==null || sale.kind==Kind.Sale))
        return transaction { db ->
            require(customer.id!=0L || book().of(Kind.Customer).none {
                it.phone==customer.phone && it.name.equals(customer.name,true)
            }) { "Customer already exists. Select the saved account." }
            val customerId=writeRecord(db,customer)
            val saleId=sale?.let { writeRecord(db,it.copy(party=customerId)) }
            customerId to saleId
        }
    }

    fun writeVendorProduct(vendor:Entry?,stock:Entry):Pair<Long,Long> {
        require(stock.kind==Kind.Stock && (vendor==null || vendor.kind==Kind.Vendor))
        return transaction { db ->
            val vendorId=vendor?.let { writeRecord(db,it) } ?: 0L
            val product=stock.copy(party=vendorId,paid=if(vendorId==0L) stock.total else stock.paid)
            val stockId=writeRecord(db,product)
            vendorId to stockId
        }
    }

    private fun writeRecord(db:SQLiteDatabase,e:Entry,delete:Boolean=false):Long {
        if(!delete) {
            require(e.name.length<=160 && e.phone.length<=60 && e.notes.length<=3000 &&
                e.ref.length<=150 && e.address.length<=500 && e.method.length<=80) {
                "Shorten the entry before saving"
            }
        }
        val old=book()
        val prev=old[e.id]
        if(e.id!=0L) require(prev?.kind==e.kind)
        if(prev!=null && old.rows.any { it.bill==e.id || it.stock==e.id }) {
            if(prev.kind==Kind.Stock) require(prev.date==e.date && prev.cost==e.cost) { "Linked history. Keep purchase date and unit cost." }
            require(!delete && prev.party==e.party) { "Linked history. Keep this record and account." }
        }
        val args=arrayOf(e.id.toString())
        val id=if(delete) {
            check(db.delete("entries","id=?",args)==1)
            e.id
        } else {
            if(e.stock!=0L && (e.stock!=prev?.stock || e.qty>prev.qty)) {
                val s=requireNotNull(old[e.stock])
                require(!s.expired && old.left(s)+(prev?.takeIf { it.stock==s.id }?.qty?:0)>=e.qty) { "Stock unavailable" }
            }
            val v=ContentValues().apply {
                put("purchaseTime",e.purchaseTime); put("address",e.address); put("kind",e.kind.name); put("name",e.name); put("phone",e.phone); put("date",e.date)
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
        queue(db,id,delete)
        val next=book()
        next.rows.forEach(next::validate)
        return id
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
            it.writeInt(4)
            it.writeLong(System.currentTimeMillis())
            val snapshot=File.createTempFile("ledger",".db",ctx.noBackupFilesDir)
            try {
                file.copyTo(snapshot,overwrite=true)
                SQLiteDatabase.openDatabase(snapshot.path,null,SQLiteDatabase.OPEN_READWRITE).use { db ->
                    db.execSQL("UPDATE entries SET secret='' WHERE kind='Vendor'")
                    db.execSQL("VACUUM")
                }
                snapshot.inputStream().use { input->input.copyTo(it) }
            } finally { SQLiteDatabase.deleteDatabase(snapshot) }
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
                require(data.readUTF()=="Business Manager Pro 1.0.0" && data.readInt() in 2..4 && data.readLong()>0)
                stage.outputStream().use { data.copyTo(it) }
            }
            SQLiteDatabase.openDatabase(stage.path,null,SQLiteDatabase.OPEN_READONLY).use { db ->
                require(db.version in 2..4)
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
                    val passwords=mutableMapOf<String,Pair<String,String>>()
                    db.rawQuery("SELECT uuid,ref,secret FROM entries JOIN object_ids ON local=id WHERE kind='Vendor'",null).use { c ->
                        while(c.moveToNext()) passwords[c.getString(0)]=c.getString(1) to c.getString(2)
                    }
                    for(table in listOf("entries","settings","changes","audit","syncState")) {
                        db.execSQL("DELETE FROM $table")
                        val columns=db.rawQuery("SELECT * FROM saved.$table LIMIT 0",null).use { it.columnNames.joinToString(",") }
                        db.execSQL("INSERT INTO $table ($columns) SELECT $columns FROM saved.$table")
                    }
                    db.delete("outbox",null,null)
                    db.delete("object_ids",null,null)
                    val version=db.rawQuery("PRAGMA saved.user_version",null).use { it.moveToFirst();it.getInt(0) }
                    if(version>=3) {
                        db.execSQL("INSERT INTO object_ids SELECT * FROM saved.object_ids")
                        db.execSQL("INSERT INTO outbox SELECT * FROM saved.outbox")
                        passwords.forEach { (uuid,credential) ->
                            db.execSQL("UPDATE entries SET secret=? WHERE kind='Vendor' AND ref=? AND id=(SELECT local FROM object_ids WHERE uuid=?)",
                                arrayOf<Any>(credential.second,credential.first,uuid))
                        }
                    } else seed(db)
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
    fun pendingCount()=readableDatabase.rawQuery("SELECT count(*) FROM outbox",null).use {
        check(it.moveToFirst()); it.getInt(0)
    }
    private val shared=listOf("id","kind","name","phone","date","party","stock","bill","qty","cost","price","paid",
        "start","expiry","method","ref","notes","vendor","created","updated","address","purchaseTime")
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
            db.delete("outbox",null,null)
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
            db.delete("outbox",null,null)
            val previousIds=mutableMapOf<Long,String>()
            db.rawQuery("SELECT local,uuid FROM object_ids",null).use { c->while(c.moveToNext()) previousIds[c.getLong(0)]=c.getString(1) }
            db.delete("object_ids",null,null)
            json.optJSONObject("settings")?.let {
                val currency=it.getString("currency")
                val days=it.getInt("days")
                require(currency.isNotBlank()&&currency.length<=8&&days in 0..3650)
                db.execSQL("UPDATE settings SET currency=?,days=?",arrayOf<Any>(currency,days))
            }
            val incoming=json.getJSONArray("changes")
            for(i in 0 until incoming.length()) {
                val row=incoming.getJSONObject(i)
                val local=row.getLong("recordId")
                val uid=row.optString("uuid",previousIds[local]?:java.util.UUID.randomUUID().toString())
                db.execSQL("INSERT INTO object_ids VALUES(?,?)",arrayOf<Any>(local,uid))
                if(previousIds[local]!=uid) previousIds.remove(local)
            }
            for((table,keys) in listOf("entries" to shared,"changes" to changeKeys)) {
                db.delete(table,null,null)
                val rows=json.getJSONArray(table)
                for(i in 0 until rows.length()) {
                    val row=rows.getJSONObject(i)
                    val values=ContentValues()
                    keys.forEach { if(row.has(it)) values.put(it,row.getString(it)) }
                    if(table=="entries") {
                        val prev=old[row.getLong("id")]?.takeIf { previousIds.containsKey(it.id) && it.kind.name==row.getString("kind") }
                        values.put("login",prev?.login.orEmpty()); values.put("secret",prev?.takeIf {
                            it.kind!=Kind.Vendor || it.ref.equals(row.optString("ref"),true)
                        }?.secret.orEmpty())
                    } else {
                        require(row.getString("ownerUserId")==owner)
                        values.put("pending",0); values.put("version",row.optLong("version",version))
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
