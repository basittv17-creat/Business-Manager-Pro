package com.awasigogera.business

import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import javax.crypto.KeyGenerator
import com.awasigogera.business.Kind.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class StoreTest {
    private val context get()=RuntimeEnvironment.getApplication()
    private val vault=Vault(KeyGenerator.getInstance("AES").generateKey())
    private lateinit var store:Store
    @Before fun setup() {
        context.deleteDatabase("ledger.db")
        store=Store(context,vault)
    }
    @After fun close()=store.close()

    @Test fun linkedBalancesRollbackAndReopen() {
        val customer=store.write(Entry(Customer,name="C"))
        val vendor=store.write(Entry(Vendor,name="V"))
        val item=store.write(Entry(Stock,name="A",party=vendor,cost=150,paid=50))
        val sale=Entry(Sale,name="A",party=customer,stock=item,cost=150,price=300,paid=100)
        val id=store.write(sale)
        assertThrows(IllegalArgumentException::class.java) { store.write(sale) }
        assertThrows(Exception::class.java) { store.write(store.book()[customer]!!,true) }
        val receipt=store.write(Entry(Receipt,bill=id,price=100))
        store.write(Entry(Payment,bill=item,price=40))
        assertThrows(IllegalArgumentException::class.java) { store.write(Entry(Receipt,bill=id,price=101)) }
        store.close()
        val b=store.book()
        assertEquals(1,b.of(Sale).size)
        assertEquals(0,b.left(b[item]!!))
        assertEquals(100L,b.due(b[id]!!))
        assertEquals(60L,b.due(b[item]!!))
        store.write(b[receipt]!!.copy(price=50))
        assertEquals(150L,store.book().due(b[id]!!))
        store.write(b[receipt]!!,true)
        store.write(b[id]!!,true)
        assertEquals(1,store.book().left(b[item]!!))
    }
    @Test fun repeatCustomerPurchasesAndIndependentReceiptsSurviveReopen() {
        val customer=store.write(Entry(Customer,name="Ali",phone="03001234567"))
        val first=store.write(Entry(Sale,name="Product A",party=customer,price=50000,paid=40000))
        val second=store.write(Entry(Sale,name="Product B",party=customer,price=60000,paid=40000))
        fun verify(a:Long,b:Long) {
            val book=store.book()
            assertEquals(1,book.of(Customer).size)
            assertEquals(setOf(first,second),book.customerSales(customer).map { it.id }.toSet())
            assertEquals(a,book.due(book[first]!!))
            assertEquals(b,book.due(book[second]!!))
            assertEquals(a+b,book.customerDue(customer))
        }
        verify(10000,20000)
        store.write(Entry(Receipt,bill=first,price=4000))
        verify(6000,20000)
        store.write(Entry(Receipt,bill=first,price=6000))
        verify(0,20000)
        assertThrows(IllegalArgumentException::class.java) { store.write(Entry(Receipt,bill=first,price=1)) }
        store.write(Entry(Receipt,bill=second,price=20000))
        store.close()
        verify(0,0)
        assertEquals(3,store.book().of(Receipt).size)
        assertTrue(store.state().second)
    }
    @Test fun authenticatedRestore() {
        val id=store.write(Entry(Stock,name="A",login="sensitive-id",secret="sensitive-value"))
        store.configure("PKR",10)
        assertNotEquals("sensitive-id",store.book()[id]!!.login)
        val bytes=ByteArrayOutputStream().also { store.backup(it) }.toByteArray()
        assertFalse(String(bytes).contains("sensitive-value"))
        store.write(Entry(Expense,name="Rent",price=50))
        val corrupt=bytes.clone()
        corrupt[20]=(corrupt[20].toInt() xor 1).toByte()
        assertThrows(Exception::class.java) { store.restore(corrupt.inputStream()) }
        assertEquals(2,store.book().rows.size)
        store.restore(bytes.inputStream())
        assertEquals(1,store.book().rows.size)
        assertEquals("sensitive-value",store.reveal(store.book()[id]!!).secret)
        assertEquals("PKR" to 10,store.settings())
        store.restore(store.previous())
        assertEquals(2,store.book().rows.size)
    }
    @Test fun vendorProductsAndCustomerSalesAreAtomicAndGmailPasswordStaysLocal() {
        val (vendorId,stockId)=store.writeVendorProduct(
            Entry(Vendor,name="Supplier",phone="03001234567",ref="supplier@example.test",secret="gmail-secret"),
            Entry(Stock,name="CapCut",qty=10,cost=10000,price=15000)
        )
        val vendor=store.book()[vendorId]!!
        val stock=store.book()[stockId]!!
        assertEquals("Supplier",vendor.name)
        assertEquals("CapCut",stock.name)
        assertEquals(10,store.book().left(stock))
        assertEquals("gmail-secret",store.reveal(vendor).secret)
        val encrypted=store.readableDatabase.rawQuery("SELECT secret FROM entries WHERE id=?",
            arrayOf(vendorId.toString())).use { it.moveToFirst();it.getString(0) }
        assertNotEquals("gmail-secret",encrypted)
        val payload=store.payload()
        assertTrue(payload.contains("supplier@example.test"))
        assertFalse(payload.contains("gmail-secret"))

        val (customerId,saleId)=store.writeCustomerSale(
            Entry(Customer,name="Client",phone="03009998877"),
            Entry(Sale,name="CapCut",stock=stockId,cost=10000,price=15000,paid=10000,vendor=vendorId)
        )
        val book=store.book()
        val sale=book[requireNotNull(saleId)]!!
        assertEquals(customerId,sale.party)
        assertEquals(5000L,book.due(sale))
        assertEquals(9,book.left(book[stockId]!!))
        assertEquals(100000L,book.due(book[stockId]!!))

        val before=book.of(Customer).size
        assertThrows(Exception::class.java) {
            store.writeCustomerSale(Entry(Customer,name="Rollback Client"),
                Entry(Sale,name="Invalid",stock=999999,cost=0,price=100))
        }
        assertEquals(before,store.book().of(Customer).size)
    }
    @Test fun timedPurchasesAndStockLimitsSurviveSync() {
        val stock=store.write(Entry(Stock,name="Seats",qty=3))
        val customer=Entry(Customer,name="Buyer")
        val sale=Entry(Sale,name="Seats",stock=stock,qty=2,purchaseTime="07:09",price=500)
        val (id,bill)=store.writeCustomerSale(customer,sale)
        assertThrows(IllegalArgumentException::class.java) { store.writeCustomerSale(customer,null) }
        assertThrows(IllegalArgumentException::class.java) { store.writeCustomerSale(customer.copy(name="Other"),sale) }
        assertEquals(1,store.book().of(Customer).size)
        store.write(sale.copy(party=id,qty=1))
        assertThrows(IllegalArgumentException::class.java) { store.write(sale.copy(party=id,qty=1)) }
        val yesterday=LocalDate.now().minusDays(1).toString()
        val expired=store.write(Entry(Stock,name="Old",date=yesterday,expiry=yesterday))
        assertThrows(IllegalArgumentException::class.java) { store.write(sale.copy(party=id,qty=1,stock=expired,date=yesterday)) }
        store.write(Entry(Sale,name="Manual",party=id,price=100))
        val data=store.payload()
        store.synced(1)
        store.receive(data,2)
        val result=store.book()
        assertEquals("07:09",result[requireNotNull(bill)]!!.purchaseTime)
        assertEquals(0,result.left(result[stock]!!))
        assertEquals(1100L,result.customerDue(id))
    }

    private fun android.database.sqlite.SQLiteDatabase.legacyEntries(old:Int) {
        setForeignKeyConstraintsEnabled(false)
        try {
            execSQL("ALTER TABLE entries RENAME TO current_entries")
            execSQL("""CREATE TABLE entries(
            id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL,
            name TEXT NOT NULL, phone TEXT NOT NULL, date TEXT NOT NULL,
            party INTEGER REFERENCES entries(id), stock INTEGER REFERENCES entries(id), bill INTEGER REFERENCES entries(id),
            qty INTEGER NOT NULL CHECK(qty>0), cost INTEGER NOT NULL CHECK(cost>=0),
            price INTEGER NOT NULL CHECK(price>=0), paid INTEGER NOT NULL CHECK(paid>=0),
            start TEXT NOT NULL, expiry TEXT NOT NULL, method TEXT NOT NULL, ref TEXT NOT NULL,
            notes TEXT NOT NULL, login TEXT NOT NULL, secret TEXT NOT NULL, vendor INTEGER REFERENCES entries(id),
            created INTEGER NOT NULL DEFAULT (strftime('%s','now')), updated INTEGER NOT NULL)""")
            if(old>=2) execSQL("ALTER TABLE entries ADD COLUMN address TEXT NOT NULL DEFAULT ''")
            val columns=rawQuery("SELECT * FROM entries LIMIT 0",null).use { it.columnNames.joinToString(",") }
            execSQL("INSERT INTO entries SELECT $columns FROM current_entries")
            execSQL("DROP TABLE current_entries")
        } finally { setForeignKeyConstraintsEnabled(true) }
    }

    @Test fun legacyV1AndV3PreserveHistory() {
        for(old in listOf(1,3)) {
            Store(context,vault,"legacy$old").use { db ->
                val id=db.write(Entry(Customer,name="Historic"))
                db.writableDatabase.apply {
                    legacyEntries(old)
                    if(old==1) {
                        for(table in listOf("outbox","object_ids","audit","changes","syncState"))
                            execSQL("DROP TABLE $table")
                    }
                    version=old
                }
                db.close()
                val row=db.book()[id]!!
                assertEquals("",row.purchaseTime)
                assertEquals("Historic",row.name)
                assertEquals(1,db.pendingCount())
            }
        }
    }

    @Test fun vendorSecretExcludedFromBackupAndOutbox() {
        val id=store.write(Entry(Vendor,name="Supplier",secret="local-pass"))
        val encrypted=store.book()[id]!!.secret
        assertFalse(store.next().toString().contains("local-pass"))
        assertFalse(store.next().toString().contains(encrypted))
        val bytes=ByteArrayOutputStream().also { store.backup(it) }.toByteArray()
        assertFalse(String(vault.crypt(bytes,false,"backup"),Charsets.ISO_8859_1).contains(encrypted))
        store.restore(bytes.inputStream())
        assertEquals("local-pass",store.reveal(store.book()[id]!!).secret)
    }

    @Test fun windows() {
        val now=LocalDate.now()
        for(day in 0..8) store.write(Entry(Stock,name="Item",expiry=now.plusDays(day.toLong()).toString()))
        assertEquals(8,store.book().alerts(Stock,now,7).size)
        assertEquals(1,store.book().alerts(Stock,now,0).size)
    }
    @Test fun syncRoundTrip() {
        store.write(Entry(Stock,name="Software",secret="private",login="personal"))
        val data=store.payload()
        assertFalse(data.contains("private") || data.contains("personal") || data.contains("secret"))
        store.synced(1)
        store.receive(data,2)
        assertEquals(2L to false,store.state())
        assertEquals("private",store.reveal(store.book().rows.single()).secret)
        assertThrows(Exception::class.java) { store.receive("{}",3) }
        assertEquals(1,store.book().rows.size)
    }
    @Test fun separateProfilesAndTombstones() {
        Store(context,vault,"one").use { first ->
            val id=first.write(Entry(Customer,name="One",address="A"))
            val copy=ByteArrayOutputStream().also { first.backup(it) }.toByteArray()
            Store(context,vault,"two").use { second ->
                assertTrue(second.book().rows.isEmpty())
                assertThrows(Exception::class.java) { second.restore(copy.inputStream()) }
            }
            first.write(first.book()[id]!!,true)
            first.readableDatabase.rawQuery("SELECT deleted,pending FROM changes",null).use {
                assertTrue(it.moveToFirst())
                assertEquals(1,it.getInt(0))
                assertEquals(1,it.getInt(1))
            }
        }
    }
    @Test fun queueSurvivesReopenAndRetainsRecordIdentity() {
        val id=store.write(Entry(Customer,name="C"))
        assertEquals(1,store.pendingCount())
        val first=store.next()!!
        store.close()
        assertEquals(first.toString(),store.next()!!.toString())
        store.write(store.book()[id]!!.copy(name="Updated"))
        assertEquals(2,store.pendingCount())
        store.acknowledge(first,1)
        assertEquals(1,store.pendingCount())
        val second=store.next()!!
        assertEquals(first.getString("uuid"),second.getString("uuid"))
        assertNotEquals(first.getString("op"),second.getString("op"))
        assertEquals(1,second.getInt("version"))
        assertEquals("Updated",second.getJSONObject("data").getString("name"))
        store.acknowledge(second,2)
        assertEquals(0,store.pendingCount())
        assertNull(store.next())
        store.write(store.book()[id]!!,true)
        assertEquals(1,store.pendingCount())
        assertTrue(store.next()!!.isNull("data"))
    }
    @Test fun v2MigrationPreservesBalancesAndEncryptedFields() {
        val customer=store.write(Entry(Customer,name="Account"))
        val sale=store.write(Entry(Sale,name="License",party=customer,price=900,paid=500,secret="local-only"))
        store.writableDatabase.apply {
            execSQL("DROP TABLE outbox")
            execSQL("DROP TABLE object_ids")
            legacyEntries(2)
            version=2
        }
        store.close()
        val b=store.book()
        assertEquals(4,store.readableDatabase.version)
        assertEquals(400L,b.due(b[sale]!!))
        assertEquals("local-only",store.reveal(b[sale]!!).secret)
        assertEquals(customer,store.next()!!.getLong("local"))
        store.acknowledge(store.next()!!,1)
        assertEquals(sale,store.next()!!.getLong("local"))
        assertFalse(store.next().toString().contains("local-only"))
    }
}
