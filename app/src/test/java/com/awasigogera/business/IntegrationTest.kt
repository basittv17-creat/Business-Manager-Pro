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
        var code=""
        var offline=false
        var drop=false
        fun client()=Cloud(ctx,vault) { path,data,token->
            if(offline)throw java.io.IOException()
            output.write(JSONObject().put("path",path).put("data",data).put("token",token).toString())
            output.newLine()
            output.flush()
            val response=JSONObject(input.readLine())
            if(response.has("mail"))code=response.getString("mail")
            if(drop && path=="/sync/push" && data.optJSONObject("data")?.optString("kind")=="Receipt"){drop=false;throw java.io.IOException()}
            response.getInt("status") to response.getJSONObject("data")
        }
        val cloud=client()
        val owner="owner@example.test"
        val person="staff@example.test"
        val temporary=UUID.randomUUID().toString()
        val changed=UUID.randomUUID().toString()
        try {
            cloud.clear()
            cloud.code(owner,"bootstrap")
            cloud.register(owner,"Owner",code,temporary.toCharArray(),"bootstrap")
            assertTrue(cloud.login(owner,temporary.toCharArray(),true).change)
            assertTrue(client().resume()!!.change)
            cloud.changePassword(owner,temporary.toCharArray(),changed.toCharArray())
            assertNull(cloud.resume())
            assertTrue(cloud.login(owner,changed.toCharArray(),true).admin)
            cloud.invite(person)
            assertTrue(cloud.logout())
            cloud.code(person,"signup")
            cloud.register(person,"Staff",code,temporary.toCharArray(),"signup")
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
            cloud.logout()
            val manager=cloud.login(owner,changed.toCharArray(),true)
            ctx.deleteDatabase(Store.dbName(person))
            Store(ctx,vault,person,owner).use { store->
                cloud.sync(manager,person,store)
                val b=store.book()
                assertEquals(350L,b.due(b.of(Kind.Sale).single()))
                assertEquals("PKR" to 9,store.settings())
            }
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
