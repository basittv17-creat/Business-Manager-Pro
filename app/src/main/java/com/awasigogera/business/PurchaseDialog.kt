package com.awasigogera.business

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.Build
import android.os.PersistableBundle

internal fun MainActivity.showSaved(customerId:Long,saleId:Long?) {
    val customer=book[customerId]?:return
    val dialog=AlertDialog.Builder(this).setPositiveButton("Close",null)
    if(saleId==null) {
        dialog.setTitle("Customer Saved Successfully").setMessage(customer.name).show()
        return
    }
    val sale=book[saleId]?:return
    val stock=book[sale.stock]
    val vendor=book[sale.vendor]?.takeIf { it.kind==Kind.Vendor && it.id==stock?.party }
    val due=book.due(sale)
    val details=listOf(
        "Customer: "+customer.name,
        "Product: "+sale.name,
        "Vendor: "+(vendor?.name?:"—"),
        "Quantity: "+sale.qty,
        "Purchase: "+sale.date+" "+sale.purchaseTime,
        "Selling price: "+money(sale.price),
        "Paid: "+money(sale.total-due),
        "Pending: "+money(due)
    ).joinToString("\n")
    val account=user
    val warning="Copy Details may put sensitive login information on the shared clipboard. Send only to a trusted recipient."
    dialog.setTitle("Purchase Saved Successfully")
        .setMessage(details+(stock?.let { "\nRemaining stock: "+book.left(it) }?:"")+"\n\n"+warning)
        .setNeutralButton("Copy Details") { _,_ ->
            if(account==null || account!=user || account.admin || busy) return@setNeutralButton
            work({
                val current=store.book()
                require(current[saleId]==sale && current[sale.stock]==stock &&
                    (vendor==null || current[vendor.id]==vendor)) { "Purchase changed. Reopen the account." }
                val password=vendor?.let { store.reveal(it).secret }.orEmpty()
                buildString {
                    if(vendor!=null && (vendor.ref.isNotBlank() || password.isNotEmpty())) {
                        if(vendor.ref.isNotBlank()) {
                            append("If you want to log in to "+sale.name+", use this email:\nEmail: "+vendor.ref+"\n")
                        }
                        append(if(password.isEmpty()) "Password is not saved on this device" else "Password: "+password)
                        append("\n\n")
                    }
                    append(details)
                }
            }) { text ->
                if(user==account) {
                    val clip=ClipData.newPlainText("Purchase details",text)
                    if(Build.VERSION.SDK_INT>=33) clip.description.extras=PersistableBundle().apply {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true)
                    }
                    requireNotNull(getSystemService(ClipboardManager::class.java)).setPrimaryClip(clip)
                    toast("Details copied")
                }
            }
        }.show()
}
