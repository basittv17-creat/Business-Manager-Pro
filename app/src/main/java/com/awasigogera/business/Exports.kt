package com.awasigogera.business

import android.content.*
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.*
import android.print.*
import java.io.*
import com.awasigogera.business.Kind.*

fun MainActivity.pickFile(name:String,mime:String,done:(android.net.Uri)->Unit) {
    pending=done
    val intent=Intent(if(name=="") Intent.ACTION_OPEN_DOCUMENT else Intent.ACTION_CREATE_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE).setType(mime)
    if(name!="") intent.putExtra(Intent.EXTRA_TITLE,name)
    try { startActivityForResult(intent,21) }
    catch(_:ActivityNotFoundException) { pending=null; toast("No file picker available") }
}
fun MainActivity.settings() {
    with(body) {
        label("Settings",25)
        label("Business Manager Pro  •  1.0.0\nOffline SQLite v3  •  ${book.rows.size} records")
        val unit=field("Currency",currency)
        val window=field("Expiry alert days (0–3650)",days.toString(),2)
        btn("Save preferences",true) {
            val c=unit.text.toString().trim()
            val d=window.text.toString().toIntOrNull()?:-1
            work({ store.configure(c,d) }) { toast("Saved"); refresh() }
        }
        label("Local data",20)
        label("Encrypted backups require this installation on this phone. Uninstalling removes the key. Keep the app installed. Restore limit 32 MB.")
        btn("Save encrypted backup") {
            pickFile("Business-${today()}.bmpbackup","application/octet-stream") { uri ->
                work({ store.backup(requireNotNull(contentResolver.openOutputStream(uri,"wt"))) }) { toast("Backup saved") }
            }
        }
        fun restore(source:()->InputStream) {
            confirm("Replace all records and preferences? The current database will be saved locally first.") {
                work({ store.restore(source()) }) { toast("Restored"); refresh { root { dashboard() } } }
            }
        }
        btn("Restore backup") {
            pickFile("","*/*") { uri-> restore { requireNotNull(contentResolver.openInputStream(uri)) } }
        }
        btn("Recover data from before last restore") { restore { store.previous() } }
        btn("Export / Share records") { go { listing(null) } }
        if(user?.email==owner) {
            label("Google backup",20)
            label("Authorize your own Gmail to save a snapshot. The Cloudflare sync status does not include Google backups.")
            btn("Save my records to Google Sheets") { authorizeExport(true) }
            btn("Save my records to Google Drive") { authorizeExport(false) }
        }
    }
}

fun MainActivity.output(title:String,entries:List<Entry>,type:String) {
    val lines=listOf(title)+totals(entries).lines()+entries.flatMap {
        listOf("",date(it.date)+"   /   "+description(it))+summary(it).lines()+
            if(it.kind==Sale) listOf("Cost "+money(it.cost)+"   Profit "+money(it.price-it.cost)) else emptyList()
    }
    when(type) {
        "Share" -> {
            val text=lines.joinToString("\n")
            if(text.toByteArray().size>240000) { toast("Select fewer records or save CSV"); return }
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT,text),"Share report"))
        }
        "Print" -> (getSystemService(Context.PRINT_SERVICE) as PrintManager).print(title,ReportPrint(lines),null)
        "PDF" -> pickFile("Report-${today()}.pdf","application/pdf") { uri ->
            work({ requireNotNull(contentResolver.openOutputStream(uri,"wt")).use { pdf(lines,it) } }) { toast("PDF saved") }
        }
        "Excel" -> {
            val snapshot=book
            pickFile("Report-${today()}.csv","text/csv") { uri ->
                work({
                    requireNotNull(contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use { out ->
                        out.write("\uFEFFType,ID,Date,Name,Account,Reference,Quantity,Cost,Price,Total,Initial Paid,Due,Expiry,Method,Remaining,Profit\r\n")
                        for(e in entries) {
                            val bill=e.kind==Sale || e.kind==Stock
                            val account=snapshot[snapshot[e.bill]?.party?:e.party]?.name.orEmpty()
                            val fields=listOf(e.kind.name,e.code,e.date,e.name,account,e.ref,
                                if(e.kind==Stock) e.qty.toString() else "",decimal(e.cost),decimal(e.price),
                                decimal(e.total),decimal(e.paid),if(bill) decimal(snapshot.due(e)) else "",
                                e.expiry,e.method,if(e.kind==Stock) snapshot.left(e).toString() else "",
                                if(e.kind==Sale) decimal(e.price-e.cost) else "")
                            out.write(fields.joinToString(",") { csv(it) }+"\r\n")
                        }
                    }
                }) { toast("Excel-compatible CSV saved") }
            }
        }
    }
}
internal fun csv(value:String):String {
    val prefix=if(value.trimStart().firstOrNull() in listOf('=','+','-','@') && value.toBigDecimalOrNull()==null) "'" else ""
    return "\""+prefix+value.replace("\"","\"\"")+"\""
}
internal fun pdf(lines:List<String>,out:OutputStream,ranges:Array<out PageRange> = arrayOf(PageRange.ALL_PAGES)):Array<PageRange> {
    val written=mutableListOf<PageRange>()
    val doc=PdfDocument()
    try {
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=12f }
        var page:PdfDocument.Page?=null
        var y=900f
        var count=0
        for(line in lines) {
            var rest=line
            do {
                if(y>790f) {
                    page?.let { doc.finishPage(it) }
                    val index=count++
                    page=if(ranges.any { index in it.start..it.end }) {
                        written.add(PageRange(index,index))
                        doc.startPage(PdfDocument.PageInfo.Builder(595,842,count).create())
                    } else null
                    paint.color=Color.rgb(245,220,140)
                    page?.canvas?.drawRect(32f,30f,563f,65f,paint)
                    paint.color=Color.BLACK
                    page?.canvas?.drawText("Business Manager Pro     /     $count",44f,52f,paint)
                    y=90f
                }
                val n=paint.breakText(rest,true,505f,null).coerceAtLeast(1)
                page?.canvas?.drawText(rest.take(n),44f,y,paint)
                rest=rest.drop(n)
                y+=17f
            } while(rest.isNotEmpty())
        }
        page?.let { doc.finishPage(it) }
        require(written.isNotEmpty())
        doc.writeTo(out)
        return written.toTypedArray()
    } finally { doc.close() }
}
private class ReportPrint(val lines:List<String>):PrintDocumentAdapter() {
    override fun onLayout(old:PrintAttributes?,new:PrintAttributes?,signal:CancellationSignal,callback:LayoutResultCallback,extras:Bundle?) {
        if(signal.isCanceled) callback.onLayoutCancelled()
        else callback.onLayoutFinished(PrintDocumentInfo.Builder("Business.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(),true)
    }
    override fun onWrite(pages:Array<out PageRange>,fd:ParcelFileDescriptor,signal:CancellationSignal,callback:WriteResultCallback) {
        Thread {
            try {
                val printed=ParcelFileDescriptor.AutoCloseOutputStream(fd).use { pdf(lines,it,pages) }
                if(signal.isCanceled) callback.onWriteCancelled() else callback.onWriteFinished(printed)
            } catch(_:Exception) { callback.onWriteFailed("Unable to print") }
        }.start()
    }
}
