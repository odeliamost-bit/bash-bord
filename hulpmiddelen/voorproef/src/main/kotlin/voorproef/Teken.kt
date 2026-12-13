package voorproef

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.Density
import java.io.File
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.DashboardApp
import nl.odelia.dashboard.ui.Scherm
import nl.odelia.dashboard.ui.Voorbeeld
import nl.odelia.dashboard.logica.Leren
import nl.odelia.dashboard.logica.PauzeReden
import nl.odelia.dashboard.logica.Rondje
import nl.odelia.dashboard.ui.leren.LerenBegin
import nl.odelia.dashboard.ui.leren.LerenTab
import java.time.Instant
import kotlin.random.Random
import nl.odelia.dashboard.ui.theme.DashboardThema
import nl.odelia.dashboard.ui.thuis.Tab
import nl.odelia.dashboard.ui.geld.GeldBegin
import nl.odelia.dashboard.ui.geld.GeldTab
import nl.odelia.dashboard.logica.BoekSoort
import nl.odelia.dashboard.logica.Boeking
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.logica.GeldStart
import org.jetbrains.skia.EncodedImageFormat

// Nothing Phone (1): 1080 px breed, dichtheid 2.625 → 411 dp
private const val DICHT = 2.625f

fun main(args: Array<String>) {
    val uit = File(args.firstOrNull() ?: "uit").apply { mkdirs() }
    val geen = object : AppActies {}
    val staat = Voorbeeld.staat()
    // Tweede argument (mag weg): alleen plaatjes waarvan de naam zo begint, bv. "3" voor 30-geld…
    val alleen = args.getOrNull(1)
    fun teken(naam: String, b: Int, h: Int, inhoud: @Composable () -> Unit) {
        if (alleen != null && !naam.startsWith(alleen)) return
        val scene = ImageComposeScene((b * DICHT).toInt(), (h * DICHT).toInt(), Density(DICHT), content = { DashboardThema { inhoud() } })
        scene.render(0)
        val beeld = scene.render(500_000_000)
        scene.close()
        File(uit, "$naam.png").writeBytes(beeld.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        println("klaar: $naam.png")
    }
    teken("1-vandaag-scherm", 411, 870) { DashboardApp(staat, geen) }
    teken("2-vandaag-heel", 411, 1650) { DashboardApp(staat, geen) }
    teken("3-werk-heel", 411, 2100) { DashboardApp(staat, geen, beginTab = Tab.Werk) }
    teken("4-onthoud-heel", 411, 1650) { DashboardApp(staat, geen, beginTab = Tab.Onthoud) }
    teken("5-menu-open", 411, 870) { DashboardApp(staat, geen, beginMenuOpen = true) }
    teken("6-toevoegen", 411, 1500) { DashboardApp(staat, geen, beginScherm = Scherm.Toevoegen()) }
    teken("7-lijst", 411, 1300) { DashboardApp(staat, geen, beginScherm = Scherm.Lijst()) }
    teken("8-mensen", 411, 1300) { DashboardApp(staat, geen, beginScherm = Scherm.Mensen()) }
    teken("9-urenmail", 411, 1500) { DashboardApp(staat, geen, beginScherm = Scherm.Urenmail) }
    teken("23-groep-voor-mij", 411, 870) { DashboardApp(staat, geen, beginScherm = Scherm.GroepTegels(nl.odelia.dashboard.ui.menu.Groep.VoorMij)) }
    teken("24-leren-tegels", 411, 1150) { DashboardApp(staat, geen, beginScherm = Scherm.LerenTegels) }
    teken("25-simulator-kast", 411, 1500) { DashboardApp(staat, geen, beginScherm = Scherm.Simulator(nl.odelia.dashboard.ui.leren.SimDeel.Kast)) }
    teken("25b-schema-lezen", 411, 1900) { DashboardApp(staat, geen, beginScherm = Scherm.Simulator(nl.odelia.dashboard.ui.leren.SimDeel.Loop)) }
    teken("26-formules", 411, 1300) { DashboardApp(staat, geen, beginScherm = Scherm.Simulator(nl.odelia.dashboard.ui.leren.SimDeel.Formules)) }
    teken("9b-logboek", 411, 1500) { DashboardApp(staat, geen, beginScherm = Scherm.Logboek) }
    teken("9c-vertalen", 411, 900) { DashboardApp(staat, geen, beginScherm = Scherm.Vertalen(tekst = "Hoe laat begint de les morgen?")) }
    teken("10-tablet", 800, 1200) { DashboardApp(staat, geen) }
    val metWeer = staat.copy(zeilweer = Voorbeeld.zeilweer())
    // Op de computer staan geen weer-apps: grijze vlakjes in plaats van de echte icoontjes.
    val metApps = object : AppActies {
        override fun appIcoon(pakket: String) = ImageBitmap(144, 144).also {
            Canvas(it).drawRect(0f, 0f, 144f, 144f, Paint().apply { color = Color(0xFFB8C4CC) })
        }
    }
    teken("11-zeilweer", 411, 2150) { DashboardApp(metWeer, metApps, beginScherm = Scherm.Zeilweer) }
    teken("12-zeilweer-plek", 411, 870) { DashboardApp(staat, geen, beginScherm = Scherm.Zeilweer) }
    val leer = staat.copy(leren = Voorbeeld.leren())
    fun leren(naam: String, h: Int, begin: LerenBegin) = teken(naam, 411, h) { DashboardApp(leer, geen, beginScherm = Scherm.Leren(begin)) }
    leren("13-leren-overzicht", 1900, LerenBegin())
    leren("14-leren-kaarten", 1200, LerenBegin(LerenTab.Kaarten, onderwerp = "relais"))
    val rondje = Rondje(listOf("r3", "r4", "r5"), totaal = 8, goed = 5)
    leren("15-leren-kaart-vraag", 1200, LerenBegin(LerenTab.Kaarten, onderwerp = "relais", rondje = rondje))
    leren("16-leren-kaart-antwoord", 1300, LerenBegin(LerenTab.Kaarten, onderwerp = "relais", rondje = rondje, omgedraaid = true))
    leren("17-leren-quiz", 1300, LerenBegin(LerenTab.Quiz, onderwerp = "spelling", quiz = Leren.nieuweQuiz("spelling", Random(2))))
    leren("18-leren-rekenen", 1100, LerenBegin(LerenTab.Quiz, onderwerp = "ohm", quiz = Leren.nieuweQuiz("ohm", Random(5))))
    leren("19-leren-maken", 1700, LerenBegin(LerenTab.Maken, onderwerp = "project"))
    leren("20-leren-pauze-vraag", 870, LerenBegin(LerenTab.Kaarten, onderwerp = "relais", rondje = rondje, seintje = PauzeReden.Langzamer))
    leren("21-leren-pauze", 870, LerenBegin(LerenTab.Kaarten, pauzeTot = Instant.now().plusSeconds(263)))
    leren("22-leren-burgerschap", 1200, LerenBegin(LerenTab.Kaarten, onderwerp = "politiek"))

    // Geld (dec 2026): verzonnen bedragen
    val geld = staat.copy(geld = voorbeeldGeld())
    teken("30-geld-overzicht", 411, 1500) { DashboardApp(geld, geen, beginScherm = Scherm.Geld()) }
    teken("31-geld-potjes", 411, 1800) { DashboardApp(geld, geen, beginScherm = Scherm.Geld(GeldBegin(tab = GeldTab.Potjes))) }
    teken("32-geld-grafiek", 411, 1500) { DashboardApp(geld, geen, beginScherm = Scherm.Geld(GeldBegin(tab = GeldTab.Grafiek))) }
    teken("33-geld-tablet", 1280, 800) { DashboardApp(geld, geen, beginScherm = Scherm.Geld()) }
    teken("34-geld-telefoon-scherm", 411, 870) { DashboardApp(geld, geen, beginScherm = Scherm.Geld()) }
    teken("35-geld-overboeken", 411, 870) { DashboardApp(geld, geen, beginScherm = Scherm.Geld(GeldBegin(tab = GeldTab.Potjes, overboeken = true))) }
    teken("36-geld-rekenmachine", 411, 870) { nl.odelia.dashboard.ui.geld.RekenVenster("12,50", onKlaar = {}, onSluit = {}) }
    // ING-meldingen (0.30): verzonnen winkel en bedrag
    val ingTekst = "Betaald € 7,95 · CCV*BAKKERIJ DE ZOETE 13-12 14:02"
    val ingBoeking = Boeking("ing1", BoekSoort.Uit, 7_95, "vrij", "shop", Voorbeeld.nu.toLocalDate(), notitie = "🔔 Onbekend")
    val ingGeld = geld.geld.copy(boekingen = geld.geld.boekingen + ingBoeking)
    val ingBank = nl.odelia.dashboard.logica.BankData(
        aan = true,
        sporen = listOf(nl.odelia.dashboard.logica.BankSpoor("ing1", ingTekst, nl.odelia.dashboard.logica.BankMelding.tekstSleutel(ingTekst))),
        wachtrij = listOf(nl.odelia.dashboard.logica.BankWacht("w1", BoekSoort.Uit, 3_10, "Onbekend", Voorbeeld.nu.toLocalDate(), "Betaald € 3,10 · SUMUP*FIETSMAKER JAN")),
    )
    teken("37-geld-boeking-aanpassen", 411, 1100) { nl.odelia.dashboard.ui.geld.BoekingVenster("ing1", ingGeld, ingBank, geen, {}, {}) }
    teken("38-geld-ing-wacht", 411, 870) { DashboardApp(geld.copy(geld = ingGeld, bank = ingBank), geen, beginScherm = Scherm.Geld()) }
}

/** Verzonnen geld voor de plaatjes: een paar maanden boodschappen, lekkers en loon. */
private fun voorbeeldGeld(): GeldData {
    val nu = Voorbeeld.nu.toLocalDate()
    var i = 0
    fun b(soort: BoekSoort, cent: Long, cat: String, dagen: Long, potje: String = "vrij") =
        Boeking("v${i++}", soort, cent, potje, cat, nu.minusDays(dagen), notitie = null)
    val boekingen = (0L..5L).flatMap { m ->
        val d = m * 30
        listOf(
            b(BoekSoort.In, 120_000 + m * 5_000, "loon", d + 2, "inkomsten"),
            b(BoekSoort.Uit, 4_200 + m * 700, "bood", d + 1),
            b(BoekSoort.Uit, 2_100 + (m % 3) * 900, "lekkers", d + 3, "lekkers"),
            b(BoekSoort.Uit, 1_500 + (m % 2) * 1_200, "verz", d + 4),
            b(BoekSoort.Uit, 999, "abo", d + 5, "vast"),
            b(BoekSoort.Uit, if (m % 2 == 0L) 3_000 else 0, "kleding", d + 6),
        ).filter { it.cent > 0 }
    }
    val potjes = GeldStart.potjes.mapIndexed { n, p -> p.copy(startCent = listOf(5_000L, 2_500, 14_000, 1_250, 8_000, 30_000, 25_250, 40_000, 4_000)[n % 9]) }
    val vaste = listOf(
        nl.odelia.dashboard.logica.VasteLast("h", "Huur", 50_000, 1, "vast", vanzelf = true, geboekt = "2026-12"),
        nl.odelia.dashboard.logica.VasteLast("t", "Telefoon", 1_250, 25, "vast"),
        nl.odelia.dashboard.logica.VasteLast("l", "Loon", 120_000, 24, "inkomsten", soort = BoekSoort.In, vanzelf = true, geboekt = "2026-11"),
    )
    return GeldData(potjes = potjes, boekingen = boekingen, vasteLasten = vaste)
}
