package com.awasigogera.business

import android.content.Intent
import android.widget.*
import java.time.LocalDate
import com.awasigogera.business.Kind.*

fun MainActivity.description(e:Entry):String {
    val bill=book[e.bill]
    val person=book[bill?.party?:e.party]
    return listOfNotNull(e.code,person?.name,e.name,e.phone,book[e.vendor]?.name,bill?.code,e.ref)
        .filter { it.isNotBlank() }.joinToString("  ·  ")
}
fun MainActivity.summary(e:Entry):String {
    val balance=when(e.kind) {
        Customer -> "Due "+money(book.customerDue(e.id))
        Vendor -> "Due "+money(book.rows.filter { it.party==e.id }.sumOf { book.due(it) })
        Sale,Stock -> money(e.total)+"   •   Due "+money(book.due(e))
        else -> money(e.price)
    }
    val status=if(e.kind==Stock) {
        val n=book.left(e)
        when { n==0 -> "Sold"; e.expired -> "Expired × $n"; n==1 -> "Low stock × 1"; else -> "Available × $n" }
    } else if(e.kind==Sale) { if(book.due(e)==0L) "Paid in full" else "Payment pending" } else ""
    return listOf(balance,status,if(e.expiry!="") "Expiry "+date(e.expiry) else "").filter { it!="" }.joinToString("\n")
}
fun MainActivity.whatsapp(e:Entry) {
    val message="Business Manager Pro\n"+description(e)+"\n"+date(e.date)+"\n"+summary(e)
    val intent=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,message)
    try { startActivity(intent.setPackage("com.whatsapp")) }
    catch(_:android.content.ActivityNotFoundException) { startActivity(Intent.createChooser(intent.setPackage(null),"Share")) }
}
fun MainActivity.card(host:Box,e:Entry) {
    with(this) {
        host.box(card=true).apply {
            label(e.kind.name.uppercase()+"     "+date(e.date),13)
            btn(description(e)) { go { detail(e.id) } }
            label(summary(e),18)
            if(e.kind==Sale) {
                box(true).apply {
                    btn("History") { go { detail(e.party) } }
                    btn("WhatsApp") { whatsapp(e) }
                }
                box(true).apply {
                    btn("Transaction") { go { ledger(e.id) } }
                    btn("More") { go { detail(e.id) } }
                }
            }
        }
    }
}
fun MainActivity.ledger(id:Long) {
    val e=book[id]?:return
    with(body) {
        label("Transactions • "+e.code,23)
        var remaining=e.total-e.paid
        label(date(e.date)+"   Opening payment • "+money(e.paid)+" • "+e.method)
        label("Balance "+money(remaining))
        book.rows.filter { it.bill==id }.sortedWith(compareBy<Entry> { it.date }.thenBy { it.id }).forEach {
            remaining-=it.price
            card(this,it)
            label("Balance "+money(remaining))
        }
        label(if(remaining==0L) "Paid in full" else "Outstanding • "+money(remaining),18).setTextColor(balanceColor(remaining))
        if(remaining>0) btn(if(e.kind==Sale) "Receive payment" else "Pay vendor",true) {
            form(Entry(if(e.kind==Sale) Receipt else Payment,bill=id,price=remaining))
        }
    }
}
fun MainActivity.detail(id:Long) {
    val e=book[id]?:run { body.label("Record removed"); return }
    with(body) {
        label(e.kind.name+"  /  "+e.code,23)
        box(card=true).apply {
            label(description(e),18); label(summary(e),19)
            if(e.kind!=Customer && e.kind!=Vendor) label(date(e.date)+" "+e.purchaseTime+" • "+e.method)
            if(e.kind==Stock || e.kind==Sale) {
                label((if(e.kind==Sale) "Cost × "+e.qty+" • " else "Unit cost ")+money(e.cost)+"  •  Sale price "+money(e.price))
                label(if(e.kind==Sale) "Profit "+money(e.price-e.cost) else "Purchased × "+e.qty)
                label("Activation "+date(e.start))
                btn("View credentials") {
                    work({ store.reveal(e) }) { record ->
                        android.app.AlertDialog.Builder(this@detail).setTitle("License")
                            .setMessage("User ID: "+record.login+"\nPassword: "+record.secret).setPositiveButton("Close",null).show()
                    }
                }
            }
            if(e.address!="") label(e.address)
            if(e.kind==Vendor && e.ref.isNotBlank()) label("Gmail • "+e.ref)
            if(e.kind==Vendor && e.secret.isNotBlank()) label("Gmail password • Encrypted on this device")
            if(e.kind==Stock) {
                label("Available quantity • "+book.left(e))
                book[e.party]?.let { label("Vendor • "+it.name+"  ·  "+it.phone) }
            }
            if(e.notes!="") label(e.notes)
            for(link in listOf(e.party,e.vendor,e.stock,e.bill)) book[link]?.let { linked->
                btn("Open "+linked.code+" "+linked.name) { go { detail(linked.id) } }
            }
        }
        box(true).apply {
            btn("Edit",true) { form(e) }
            btn("Delete") {
                confirm("Delete ${e.code} and recalculate balances? Linked history is protected.") {
                    work({ store.write(e,true) }) {
                        toast("Deleted")
                        stack.removeAt(stack.lastIndex)
                        refresh()
                    }
                }
            }
        }
        if(e.kind==Sale || e.kind==Customer) btn("WhatsApp") { whatsapp(e) }
        if(e.kind==Customer) {
            btn("Add Product / Sale",true) { customerSaleForm(e) }
            customerPurchaseHistory(e)
            return
        }
        if(e.kind==Sale || e.kind==Stock) {
            ledger(id)
            if(e.kind==Stock && book.left(e)>0 && !e.expired) btn("Sell one unit",true) {
                form(Entry(Sale,name=e.name,stock=id,cost=e.cost,price=e.price,vendor=e.party,ref=e.ref,
                    login=e.login,secret=e.secret,start=e.start,expiry=e.expiry))
            }
        }
        val related=book.rows.filter { it.party==id || it.stock==id || it.vendor==id }
        if(e.kind==Vendor || e.kind==Customer || related.isNotEmpty()) {
            label("History",21)
            label("Total "+money(related.filter { it.party==id || it.stock==id }.sumOf { it.total }))
            if(related.isEmpty()) label("No linked entries")
            related.forEach { row ->
                card(this,row)
                book.rows.filter { it.bill==row.id }.asReversed().forEach { card(this,it) }
            }
        }
    }
}

private fun MainActivity.balanceColor(due:Long)=android.graphics.Color.parseColor(if(due>0L) "#A33B28" else "#176344")

private fun MainActivity.customerPurchaseHistory(customer:Entry) {
    val sales=book.customerSales(customer.id)
    val total=sales.sumOf { it.total }
    val due=book.customerDue(customer.id)
    with(body) {
        box(card=true).apply {
            label("Account summary",21)
            label("${sales.size} purchases")
            label("Total purchases • "+money(total),17)
            label("Total received • "+money(total-due),17)
            label("Total pending • "+money(due),22).setTextColor(balanceColor(due))
        }
        label("Purchase history",21)
        if(sales.isEmpty()) label("No purchases yet")
        sales.forEach { sale ->
            val balance=book.due(sale)
            box(card=true).apply {
                label(sale.name,21)
                label(sale.code+"  •  "+date(sale.date)+" "+sale.purchaseTime+"  × "+sale.qty,13)
                label(if(balance==0L) "Paid in full" else "Payment pending",16).setTextColor(balanceColor(balance))
                label("Purchase price • "+money(sale.total))
                label("Received • "+money(sale.total-balance))
                label("Pending Payment • "+money(balance),19).setTextColor(balanceColor(balance))
                if(sale.notes.isNotBlank()) label(sale.notes)
                if(balance>0L) btn("Receive payment • "+sale.code,true) {
                    go { detail(sale.id) }
                    form(Entry(Receipt,bill=sale.id,price=balance))
                }
                btn("View purchase • "+sale.code) { go { detail(sale.id) } }
                btn("Transactions • "+sale.code) { go { ledger(sale.id) } }
                val receipts=book.rows.filter { it.bill==sale.id }.sortedWith(compareBy<Entry> { it.date }.thenBy { it.id })
                receipts.forEach { receipt ->
                    label("Payment • "+date(receipt.date)+" • "+money(receipt.price),14)
                    btn("View receipt • "+receipt.code) { go { detail(receipt.id) } }
                }
            }
        }
    }
}

fun MainActivity.rows(host:Box,apply:(Int)->Unit) {
    with(host) {
        var current=30
        lateinit var selector:Button
        selector=btn("Rows • 30") {
            choose("Rows",listOf("10","30","100","All")) {
                current=listOf(10,30,100,Int.MAX_VALUE)[it]
                selector.text="Rows • "+if(it==3) "All" else current.toString()
                apply(current)
            }
        }
    }
}
fun MainActivity.dashboard() {
    with(body) {
        label("Dashboard",25)
        val summaryPanel=box()
        btn("Pending Payments") { go { pendingPayments() } }
        box(card=true).apply {
            label("Customers and vendors",19)
            box(true).apply {
                btn("Customers") { go { customerStart() } }
                btn("Add Customer") { customerSaleForm(null) }
            }
            btn("All Accounts") { go { listing(Customer,"All Accounts") } }
            box(true).apply {
                btn("Vendors") { go { vendorCatalog() } }
                btn("Vendor Profiles") { go { listing(Vendor,"Vendor Profiles") } }
            }
        }
        box(card=true).apply {
            label("Sales and inventory",19)
            box(true).apply {
                btn("New Sale",true) { form(Entry(Sale)) }
                btn("Sales History") { go { listing(Sale) } }
            }
            btn("Customer receipts") { go { listing(Receipt) } }
            box(true).apply {
                btn("Stock") { go { listing(Stock) } }
                btn("Expenses & Purchases") { go { purchases() } }
            }
            btn("Reports") { go { reports() } }
        }
        box(card=true).apply {
            label("Settings and account",19)
            btn("Global search") { go { listing(null) } }
            btn("Settings") { go { settings() } }
            if(syncPending) label("Unsynchronized changes or failed sync. Retry with Sync now.").setTextColor(Gold.alert)
            accountMenu()
            lateinit var more:Button
            more=btn("More") { overflow(more) }
        }
        val search=field("Search alerts")
        val day=calendar("Calendar",today())
        var reverse=false
        var limit=30
        val actions=box(true)
        val results=box()
        fun draw() {
            val d=LocalDate.parse(day.tag.toString().ifEmpty { today() })
            val sales=book.of(Sale).filter { it.date==d.toString() }
            val licenses=book.alerts(Sale,d,days)
            val items=book.alerts(Stock,d,days)
            summaryPanel.removeAllViews()
            val prefix=if(d.toString()==today()) "Today" else "Day"
            val figures=listOf("$prefix Sales" to money(sales.sumOf { it.price }),
                "$prefix Profit" to money(sales.sumOf { it.price-it.cost }),
                "Customer Due" to money(book.of(Sale).sumOf { book.due(it) }),
                "Vendor Due" to money(book.of(Stock).sumOf { book.due(it) }),
                "Expiring Customers" to licenses.distinctBy { it.party }.size.toString(),
                "Expiring Stock" to items.sumOf { book.left(it) }.toString())
            figures.chunked(2).forEach { pair ->
                val line=summaryPanel.box(true)
                pair.forEach { (title,value)-> line.box(card=true).apply { label(title,14); label(value,19) } }
            }
            results.removeAllViews()
            for((title,entries) in listOf("Customer" to licenses,"Stock" to items)) {
                results.label("$title Expiry Alerts",20)
                val filtered=entries.filter { description(it).contains(search.text,true) }
                if(filtered.isEmpty()) results.label("No matching alerts")
                (if(reverse) filtered.reversed() else filtered).take(limit).forEach {
                    val n=LocalDate.parse(it.expiry).toEpochDay()-d.toEpochDay()
                    results.label(if(n<0) "Expired ${-n} days ago" else "$n days remaining")
                    card(results,it)
                }
            }
        }
        lateinit var sort:Button
        sort=actions.btn("Most Urgent") { reverse=!reverse; sort.text=if(reverse) "Latest first" else "Most Urgent"; draw() }
        actions.btn("Change Days • $days") { go { settings() } }
        rows(actions) { limit=it; draw() }
        search.changed { draw() }
        day.addTextChangedListener(object:android.text.TextWatcher {
            override fun afterTextChanged(s:android.text.Editable?)=draw()
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int) {}
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int) {}
        })
        draw()
    }
}
fun MainActivity.pendingPayments() {
    with(body) {
        label("Pending Payments",24)
        val balances=book.of(Customer).mapNotNull { customer ->
            val due=book.customerDue(customer.id)
            if(due>0L) customer to due else null
        }.sortedByDescending { it.second }
        label("${balances.size} customers • Total pending "+money(balances.sumOf { it.second }),17)
        if(balances.isEmpty()) label("No pending payments")
        balances.forEach { (customer,due) ->
            box(card=true).apply {
                label(customer.name,18)
                if(customer.phone.isNotBlank()) label(customer.phone)
                label("Pending Payment • "+money(due),18).setTextColor(balanceColor(due))
                label("${book.customerSales(customer.id).count { book.due(it)>0L }} unpaid purchases",14)
                btn("View account") { go { detail(customer.id) } }
            }
        }
    }
}
fun MainActivity.reports() {
    body.label("Reports",25)
    for((name,k) in listOf("Sales" to Sale,"Profit & Loss" to Sale,"Customer Due" to Sale,
        "Vendor Due" to Stock,"Stock" to Stock,"Expenses" to Expense,"Purchases" to Stock)) {
        body.btn("$name Report") { go { listing(k,name) } }
    }
}
fun MainActivity.totals(list:List<Entry>):String {
    val sales=list.filter { it.kind==Sale }
    val purchases=list.filter { it.kind==Stock }
    val gross=sales.sumOf { it.price-it.cost }
    val expense=list.filter { it.kind==Expense }.sumOf { it.price }
    return buildList {
        add("${list.size} records")
        if(sales.isNotEmpty() || expense!=0L) {
            add("Sales "+money(sales.sumOf { it.price })+" • Customer due "+money(sales.sumOf { book.due(it) }))
            add("Gross profit (sales − costs) "+money(gross))
            add("Expenses "+money(expense)+" • Net profit "+money(gross-expense))
        }
        if(purchases.isNotEmpty()) {
            add("Purchases "+money(purchases.sumOf { it.total })+" • Vendor due "+money(purchases.sumOf { book.due(it) }))
            add("Remaining × "+purchases.sumOf { book.left(it) }+" • Value "+money(purchases.sumOf { it.cost*book.left(it) }))
        }
        for(k in listOf(Receipt,Payment)) if(list.any { it.kind==k })
            add(k.name+"s "+money(list.filter { it.kind==k }.sumOf { it.price }))
    }.joinToString("\n")
}
fun MainActivity.listing(k:Kind?,title:String=when(k) {
    null->"Global search"; Sale->"Sales History"; Stock->"Stock"; else->k.name+"s"
}) {
    with(body) {
        label(title,24)
        if(k!=null && k!=Payment && k!=Receipt) btn("+ Add "+k.name,true) { form(Entry(k)) }
        if(k==Payment || k==Receipt) btn("Select unpaid record") {
            go { if(k==Payment) listing(Stock,"Vendor Due") else listing(Sale,"Customer Due") }
        }
        val query=field("Search")
        val dates=box(true)
        val from=dates.box().calendar("From","")
        val to=dates.box().calendar("To","")
        val actions=box(true)
        var limit=30
        val results=box()
        fun draw() {
            results.removeAllViews()
            val start=from.tag.toString()
            val end=to.tag.toString()
            if(end!="" && end<start) { results.label("Check date range"); return }
            val list=book.rows.filter {
                (k==null || it.kind==k || (title=="Profit & Loss" && it.kind==Expense)) &&
                (!title.endsWith("Due") || book.due(it)>0) &&
                it.date>=start && (end=="" || it.date<=end) &&
                (description(it)+" "+it.address+" "+it.notes+" "+it.method+" "+summary(it)).contains(query.text,true)
            }
            results.box(card=true).label(totals(list))
            if(list.isEmpty()) results.label("No matching records")
            else {
                results.box(true).apply {
                    for(type in listOf("Print","PDF","Excel","Share")) btn(type) { output(title,list,type) }
                }
                list.take(limit).forEach { card(results,it) }
                if(list.size>limit) results.btn("Show more") { limit+=30; draw() }
            }
        }
        actions.btn("Apply dates",true) { draw() }
        rows(actions) { limit=it; draw() }
        query.changed { draw() }
        draw()
    }
}
