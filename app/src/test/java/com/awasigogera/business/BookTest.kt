package com.awasigogera.business

import org.junit.Test
import org.junit.Assert.*

class BookTest {
    val person=Entry(Kind.Customer,1,"Ali")
    val vendor=Entry(Kind.Vendor,2,"Firm")
    val stock=Entry(Kind.Stock,3,"App",party=2,cost=100,expiry=today())
    val sale=Entry(Kind.Sale,4,"App",party=1,stock=3,cost=100,price=250,paid=50)
    val receipt=Entry(Kind.Receipt,5,bill=4,price=120)
    val rows=listOf(person,vendor,stock,sale,receipt,Entry(Kind.Payment,6,bill=3,price=80))
    @Test fun balances() {
        val b=Book(rows)
        rows.forEach(b::validate)
        assertEquals(0,b.left(stock))
        assertEquals(80L,b.due(sale))
        assertEquals(20L,b.due(stock))
        assertEquals(200L,Book(rows-receipt).due(sale))
        assertEquals(1,Book(rows-sale+sale.copy(stock=0)).left(stock))
        assertTrue(b.alerts(Kind.Stock,java.time.LocalDate.now(),7).isEmpty())
    }
    @Test fun olderAndroidPasswordProofMatchesExistingProtocol() {
        for(password in listOf("test-password-123","اردو-test-123","Latin-é-123")) {
            val salt="BusinessManagerPro/v1/fixture@example.test".toByteArray(Charsets.UTF_8)
            val chars=password.toCharArray()
            val spec=javax.crypto.spec.PBEKeySpec(chars,salt,600000,256)
            try {
                val expected=javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
                assertArrayEquals(expected,legacyPasswordProof(chars,salt))
                assertEquals(expected.joinToString("") { "%02x".format(it) },stretch("fixture@example.test",chars))
                assertTrue(chars.all { it==' ' })
            } finally { spec.clearPassword(); chars.fill(' ') }
        }
    }
    @Test fun invalid() {
        for(extra in listOf(receipt.copy(id=7),receipt.copy(id=7,price=81),sale.copy(id=7))) {
            assertThrows(IllegalArgumentException::class.java) { Book(rows+extra).validate(extra) }
        }
        assertEquals(101L,cents("1.01"))
        for(s in listOf("-1","0.001","NaN")) assertThrows(IllegalArgumentException::class.java) { cents(s) }
    }
}
