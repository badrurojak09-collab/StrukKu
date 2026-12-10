package com.strukku.app.receipt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptFormatterTest {

    private fun sample(paid: Long) = Receipt(
        shopName = "Toko Berkah Jaya",
        address = "Jl. Merdeka No. 12, Bandung",
        phone = "0812-3456-7890",
        note = "Terima kasih telah berbelanja",
        transNo = "0001",
        timeText = "10/12/2026 10:15:46",
        cashier = "Siti",
        items = listOf(
            ReceiptItem("Beras 5 kg", 2, 75_000),
            ReceiptItem("Minyak goreng", 1, 18_000)
        ),
        paid = paid
    )

    @Test
    fun totalAddsAllItems() {
        assertEquals(168_000, sample(200_000).total)
    }

    @Test
    fun changeIsPaidMinusTotal() {
        assertEquals(32_000, sample(200_000).change)
        assertEquals(0, sample(200_000).shortfall)
        assertEquals(20_000, sample(148_000).shortfall)
    }

    @Test
    fun moneyUsesDotSeparators() {
        assertEquals("403.200", Money.format(403_200))
        assertEquals("0", Money.format(0))
        assertEquals("15.000", Money.format(Money.parse("Rp 15.000")))
    }

    @Test
    fun everyLineFitsReceiptWidth() {
        val lines = ReceiptFormatter.format(sample(200_000))
        assertTrue(lines.isNotEmpty())
        lines.forEach { line ->
            val parts = line.split("\n")
            parts.forEach { part ->
                assertTrue("Terlalu panjang: '$part'", part.length <= ReceiptFormatter.WIDTH)
            }
        }
    }

    @Test
    fun longShopNameIsCenteredAndShortened() {
        val receipt = sample(200_000).copy(shopName = "Toko Sangat Panjang Sekali Namanya Sampai Lebih")
        val first = ReceiptFormatter.format(receipt).first()
        assertTrue(first.trim().isNotEmpty())
        assertTrue(first.length <= ReceiptFormatter.WIDTH)
        assertTrue(first.startsWith(" "))
    }

    @Test
    fun receiptHasSeparatorsAndTotals() {
        val text = ReceiptFormatter.format(sample(200_000)).joinToString("\n")
        assertTrue(text.contains("Total"))
        assertTrue(text.contains("Kembali"))
        assertTrue(text.contains("Rp 168.000"))
        assertTrue(text.contains("Rp 32.000"))
        assertTrue(text.contains("-----------"))
    }

    @Test
    fun emptyReceiptStillFitsWidth() {
        val lines = ReceiptFormatter.format(sample(0).copy(items = emptyList()))
        lines.forEach { line -> assertTrue(line.length <= ReceiptFormatter.WIDTH) }
    }
}
