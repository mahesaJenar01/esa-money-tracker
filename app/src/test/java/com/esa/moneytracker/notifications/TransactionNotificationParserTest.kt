package com.esa.moneytracker.notifications

import com.esa.moneytracker.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionNotificationParserTest {
    @Test
    fun `transfer incoming extracts rupiah with Indonesian separators`() {
        val detected = TransactionNotificationParser.detect("Transfer dari Budi", "Rp 1.250.000,00 telah diterima.")
        assertEquals(DetectedTransaction(TransactionType.INCOME, 1_250_000L), detected)
    }

    @Test
    fun `outgoing payment skips the balance and service fee`() {
        val detected = TransactionNotificationParser.detect(
            "Pembayaran berhasil",
            "Saldo akhir Rp 999.000. Biaya admin Rp2.500. Pembayaran ke Toko sebesar IDR 125,000.00.",
        )
        assertEquals(DetectedTransaction(TransactionType.EXPENSE, 125_000L), detected)
    }

    @Test
    fun `completed notifications without a clear direction stay available for review`() {
        assertEquals(
            DetectedTransaction(null, 200_000L),
            TransactionNotificationParser.detect("Transaksi berhasil", "Nominal Rp200.000"),
        )
    }

    @Test
    fun `otp offers failed transfers and ordinary balances stay out of the checklist`() {
        val messages = listOf(
            "Kode OTP 000000 untuk pembayaran ke Toko Rp50.000",
            "Promo pembayaran: dapatkan diskon Rp50.000",
            "Transfer ke Budi sebesar Rp50.000 gagal",
            "Transfer ke Budi sebesar Rp50.000 sedang diproses",
            "Tagihan Rp50.000 jatuh tempo hari ini",
            "Saldo tersedia Rp1.200.000",
            "Transaksi berhasil. Saldo akhir Rp250.000",
        )
        messages.forEach { assertNull(it, TransactionNotificationParser.detect("Info rekening", it)) }
    }

    @Test
    fun `invalid or fractional rupiah does not turn into a different nominal`() {
        listOf("Rp1.2.3", "Rp10,25", "Rp0", "Rp9223372036854775808").forEach {
            assertNull(it, TransactionNotificationParser.detect("Transfer masuk", it))
        }
    }
}
