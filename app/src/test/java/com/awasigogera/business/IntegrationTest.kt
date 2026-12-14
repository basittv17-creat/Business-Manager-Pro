package com.awasigogera.business

import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*
import org.json.JSONObject
import java.io.File
import java.util.UUID
import javax.crypto.KeyGenerator

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class IntegrationTest {
    @Test fun androidToWorker() {
        val directory=listOf(File("../backend/cloudflare-worker"),File("backend/cloudflare-worker")).first { it.isDirectory }
        val process=ProcessBuilder("node","test/bridge.js").directory(directory).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        val input=process.inputStream.bufferedReader()
        val output=process.outputStream.bufferedWriter()
        val ctx=RuntimeEnvironment.getApplication()
        val vault=Vault(KeyGenerator.getInstance("AES").generateKey())
        var offline=false
        var drop=false
        fun client()=Cloud(ctx,vault) { path,data,token->
            if(offline)throw java.io.IOException()
            output.write(JSONObject().put("path",path).put("data",data).put("token",token).toString())
            output.newLine()
            output.flush()
            val response=JSONObject(input.readLine())
            if(drop && path=="/sync/push" && data.optJSONObject("data")?.optString("kind")=="Receipt"){drop=false;throw java.io.IOException()}
            response.getInt("status") to response.getJSONObject("data")
        }
        val cloud=client()
        val owner="owner@gmail.com"
        val person="staff@gmail.com"
        val temporary="test-admin-fixture-password"
        val changed=UUID.randomUUID().toString()
        try {
            cloud.clear()
            assertTrue(cloud.login(owner,temporary.toCharArray(),true).change)
            assertTrue(client().resume()!!.change)
            cloud.changePassword(owner,temporary.toCharArray(),changed.toCharArray())
            assertNull(cloud.resume())
            assertTrue(cloud.login(owner,changed.toCharArray(),true).admin)
            assertTrue(cloud.logout())
            assertTrue(cloud.register(person,"Staff",temporary.toCharArray()))
            cloud.login(person,temporary.toCharArray(),false)
            val staff=client().resume()!!
            assertFalse(staff.admin)
            offline=true
            assertNotNull(client().resume())
            ctx.deleteDatabase(Store.dbName(person))
            Store(ctx,vault,person).use { store->
                val buyer=store.write(Entry(Kind.Customer,name="Test"))
                val sale=store.write(Entry(Kind.Sale,name="Item",party=buyer,price=500,paid=100))
                store.write(Entry(Kind.Receipt,bill=sale,price=50))
                store.configure("PKR",9)
                offline=false
                drop=true
                assertThrows(java.io.IOException::class.java){cloud.sync(staff,person,store)}
                assertTrue(store.state().second)
                cloud.sync(staff,person,store)
                assertEquals(4L to false,store.state())
            }
            // Simulate reinstall / new device: no local database, same authenticated account.
            cloud.logout()
            assertTrue(ctx.deleteDatabase(Store.dbName(person)))
            val restored=cloud.login(person,temporary.toCharArray(),false)
            Store(ctx,vault,person).use { store->
                assertTrue(store.book().rows.isEmpty())
                cloud.sync(restored,person,store)
                assertEquals(3,store.book().rows.size)
                assertEquals("Test",store.book().of(Kind.Customer).single().name)
                assertEquals(500L,store.book().of(Kind.Sale).single().price)
                assertEquals("PKR" to 9,store.settings())
                assertEquals(4L to false,store.state())
            }
            cloud.logout()
            val manager=cloud.login(owner,changed.toCharArray(),true)
            val adminSession=cloud.sessionId()
            offline=true
            val offlineAdmin=client()
            val retainedAdmin=offlineAdmin.resume()
            assertNotNull(retainedAdmin)
            assertTrue(retainedAdmin!!.admin)
            assertFalse(offlineAdmin.online)
            assertEquals(adminSession,cloud.sessionId())
            assertThrows(java.io.IOException::class.java){offlineAdmin.members()}
            offline=false
            assertTrue(cloud.resume()!!.admin)
            Store(ctx,vault,person,owner).use { store->
                assertThrows(IllegalStateException::class.java){cloud.sync(manager,person,store)}
            }
            assertThrows(Denied::class.java){cloud.exportAudit(person,true)}
            val sales=cloud.records(person,"Sale","Item","","",0).getJSONArray("rows")
            assertEquals(1,sales.length())
            assertEquals("500",sales.getJSONObject(0).getString("price"))
            assertEquals(1,cloud.members().first { it.getString("email")==person }.getInt("sales"))
            assertTrue(cloud.logout())
            assertNull(client().resume())
        } finally {
            output.close()
            input.close()
            process.destroy()
        }
    }
}
