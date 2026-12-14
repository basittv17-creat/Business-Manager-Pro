package com.awasigogera.business

import android.os.Looper
import android.view.*
import android.widget.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE,qualifiers="w320dp-h568dp")
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class ScreenTest {
    private lateinit var a:MainActivity
    private fun waitForData() {
        for(i in 1..500) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if(!a.busy) return
            Thread.sleep(10)
        }
        fail("Database busy")
    }
    private fun views(v:View=a.window.decorView):List<TextView> {
        if(v is TextView) return listOf(v)
        if(v !is ViewGroup) return emptyList()
        return (0 until v.childCount).flatMap { views(v.getChildAt(it)) }
    }
    private fun click(label:String) {
        val button=views().filterIsInstance<Button>().first { it.text.toString()==label }
        assertTrue(button.performClick())
        waitForData()
    }
    private fun input(label:String,value:String) {
        views().filterIsInstance<EditText>().first { it.contentDescription==label }.setText(value)
    }
    @Test fun manualSaleWithShortcut() {
        RuntimeEnvironment.getApplication().deleteDatabase("ledger.db")
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        a=controller.get()
        try {
            waitForData()
            assertTrue(views().any { it.text.toString()=="Today Sales" })
            click("Sale")
            input("App / Software *","Business")
            input("Sale Price *","150.25")
            input("Cost","75")
            input("Paid at entry","50")
            click("+ New Customer")
            input("Name *","Client")
            click("Save Customer")
            click("Save Sale")
            val s=a.book.of(Kind.Sale).single()
            assertEquals(10025L,a.book.due(s))
            assertEquals(7525L,s.price-s.cost)
            assertEquals("Business",s.name)
            a.root { a.listing(Kind.Sale) }
            input("Search","Missing")
            assertTrue(views().any { it.text.toString()=="No matching records" })
            input("Search","Client")
            assertTrue(views().any { it.text.toString().contains(s.code) })
            a.root { a.reports() }
            click("Profit & Loss Report")
            assertTrue(views().any { it.text.toString().contains("75.25") })
            a.root { a.menu() }
            click("⚙  Settings")
            assertTrue(views().any { it.text.toString().contains("Google Drive") && !it.isEnabled })
        } finally { controller.pause().stop().destroy() }
    }
}
