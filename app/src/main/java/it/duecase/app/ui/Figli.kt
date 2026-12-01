package it.duecase.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.duecase.app.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

private val TINTE = listOf(Color(0xFFFFC24B), Color(0xFFA8D8C8), Color(0xFFF7B5C8), Color(0xFFC9B8F0))
private val TIPI_DOC = listOf("Identità", "Salute", "Scuola", "Legale", "Altro")

private fun eta(n: String?): String {
    val d = n?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return ""
    val p = Period.between(d, LocalDate.now())
    return if (p.years < 2) "${p.years * 12 + p.months} mesi" else "${p.years} anni"
}

@Composable
fun TabFigli(vm: AppVm) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var sel by rememberSaveable { mutableIntStateOf(0) }
    var modifica by remember { mutableStateOf<Figlio?>(null) }
    var nuovoDoc by remember { mutableStateOf(false) }
    val figli = vm.figli
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Titolo("Figli")
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            figli.forEachIndexed { i, f ->
                Row(
                    Modifier.height(56.dp).clip(RoundedCornerShape(20.dp)).background(Color.White)
                        .border(if (i == sel) 2.dp else 1.dp, if (i == sel) Ink else Bordo, RoundedCornerShape(20.dp))
                        .clickable { sel = i }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(TINTE[i % TINTE.size]), contentAlignment = Alignment.Center) { T(f.nome.take(1), 16.sp, FontWeight.Black) }
                    Spacer(Modifier.width(10.dp))
                    T(f.nome, 16.sp, FontWeight.Black, if (i == sel) Ink else Grigio)
                }
            }
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).border(1.dp, Bordo, RoundedCornerShape(20.dp))
                    .clickable { modifica = Figlio(famigliaId = vm.fid, nome = "") },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, "Aggiungi figlio", tint = Ink) }
        }
        Spacer(Modifier.height(14.dp))
        figli.getOrNull(sel.coerceIn(0, (figli.size - 1).coerceAtLeast(0)))?.let { f ->
            val oggi = LocalDate.now()
            Pannello(padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(f.nome, 26.sp, FontWeight.Black)
                        val n = f.nascita?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                        if (n != null) T("${eta(f.nascita)} · nato/a il ${n.dayOfMonth} ${n.month.getDisplayName(java.time.format.TextStyle.FULL, IT)} ${n.year}", 14.sp, colore = Grigio)
                    }
                    val c = vm.chi(oggi, f.id ?: "")
                    Box(Modifier.clip(RoundedCornerShape(14.dp)).sfondoChi(c, RoundedCornerShape(14.dp)).padding(12.dp, 6.dp)) {
                        T(if (c == "U") "Stanotte: ?" else "Stanotte ${if (c == "E") "insieme" else "da " + vm.nome(c)}", 13.sp, FontWeight.Black, if (c == "U") Ink else Color.White)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Viola).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Ink), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.School, null, tint = Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        T(if (f.noSc) "Non va ancora a scuola" else listOf(f.scuola.ifBlank { "Scuola" }, f.classe).filter { it.isNotBlank() }.joinToString(" · "), 15.sp, FontWeight.Black)
                        if (!f.noSc) T("${f.entrata}–${f.uscita} · " + f.gs.sorted().joinToString(" ") { "LMMGVSD"[(it - 1).coerceIn(0, 6)].toString() }, 13.sp, colore = Grigio2)
                    }
                }
                if (f.taglie.isNotBlank() || f.scarpe.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Taglia" to f.taglie, "Scarpe" to f.scarpe).filter { it.second.isNotBlank() }.forEach { (l, v) ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Fondo).padding(12.dp, 10.dp)) {
                                T(l, 12.sp, FontWeight.ExtraBold, Grigio); T(v, 17.sp, FontWeight.Black)
                            }
                        }
                    }
                }
                listOf("Salute" to f.salute, "Contatti utili" to f.contatti, "Abitudini e note" to f.note).filter { it.second.isNotBlank() }.forEach { (l, v) ->
                    Spacer(Modifier.height(12.dp)); T(l, 12.sp, FontWeight.ExtraBold, Grigio); T(v, 15.sp, lineHeight = 20.sp)
                }
                if (f.pediatra.isNotBlank() || f.telPed.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            T("Pediatra", 12.sp, FontWeight.ExtraBold, Grigio)
                            T(listOf(f.pediatra, f.telPed).filter { it.isNotBlank() }.joinToString(" · "), 15.sp, FontWeight.Black)
                        }
                        if (f.telPed.isNotBlank()) Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFE7F4EF)).clickable {
                                ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + f.telPed.filter { it.isDigit() || it == '+' })))
                            },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Call, "Chiama", tint = Color(0xFF1F6B55)) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                BottoneChiaro("Modifica", Modifier.fillMaxWidth()) { modifica = f }
            }
        } ?: Pannello { T("Aggiungi un figlio con il pulsante +.", 15.sp, colore = Grigio2) }

        Row(Modifier.padding(top = 22.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Documenti", 17.sp, FontWeight.Black, modifier = Modifier.weight(1f))
            Bottone("Aggiungi") { nuovoDoc = true }
        }
        val oggi = LocalDate.now()
        val docs = vm.documenti.sortedBy { it.scadenza ?: "9999" }
        if (docs.isEmpty()) Pannello { T("Carta d'identità, tessera sanitaria, libretto delle vaccinazioni, accordi: tienili qui con la scadenza.", 15.sp, colore = Grigio2) }
        docs.forEach { d ->
            val scad = d.scadenza?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val giorni = scad?.let { ChronoUnit.DAYS.between(oggi, it) }
            val urgente = giorni != null && giorni <= 45
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (urgente) SoleChiaro else Color.White)
                    .then(if (urgente) Modifier else Modifier.border(1.dp, Bordo, RoundedCornerShape(20.dp)))
                    .clickable(enabled = d.path != null) { scope.launch { vm.url(d.path!!)?.let { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) } } }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(if (urgente) Sole else Sabbia), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Description, null, tint = Ink)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T(d.titolo, 15.sp, FontWeight.Black)
                    val sotto = listOfNotNull(
                        vm.nomeFiglio(d.figlioId), d.cat,
                        when {
                            giorni == null -> null
                            giorni < 0 -> "scaduto"
                            giorni <= 45 -> "scade tra $giorni giorni"
                            else -> "scade il ${scad?.giornoBreve()}"
                        },
                    ).joinToString(" · ")
                    T(sotto, 13.sp, FontWeight.ExtraBold, if (urgente) SoleScuro else Grigio)
                    if (d.nota.isNotBlank()) T(d.nota, 13.sp, colore = Grigio2)
                }
                if (d.autore == vm.me) T("Elimina", 13.sp, FontWeight.Black, Altro, Modifier.clickable { vm.eliminaDocumento(d) }.padding(6.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    modifica?.let { SchermoFiglio(vm, it) { modifica = null } }
    if (nuovoDoc) SchermoDocumento(vm) { nuovoDoc = false }
}

@Composable
private fun SchermoFiglio(vm: AppVm, f0: Figlio, onChiudi: () -> Unit) {
    var f by remember { mutableStateOf(f0) }
    var conferma by remember { mutableStateOf(false) }
    Schermo(onChiudi) {
        Testata(f0.nome.ifBlank { "Nuovo figlio" }, "", onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Campo(f.nome, { f = f.copy(nome = it) }, "Nome")
            CampoData(f.nascita?.let { runCatching { LocalDate.parse(it) }.getOrNull() }, "Data di nascita") { f = f.copy(nascita = it?.toString()) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("Non va ancora a scuola", 16.sp, FontWeight.Black, modifier = Modifier.weight(1f))
                Switch(f.noSc, { f = f.copy(noSc = it) }, colors = SwitchDefaults.colors(checkedTrackColor = Ink))
            }
            if (!f.noSc) {
                Campo(f.scuola, { f = f.copy(scuola = it) }, "Scuola")
                Campo(f.classe, { f = f.copy(classe = it) }, "Classe o sezione")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoOra(f.entrata, "Entrata", Modifier.weight(1f)) { f = f.copy(entrata = it) }
                    CampoOra(f.uscita, "Uscita", Modifier.weight(1f)) { f = f.copy(uscita = it) }
                }
                T("Giorni di scuola", 13.sp, FontWeight.ExtraBold, Grigio)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("L", "M", "M", "G", "V", "S").forEachIndexed { i, g ->
                        val on = (i + 1) in f.gs
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Ink else Color.White)
                                .border(1.dp, if (on) Ink else Bordo2, RoundedCornerShape(12.dp))
                                .clickable { f = f.copy(gs = if (on) f.gs - (i + 1) else (f.gs + (i + 1)).sorted()) },
                            contentAlignment = Alignment.Center,
                        ) { T(g, 15.sp, FontWeight.Black, if (on) Color.White else Ink) }
                    }
                }
            }
            Campo(f.pediatra, { f = f.copy(pediatra = it) }, "Pediatra")
            Campo(f.telPed, { f = f.copy(telPed = it) }, "Telefono pediatra", tastiera = androidx.compose.ui.text.input.KeyboardType.Phone)
            Campo(f.salute, { f = f.copy(salute = it) }, "Salute, allergie, farmaci", righe = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Campo(f.taglie, { f = f.copy(taglie = it) }, "Taglia vestiti", Modifier.weight(1f))
                Campo(f.scarpe, { f = f.copy(scarpe = it) }, "Numero scarpe", Modifier.weight(1f))
            }
            Campo(f.contatti, { f = f.copy(contatti = it) }, "Contatti utili", righe = 2)
            Campo(f.note, { f = f.copy(note = it) }, "Abitudini e note", righe = 2)
            Bottone("Salva", Modifier.fillMaxWidth(), abilitato = f.nome.isNotBlank() && !vm.occupato) {
                vm.salvaFiglio(f.copy(nome = f.nome.trim()), onChiudi)
            }
            if (f0.id != null) {
                if (conferma) Bottone("Conferma: elimina ${f0.nome} e i suoi giorni", Modifier.fillMaxWidth(), colore = Papa) { vm.eliminaFiglio(f0.id, onChiudi) }
                else BottoneChiaro("Elimina", Modifier.fillMaxWidth()) { conferma = true }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SchermoDocumento(vm: AppVm, onChiudi: () -> Unit) {
    val ctx = LocalContext.current
    var titolo by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("Identità") }
    var fig by remember { mutableStateOf("*") }
    var scad by remember { mutableStateOf<LocalDate?>(null) }
    var nota by remember { mutableStateOf("") }
    var file by remember { mutableStateOf<Uri?>(null) }
    val scegli = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file = it }
    Schermo(onChiudi) {
        Testata("Nuovo documento", "", onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Campo(titolo, { titolo = it }, "Titolo", suggerimento = "Es. carta d'identità")
            T("Tipo", 13.sp, FontWeight.ExtraBold, Grigio)
            Scelte(TIPI_DOC.map { it to it }, cat, { cat = it })
            T("Di chi", 13.sp, FontWeight.ExtraBold, Grigio)
            Scelte(listOf("*" to "Tutti") + vm.figli.map { (it.id ?: "") to it.nome }, fig, { fig = it })
            CampoData(scad, "Scadenza (facoltativa)") { scad = it }
            BottoneChiaro(if (file == null) "Allega foto o PDF" else "File allegato ✓", Modifier.fillMaxWidth()) { scegli.launch(arrayOf("image/*", "application/pdf")) }
            Campo(nota, { nota = it }, "Note", righe = 2, suggerimento = "Es. l'originale è da Mamma")
            Bottone("Salva", Modifier.fillMaxWidth(), abilitato = titolo.isNotBlank() && !vm.occupato) {
                vm.aggiungiDocumento(ctx, Documento(famigliaId = vm.fid, titolo = titolo.trim(), cat = cat, figlioId = fig.takeIf { it != "*" }, scadenza = scad?.toString(), nota = nota.trim(), autore = vm.me), file, onChiudi)
            }
        }
    }
}
