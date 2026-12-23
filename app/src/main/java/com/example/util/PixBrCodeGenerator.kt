package com.example.util

import java.text.Normalizer
import java.util.Locale

/**
 * Gerador puro do padrão oficial BR Code (EMVCo / Banco Central do Brasil) para Pix Copia e Cola
 * com valor exato da fatura e checksum CRC16-CCITT (polinômio 0x1021, inicial 0xFFFF).
 */
object PixBrCodeGenerator {

    private fun tlv(id: String, value: String): String {
        val len = value.length.toString().padStart(2, '0')
        return "$id$len$value"
    }

    private fun sanitizeAscii(input: String, maxLen: Int, fallback: String): String {
        val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
        val ascii = decomposed
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""[^A-Za-z0-9\s\-./]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .uppercase(Locale.US)
            .take(maxLen)
        return ascii.ifBlank { fallback }
    }

    private fun sanitizeTxId(input: String): String {
        val cleaned = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""[^A-Za-z0-9]"""), "")
            .uppercase(Locale.US)
            .take(25)
        return cleaned.ifBlank { "***" }
    }

    /**
     * Gera o payload EMV "Pix Copia e Cola" aceito por todos os aplicativos bancários brasileiros.
     * Retorna null se [pixKey] estiver vazia.
     */
    fun generatePayload(
        pixKey: String,
        beneficiaryName: String,
        amountCents: Long,
        city: String = "BRASIL",
        txId: String = "JULIUSFATURA"
    ): String? {
        val cleanKey = pixKey.trim()
        if (cleanKey.isEmpty()) return null

        val merchantName = sanitizeAscii(beneficiaryName, maxLen = 25, fallback = "JULIUS")
        val merchantCity = sanitizeAscii(city, maxLen = 15, fallback = "BRASIL")
        val cleanTxId = sanitizeTxId(txId)

        // ID 26: Merchant Account Information (GUI do Pix + Chave Pix)
        val gui = tlv("00", "br.gov.bcb.pix")
        val keyField = tlv("01", cleanKey.take(77))
        val merchantAccountInfo = tlv("26", gui + keyField)

        val sb = StringBuilder()
        sb.append(tlv("00", "01")) // Payload Format Indicator
        sb.append(merchantAccountInfo)
        sb.append(tlv("52", "0000")) // Merchant Category Code
        sb.append(tlv("53", "986"))  // Transaction Currency (BRL = 986)
        if (amountCents > 0L) {
            val formattedAmount = String.format(Locale.US, "%.2f", amountCents / 100.0)
            sb.append(tlv("54", formattedAmount))
        }
        sb.append(tlv("58", "BR")) // Country Code
        sb.append(tlv("59", merchantName))
        sb.append(tlv("60", merchantCity))
        sb.append(tlv("62", tlv("05", cleanTxId))) // Additional Data Field Template (txid)
        sb.append("6304") // CRC16 header

        val crcHex = computeCrc16Ccitt(sb.toString())
        sb.append(crcHex)
        return sb.toString()
    }

    fun computeCrc16Ccitt(payload: String): String {
        var crc = 0xFFFF
        val bytes = payload.toByteArray(Charsets.UTF_8)
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc.toString(16).uppercase(Locale.US).padStart(4, '0')
    }
}
