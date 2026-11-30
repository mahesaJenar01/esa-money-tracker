package com.esa.moneytracker.notifications

import com.esa.moneytracker.data.model.TransactionType

data class DetectedTransaction(val type: TransactionType?, val amount: Long)

object TransactionNotificationParser {
    private val nonTransaction = Regex(
        "\\b(?:otp|one[ -]time password|kode (?:verifikasi|keamanan|otorisasi)|verification code|" +
            "gagal|ditolak|dibatalkan|tidak berhasil|belum berhasil|failed|declined|unsuccessful|" +
            "pending|sedang diproses|menunggu (?:pembayaran|konfirmasi)|" +
            "jatuh tempo|ingatkan|bayar sekarang|segera bayar|permintaan (?:transfer|pembayaran)|" +
            "(?:limit|batas) (?:harian|transaksi|pembayaran)|" +
            "penawaran|promo|diskon|voucher)\\b",
    )
    private val incoming = Regex(
        "\\b(?:pemasukan|(?:uang|dana|transfer|saldo) masuk|(?:dana|transfer|top[ -]?up|pembayaran) (?:telah )?diterima|" +
            "(?:menerima|diterima) (?:dana|transfer|uang|pembayaran)|" +
            "transfer(?: diterima)? dari (?!rekening anda\\b)|rekening (?:anda )?dikredit|kredit masuk|" +
            "pengembalian dana|refund (?:berhasil|diterima)|" +
            "(?:received|incoming) (?:a )?(?:payment|transfer|funds)|(?:has been )?credited)\\b",
    )
    private val outgoing = Regex(
        "\\b(?:pengeluaran|(?:uang|dana|transfer|saldo) keluar|(?:berhasil )?(?:mengirim|mengirimkan) (?:uang|dana|transfer)|" +
            "transfer (?:berhasil )?(?:ke|kepada)|pembayaran (?:ke|kepada|berhasil|sukses)|" +
            "(?:bayar|dibayar) (?:ke|kepada)|(?:tarik tunai|penarikan tunai)|" +
            "debit|didebit|debited|(?:sent|outgoing) (?:a )?(?:payment|transfer|funds)|purchase)\\b",
    )
    private val activity = Regex("\\b(?:transaksi|transaction|pembayaran|payment|transfer|top[ -]?up|refund|cashback)\\b")
    private val completed = Regex("\\b(?:berhasil|sukses|selesai|success(?:ful(?:ly)?)?|completed)\\b")
    private val rupiah = Regex("(?<![a-z])(?:rp\\.?|idr)\\s*([0-9]+(?:[.,][0-9]+)*)(?![0-9])")
    private val indonesianAmount = Regex("\\d+(?:\\.\\d{3})*(?:,00)?")
    private val englishAmount = Regex("\\d+(?:,\\d{3})*(?:\\.00)?")
    private val secondaryAmount = Regex(
        "\\b(?:saldo(?: (?:akhir|tersedia|saat ini))?(?: anda)?|sisa saldo|(?:available )?balance|" +
            "biaya(?: (?:admin|layanan|transfer))?|fee)\\s*[:=]?\\s*$",
    )

    fun detect(title: String, body: String): DetectedTransaction? {
        val text = "$title\n$body".lowercase().replace('\u00a0', ' ').replace('\u202f', ' ')
        if (nonTransaction.containsMatchIn(text)) return null

        val received = incoming.containsMatchIn(text)
        val sent = outgoing.containsMatchIn(text)
        val type = when {
            received && !sent -> TransactionType.INCOME
            sent && !received -> TransactionType.EXPENSE
            (received && sent) || (activity.containsMatchIn(text) && completed.containsMatchIn(text)) -> null
            else -> return null
        }

        val amount = rupiah.findAll(text).firstNotNullOfOrNull { match ->
            val prefix = text.substring((match.range.first - 40).coerceAtLeast(0), match.range.first)
            if (secondaryAmount.containsMatchIn(prefix)) null else wholeRupiah(match.groupValues[1])
        } ?: return null

        return DetectedTransaction(type, amount)
    }

    private fun wholeRupiah(value: String): Long? {
        val whole = when {
            indonesianAmount.matches(value) -> value.substringBefore(',').replace(".", "")
            englishAmount.matches(value) -> value.substringBefore('.').replace(",", "")
            else -> return null
        }
        return whole.toLongOrNull()?.takeIf { it > 0 }
    }
}
