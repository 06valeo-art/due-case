package it.duecase.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.duecase.app.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

private val CATEGORIE = listOf("Scuola", "Mensa e rette", "Salute", "Sport", "Abbigliamento", "Svago", "Altro")

@Composable
fun TabSpese(vm: AppVm) {
    var filtro by rememberSaveable { mutableStateOf("tutte") }
    var nuova by remember { mutableStateOf(false) }
    var rimborso by remember { mutableStateOf(false) }
    var dettaglio by remember { mutableStateOf<Spesa?>(null) }
    val saldo = vm.saldo()
    val approvate = vm.spese.filter { it.stato == "ok" && it.tipo == "spesa" }
    val pagA = approvate.filter { it.pagato == "A" }.sumOf { it.cent }
    val pagB = approvate.filter { it.pagato == "B" }.sumOf { it.cent }
    val daMe = vm.spese.filter { it.stato == "attesa" && it.autore != vm.me }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Titolo("Spese")
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Ink).padding(20.dp)) {
            T(if (saldo == 0) "Saldo delle spese approvate" else if (saldo > 0) "${vm.nome("B")} deve a ${vm.nome("A")}" else "${vm.nome("A")} deve a ${vm.nome("B")}", 14.sp, FontWeight.ExtraBold, Color(0xFFD9CDE0))
            T(if (saldo == 0) "Siete in pari" else euro(abs(saldo)), 42.sp, FontWeight.Black, Color.White, lineHeight = 46.sp)
            if (pagA + pagB > 0) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))) {
                    if (pagA > 0) Box(Modifier.weight(pagA.toFloat()).fillMaxHeight().background(Colori.a))
                    if (pagB > 0) Box(Modifier.weight(pagB.toFloat()).fillMaxHeight().background(Colori.b))
                }
                Spacer(Modifier.height(6.dp))
                Row {
                    T("${vm.nome("A")} ha pagato ${euro(pagA)}", 13.sp, colore = Color(0xFFD9CDE0), modifier = Modifier.weight(1f))
                    T("${vm.nome("B")} ${euro(pagB)}", 13.sp, colore = Color(0xFFD9CDE0))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bottone("Aggiungi spesa", Modifier.weight(1f), colore = coloreChi(vm.me)) { nuova = true }
            BottoneChiaro("Rimborso", Modifier.weight(0.8f)) { rimborso = true }
        }
        daMe.forEach { s ->
            Spacer(Modifier.height(14.dp))
            Pannello(colore = SoleChiaro, bordo = false) {
                Row {
                    Column(Modifier.weight(1f)) {
                        T(if (s.tipo == "rimborso") "DA CONFERMARE" else "DA APPROVARE" + if (s.straord) " · straordinaria" else "", 12.sp, FontWeight.Black, SoleScuro)
                        T(titoloSpesa(vm, s), 17.sp, FontWeight.Black)
                        T(sottoSpesa(vm, s), 13.sp, colore = Color(0xFF6E5A2C))
                    }
                    T(euro(s.cent), 18.sp, FontWeight.Black)
                }
                if (s.nota.isNotBlank()) T(s.nota, 14.sp, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bottone(if (s.tipo == "rimborso") "Confermo, ricevuto" else "Approva", Modifier.weight(1f)) { vm.rispondiSpesa(s.id ?: "", true) }
                    BottoneChiaro("Contesta", Modifier.weight(0.8f)) { dettaglio = s.copy(stato = "contesta") }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Scelte(listOf("tutte" to "Tutte", "attesa" to "In attesa (${vm.spese.count { it.stato == "attesa" }})"), filtro, { filtro = it })
        val lista = vm.spese.filter { filtro == "tutte" || it.stato == "attesa" }
        if (lista.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            Pannello { T("Nessuna spesa. Ogni spesa entra nel saldo quando l'altro genitore la approva.", 15.sp, colore = Grigio2) }
        }
        lista.groupBy { it.data.take(7) }.forEach { (mese, gruppo) ->
            val tot = gruppo.filter { it.tipo == "spesa" && it.stato != "no" }.sumOf { it.cent }
            Row(Modifier.padding(top = 18.dp, bottom = 8.dp)) {
                T(runCatching { LocalDate.parse("$mese-01").meseAnno() }.getOrDefault(mese), 17.sp, FontWeight.Black, modifier = Modifier.weight(1f))
                T(euro(tot), 15.sp, FontWeight.Black, Grigio2)
            }
            Pannello(padding = 4.dp) {
                gruppo.forEachIndexed { i, s ->
                    Row(
                        Modifier.fillMaxWidth().clickable { dettaglio = s }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(coloreChi(s.pagato)), contentAlignment = Alignment.Center) {
                            T((if (s.tipo == "rimborso") "R" else s.descr.take(1)).uppercase(), 16.sp, FontWeight.Black, Color.White)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            T(titoloSpesa(vm, s), 15.sp, FontWeight.Black, maxLines = 1)
                            T(sottoSpesa(vm, s) + statoSpesa(s), 13.sp, colore = if (s.stato == "no") Papa else Grigio, maxLines = 1)
                        }
                        T(euro(s.cent), 16.sp, FontWeight.Black)
                    }
                    if (i < gruppo.lastIndex) Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(1.dp).background(Bordo))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    if (nuova) SchermoNuovaSpesa(vm) { nuova = false }
    if (rimborso) SchermoRimborso(vm) { rimborso = false }
    dettaglio?.let { SchermoDettaglioSpesa(vm, it) { dettaglio = null } }
}

private fun titoloSpesa(vm: AppVm, s: Spesa) =
    if (s.tipo == "rimborso") "Rimborso da ${vm.nome(s.pagato)} a ${vm.nome(if (s.pagato == "A") "B" else "A")}" else s.descr

private fun sottoSpesa(vm: AppVm, s: Spesa): String {
    val d = runCatching { LocalDate.parse(s.data).giornoBreve() }.getOrDefault(s.data)
    return if (s.tipo == "rimborso") d else "$d · ${vm.nomeFiglio(s.figlioId)} · ${s.cat} · ${vm.nome(s.pagato)}"
}

private fun statoSpesa(s: Spesa) = when (s.stato) {
    "attesa" -> " · in attesa"
    "no" -> " · contestata"
    else -> ""
}

@Composable
private fun SchermoNuovaSpesa(vm: AppVm, onChiudi: () -> Unit) {
    val ctx = LocalContext.current
    var descr by remember { mutableStateOf("") }
    var importo by remember { mutableStateOf("") }
    var data by remember { mutableStateOf(LocalDate.now()) }
    var cat by remember { mutableStateOf("Scuola") }
    var fig by remember { mutableStateOf("*") }
    var pagato by remember { mutableStateOf(vm.me) }
    var quota by remember { mutableStateOf((vm.fam?.quotaA ?: 50).toString()) }
    var straord by remember { mutableStateOf(false) }
    var nota by remember { mutableStateOf("") }
    var file by remember { mutableStateOf<Uri?>(null) }
    val scegli = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file = it }
    Schermo(onChiudi) {
        Testata("Nuova spesa", "", onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Campo(descr, { descr = it }, "Descrizione", suggerimento = "Es. libri di scuola")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                Campo(importo, { importo = it }, "Importo (€)", Modifier.weight(1f), tastiera = KeyboardType.Decimal, suggerimento = "0,00")
                CampoData(data, "Data", Modifier.weight(1f)) { if (it != null) data = it }
            }
            T("Categoria", 13.sp, FontWeight.ExtraBold, Grigio)
            Scelte(CATEGORIE.map { it to it }, cat, { cat = it })
            T("Per", 13.sp, FontWeight.ExtraBold, Grigio)
            Scelte(listOf("*" to "Tutti") + vm.figli.map { (it.id ?: "") to it.nome }, fig, { fig = it })
            T("Pagata da", 13.sp, FontWeight.ExtraBold, Grigio)
            Scelte(listOf("A" to vm.nome("A"), "B" to vm.nome("B")), pagato, { pagato = it }, ::coloreChi)
            Campo(quota, { quota = it.filter(Char::isDigit).take(3) }, "Parte di ${vm.nome("A")} (%)", tastiera = KeyboardType.Number)
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("Spesa straordinaria", 16.sp, FontWeight.Black, modifier = Modifier.weight(1f))
                Switch(straord, { straord = it }, colors = SwitchDefaults.colors(checkedTrackColor = Ink))
            }
            BottoneChiaro(if (file == null) "Allega scontrino (foto o PDF)" else "Scontrino allegato ✓", Modifier.fillMaxWidth()) {
                scegli.launch(arrayOf("image/*", "application/pdf"))
            }
            Campo(nota, { nota = it }, "Note", righe = 2)
            T("Entra nel saldo quando l'altro genitore la approva.", 13.sp, colore = Grigio)
            val cent = parseEuro(importo)
            Bottone("Registra la spesa", Modifier.fillMaxWidth(), abilitato = descr.isNotBlank() && (cent ?: 0) > 0 && !vm.occupato) {
                vm.aggiungiSpesa(
                    ctx,
                    Spesa(
                        famigliaId = vm.fid, data = data.toString(), descr = descr.trim(), cent = cent ?: 0, cat = cat,
                        figlioId = fig.takeIf { it != "*" }, pagato = pagato, quotaA = (quota.toIntOrNull() ?: 50).coerceIn(0, 100),
                        straord = straord, nota = nota.trim(), autore = vm.me,
                    ),
                    file, onChiudi,
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SchermoRimborso(vm: AppVm, onChiudi: () -> Unit) {
    val ctx = LocalContext.current
    val s = vm.saldo()
    var paga by remember { mutableStateOf(if (s > 0) "B" else if (s < 0) "A" else vm.me) }
    var importo by remember { mutableStateOf(if (s != 0) String.format(IT, "%.2f", abs(s) / 100.0) else "") }
    var data by remember { mutableStateOf(LocalDate.now()) }
    var nota by remember { mutableStateOf("") }
    Schermo(onChiudi) {
        Testata("Registra un rimborso", "", onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T("Chi ha pagato", 13.sp, FontWeight.ExtraBold, Grigio)
            Scelte(listOf("A" to vm.nome("A"), "B" to vm.nome("B")), paga, { paga = it }, ::coloreChi)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                Campo(importo, { importo = it }, "Importo (€)", Modifier.weight(1f), tastiera = KeyboardType.Decimal)
                CampoData(data, "Data", Modifier.weight(1f)) { if (it != null) data = it }
            }
            Campo(nota, { nota = it }, "Note", righe = 2, suggerimento = "Es. bonifico del 3 dicembre")
            T("Chi riceve conferma, poi il saldo si aggiorna.", 13.sp, colore = Grigio)
            val cent = parseEuro(importo)
            Bottone("Registra", Modifier.fillMaxWidth(), abilitato = (cent ?: 0) > 0 && !vm.occupato) {
                vm.aggiungiSpesa(
                    ctx,
                    Spesa(famigliaId = vm.fid, tipo = "rimborso", data = data.toString(), descr = "Rimborso", cent = cent ?: 0, pagato = paga, nota = nota.trim(), autore = vm.me),
                    null, onChiudi,
                )
            }
        }
    }
}

@Composable
private fun SchermoDettaglioSpesa(vm: AppVm, s0: Spesa, onChiudi: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var contesta by remember { mutableStateOf(s0.stato == "contesta") }
    var nota by remember { mutableStateOf("") }
    val s = vm.spese.find { it.id == s0.id } ?: s0
    Schermo(onChiudi) {
        Testata(titoloSpesa(vm, s), euro(s.cent), onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Pannello {
                T(sottoSpesa(vm, s), 15.sp, colore = Grigio2)
                if (s.straord) T("Spesa straordinaria", 15.sp, FontWeight.Black)
                if (s.tipo == "spesa" && s.quotaA != 50) T("Parte di ${vm.nome("A")}: ${s.quotaA}%", 15.sp)
                T(when (s.stato) { "ok" -> "Approvata"; "no" -> "Contestata"; else -> "In attesa di ${vm.nome(if (s.autore == "A") "B" else "A")}" }, 15.sp, FontWeight.Black, if (s.stato == "no") Papa else Ink)
                if (s.nota.isNotBlank()) T(s.nota, 15.sp)
                if (s.rispNota.isNotBlank()) T("Risposta: ${s.rispNota}", 15.sp, colore = Grigio2)
                T("Inserita da ${vm.nome(s.autore)}", 13.sp, colore = Altro)
            }
            s.filePath?.let { p ->
                BottoneChiaro("Vedi lo scontrino", Modifier.fillMaxWidth()) {
                    scope.launch { vm.url(p)?.let { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) } }
                }
            }
            if (s.stato == "attesa" && s.autore != vm.me) {
                if (contesta) {
                    Campo(nota, { nota = it }, "Perché la contesti", righe = 3, suggerimento = "Es. non era stata concordata")
                    Bottone("Invia", Modifier.fillMaxWidth()) { vm.rispondiSpesa(s.id ?: "", false, nota.trim()); onChiudi() }
                } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bottone("Approva", Modifier.weight(1f)) { vm.rispondiSpesa(s.id ?: "", true); onChiudi() }
                    BottoneChiaro("Contesta", Modifier.weight(1f)) { contesta = true }
                }
            }
            if (s.autore == vm.me && s.stato != "ok") BottoneChiaro("Elimina", Modifier.fillMaxWidth()) { vm.eliminaSpesa(s); onChiudi() }
        }
    }
}
