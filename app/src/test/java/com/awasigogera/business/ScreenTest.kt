package com.awasigogera.business

import android.os.Looper
import android.view.*
import android.widget.*
import org.junit.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import javax.crypto.KeyGenerator

class LocalScreen:MainActivity() {
    override fun startSession() {
        store=Store(applicationContext)
        refresh { root { dashboard() } }
    }
}
class LocalEmployeeScreen:MainActivity() {
    override fun startSession() {
        val email="employee@example.test"
        val identity=Identity(email,false,System.currentTimeMillis()+1800000L)
        user=identity
        owner=email
        store=Store(applicationContext,Vault(KeyGenerator.getInstance("AES").generateKey()),owner=email,actor=email)
        configureWorkspace(identity)
        toolbar.visibility=View.VISIBLE
        refresh { root { employeeHome() } }
    }
    override fun onResume() {
        // Preserve Android lifecycle while skipping production Worker revalidation for this local fixture.
        val identity=user
        user=null
        try { super.onResume() } finally { user=identity }
    }
}

class LocalAdminScreen:MainActivity() {
    override fun startSession() {
        val email="owner@example.test"
        val identity=Identity(email,true,System.currentTimeMillis()+1800000L)
        user=identity
        owner=email
        store=Store(applicationContext,owner=email,actor=email)
        configureWorkspace(identity)
        toolbar.visibility=View.VISIBLE
        refresh { root { adminPanel() } }
    }
    internal override fun loadAdminOverview():JSONObject {
        val now=System.currentTimeMillis()
        val employee=JSONObject()
            .put("email","staff@example.test").put("display_name","Staff Member").put("status","ACTIVE")
            .put("records",4).put("customers",1).put("sales",2).put("last_sync",now)
            .put("pending_changes",0).put("sync_state","SYNCED").put("sync_status_at",now)
            .put("today_login_count",1).put("today_login_at",now).put("today_record_changes",2)
            .put("today_created",1).put("today_updated",1).put("today_deleted",0)
            .put("today_activity_at",now).put("today_sales_count",1).put("today_sales_total",50000)
            .put("active_sessions",1)
        val summary=JSONObject().put("total_employees",1).put("active_employees",1)
            .put("logged_in_today",1).put("worked_today",1).put("not_logged_in_today",0).put("pending_sync",0)
        return JSONObject().put("today","2026-12-15").put("summary",summary)
            .put("employees",JSONArray().put(employee))
    }
    override fun onResume() {
        val identity=user
        user=null
        try { super.onResume() } finally { user=identity }
    }
}

class LoginFeedbackScreen:MainActivity() {
    var loginError:Throwable?=Denied()
    var submittedEmail:String?=null
    var submittedAdmin:Boolean?=null
    override fun startSession() { locked() }
    internal override fun loginForAuth(email:String,password:CharArray,admin:Boolean):Identity {
        submittedEmail=email
        submittedAdmin=admin
        loginError?.let { throw it }
        return Identity(email,admin,System.currentTimeMillis()+1800000L)
    }
}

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
    private fun clickStarting(label:String) {
        val button=views().filterIsInstance<Button>().first { it.text.toString().startsWith(label) }
        assertTrue(button.performClick())
        waitForData()
    }
    @Test fun premiumLoginShowsLoadingAndUsefulFailureThenAllowsRetry() {
        val controller=Robolectric.buildActivity(LoginFeedbackScreen::class.java).setup()
        val fixture=controller.get()
        a=fixture
        waitForData()
        try {
            click("Log In")
            input("Email *","bad-email")
            input("App password *","test-only-password")
            click("Log In")
            assertTrue(views().any { it.text.toString()=="Enter a valid email address." })
            input("Email *","login-feedback@example.test")
            val submit=views().filterIsInstance<Button>().first { it.text.toString()=="Log In" }
            assertTrue(submit.performClick())
            assertFalse(submit.isEnabled)
            assertEquals("Signing in…",submit.text.toString())
            assertTrue(views().any { it.text.toString()=="Please wait…" && it.isShown })
            waitForData()
            assertTrue(submit.isEnabled)
            assertTrue(views().any { it.text.toString().contains("Check your email, app password and login type") })
            fixture.loginError=java.net.SocketTimeoutException()
            click("Log In")
            assertTrue(views().any { it.text.toString().contains("Network timeout") })
            fixture.loginError=Unavailable()
            click("Log In")
            assertTrue(views().any { it.text.toString().contains("Server temporarily unavailable") })
            fixture.loginError=null
            click("Log In")
            assertEquals("login-feedback@example.test",a.user?.email)
            assertTrue(views(a.body).any { it.text.toString()=="Customers" })
            assertEquals("Login successful",org.robolectric.shadows.ShadowToast.getTextOfLatestToast())
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun adminLoginStartsBlankRequiresManualEmailAndNeverAutofills() {
        val controller=Robolectric.buildActivity(LoginFeedbackScreen::class.java).setup()
        val fixture=controller.get()
        a=fixture
        waitForData()
        fun openAdmin() {
            a.root { a.loginPage() }
            val more=views().filterIsInstance<Button>().first { it.contentDescription=="More" }
            assertTrue(more.performClick())
            val popup=org.robolectric.shadows.ShadowPopupMenu.getLatestPopupMenu()
            val adminItem=(0 until popup.menu.size()).map { popup.menu.getItem(it) }.first { it.title=="Admin" }
            assertTrue(org.robolectric.Shadows.shadowOf(popup).getOnMenuItemClickListener().onMenuItemClick(adminItem))
            click("Admin Login")
        }
        try {
            openAdmin()
            val email=views().filterIsInstance<EditText>().first { it.contentDescription=="Email *" }
            val password=views().filterIsInstance<EditText>().first { it.contentDescription=="App password *" }
            assertEquals("",email.text.toString())
            assertEquals("",password.text.toString())
            assertTrue(email.isEnabled)
            assertFalse(email.isSaveEnabled)
            assertFalse(password.isSaveEnabled)
            assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS,email.importantForAutofill)
            assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS,password.importantForAutofill)
            input("App password *","test-only-password")
            click("Log In")
            assertNull(fixture.submittedEmail)
            assertTrue(views().any { it.text.toString()=="Enter a valid email address." })
            input("Email *","  OWNER@example.test  ")
            click("Log In")
            assertEquals("owner@example.test",fixture.submittedEmail)
            assertEquals(true,fixture.submittedAdmin)
            assertNull(a.user)
            openAdmin()
            assertEquals("",views().filterIsInstance<EditText>().first { it.contentDescription=="Email *" }.text.toString())
            assertEquals("",views().filterIsInstance<EditText>().first { it.contentDescription=="App password *" }.text.toString())
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun authenticationFailureCategoriesDoNotGuessCredentialDetails() {
        assertTrue(authFailureMessage(Denied(),true).contains("email, app password"))
        assertTrue(authFailureMessage(java.io.IOException(),true).contains("Network error"))
        assertTrue(authFailureMessage(Quota(),true).contains("Too many requests"))
        assertTrue(authFailureMessage(Unavailable(),true).contains("Server temporarily unavailable"))
    }
    @Test fun defaultScreenIsLocked() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            assertEquals(0, a.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE)
            assertNull(a.user)
            assertTrue(views().any { it.text.toString()=="Sign Up" })
            assertTrue(views().any { it.text.toString()=="Log In" })
            assertTrue(views().any { it.contentDescription=="More" })
            click("Sign Up")
            assertTrue(views().none { it.contentDescription=="Company registration code *" })
            assertTrue(views().any { it.contentDescription=="New app password *" })
            assertTrue(views().none { it.text.toString()=="Verify with Google" })
            a.forceChange(Identity("owner@example.test",true,Long.MAX_VALUE,true))
            assertTrue(views().any { it.text.toString()=="Change Password" })
            assertEquals(View.GONE,a.navigation.visibility)
            assertTrue(views().none { it.text.toString()=="Today Sales" })
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun renewedSessionUpdatesExpiryAndPasswordGate() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            val initial=Identity("staff@example.test",false,System.currentTimeMillis()+60000)
            val renewed=initial.copy(until=initial.until+60000)
            a.user=initial
            a.owner=initial.email
            assertTrue(a.applySession(renewed))
            assertEquals(renewed,a.user)
            assertFalse(a.applySession(renewed.copy(change=true)))
            assertNull(a.user)
            assertTrue(views().any { it.text.toString()=="Change Password" })
            assertEquals(View.GONE,a.navigation.visibility)
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun manualSaleWithShortcut() {
        RuntimeEnvironment.getApplication().deleteDatabase("ledger.db")
        val controller=Robolectric.buildActivity(LocalScreen::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            waitForData()
            assertEquals(0, a.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE)
            assertTrue(views().any { it.text.toString()=="Today Sales" })
            click("Sale")
            input("App / Software *","Business")
            input("Purchase Price *","150.25")
            input("Cost","75")
            input("Pending Payment","100.25")
            click("Search / New Customer")
            click("+ Create New Customer")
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
            assertTrue(views().none { it.text.toString().contains("Google Drive") })
            a.user=Identity("employee@example.test",false,System.currentTimeMillis()+60000)
            a.owner="employee@example.test"
            a.root { a.settings() }
            assertTrue(views().none { it.text.toString().contains("Google Drive") })
            assertTrue(views().none { it.text.toString().contains("Google Sheets") })
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun employeeWorkspaceAddsVendorsAndKeepsExistingCustomerFlows() {
        val email="employee@example.test"
        RuntimeEnvironment.getApplication().deleteDatabase(Store.dbName(email))
        val controller=Robolectric.buildActivity(LocalEmployeeScreen::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            assertEquals(email,a.user?.email)
            assertFalse(a.user!!.admin)
            assertEquals("EMPLOYEE ACCOUNT",a.toolbarTitle.text.toString())
            assertEquals(View.GONE,a.toolbarSearch.visibility)
            assertEquals(View.GONE,a.syncButton?.visibility)
            assertEquals(View.GONE,a.navigation.visibility)
            assertEquals(0,a.navigation.childCount)
            assertEquals(listOf("Customers","Vendors","Dashboard"),
                views(a.body).filterIsInstance<Button>().map { it.text.toString() })
            assertTrue(views(a.toolbar).filterIsInstance<Button>().all { it.visibility==View.GONE })
            click("Vendors")
            assertTrue(views().any { it.text.toString()=="Vendors" })
            a.onBackPressed()
            click("Dashboard")
            assertEquals(View.GONE,a.navigation.visibility)
            for(metric in listOf("Today Sales","Today Profit","Customer Due","Vendor Due","Expiring Customers","Expiring Stock"))
                assertTrue("Missing dashboard metric: $metric",views().any { it.text.toString()==metric })

            click("All Accounts")
            assertTrue(views().any { it.text.toString()=="All Accounts" })
            assertTrue(views().any { it.text.toString()=="+ Add Customer" })

            a.onBackPressed()
            click("Customers")
            assertTrue(views().any { it.text.toString()=="Find Existing Customer" })
            click("＋")
            assertTrue(views().any { it.text.toString()=="New Customer" })
            input("Name *","Client")
            input("Phone / Contact","03001234567")
            input("Address","Main Market")
            click("Save Customer")
            assertTrue(a.book.of(Kind.Customer).any { it.name=="Client" && it.phone=="03001234567" && it.address=="Main Market" })

            a.onBackPressed()
            input("Search by customer name or mobile number","34567")
            assertTrue(views().any { it.text.toString().contains("Client") })
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun adminWorkspaceStartsWithEmployeeListAndReadOnlyDailyDashboard() {
        val controller=Robolectric.buildActivity(LocalAdminScreen::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            assertTrue(a.user?.admin==true)
            assertEquals("ADMIN PANEL",a.toolbarTitle.text.toString())
            assertEquals(View.GONE,a.navigation.visibility)
            assertEquals(View.GONE,a.toolbarSearch.visibility)
            assertEquals(View.GONE,a.syncButton?.visibility)
            val visible=views()
            val labels=visible.map { it.text.toString() }
            assertTrue(labels.contains("Employees • 1"))
            assertTrue(labels.contains("Staff Member"))
            assertTrue(labels.contains("Admin Dashboard"))
            assertTrue(labels.contains("Employee Working Today"))
            assertTrue(labels.contains("Today Login Employees"))
            assertTrue(labels.any { it.contains("Worked today") })
            assertTrue(labels.any { it.contains("Successful logins today") })
            assertTrue(labels.any { it.contains("Sales today") })
            assertTrue(visible.filterIsInstance<Button>().any { it.text.toString()=="View records" })
            assertFalse(visible.filterIsInstance<Button>().any { it.text.toString()=="New Sale" })
            assertFalse(visible.filterIsInstance<Button>().any { it.text.toString()=="Sale" })
            assertFalse(visible.filterIsInstance<Button>().any { it.text.toString()=="History" })
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun employeeCanFindExistingCustomerAddProductAndSeePendingPayments() {
        val email="employee@example.test"
        RuntimeEnvironment.getApplication().deleteDatabase(Store.dbName(email))
        val controller=Robolectric.buildActivity(LocalEmployeeScreen::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            val customer=a.store.write(Entry(Kind.Customer,name="Client",phone="03001234567",address="Main Market"))
            a.refresh { a.root { a.menu() } }
            waitForData()
            assertTrue(a.syncPending)
            click("New Sale")
            click("Search / New Customer")
            input("Search customer by name or phone","Cli")
            clickStarting("Client")
            assertTrue(views().any { it.contentDescription=="Purchase Date *" || it.text.toString()=="Purchase Date *" })
            assertTrue(views().any { it.contentDescription=="App / Software *" })
            assertTrue(views().any { it.contentDescription=="Purchase Price *" })
            assertTrue(views().any { it.contentDescription=="Pending Payment" })
            assertTrue(views().none { it.contentDescription=="Phone / Contact" || it.contentDescription=="Address" })
            input("App / Software *","Second Product")
            input("Purchase Price *","500")
            input("Pending Payment","200")
            click("Save Sale")
            val sale=a.book.of(Kind.Sale).single()
            assertEquals(customer,sale.party)
            assertEquals("",sale.phone)
            assertEquals("",sale.address)
            assertEquals(20000L,a.book.due(sale))
            a.root { a.dashboard() }
            click("Pending Payments")
            assertTrue(views().any { it.text.toString()=="Client" })
            assertTrue(views().any { it.text.toString().contains("200.00") })
            a.createEmployeeAccount()
            input("Search by customer name or mobile number","Cli")
            clickStarting("Client")
            click("Add Product / Sale")
            input("Product Name / App","Third Product")
            input("Selling Price","300")
            input("Pending Payment","100")
            click("Save Sale")
            val next=a.book.customerSales(customer).first { it.id!=sale.id }
            assertEquals(2,a.book.customerSales(customer).size)
            assertEquals(30000L,a.book.customerDue(customer))
            a.root { a.detail(customer) }
            assertTrue(views().any { it.text.toString()=="Second Product" })
            assertTrue(views().any { it.text.toString()=="Third Product" })
            click("Receive payment • "+sale.code)
            click("Save Receipt")
            assertEquals(0L,a.book.due(a.book[sale.id]!!))
            assertEquals(10000L,a.book.due(a.book[next.id]!!))
            a.root { a.detail(customer) }
            assertTrue(views().any { it.text.toString()=="Paid in full" })
            click("Receive payment • "+next.code)
            click("Save Receipt")
            assertEquals(0L,a.book.customerDue(customer))
            assertEquals(2,a.book.customerSales(customer).size)
            a.root { a.pendingPayments() }
            assertTrue(views().any { it.text.toString()=="No pending payments" })
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun vendorCatalogAndCustomerPlusFlowUseSavedVendorStock() {
        val email="employee@example.test"
        RuntimeEnvironment.getApplication().deleteDatabase(Store.dbName(email))
        val controller=Robolectric.buildActivity(LocalEmployeeScreen::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            click("Vendors")
            click("＋")
            input("Product Name *","CapCut Pro")
            input("Vendor Name","Supplier")
            input("Vendor Mobile Number","03001234567")
            input("Gmail Address","supplier@example.test")
            input("Gmail Password (encrypted on this device, not synced)","gmail-secret")
            input("Vendor Price","100")
            input("Quantity","10")
            input("Suggested Selling Price","150")
            click("Save")
            assertTrue("Vendor product save feedback: "+org.robolectric.shadows.ShadowToast.getTextOfLatestToast(),
                a.book.of(Kind.Stock).isNotEmpty())
            val stock=a.book.of(Kind.Stock).single()
            val vendor=a.book[stock.party]!!
            assertEquals("CapCut Pro",stock.name)
            assertEquals("Supplier",vendor.name)
            assertEquals(10,a.book.left(stock))
            assertTrue(views().any { it.text.toString()=="Available quantity • 10" })
            assertTrue(a.store.payload().contains("supplier@example.test"))
            assertFalse(a.store.payload().contains("gmail-secret"))
            assertEquals("gmail-secret",a.store.reveal(vendor).secret)
            for(query in listOf("capcut","SUPPLIER","12345")) {
                input("Search by product name, vendor name or number",query)
                assertTrue(views().any { it.text.toString()=="CapCut Pro" })
            }
            input("Search by product name, vendor name or number","absent")
            assertFalse(views().any { it.text.toString()=="CapCut Pro" })
            input("Search by product name, vendor name or number","")
            click("Edit Product")
            input("Note","Restocked")
            click("Save")
            assertEquals("Restocked",a.book[stock.id]!!.notes)
            assertEquals(stock.date,a.book[stock.id]!!.date)
            assertEquals(vendor.id,a.book.of(Kind.Vendor).single().id)

            a.createEmployeeAccount()
            click("＋")
            input("Name *","Client")
            input("Phone / Contact","03009998877")
            click("Select Product")
            clickStarting("CapCut Pro")
            input("Sold quantity","2")
            input("Pending Payment","50")
            click("Save Customer")
            val customer=a.book.of(Kind.Customer).single()
            val sale=a.book.customerSales(customer.id).single()
            assertEquals(stock.id,sale.stock)
            assertEquals(vendor.id,sale.vendor)
            assertEquals(20000L,sale.cost)
            assertEquals(15000L,sale.price)
            assertEquals(5000L,a.book.due(sale))
            assertEquals(8,a.book.left(a.book[stock.id]!!))
            assertEquals(5,sale.purchaseTime.length)
            val popup=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog()
            popup.getButton(android.content.DialogInterface.BUTTON_NEUTRAL).performClick()
            waitForData()
            val clip=requireNotNull(a.getSystemService(android.content.ClipboardManager::class.java)).primaryClip!!
            assertTrue(clip.getItemAt(0).text.toString().contains("Password: gmail-secret"))
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun stockSaleAndVendorLedger() {
        RuntimeEnvironment.getApplication().deleteDatabase("ledger.db")
        val controller=Robolectric.buildActivity(LocalScreen::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            waitForData()
            click("Sale")
            click("From Stock")
            click("Search / New Customer")
            click("+ Create New Customer")
            input("Name *","Client")
            click("Save Customer")
            click("+ New Stock")
            click("+ New Vendor")
            input("Name *","Supplier")
            click("Save Vendor")
            input("App / Software *","Office")
            input("Unit Cost *","25")
            input("Suggested Sale Price","45")
            input("Paid at entry","10")
            click("Save Stock")
            click("Save Sale")
            val item=a.book.of(Kind.Stock).single()
            assertEquals(0,a.book.left(item))
            assertEquals(1500L,a.book.due(item))
            assertEquals(4500L,a.book.due(a.book.of(Kind.Sale).single()))
            click("Receive payment")
            click("Save Receipt")
            assertEquals(0L,a.book.due(a.book.of(Kind.Sale).single()))
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun passwordManagerAutofillHintsCoverLoginSignupAndPasswordChange() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        a=controller.get()
        waitForData()
        try {
            click("Log In")
            var email=views().filterIsInstance<EditText>().first { it.contentDescription=="Email *" }
            var password=views().filterIsInstance<EditText>().first { it.contentDescription=="App password *" }
            assertEquals(View.IMPORTANT_FOR_AUTOFILL_YES,email.importantForAutofill)
            assertTrue(email.autofillHints.orEmpty().contains(View.AUTOFILL_HINT_USERNAME))
            assertTrue(email.autofillHints.orEmpty().contains(View.AUTOFILL_HINT_EMAIL_ADDRESS))
            assertEquals(View.IMPORTANT_FOR_AUTOFILL_YES,password.importantForAutofill)
            assertTrue(password.autofillHints.orEmpty().contains(View.AUTOFILL_HINT_PASSWORD))

            a.root { a.loginPage() }
            click("Sign Up")
            password=views().filterIsInstance<EditText>().first { it.contentDescription=="New app password *" }
            assertTrue(password.autofillHints.orEmpty().contains("newPassword"))
            val repeat=views().filterIsInstance<EditText>().first { it.contentDescription=="Confirm app password *" }
            assertNotEquals(View.IMPORTANT_FOR_AUTOFILL_YES,repeat.importantForAutofill)

            a.forceChange(Identity("owner@example.test",true,Long.MAX_VALUE,true))
            email=views().filterIsInstance<EditText>().first { it.contentDescription=="Email *" }
            val current=views().filterIsInstance<EditText>().first { it.contentDescription=="Current app password *" }
            password=views().filterIsInstance<EditText>().first { it.contentDescription=="New app password *" }
            assertEquals(View.IMPORTANT_FOR_AUTOFILL_YES,email.importantForAutofill)
            assertTrue(current.autofillHints.orEmpty().contains(View.AUTOFILL_HINT_PASSWORD))
            assertTrue(password.autofillHints.orEmpty().contains("newPassword"))
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun newPasswordLengthPolicy() {
        assertFalse(validNewPassword("abc12".toCharArray()))
        assertTrue(validNewPassword("abc123".toCharArray()))
        assertTrue(validNewPassword("abcdef".toCharArray()))
        assertTrue(validNewPassword("longer-unique-password".toCharArray()))
        assertTrue(validNewPassword("a".repeat(128).toCharArray()))
        assertFalse(validNewPassword("a".repeat(129).toCharArray()))
        assertFalse(validNewPassword("      ".toCharArray()))
        assertFalse(validNewPassword(("abcde"+0.toChar()).toCharArray()))
    }
    @Test fun csvEscaping() {
        assertEquals("\"'=1+1\"",csv("=1+1"))
        assertEquals("\"a\"\"b\"",csv("a\"b"))
    }
}
