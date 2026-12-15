package com.awasigogera.business

import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

private fun adminTime(value:Long):String =
    if(value>0L) DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(value)) else "—"

private fun adminDateTime(value:Long):String =
    if(value>0L) DateFormat.getDateTimeInstance().format(Date(value)) else "—"

fun MainActivity.adminPanel() {
    if(user?.admin!=true) return
    work({ loadAdminOverview() }) { overview->
        val array=overview.optJSONArray("employees")
        val employees=if(array==null) emptyList() else (0 until array.length()).map { array.getJSONObject(it) }
        val summary=overview.optJSONObject("summary") ?: JSONObject()
        val dailyActivityAvailable=overview.has("summary") &&
            employees.all { it.has("today_login_count") && it.has("today_record_changes") }
        go {
            body.label("ADMIN PANEL",26)
            body.label("Read-only owner workspace • Employee business records")

            // Employee directory is deliberately the first section on the Admin landing screen.
            body.label("Employees • ${employees.size}",23)
            if(employees.isEmpty()) body.label("No employee accounts")
            for(employee in employees) body.box(card=true).apply {
                val email=employee.optString("email")
                val name=employee.optString("display_name").ifBlank { email }
                label(name,18)
                label(email,13)
                label(employee.optString("status","UNKNOWN")+" • "+
                    employee.optLong("records")+" records")
                label("Customers ${employee.optLong("customers")} • Sales ${employee.optLong("sales")}")
                if(dailyActivityAvailable) {
                    label("Today's sales • ${employee.optLong("today_sales_count")} • "+
                        money(employee.optLong("today_sales_total")),15)
                } else {
                    label("Today's sales • waiting for updated server activity data",13)
                }
                val lastSync=employee.optLong("last_sync",0)
                label(if(lastSync==0L) "No business records synced yet"
                    else "Last record sync • "+adminDateTime(lastSync),13)
                val pending=employee.optLong("pending_changes",0)
                when(employee.optString("sync_state","UNKNOWN")) {
                    "PENDING" -> label("⚠ Pending sync • $pending changes reported by employee devices")
                    "SYNCED" -> label("Latest reported device state • Synced")
                    else -> label("Device sync status • Not reported")
                }
                val statusAt=employee.optLong("sync_status_at",0)
                if(statusAt>0L) label("Last device status report • "+adminDateTime(statusAt),12)
                label("Offline devices may contain newer records not yet visible here.",12)
                btn("View records") { go { employeeRecords(email) } }
            }

            // Admin dashboard is a read-only business overview, not the employee sales workspace.
            body.label("Admin Dashboard",24)
            body.box(card=true).apply {
                label("Employees • ${summary.optLong("total_employees",employees.size.toLong())}",18)
                label("Active employees • ${summary.optLong("active_employees",employees.count { it.optString("status")=="ACTIVE" }.toLong())}")
                label("Logged in today • ${summary.optLong("logged_in_today",employees.count { it.optLong("today_login_count")>0 }.toLong())}")
                label("Worked today • ${summary.optLong("worked_today",employees.count { it.optLong("today_record_changes")>0 }.toLong())}")
                label("Not logged in today • ${summary.optLong("not_logged_in_today",0)}")
                label("Pending sync reported by devices • ${summary.optLong("pending_sync",employees.sumOf { it.optLong("pending_changes") })}")
                if(!dailyActivityAvailable) {
                    label("Daily activity details will appear after the updated Cloudflare Worker is deployed.",13)
                }
            }

            body.label("Employee Working Today",23)
            if(!dailyActivityAvailable) {
                body.label("Today's login and work activity is not available from the current server version.")
            } else if(employees.isEmpty()) {
                body.label("No employee accounts")
            }
            if(dailyActivityAvailable) {
                for(employee in employees.sortedWith(
                    compareByDescending<JSONObject> { it.optLong("today_record_changes") }
                        .thenByDescending { it.optLong("today_sales_count") }
                        .thenBy { it.optString("display_name") }
                )) body.box(card=true).apply {
                val email=employee.optString("email")
                label(employee.optString("display_name").ifBlank { email },18)
                val changes=employee.optLong("today_record_changes")
                val logins=employee.optLong("today_login_count")
                val pending=employee.optLong("pending_changes")
                val sales=employee.optLong("today_sales_count")
                when {
                    pending>0L -> label("Pending local sync • $pending changes; today's activity may be incomplete")
                    changes>0L || sales>0L -> label("Worked today • $changes synced record changes")
                    logins>0L -> label("Logged in today • no synced business changes recorded")
                    else -> label("No successful login or synced work recorded today")
                }
                label("Created • ${employee.optLong("today_created")}  Updated • ${employee.optLong("today_updated")}  Deleted • ${employee.optLong("today_deleted")}",13)
                label("Sales today • $sales • "+money(employee.optLong("today_sales_total")),15)
                label("Last login today • "+adminTime(employee.optLong("today_login_at")),13)
                label("Last synced work today • "+adminTime(employee.optLong("today_activity_at")),13)
                    label(if(employee.optLong("active_sessions")>0L)
                        "A valid app session exists (not live presence)" else "No currently valid app session",12)
                }
            }
            body.label("Today Login Employees",23)
            if(!dailyActivityAvailable) {
                body.label("The updated login activity report is waiting for the Cloudflare Worker update.")
            } else {
                val loggedIn=employees.filter { it.optLong("today_login_count")>0L }
                    .sortedByDescending { it.optLong("today_login_at") }
                if(loggedIn.isEmpty()) body.label("No employee login has been recorded today")
                for(employee in loggedIn) body.box(card=true).apply {
                    label(employee.optString("display_name").ifBlank { employee.optString("email") },18)
                    label(employee.optString("email"),13)
                    label("Successful logins today • ${employee.optLong("today_login_count")}")
                    label("Last login • "+adminTime(employee.optLong("today_login_at")),13)
                }
            }
            body.label("Activity is based on successful logins and business changes synced to Cloudflare. Offline unsynced work may not be visible.",12)
        }
    }
}

private fun MainActivity.employeeRecords(email:String) {
    val filters=listOf("All records","Customer","Sale","Vendor","Stock / Purchases","Expense","Receipt","Payment","Settings")
    var kind=""
    body.label(email,20)
    val search=body.field("Search name, phone, address, reference or ID")
    val from=body.calendar("From","")
    val to=body.calendar("To","")
    lateinit var type:android.widget.Button
    type=body.btn(filters.first()) {
        choose("Record type",filters) {
            type.text=filters[it]
            kind=when(it){0->"";4->"Stock";else->filters[it]}
        }
    }
    val result=body.box()
    fun load(offset:Int) {
        val query=search.text.toString().trim()
        val selectedKind=kind
        val fromDate=from.tag as? String ?: ""
        val toDate=to.tag as? String ?: ""
        work({
            cloud.records(email,selectedKind,query,fromDate,toDate,offset)
        }) { page->
            result.removeAllViews()
            val rows=page.getJSONArray("rows")
            if(rows.length()==0) result.label("No matching records")
            for(i in 0 until rows.length()) {
                val row=rows.getJSONObject(i)
                val label=listOf("kind","name","date").map { row.optString(it) }.filter { it.isNotBlank() }.joinToString(" • ")
                val context=if(row.has("sale_count")) " • Recorded sales: "+row.getInt("sale_count") else
                    row.optString("customer_name").let { if(it.isBlank()) "" else " • Customer: "+it }
                result.btn(label+context) { go { recordDetail(row) } }
            }
            if(offset>0) result.btn("Previous page") { load(offset-50) }
            if(page.getBoolean("more")) result.btn("Next page") { load(offset+50) }
        }
    }
    body.btn("Apply filters",true) { load(0) }
    result.post { load(0) }
}

private fun MainActivity.recordDetail(row:JSONObject) {
    val fields=linkedMapOf("id" to "Record ID","name" to "Name","phone" to "Phone","address" to "Address",
        "date" to "Date","qty" to "Quantity","price" to "Price","cost" to "Cost","paid" to "Initially paid",
        "party" to "Account ID","vendor" to "Vendor ID","stock" to "Stock ID","bill" to "Ledger record ID",
        "method" to "Payment method","ref" to "Reference","start" to "Activation","expiry" to "Expiry",
        "notes" to "Notes","currency" to "Currency","days" to "Expiry alert days",
        "customer_name" to "Customer name","customer_phone" to "Customer phone","customer_address" to "Customer address",
        "sale_count" to "Recorded sales for this customer")
    body.label(row.getString("kind"),24)
    for((key,label) in fields) {
        val value=row.optString(key)
        if(value.isNotBlank()) {
            val display=if(key in listOf("price","paid","cost"))value.toLongOrNull()?.let(::decimal)?:value else value
            body.label("$label • $display")
        }
    }
}

fun MainActivity.employeeAccessSetup() {
    if(user?.admin!=true) return
    work({ cloud.members() }) { employees->
        go {
            body.label("Employee access setup",24)
            body.label("New employees register automatically. You can disable access if needed.")
            for(employee in employees) body.box(card=true).apply {
                val email=employee.getString("email")
                val status=employee.getString("status")
                label(email+" • "+status)
                val action=when(status){"PENDING"->"Approve";"DISABLED"->"Activate";else->"Deactivate"}
                btn(action) {
                    confirm("$action • $email?") {
                        work({ cloud.status(email,if(status=="ACTIVE") "DISABLED" else "ACTIVE") }) {
                            onBackPressed()
                            employeeAccessSetup()
                        }
                    }
                }
            }
        }
    }
}
