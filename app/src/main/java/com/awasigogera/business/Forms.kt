package com.awasigogera.business

import android.widget.*
import android.view.View
import android.view.Gravity
import android.graphics.drawable.GradientDrawable
import android.text.*
import com.awasigogera.business.Kind.*

private fun MainActivity.guardPassword(field:EditText) {
    field.isSaveEnabled=false
    field.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v:View) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        override fun onViewDetachedFromWindow(v:View) {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    })
}

fun EditText.changed(action:()->Unit) {
    addTextChangedListener(object:TextWatcher {
        override fun afterTextChanged(s:Editable?)=action()
        override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int) {}
        override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int) {}
    })
}
private fun MainActivity.roundPlus(host:Box,description:String,action:()->Unit) {
    val button=Button(this).apply {
        text="＋"
        isAllCaps=false
        textSize=24f
        setTextColor(android.graphics.Color.parseColor("#302817"))
        minWidth=0
        minimumWidth=0
        minimumHeight=dp(54)
        background=GradientDrawable().apply {
            shape=GradientDrawable.OVAL
            setColor(android.graphics.Color.parseColor("#E5BF55"))
            setStroke(dp(1),android.graphics.Color.parseColor("#D8C9A3"))
        }
        contentDescription=description
        setOnClickListener { if(!busy) action() }
    }
    host.addView(button,LinearLayout.LayoutParams(dp(54),dp(54)).apply {
        gravity=if(host.orientation==LinearLayout.HORIZONTAL) Gravity.CENTER_VERTICAL else Gravity.END
        setMargins(dp(4),dp(8),dp(10),dp(8))
    })
}

fun MainActivity.customerStart() {
    with(body) {
        label("Find Existing Customer",24)
        label("Find an existing customer or add a new customer account.",14)
        val search=field("Search by customer name or mobile number").apply { hint=contentDescription; textSize=18f }
        val results=box()
        fun draw() {
            results.removeAllViews()
            val query=search.text.toString().trim()
            val matches=book.of(Customer).filter {
                query.isBlank() || it.name.contains(query,true) || it.phone.contains(query,true)
            }.sortedBy { it.name.lowercase() }
            if(matches.isEmpty()) results.label(if(book.of(Customer).isEmpty()) "No customers saved on this device. Tap + to begin." else "No matching customers. Use + to add a new customer.")
            matches.forEach { customer ->
                results.box(card=true).apply {
                    btn(customer.name,true) { go { detail(customer.id) } }
                    setOnClickListener { go { detail(customer.id) } }
                    if(customer.phone.isNotBlank()) label("Mobile • "+customer.phone,13)
                }
            }
        }
        search.changed(::draw)
        draw()
        val plus=box()
        roundPlus(plus,"Create New Customer") { customerSaleForm(null) }
    }
}

private fun MainActivity.purchaseClock(host:Box,initial:String):Button {
    val format=java.time.format.DateTimeFormatter.ofPattern("HH:mm",java.util.Locale.ROOT)
    host.label("Purchase Time")
    lateinit var clock:Button
    clock=host.btn(initial.ifEmpty { "Set time" }) {
        val time=if(clock.tag=="") java.time.LocalTime.now() else java.time.LocalTime.parse(clock.tag.toString())
        android.app.TimePickerDialog(this,{ _,h,m ->
            val value=java.time.LocalTime.of(h,m).format(format)
            clock.tag=value
            clock.text=value
        },time.hour,time.minute,true).show()
    }
    clock.tag=initial
    return clock
}

fun MainActivity.customerSaleForm(existing:Entry?) {
    val panel=Box(this).apply { orientation=LinearLayout.VERTICAL }
    go { body.add(panel) }
    with(panel) {
        var saveAction:(()->Unit)?=null
        val header=box(true)
        header.label(if(existing==null) "New Customer" else "New Purchase",22)
        header.btn(if(existing==null) "Save Customer" else "Save Sale",true) { saveAction?.invoke() }
        if(existing!=null) {
            box(card=true).apply {
                label(existing.name,20)
                label("Mobile • "+existing.phone.ifBlank { "Not provided" },14)
            }
        }
        val customerName=if(existing==null) field("Name *") else null
        val customerPhone=if(existing==null) field("Phone / Contact","",3) else null
        val now=java.time.LocalDateTime.now()
        val purchased=calendar("Purchasing Date",now.toLocalDate().toString())
        val clock=purchaseClock(this,now.toLocalTime().toString().take(5))
        val sellingPrice=field("Selling Price","",8194)
        val pendingPayment=field("Pending Payment","",8194)

        val note=field("Note")
        val modes=box(true)
        label("Product details",19)
        val productName=field("Product Name / App")
        val vendorPrice=field("Vendor Price / Cost","",8194)
        val address=if(existing==null) field("Address") else null
        val units=field("Sold quantity","1",2)
        var selectedStock=0L
        val vendorSummary=label("Enter a product name or choose an available vendor product.",14)
        val picker=box(card=true)
        picker.visibility=View.GONE
        val productSearch=picker.field("Search by product name, vendor name or number").apply { hint=contentDescription }
        val productResults=picker.box()
        fun drawProducts() {
            productResults.removeAllViews()
            val query=productSearch.text.toString().trim()
            val matches=book.of(Stock).filter { stock ->
                book.left(stock)>0 && !stock.expired && (
                    query.isBlank() || stock.name.contains(query,true) ||
                    (book[stock.party]?.name?.contains(query,true)==true) ||
                    (book[stock.party]?.phone?.contains(query,true)==true) ||
                    (book[stock.party]?.ref?.contains(query,true)==true)
                )
            }.sortedBy { it.name.lowercase() }
            if(matches.isEmpty()) productResults.label("No available vendor products")
            matches.forEach { stock ->
                val supplier=book[stock.party]
                productResults.btn(stock.name+"  ·  "+(supplier?.name?: "Vendor")+"  ·  Qty "+book.left(stock)+"  ·  "+date(stock.date)+"  ·  "+money(stock.cost)) {
                    selectedStock=stock.id
                    units.setText("1")
                    productName.isEnabled=false
                    vendorPrice.isEnabled=false
                    productName.setText(stock.name)
                    vendorPrice.setText(decimal(stock.cost))
                    sellingPrice.setText(if(stock.price>0L) decimal(stock.price) else "")
                    vendorSummary.text="Vendor • "+(supplier?.name?: "Not specified")+
                        "   ·   Mobile • "+(supplier?.phone?: "—")+
                        "   ·   Gmail • "+(supplier?.ref?.ifBlank { "—" }?:"—")+
                        "   ·   Purchased "+date(stock.date)+" • "+money(stock.cost)+
                        "   ·   Available • "+book.left(stock)
                    picker.visibility=View.GONE
                }
            }
        }
        productSearch.changed(::drawProducts)
        modes.btn("Manual Product") {
            picker.visibility=View.GONE
            selectedStock=0L
            vendorPrice.isEnabled=true
            productName.isEnabled=true
            vendorPrice.setText("")
            productName.setText("")
            sellingPrice.setText("")
            units.setText("1")
            vendorSummary.text="Manual product"
        }
        modes.btn("Select Product") {
            picker.visibility=if(picker.visibility==View.VISIBLE) View.GONE else View.VISIBLE
            if(picker.visibility==View.VISIBLE) drawProducts()
        }
        productName.changed {
            if(selectedStock!=0L && book[selectedStock]?.name!=productName.text.toString().trim()) {
                selectedStock=0L
                vendorSummary.text="Manual product • enter its vendor cost if applicable."
            }
        }
        units.changed {
            val limit=book[selectedStock]?.let(book::left)?:100000
            val n=units.text.toString().toIntOrNull()?:0
            units.error=if(n in 1..limit) null else "Enter 1 to $limit units"
        }
        val summary=label("",16)
        fun updateSummary() {
            summary.text=runCatching {
                val price=if(sellingPrice.text.isNullOrBlank()) 0L else cents(sellingPrice.text.toString().trim())
                val cost=if(vendorPrice.text.isNullOrBlank()) 0L else cents(vendorPrice.text.toString().trim())
                val due=if(pendingPayment.text.isNullOrBlank()) price else cents(pendingPayment.text.toString().trim())
                "Profit • "+money(price-cost*(units.text.toString().toIntOrNull()?:1))+"   ·   Customer pending • "+money(due)
            }.getOrDefault("Check the entered amounts")
        }
        listOf(vendorPrice,sellingPrice,pendingPayment,units).forEach { it.changed(::updateSummary) }
        updateSummary()
        label("Selling price is the total for all units. Vendor cost is per unit.",12)
        label("Pending payment is the amount still to be received. If left blank, the full selling price remains pending.",12)
        saveAction = {
            val prepared:Pair<Entry,Entry?>?=try {
                val name=existing?.name?:customerName?.text?.toString()?.trim().orEmpty()
                require(name.length in 2..160) { "Enter customer name" }
                val phone=existing?.phone?:customerPhone?.text?.toString()?.trim().orEmpty()
                val product=productName.text.toString().trim()
                val priceText=sellingPrice.text.toString().trim()
                val pendingText=pendingPayment.text.toString().trim()
                val sale=if(product.isBlank() && priceText.isBlank() && pendingText.isBlank()) null else {
                    require(product.isNotBlank()) { "Enter product name or choose a vendor product" }
                    require(priceText.isNotBlank()) { "Enter selling price" }
                    val price=cents(priceText)
                    val cost=if(vendorPrice.text.isNullOrBlank()) 0L else cents(vendorPrice.text.toString().trim())
                    val due=if(pendingText.isBlank()) price else cents(pendingText)
                    require(due in 0L..price) { "Pending payment cannot exceed selling price" }
                    val quantity=units.text.toString().toIntOrNull()?:0
                    require(quantity in 1..100000 && cost<=999999999999L/quantity) { "Check quantity and total cost" }
                    require(purchased.tag!="") { "Select purchase date" }
                    val stock=if(selectedStock==0L) null else book[selectedStock]
                    require(selectedStock==0L || (stock!=null && book.left(stock)>=quantity && !stock.expired)) {
                        "Selected vendor product is no longer available"
                    }
                    Entry(Sale,name=product,party=existing?.id?:0L,stock=stock?.id?:0L,
                        date=purchased.tag.toString(),purchaseTime=clock.tag.toString(),qty=quantity,
                        notes=note.text.toString().trim(),cost=cost*quantity,price=price,paid=price-due,vendor=stock?.party?:0L,method="Cash")
                }
                require(existing==null || sale!=null) { "Enter a product and selling price" }
                val profile=Entry(Customer,id=existing?.id?:0L,name=name,phone=phone,
                    notes=if(sale==null) note.text.toString().trim() else "",address=address?.text?.toString()?.trim().orEmpty())
                profile to sale
            } catch(ex:IllegalArgumentException) {
                toast(ex.message?: "Check customer and product details")
                null
            }
            if(prepared!=null) {
                val profile=prepared.first
                val sale=prepared.second
                work({
                    if(existing==null) store.writeCustomerSale(profile,sale)
                    else existing.id to store.write(requireNotNull(sale).copy(party=existing.id))
                }) { (customerId,saleId) ->
                    stack.removeAt(stack.lastIndex)
                    panel.removeAllViews()
                    toast(if(saleId==null) "Customer saved" else "Customer and product saved")
                    refresh {
                        go { detail(customerId) }
                        showSaved(customerId,saleId)
                    }
                }
            }
        }
        btn("Cancel") { onBackPressed() }
    }
}

fun MainActivity.vendorCatalog() {
    with(body) {
        val header=box(true)
        header.label("Vendors",24)
        roundPlus(header,"Add Vendor Product") { vendorProductForm(null) }
        label("Products, supplier details and available quantity.",14)
        val search=field("Search by product name, vendor name or number").apply { hint=contentDescription }
        btn("Vendor Profiles") { go { listing(Vendor,"Vendor Profiles") } }
        val results=box()
        fun draw() {
            results.removeAllViews()
            val query=search.text.toString().trim()
            val products=book.of(Stock).filter { stock ->
                query.isBlank() || stock.name.contains(query,true) ||
                    (book[stock.party]?.name?.contains(query,true)==true) ||
                    (book[stock.party]?.phone?.contains(query,true)==true) ||
                    (book[stock.party]?.ref?.contains(query,true)==true)
            }.sortedBy { it.name.lowercase() }
            if(products.isEmpty()) results.label(if(query.isBlank()) "No vendor products yet. Tap + to add a product." else "No matching products")
            products.forEach { stock ->
                val supplier=book[stock.party]
                results.box(card=true).apply {
                    label(stock.name,21)
                    label("Vendor • "+(supplier?.name?:stock.notes.ifBlank { "Not specified" }),15)
                    label("Mobile • "+(supplier?.phone?:stock.phone).ifBlank { "Not provided" },13)
                    if(supplier?.ref?.isNotBlank()==true) label("Gmail • "+supplier.ref,13)
                    label("Available quantity • "+book.left(stock),18)
                    label("Purchased • "+date(stock.date),14)
                    label("Vendor price • "+money(stock.cost),15)
                    if(stock.price>0L) label("Suggested selling price • "+money(stock.price),14)
                    if(book.due(stock)==0L) label("Paid",14) else label("Vendor pending • "+money(book.due(stock)),14)
                    box(true).apply {
                        btn("Edit Product",true) { vendorProductForm(stock) }
                        btn("Details") { go { detail(stock.id) } }
                    }
                }
            }
        }
        search.changed(::draw)
        draw()
    }
}

fun MainActivity.vendorProductForm(original:Entry?) {
    fun build(item:Entry?,supplier:Entry?) {
        val panel=Box(this).apply { orientation=LinearLayout.VERTICAL }
        go { body.add(panel) }
        with(panel) {
            var saveAction:(()->Unit)?=null
            val header=box(true)
            header.label(if(item==null) "Add Vendor Product" else "Edit Vendor Product",21)
            val save=header.btn("Save",true) { saveAction?.invoke() }
            save.contentDescription="Save Vendor Product"

            val productName=field("Product Name *",item?.name.orEmpty())
            val vendorName=field("Vendor Name",supplier?.name.orEmpty())
            val vendorPhone=field("Vendor Mobile Number",supplier?.phone.orEmpty(),3)
            val buying=calendar("Date of Buying",item?.date?:today())
            val vendorPrice=field("Vendor Price","",8194).apply {
                if(item!=null && item.cost>0L) setText(decimal(item.cost))
            }
            val quantity=field("Quantity",item?.qty?.toString()?: "1",2)
            val sellingPrice=field("Suggested Selling Price","",8194).apply {
                if(item!=null && item.price>0L) setText(decimal(item.price))
            }
            val email=field("Gmail Address",supplier?.ref.orEmpty(),33)
            val password=field("Gmail Password (encrypted on this device, not synced)",supplier?.secret.orEmpty(),129)
            guardPassword(password)
            val eye=CheckBox(this@vendorProductForm).apply {
                text="Show Gmail password"
                minimumHeight=dp(48)
                setOnCheckedChangeListener { _,checked -> password.inputType=if(checked) 145 else 129 }
            }
            add(eye)
            label("The Gmail password is encrypted on this phone and is not uploaded or synchronized.",12)
            var selectedVendorId=supplier?.id?:0L
            btn("Choose Existing Vendor") {
                val vendors=book.of(Vendor).sortedBy { it.name.lowercase() }
                if(vendors.isEmpty()) toast("No saved vendor profiles yet")
                else choose("Choose vendor",vendors.map { it.name+"  ·  "+it.phone }) { index ->
                    val chosen=vendors[index]
                    work({ store.reveal(chosen) }) { record ->
                        eye.isChecked=false
                        selectedVendorId=record.id
                        vendorName.setText(record.name)
                        vendorPhone.setText(record.phone)
                        email.setText(record.ref)
                        password.setText(record.secret)
                    }
                }
            }
            val note=field("Note",item?.notes.orEmpty())
            label("Product name is required. Other supplier details and prices are optional; quantity defaults to 1.",12)
            saveAction = {
                val prepared:Triple<String,Int,Pair<Long,Long>>?=try {
                    val name=productName.text.toString().trim()
                    require(name.isNotBlank() && name.length<=160) { "Enter product name" }
                    val count=if(quantity.text.isNullOrBlank()) 1 else quantity.text.toString().trim().toIntOrNull()
                        ?: throw IllegalArgumentException("Enter a valid quantity")
                    require(count in 1..100000) { "Quantity must be between 1 and 100000" }
                    val cost=if(vendorPrice.text.isNullOrBlank()) 0L else cents(vendorPrice.text.toString().trim())
                    val price=if(sellingPrice.text.isNullOrBlank()) 0L else cents(sellingPrice.text.toString().trim())
                    Triple(name,count,cost to price)
                } catch(ex:IllegalArgumentException) {
                    toast(ex.message?: "Check product details")
                    null
                }
                if(prepared!=null) {
                    val name=prepared.first
                    val count=prepared.second
                    val cost=prepared.third.first
                    val price=prepared.third.second
                    val nameOfVendor=vendorName.text.toString().trim()
                    val mobile=vendorPhone.text.toString().trim()
                    val gmail=email.text.toString().trim()
                    val gmailPassword=password.text.toString()
                    val purchased=buying.tag.toString().ifBlank { item?.date?:today() }
                    val stock=(item?:Entry(Stock)).copy(date=purchased,notes=note.text.toString().trim(),
                        name=name,qty=count,cost=cost,price=price)
                    work({
                        val vendors=store.book().of(Vendor)
                        val matches=vendors.filter {
                            (nameOfVendor.isNotBlank() && it.name.equals(nameOfVendor,true)) ||
                            (mobile.isNotBlank() && it.phone==mobile) ||
                            (gmail.isNotBlank() && it.ref.equals(gmail,true))
                        }
                        val saved=if(selectedVendorId>0) requireNotNull(vendors.find { it.id==selectedVendorId })
                            else {
                                require(matches.size<=1) { "Multiple vendors match. Choose an existing vendor." }
                                matches.singleOrNull()
                            }
                        require(matches.none { it.id!=saved?.id && ((mobile.isNotBlank() && it.phone==mobile) ||
                            (gmail.isNotBlank() && it.ref.equals(gmail,true))) }) { "Contact belongs to another vendor" }
                        val old=saved?.let(store::reveal)
                        if(old!=null && selectedVendorId==0L) {
                            require((mobile.isBlank() || old.phone.isBlank() || mobile==old.phone) &&
                                (gmail.isBlank() || old.ref.isBlank() || gmail.equals(old.ref,true)) &&
                                (nameOfVendor.isBlank() || old.name.equals(nameOfVendor,true))) {
                                "Conflicting contact details. Choose an existing vendor."
                            }
                        }
                        val address=gmail.ifBlank { old?.ref.orEmpty() }
                        val hasVendor=old!=null || listOf(nameOfVendor,mobile,gmail,gmailPassword).any { it.isNotBlank() }
                        val vendor=if(!hasVendor) null else (old?:Entry(Vendor)).copy(
                            name=nameOfVendor.ifBlank { old?.name?:"Unnamed vendor" },
                            phone=mobile.ifBlank { old?.phone.orEmpty() },ref=address,
                            secret=if(old!=null && !address.equals(old.ref,true) && gmailPassword==old.secret) ""
                                else gmailPassword.ifBlank { old?.secret.orEmpty() })
                        store.writeVendorProduct(vendor,stock)
                    }) { (_,stockId) ->
                        stack.removeAt(stack.lastIndex)
                        panel.removeAllViews()
                        toast("Vendor product saved")
                        refresh { render() }
                    }
                }
            }
            btn("Cancel") { onBackPressed() }
        }
    }
    if(original==null) build(null,null)
    else work({
        val item=store.reveal(original)
        val supplier=item.party.takeIf { it>0L }?.let { book[it]?.let { record->store.reveal(record) } }
        item to supplier
    }) { (item,supplier) -> build(item,supplier) }
}
fun MainActivity.form(original:Entry,created:((Entry)->Unit)?=null) {
    work({ store.reveal(original) }) { e ->
        val panel=Box(this).apply { orientation=LinearLayout.VERTICAL }
        go { body.add(panel) }
        with(panel) {
            val k=e.kind
            val sale=k==Sale
            val stock=k==Stock
            val product=sale || stock
            val payment=k==Payment || k==Receipt
            val profile=k==Customer || k==Vendor
            label((if(e.id==0L) "New " else "Edit ")+(if(stock) "Stock / Purchase" else k.name),24)
            var party=e.party
            var vendor=e.vendor
            var source=e.stock
            var manual=source==0L
            val mode=if(sale) box(true) else null
            val day=if(!profile) calendar(if(sale) "Purchase Date *" else "Date *",e.date) else null
            val clock=if(sale) purchaseClock(this,if(e.id==0L) java.time.LocalTime.now().toString().take(5) else e.purchaseTime) else null
            val account=if(product) btn("") {} else null
            fun accountLabel() {
                account?.text=(if(sale) "Customer *" else "Vendor")+"  ·  "+(book[party]?.name?:"Select")
            }
            fun pick(kind:Kind,accept:(Long)->Unit) {
                val list=book.of(kind)
                choose(kind.name,listOf("None")+list.map { it.name+"  "+it.phone }) {
                    accept(list.getOrNull(it-1)?.id?:0)
                }
            }
            val customerSearchBox=if(sale) box() else null
            val customerSearch=customerSearchBox?.field("Search customer by name or phone")
            val customerResults=customerSearchBox?.box()
            customerSearchBox?.visibility=View.GONE
            fun drawCustomerMatches() {
                val results=customerResults ?: return
                results.removeAllViews()
                val query=customerSearch?.text?.toString()?.trim().orEmpty()
                val matches=book.of(Customer).filter {
                    query.isBlank() || it.name.contains(query,true) || it.phone.contains(query,true)
                }
                if(matches.isEmpty()) results.label(if(book.of(Customer).isEmpty()) "No customers saved on this device. Tap + to begin." else "No matching customers")
                matches.forEach { customer ->
                    results.btn(customer.name+"  ·  "+customer.phone) {
                        party=customer.id
                        accountLabel()
                        customerSearchBox?.visibility=View.GONE
                    }
                }
            }
            fun openCustomerSearch() {
                customerSearchBox?.visibility=View.VISIBLE
                drawCustomerMatches()
                customerSearch?.requestFocus()
            }
            customerSearch?.changed(::drawCustomerMatches)
            account?.setOnClickListener {
                if(sale) openCustomerSearch()
                else pick(Vendor) { party=it; accountLabel() }
            }
            accountLabel()
            if(product) btn(if(sale) "Search / New Customer" else "+ New Vendor") {
                if(sale) openCustomerSearch()
                else form(Entry(Vendor)) { party=it.id; accountLabel() }
            }
            customerSearchBox?.btn("+ Create New Customer") {
                form(Entry(Customer)) {
                    party=it.id
                    accountLabel()
                    customerSearchBox?.visibility=View.GONE
                }
            }
            if(payment) label("For ${book[e.bill]?.code}  ·  ${book[book[e.bill]?.party?:0]?.name}",18)
            val stockBox=if(sale) box() else null
            val name=if(payment) null else field(when {
                profile->"Name *"
                product->"App / Software *"
                else->"Category *"
            },e.name)
            val address=if(k==Customer) field("Address",e.address) else null
            val phone=if(profile) field("Phone / Contact",e.phone,3) else null
            val vendorEmail=if(k==Vendor) field("Gmail Address",e.ref,33) else null
            val vendorPassword=if(k==Vendor) field("Gmail Password (encrypted on this device, not synced)",e.secret,129) else null
            if(vendorPassword!=null) {
                guardPassword(vendorPassword)
                label("Gmail password is encrypted on this phone and is not synchronized.",12)
                val eye=CheckBox(this@form).apply {
                    text="Show Gmail password"; minimumHeight=dp(48)
                    setOnCheckedChangeListener { _,checked -> vendorPassword.inputType=if(checked) 145 else 129 }
                }
                add(eye)
            }
            val qty=if(stock) field("Quantity *",e.qty.toString(),2) else null
            val login=if(product) field("Username / User ID",e.login,145) else null
            val password=if(product) field("Password",e.secret,129) else null
            if(password!=null) {
                val eye=CheckBox(this@form).apply {
                    text="Show password"; minimumHeight=dp(48)
                    setOnCheckedChangeListener { _,checked-> password.inputType=if(checked) 145 else 129 }
                }
                add(eye)
            }
            val vendorButton=if(sale) btn("Vendor  ·  "+(book[vendor]?.name?:"Select")) {} else null
            vendorButton?.setOnClickListener {
                pick(Vendor) { vendor=it; vendorButton.text="Vendor  ·  "+(book[it]?.name?:"Select") }
            }
            val ref=if(!profile) field(if(product) "Purchase Ref" else "Reference",e.ref) else null
            fun amount(title:String,n:Long)=field(title,if(n==0L && e.id==0L) "" else decimal(n),8194)
            val cost=if(product) amount(if(stock) "Unit Cost *" else "Cost",e.cost) else null
            val price=if(!profile) amount(if(sale) "Purchase Price *" else if(stock) "Suggested Sale Price" else "Amount *",e.price) else null
            val paid=if(product && !sale) amount("Paid at entry",e.paid) else null
            val pendingPayment=if(sale) amount("Pending Payment",if(e.id==0L) 0L else book.due(e)) else null
            fun EditText?.value()=this?.text?.toString()?.trim().orEmpty()
            fun EditText?.number()=cents(value().ifBlank { "0" })
            if(product) {
                val summary=label("",18)
                fun compute() {
                    summary.text=runCatching {
                        val total=if(stock) Math.multiplyExact(cost.number(),qty.value().toLong()) else price.number()
                        val receipts=if(sale && e.id!=0L) book.rows.filter { it.bill==e.id }.sumOf { it.price } else 0L
                        val due=if(sale) {
                            if(pendingPayment.value().isBlank()) total-e.paid-receipts else pendingPayment.number()
                        } else total-paid.number()-receipts
                        (if(stock) "Purchase "+money(total) else "Profit "+money(total-cost.number()))+
                            "   ·   Due "+money(due)
                    }.getOrDefault("Check amounts")
                }
                listOfNotNull(qty,cost,price,paid,pendingPayment).forEach { it.changed(::compute) }
                compute()
            }
            val start=if(product) calendar("Activation Date",e.start) else null
            val expiry=if(product) calendar("Expiry Date • required for timed licenses",e.expiry) else null
            val timed=if(product) CheckBox(this@form).also {
                it.text="Time-limited license"; it.isChecked=e.expiry!=""
                it.minimumHeight=dp(48); add(it)
            } else null
            val method=if(!profile) field("Payment Method *",e.method) else null
            val notes=field("Notes",e.notes,131073)
            if(sale) {
                val select=stockBox!!.btn("") {}
                fun update() {
                    stockBox.visibility=if(manual) View.GONE else View.VISIBLE
                    select.text="Available Stock *  ·  "+(book[source]?.let { it.code+" "+it.name }?:"Select")
                    mode!!.getChildAt(0).isEnabled=manual
                    mode.getChildAt(1).isEnabled=!manual
                }
                fun use(s:Entry) {
                    work({ store.reveal(s) }) { item ->
                        source=item.id
                        name?.setText(item.name); login?.setText(item.login); password?.setText(item.secret)
                        vendor=item.party; vendorButton?.text="Vendor  ·  "+(book[vendor]?.name?:"None")
                        ref?.setText(item.ref); cost?.setText(decimal(item.cost)); price?.setText(decimal(item.price))
                        start?.tag=item.start; start?.text=date(item.start)
                        expiry?.tag=item.expiry; expiry?.text=date(item.expiry); timed?.isChecked=item.expiry!=""
                        update()
                    }
                }
                select.setOnClickListener {
                    val available=book.of(Stock).filter { book.left(it)>0 && !it.expired }
                    if(available.isEmpty()) toast("No available stock")
                    else choose("Available stock",available.map { it.code+" • "+it.name+" × "+book.left(it) }) { use(available[it]) }
                }
                stockBox.btn("+ New Stock") { form(Entry(Stock)) { use(it) } }
                mode!!.btn("From Stock") { manual=false; update() }
                mode.btn("Manual") { manual=true; update() }
                update()
            }
            fun save(pdf:Boolean) {
                val record=try {
                    require(day==null || day.tag!="") { "Select date" }
                    require(!sale || manual || source!=0L) { "Select stock" }
                    require(!sale || price.value()!="") { "Enter sale price" }
                    require(!stock || cost.value()!="") { "Enter cost" }
                    require(timed?.isChecked!=true || expiry?.tag!="") { "Choose expiry" }
                    require(manual || book[source]?.expiry.isNullOrEmpty() || expiry?.tag!="") { "Stock requires expiry" }
                    val count=if(stock) requireNotNull(qty.value().toIntOrNull()) { "Enter quantity" } else e.qty
                    require(count in 1..100000) { "Check quantity" }
                    val receipts=if(sale && e.id!=0L) book.rows.filter { it.bill==e.id }.sumOf { it.price } else 0L
                    val pendingDue=if(sale) {
                        if(pendingPayment.value().isBlank()) price.number()-e.paid-receipts else pendingPayment.number()
                    } else 0L
                    require(!sale || pendingDue in 0L..(price.number()-receipts)) {
                        "Pending payment cannot exceed the remaining purchase price"
                    }
                    e.copy(name=name.value(),phone=phone.value(),address=address.value(),party=party,vendor=vendor,stock=if(manual) 0 else source,
                        date=day?.tag?.toString()?:e.date,purchaseTime=clock?.tag?.toString().orEmpty(),qty=count,cost=cost.number(),price=price.number(),
                        paid=if(sale) price.number()-pendingDue-receipts
                            else if(stock && party==0L && paid.value()=="") cost.number()*count else paid.number(),
                        start=start?.tag?.toString().orEmpty(),expiry=expiry?.tag?.toString().orEmpty(),
                        ref=vendorEmail?.text?.toString()?.trim() ?: ref.value(),
                        method=method?.text?.toString()?.trim()?:"Cash",notes=notes.value(),
                        login=login.value(),secret=vendorPassword?.text?.toString() ?: password?.text?.toString().orEmpty())
                } catch(ex:IllegalArgumentException) { toast(ex.message?:"Check fields"); return }
                work({ store.write(record) }) { id ->
                    stack.removeAt(stack.lastIndex)
                    panel.removeAllViews()
                    toast("Saved")
                    refresh {
                        val row=book[id]!!
                        if(created!=null) { render(); created(row) }
                        else {
                            if(e.id!=0L && stack.size>1) stack.removeAt(stack.lastIndex)
                            go { detail(id) }
                            if(sale && e.id==0L && !pdf) showSaved(row.party,row.id)
                            if(pdf) output(row.code,listOf(row),"PDF")
                        }
                    }
                }
            }
            btn("Save "+k.name,true) { save(false) }
            if(sale) btn("Save & PDF") { save(true) }
            btn("Cancel") { onBackPressed() }
        }
    }
}
