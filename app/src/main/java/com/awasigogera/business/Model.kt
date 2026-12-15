package com.awasigogera.business

import java.time.LocalDate
import java.math.BigDecimal

fun today() = LocalDate.now().toString()
fun cents(raw:String):Long {
    require(raw.matches(Regex("[0-9]{1,10}([.][0-9]{1,2})?"))) { "Enter a positive amount with up to two decimals" }
    return BigDecimal(raw).movePointRight(2).longValueExact()
}
fun decimal(value:Long) = BigDecimal.valueOf(value,2).toPlainString()

enum class Kind { Customer, Vendor, Stock, Sale, Expense, Receipt, Payment }
data class Entry(
    val kind:Kind, val id:Long=0, val name:String="", val phone:String="",
    val date:String=today(), val party:Long=0, val stock:Long=0, val bill:Long=0,
    val qty:Int=1, val cost:Long=0, val price:Long=0, val paid:Long=0,
    val start:String="", val expiry:String="", val method:String="Cash",
    val ref:String="", val notes:String="", val login:String="", val secret:String="",
    val vendor:Long=0, val address:String="", val purchaseTime:String=""
) {
    val code get() = (if(kind==Kind.Sale) "SAL" else kind.name.take(3).uppercase())+"-"+id.toString().padStart(6,'0')
    val total get() = if(kind==Kind.Stock) Math.multiplyExact(cost,qty.toLong()) else price
    val expired get() = expiry.isNotEmpty() && expiry<today()
    fun checkDates() {
        LocalDate.parse(date)
        require(purchaseTime.isEmpty() || (kind==Kind.Sale && purchaseTime.matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]")))) { "Invalid purchase time" }
        if(start!="") LocalDate.parse(start)
        if(expiry!="") {
            LocalDate.parse(expiry)
            require(expiry>=start && expiry>=date) { "Expiry precedes activation or entry" }
        }
    }
}
class Book(val rows:List<Entry>) {
    private val index=rows.associateBy { it.id }
    private val sales=rows.filter { it.kind==Kind.Sale }.groupingBy { it.stock }.fold(0) { n,e -> Math.addExact(n,e.qty) }
    private val payments=rows.filter { it.bill!=0L }.groupBy { it.bill }
    operator fun get(id:Long)=index[id]
    fun of(k:Kind)=rows.filter { it.kind==k }
    fun left(e:Entry)=e.qty-(sales[e.id]?:0)
    fun due(e:Entry)=e.total-e.paid-payments[e.id].orEmpty().sumOf { it.price }
    fun customerSales(customerId:Long)=of(Kind.Sale).filter { it.party==customerId }
    fun customerDue(customerId:Long)=customerSales(customerId).sumOf(::due)
    fun alerts(k:Kind,day:LocalDate,days:Int)=of(k).filter {
        it.expiry!="" && it.expiry<=day.plusDays(days.toLong()).toString() && (k!=Kind.Stock || left(it)>0)
    }.sortedBy { it.expiry }
    fun validate(e:Entry) {
        e.checkDates()
        require(e.qty in 1..100000 && minOf(e.cost,e.price,e.paid)>=0 && e.method.isNotBlank())
        require(e.total<=999999999999L) { "Amount too large" }
        if(e.vendor!=0L) require(this[e.vendor]?.kind==Kind.Vendor)
        if(e.bill==0L) require(e.name.isNotBlank()) { "Name is required" }
        when(e.kind) {
            Kind.Stock,Kind.Sale -> {
                if(e.kind==Kind.Stock) {
                    require(left(e)>=0) { "Quantity below sold count" }
                    if(e.party!=0L) require(this[e.party]?.kind==Kind.Vendor)
                    else require(e.paid==e.total) { "Choose vendor for credit" }
                } else {
                    require(this[e.party]?.kind==Kind.Customer) { "Select customer" }
                    if(e.stock!=0L) {
                        val s=requireNotNull(this[e.stock])
                        require(s.kind==Kind.Stock && left(s)>=0 && (s.expiry=="" || e.date<=s.expiry) && e.date>=s.date) { "Check stock availability and dates" }
                    }
                }
                require(due(e)>=0) { "Payment exceeds balance" }
            }
            Kind.Payment,Kind.Receipt -> {
                val b=requireNotNull(this[e.bill])
                require(b.kind==(if(e.kind==Kind.Payment) Kind.Stock else Kind.Sale) && b.party!=0L)
                require(e.price>0 && e.date>=b.date && due(b)>=0) { "Check amount, balance and date" }
                require(rows.none { it.id!=e.id && it.bill==e.bill && it.date==e.date && it.price==e.price && it.method==e.method && it.ref==e.ref }) { "Duplicate payment. Use a distinct reference." }
            }
            Kind.Expense -> require(e.price>0)
            else -> Unit
        }
    }
}
