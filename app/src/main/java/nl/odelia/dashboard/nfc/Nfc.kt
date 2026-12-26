package nl.odelia.dashboard.nfc

import android.content.Context
import android.nfc.FormatException
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import java.io.IOException
import nl.odelia.dashboard.logica.Sticker
import nl.odelia.dashboard.ui.sticker.StickerStand

/** De klok-sticker schrijven, en onthouden wanneer er voor het laatst getikt of geschreven is. */
object Nfc {
    private const val LAATSTE_TIK = "laatste_tik"
    private const val GEMAAKT = "gemaakt"

    private fun geheugen(context: Context) = context.applicationContext.getSharedPreferences("sticker", Context.MODE_PRIVATE)

    fun laatsteTik(context: Context) = geheugen(context).getLong(LAATSTE_TIK, 0)
    fun gemaakt(context: Context) = geheugen(context).getLong(GEMAAKT, 0)
    fun zetTik(context: Context, nu: Long) = geheugen(context).edit().putLong(LAATSTE_TIK, nu).apply()
    fun zetGemaakt(context: Context, nu: Long) = geheugen(context).edit().putLong(GEMAAKT, nu).apply()

    /** Eerst onze eigen klok-regel, dan "open Bash-bord" (zodat Android geen andere app kiest). */
    private fun bericht(context: Context) = NdefMessage(
        arrayOf(
            NdefRecord.createExternal(Sticker.DOMEIN, Sticker.SOORT, byteArrayOf(1)),
            NdefRecord.createApplicationRecord(context.packageName),
        ),
    )

    private fun vanOns(b: NdefMessage) = b.records.firstOrNull()?.let {
        it.tnf == NdefRecord.TNF_EXTERNAL_TYPE && String(it.type, Charsets.US_ASCII) == "${Sticker.DOMEIN}:${Sticker.SOORT}"
    } ?: false

    private fun isLeeg(b: NdefMessage?) = b == null || b.records.all { it.tnf == NdefRecord.TNF_EMPTY }

    /** Schrijft de sticker. Duurt even, dus niet op de hoofd-thread. Zet hem nooit op slot: opnieuw gebruiken kan altijd. */
    fun schrijf(context: Context, tag: Tag, overschrijf: Boolean): StickerStand {
        val bericht = bericht(context)
        return try {
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.use {
                    it.connect()
                    val oud = it.cachedNdefMessage
                    when {
                        !it.isWritable -> StickerStand.OpSlot
                        it.maxSize < bericht.toByteArray().size -> StickerStand.TeKlein
                        !overschrijf && !isLeeg(oud) && !vanOns(oud) -> StickerStand.Bezet
                        else -> {
                            it.writeNdefMessage(bericht)
                            StickerStand.Gelukt
                        }
                    }
                }
            } else {
                val leeg = NdefFormatable.get(tag) ?: return StickerStand.TeKlein
                leeg.use {
                    it.connect()
                    it.format(bericht)
                    StickerStand.Gelukt
                }
            }
        } catch (_: IOException) {
            StickerStand.Mislukt // te vroeg weggehaald
        } catch (_: FormatException) {
            StickerStand.Mislukt
        } catch (_: SecurityException) {
            StickerStand.Mislukt // sticker was al weg
        }
    }
}
