package it.duecase.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.duecase.app.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

private val OPZIONI_CHI = listOf("A", "B", "E", "X")

@Composable
fun TabCalendario(vm: AppVm, apriGiorno: (LocalDate) -> Unit, apriImpostazioni: () -> Unit) {
    val oggi = LocalDate.now()
    var mese by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val ym = YearMonth.parse(mese)
    var multi by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf(setOf<LocalDate>()) }
    var colore by remember { mutableStateOf(vm.me) }
    var perFiglio by remember { mutableStateOf("*") }
    var nuovoEvento by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(oggi.giornoLungo(), 14.sp, FontWeight.ExtraBold, Grigio)
                T("Due Case", 26.sp, FontWeight.Black)
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White).border(1.dp, Bordo, CircleShape).clickable(onClick = apriImpostazioni),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Settings, "Impostazioni", tint = Ink) }
        }
        Spacer(Modifier.height(14.dp))
        Stanotte(vm, oggi)
        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Tondo(Icons.Rounded.ChevronLeft, "Mese precedente") { mese = ym.minusMonths(1).toString() }
            T(ym.atDay(1).meseAnno(), 22.sp, FontWeight.Black, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
            if (ym != YearMonth.now()) TextButton(onClick = { mese = YearMonth.now().toString() }) { T("Oggi", 14.sp, FontWeight.Black) }
            Tondo(Icons.Rounded.ChevronRight, "Mese successivo") { mese = ym.plusMonths(1).toString() }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach {
                T(it.iniziale(), 12.sp, FontWeight.ExtraBold, Grigio, Modifier.weight(1f).padding(start = 8.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        val inizio = ym.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val fine = ym.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val settimane = ((fine.toEpochDay() - inizio.toEpochDay() + 1) / 7).toInt()
        val conEventi = vm.eventi.map { it.data }.toSet()
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(settimane) { w ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(7) { i ->
                        val d = inizio.plusDays((w * 7 + i).toLong())
                        val chiList = if (vm.figli.isEmpty()) listOf("U") else vm.figli.map { vm.chi(d, it.id ?: "") }
                        val mostra = if (multi && d in sel) colore else if (chiList.distinct().size == 1) chiList[0] else "M"
                        val pomList = vm.figli.map { vm.giorno(d, it.id ?: "")?.pom?.chi }
                        Giorno(
                            d, mostra, chiList, d.month == ym.month, d == oggi, multi && d in sel,
                            d.toString() in conEventi, vm.figli.any { vm.giorno(d, it.id ?: "")?.modificata == true },
                            Modifier.weight(1f), pomList.filterNotNull().distinct().singleOrNull()?.takeIf { pomList.all { it != null } },
                        ) {
                            if (multi) sel = if (d in sel) sel - d else sel + d else apriGiorno(d)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Legenda(vm)
        Spacer(Modifier.height(14.dp))

        if (multi) {
            Pannello(colore = Sabbia, bordo = false) {
                T("1. Con chi stanno", 15.sp, FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Scelte((OPZIONI_CHI + "U").map { it to if (it == "U") "Da decidere" else vm.nome(it) }, colore, { colore = it }, ::coloreChi)
                if (vm.figli.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    Scelte(listOf("*" to "Tutti i figli") + vm.figli.map { (it.id ?: "") to "Solo ${it.nome}" }, perFiglio, { perFiglio = it })
                }
                Spacer(Modifier.height(10.dp))
                T("2. Tocca i giorni sul calendario, anche in altri mesi.", 15.sp, FontWeight.Black)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bottone("Salva ${sel.size} ${if (sel.size == 1) "giorno" else "giorni"}", Modifier.weight(1f), abilitato = sel.isNotEmpty() && !vm.occupato) {
                        vm.segna(sel, if (perFiglio == "*") vm.figli.mapNotNull { it.id } else listOf(perFiglio), colore)
                        sel = emptySet(); multi = false
                    }
                    BottoneChiaro("Annulla") { sel = emptySet(); multi = false }
                }
            }
        } else {
            T("Tocca un giorno per scegliere con chi stanno i figli.", 14.sp, colore = Grigio)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Bottone("Segna più giorni", Modifier.weight(1f)) { multi = true; colore = vm.me }
                BottoneChiaro("Evento", Modifier.weight(0.7f)) { nuovoEvento = true }
            }
        }
        Spacer(Modifier.height(16.dp))
        Domani(vm, oggi.plusDays(1))
        Spacer(Modifier.height(16.dp))
        InArrivo(vm, oggi)
        Spacer(Modifier.height(24.dp))
    }
    if (nuovoEvento) SchermoEvento(vm, oggi) { nuovoEvento = false }
}

@Composable
private fun Tondo(icona: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(Color.White).border(1.dp, Bordo, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icona, desc, tint = Ink) }
}

@Composable
private fun Giorno(
    d: LocalDate, mostra: String, chiList: List<String>, nelMese: Boolean, oggi: Boolean, selezionato: Boolean,
    evento: Boolean, modificato: Boolean, modifier: Modifier, pomeriggio: String? = null, onClick: () -> Unit,
) {
    val forma = RoundedCornerShape(14.dp)
    val chiaro = mostra == "U"
    Box(
        modifier
            .aspectRatio(0.95f)
            .then(if (oggi || selezionato) Modifier.border(2.5.dp, Ink, RoundedCornerShape(16.dp)).padding(3.dp) else Modifier)
            .then(
                if (mostra == "M") {
                    Modifier.clip(forma).background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            *chiList.flatMapIndexed { i, c ->
                                val col = if (c == "E") Colori.insieme else coloreChi(c)
                                listOf(i.toFloat() / chiList.size to col, (i + 1f) / chiList.size to col)
                            }.toTypedArray(),
                        ),
                    )
                } else Modifier.sfondoChi(mostra, forma),
            )
            .then(if (!nelMese) Modifier.background(Fondo.copy(alpha = 0.6f)) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = 7.dp, top = 5.dp),
    ) {
        T(d.dayOfMonth.toString(), 15.sp, FontWeight.Black, if (chiaro) Ink else Color.White)
        if (evento) Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).size(6.dp).clip(CircleShape).background(if (chiaro) Ink else Color.White))
        if (pomeriggio != null) Box(
            Modifier.align(Alignment.BottomStart).padding(start = 0.dp, bottom = 5.dp, end = 16.dp).fillMaxWidth(0.55f).height(5.dp)
                .clip(RoundedCornerShape(3.dp)).sfondoChi(pomeriggio, RoundedCornerShape(3.dp)),
        )
        if (modificato) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(7.dp).clip(RoundedCornerShape(2.dp)).background(Sole))
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Legenda(vm: AppVm) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("A", "B", "E", "U").forEach { c ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(13.dp).sfondoChi(c, RoundedCornerShape(4.dp)))
                Spacer(Modifier.width(6.dp))
                T(if (c == "E") "Insieme" else if (c == "U") "Da segnare" else vm.nome(c), 13.sp, FontWeight.ExtraBold, Grigio2)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(Sole))
            Spacer(Modifier.width(6.dp))
            T("Giornata modificata", 13.sp, FontWeight.ExtraBold, Grigio2)
        }
    }
}

@Composable
private fun Stanotte(vm: AppVm, oggi: LocalDate) {
    val figli = vm.figli
    val chiList = figli.map { vm.chi(oggi, it.id ?: "") }
    val unico = chiList.distinct().singleOrNull() ?: if (figli.isEmpty()) "U" else "M"
    val nomi = when (figli.size) {
        0 -> "I figli"
        1 -> figli[0].nome
        else -> figli.dropLast(1).joinToString(", ") { it.nome } + " e " + figli.last().nome
    }
    val testo = when (unico) {
        "U" -> "da segnare"
        "M" -> "divisi"
        "X" -> "con ${vm.notte(oggi, figli[0]).con.ifBlank { "altri" }}"
        "E" -> "con ${vm.nome("E")}"
        else -> "da ${vm.nome(unico)}"
    }
    var prossimo = ""
    if (unico in listOf("A", "B", "E", "X")) {
        for (i in 1..60) {
            val d = oggi.plusDays(i.toLong())
            val c = figli.map { vm.chi(d, it.id ?: "") }.distinct().singleOrNull()
            if (c != unico) {
                prossimo = if (c == null || c == "U") "" else "${if (i == 1) "Domani" else d.giornoLungo().substringBefore(" ")} ${if (c == "E") "con ${vm.nome("E")}" else "da ${vm.nome(c)}"}"
                break
            }
        }
    }
    val chiaro = unico == "U" || unico == "M"
    Box(
        Modifier.fillMaxWidth().height(136.dp)
            .then(
                when (unico) {
                    "M" -> Modifier.clip(RoundedCornerShape(26.dp)).background(Ink)
                    "U" -> Modifier.clip(RoundedCornerShape(26.dp)).background(Color.White).border(1.5.dp, Bordo2, RoundedCornerShape(26.dp))
                    else -> Modifier.sfondoChi(unico, RoundedCornerShape(26.dp))
                },
            ),
    ) {
        Casette(
            Modifier.align(Alignment.BottomEnd).size(190.dp, 136.dp),
            sinistra = if (unico == "A") Color.White else Colori.a, destra = if (unico == "B") Color.White else Colori.b,
        )
        Column(Modifier.padding(start = 20.dp, top = 18.dp, end = 150.dp)) {
            val c = if (unico == "U") Ink else Color.White
            T("Stanotte", 14.sp, FontWeight.ExtraBold, c.copy(alpha = 0.85f))
            T("$nomi $testo", 22.sp, FontWeight.Black, c, lineHeight = 25.sp)
            if (prossimo.isNotEmpty()) T(prossimo, 13.sp, FontWeight.ExtraBold, c.copy(alpha = 0.9f), modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun Domani(vm: AppVm, d: LocalDate) {
    val conScuola = vm.figli.mapNotNull { f -> vm.scuola(d, f)?.let { f to it } }
    if (conScuola.isEmpty()) return
    Pannello {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("Domani, scuola", 17.sp, FontWeight.Black, modifier = Modifier.weight(1f))
            T(d.giornoBreve(), 13.sp, FontWeight.ExtraBold, Grigio)
        }
        conScuola.forEach { (f, _) ->
            val t = vm.giornata(d, f)
            val porta = t.firstOrNull { it.titolo.startsWith("Porta") }
            val ritira = t.firstOrNull { it.titolo.startsWith("Ritira") }
            Spacer(Modifier.height(10.dp))
            if (conScuola.size > 1) T(f.nome, 14.sp, FontWeight.Black, Grigio2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                listOfNotNull(porta, ritira).forEach { p ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(coloreChi(p.tipo).copy(alpha = 0.12f)).padding(10.dp, 8.dp),
                    ) {
                        T("${p.ora} · ${if (p.titolo.startsWith("Porta")) "porta" else "ritira"}", 12.sp, FontWeight.ExtraBold, Grigio2)
                        T(p.titolo.substringAfter(": "), 16.sp, FontWeight.Black, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun InArrivo(vm: AppVm, oggi: LocalDate) {
    val lim = oggi.plusDays(45)
    val ev = vm.eventi.mapNotNull { e -> runCatching { LocalDate.parse(e.data) }.getOrNull()?.takeIf { !it.isBefore(oggi) && !it.isAfter(lim) }?.let { it to e } }
    if (ev.isEmpty()) return
    Pannello {
        T("In arrivo", 17.sp, FontWeight.Black)
        ev.take(6).forEach { (d, e) ->
            Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                T(d.giornoBreve(), 14.sp, FontWeight.Black, modifier = Modifier.width(96.dp))
                Column(Modifier.weight(1f)) {
                    T(e.titolo, 15.sp, FontWeight.Black)
                    T(listOf(e.ora, vm.nomeFiglio(e.figlioId)).filter { it.isNotBlank() }.joinToString(" · "), 13.sp, colore = Grigio)
                }
                if (e.autore == vm.me) Icon(Icons.Rounded.Close, "Elimina evento", tint = Altro, modifier = Modifier.size(20.dp).clickable { e.id?.let(vm::eliminaEvento) })
            }
        }
    }
}

// ---------------- un giorno ----------------

@Composable
fun SchermoGiorno(vm: AppVm, d: LocalDate, onChiudi: () -> Unit) {
    var figlioIdx by remember { mutableIntStateOf(0) }
    var modifica by remember { mutableStateOf(false) }
    var evento by remember { mutableStateOf(false) }
    val figli = vm.figli
    Schermo(onChiudi) {
        val sc = figli.any { vm.scuola(d, it) != null }
        Testata(d.giornoLungo(), if (sc) "Giorno di scuola" else "Niente scuola", onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            if (figli.isEmpty()) {
                T("Aggiungi i figli nella scheda Figli.", 16.sp, colore = Grigio2)
                return@Column
            }
            Pannello {
                T("Con chi stanno?", 17.sp, FontWeight.Black)
                val tutti = figli.map { vm.chi(d, it.id ?: "") }.distinct().singleOrNull()
                if (figli.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    T("Tutti i figli", 13.sp, FontWeight.ExtraBold, Grigio)
                }
                Spacer(Modifier.height(8.dp))
                Scelte(OPZIONI_CHI.map { it to vm.nome(it) }, tutti, { c ->
                    vm.segna(listOf(d), figli.mapNotNull { it.id }, if (c == tutti) "U" else c)
                }, ::coloreChi)
                if (figli.size > 1) figli.forEach { f ->
                    val cur = vm.chi(d, f.id ?: "")
                    Spacer(Modifier.height(12.dp))
                    T("Solo ${f.nome}", 13.sp, FontWeight.ExtraBold, Grigio)
                    Spacer(Modifier.height(6.dp))
                    Scelte(OPZIONI_CHI.map { it to vm.nome(it) }, cur, { c -> vm.segna(listOf(d), listOf(f.id ?: ""), if (c == cur) "U" else c) }, ::coloreChi)
                }
                Spacer(Modifier.height(10.dp))
                T("Tocca di nuovo la scelta fatta per tornare a «da decidere».", 13.sp, colore = Grigio)
            }
            Spacer(Modifier.height(14.dp))
            if (figli.size > 1) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Sabbia).padding(4.dp)) {
                    figli.forEachIndexed { i, f ->
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (i == figlioIdx) Color.White else Color.Transparent).clickable { figlioIdx = i },
                            contentAlignment = Alignment.Center,
                        ) { T(f.nome, 15.sp, FontWeight.Black, if (i == figlioIdx) Ink else Grigio) }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            val f = figli[figlioIdx.coerceIn(0, figli.lastIndex)]
            Pannello {
                Linea(vm.giornata(d, f))
                val g = vm.giorno(d, f.id ?: "")
                if (g != null && g.autore.isNotEmpty()) {
                    T("Modificato da ${vm.nome(g.autore)}", 12.sp, FontWeight.ExtraBold, Altro)
                }
            }
            val ev = vm.eventi.filter { it.data == d.toString() }
            if (ev.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Pannello {
                    T("Eventi", 17.sp, FontWeight.Black)
                    ev.forEach { e ->
                        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(e.ora.ifBlank { "Tutto il giorno" }, 14.sp, FontWeight.Black, modifier = Modifier.width(110.dp))
                            Column(Modifier.weight(1f)) {
                                T(e.titolo, 15.sp, FontWeight.Black)
                                val s = listOf(vm.nomeFiglio(e.figlioId), e.nota).filter { it.isNotBlank() }.joinToString(" · ")
                                if (s.isNotEmpty()) T(s, 13.sp, colore = Grigio)
                            }
                            if (e.autore == vm.me) Icon(Icons.Rounded.Close, "Elimina evento", tint = Altro, modifier = Modifier.size(20.dp).clickable { e.id?.let(vm::eliminaEvento) })
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Bottone("Modifica la giornata", Modifier.weight(1f)) { modifica = true }
                BottoneChiaro("Evento", Modifier.weight(0.6f)) { evento = true }
            }
            Spacer(Modifier.height(24.dp))
        }
        if (modifica && figli.isNotEmpty()) SchermoModificaGiorno(vm, d, figli[figlioIdx.coerceIn(0, figli.lastIndex)]) { modifica = false }
        if (evento) SchermoEvento(vm, d) { evento = false }
    }
}

@Composable
fun Linea(tappe: List<Tappa>) {
    Column {
        tappe.forEachIndexed { i, t ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                T(t.ora, 13.sp, FontWeight.Black, Grigio2, Modifier.width(92.dp).padding(top = 1.dp))
                Column(Modifier.width(16.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(4.dp))
                    Pallino(t.tipo)
                    if (i < tappe.lastIndex) Box(Modifier.padding(vertical = 3.dp).width(2.dp).weight(1f).background(Bordo))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).padding(bottom = 14.dp)) {
                    T(t.titolo, 16.sp, FontWeight.Black, lineHeight = 20.sp)
                    if (t.sotto.isNotEmpty()) T(t.sotto, 13.sp, colore = Grigio)
                }
            }
        }
    }
}

@Composable
private fun SchermoModificaGiorno(vm: AppVm, d: LocalDate, f: Figlio, onChiudi: () -> Unit) {
    val g0 = vm.giorno(d, f.id ?: "") ?: Giorno(vm.fid, d.toString(), f.id ?: "")
    var acc by remember { mutableStateOf(g0.acc) }
    var accN by remember { mutableStateOf(g0.accN) }
    var rit by remember { mutableStateOf(g0.rit) }
    var ritN by remember { mutableStateOf(g0.ritN) }
    var noSc by remember { mutableStateOf(g0.noSc) }
    var dove by remember { mutableStateOf(g0.dove) }
    var con by remember { mutableStateOf(g0.con) }
    var extra by remember { mutableStateOf(g0.impegni) }
    var pomChi by remember { mutableStateOf(g0.pom?.chi ?: "") }
    var pomN by remember { mutableStateOf(g0.pom?.con ?: "") }
    var pomFine by remember { mutableStateOf(g0.pom?.alle?.takeIf(::isOra) ?: "20:00") }
    var pomDove by remember { mutableStateOf(g0.pom?.dove ?: "") }
    val sc = vm.scuola(d, f.copy(id = "-"))
    val n = vm.notte(d, f)
    Schermo(onChiudi) {
        Testata(d.giornoLungo(), f.nome, onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (sc != null) {
                Pannello {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T("Oggi niente scuola", 16.sp, FontWeight.Black, modifier = Modifier.weight(1f))
                        Switch(noSc, { noSc = it }, colors = SwitchDefaults.colors(checkedTrackColor = Ink))
                    }
                    if (!noSc) {
                        Spacer(Modifier.height(12.dp))
                        T("Porta a scuola alle ${sc.first}", 15.sp, FontWeight.Black)
                        Spacer(Modifier.height(8.dp))
                        Scelte(listOf("" to "Come previsto", "A" to vm.nome("A"), "B" to vm.nome("B"), "X" to "Un'altra persona"), acc, { acc = it }) { if (it.isEmpty()) Ink else coloreChi(it) }
                        if (acc == "X") { Spacer(Modifier.height(8.dp)); Campo(accN, { accN = it }, "Chi", suggerimento = "Es. nonna Rita") }
                        Spacer(Modifier.height(14.dp))
                        T("Ritira alle ${sc.second}", 15.sp, FontWeight.Black)
                        Spacer(Modifier.height(8.dp))
                        Scelte(listOf("" to "Come previsto", "A" to vm.nome("A"), "B" to vm.nome("B"), "X" to "Un'altra persona"), rit, { rit = it }) { if (it.isEmpty()) Ink else coloreChi(it) }
                        if (rit == "X") { Spacer(Modifier.height(8.dp)); Campo(ritN, { ritN = it }, "Chi", suggerimento = "Es. nonno Mario") }
                    }
                }
            }
            Pannello {
                T(if (sc != null) "Pomeriggio, dopo la scuola" else "Durante il giorno", 16.sp, FontWeight.Black)
                T("Se fino a sera sta con qualcun altro e va dall'altro genitore solo per dormire.", 13.sp, colore = Grigio)
                Spacer(Modifier.height(8.dp))
                Scelte(
                    listOf("" to "Come la notte", "A" to vm.nome("A"), "B" to vm.nome("B"), "E" to "Insieme", "X" to "Un'altra persona"),
                    pomChi, { pomChi = it },
                ) { if (it.isEmpty()) Ink else coloreChi(it) }
                if (pomChi.isNotEmpty()) {
                    if (pomChi == "X") { Spacer(Modifier.height(8.dp)); Campo(pomN, { pomN = it }, "Con chi", suggerimento = "Es. i nonni") }
                    Spacer(Modifier.height(8.dp))
                    Campo(pomDove, { pomDove = it }, "Dove (facoltativo)", suggerimento = "Es. casa dei nonni")
                    Spacer(Modifier.height(8.dp))
                    CampoOra(pomFine, "Fino alle, poi va a dormire da ${if (n.chi == "U") "chi è segnato per la notte" else vm.nome(n.chi)}") { pomFine = it }
                }
            }
            Pannello {
                T("Sera e notte", 16.sp, FontWeight.Black)
                T(if (n.chi == "U") "Non hai ancora segnato con chi stanno: fallo dalla pagina del giorno." else "Stanno con ${vm.nome(n.chi)}: per cambiarlo usa «Con chi stanno».", 13.sp, colore = Grigio)
                Spacer(Modifier.height(8.dp))
                Campo(dove, { dove = it }, "Dove", suggerimento = vm.casa(n.chi))
                Spacer(Modifier.height(8.dp))
                Campo(con, { con = it }, "Con chi", suggerimento = if (n.chi in listOf("X", "U")) "" else vm.nome(n.chi))
            }
            Pannello {
                T("Impegni", 16.sp, FontWeight.Black)
                T("Sport, visite, feste: orario, dove e con chi.", 13.sp, colore = Grigio)
                extra.forEachIndexed { i, x ->
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        CampoOra(x.dalle, "Dalle", Modifier.weight(1f)) { v -> extra = extra.toMutableList().also { it[i] = x.copy(dalle = v) } }
                        CampoOra(x.alle, "Alle", Modifier.weight(1f)) { v -> extra = extra.toMutableList().also { it[i] = x.copy(alle = v) } }
                        Box(Modifier.size(52.dp).clickable { extra = extra.filterIndexed { j, _ -> j != i } }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Delete, "Togli impegno", tint = Altro)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Campo(x.dove, { v -> extra = extra.toMutableList().also { it[i] = x.copy(dove = v) } }, "Cosa e dove", suggerimento = "Es. piscina comunale")
                    Spacer(Modifier.height(8.dp))
                    Campo(x.con, { v -> extra = extra.toMutableList().also { it[i] = x.copy(con = v) } }, "Con chi")
                }
                TextButton(onClick = { extra = extra + Impegno("17:00") }) { T("Aggiungi un impegno", 15.sp, FontWeight.Black) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Bottone("Salva", Modifier.weight(1f), abilitato = !vm.occupato) {
                    vm.salvaGiorno(
                        g0.copy(
                            acc = acc, accN = if (acc == "X") accN.trim() else "", rit = rit, ritN = if (rit == "X") ritN.trim() else "",
                            noSc = noSc, dove = dove.trim(), con = con.trim(),
                            extra = extra.filter { isOra(it.dalle) }.sortedBy { it.dalle } +
                                if (pomChi.isEmpty() || (pomChi == "X" && pomN.isBlank())) emptyList()
                                else listOf(Impegno(sc?.second ?: "", pomFine, pomDove.trim(), if (pomChi == "X") pomN.trim() else "", "pom", pomChi)),
                        ),
                        onChiudi,
                    )
                }
                if (g0.modificata) BottoneChiaro("Ripristina") {
                    vm.salvaGiorno(g0.copy(acc = "", accN = "", rit = "", ritN = "", noSc = false, dove = "", con = "", extra = emptyList()), onChiudi)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun SchermoEvento(vm: AppVm, d0: LocalDate, onChiudi: () -> Unit) {
    var titolo by remember { mutableStateOf("") }
    var data by remember { mutableStateOf(d0) }
    var ora by remember { mutableStateOf("") }
    var fig by remember { mutableStateOf("*") }
    var nota by remember { mutableStateOf("") }
    Schermo(onChiudi) {
        Testata("Nuovo evento", "", onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Campo(titolo, { titolo = it }, "Titolo", suggerimento = "Es. colloquio con le maestre")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CampoData(data, "Giorno", Modifier.weight(1f)) { if (it != null) data = it }
                CampoOra(ora, "Ora", Modifier.weight(1f)) { ora = it }
            }
            T("Per", 13.sp, FontWeight.ExtraBold, Grigio)
            Scelte(listOf("*" to "Tutti") + vm.figli.map { (it.id ?: "") to it.nome }, fig, { fig = it })
            Campo(nota, { nota = it }, "Note", righe = 2)
            Bottone("Salva", Modifier.fillMaxWidth(), abilitato = titolo.isNotBlank() && !vm.occupato) {
                vm.aggiungiEvento(Evento(famigliaId = vm.fid, data = data.toString(), ora = ora, titolo = titolo.trim(), figlioId = fig.takeIf { it != "*" }, nota = nota.trim()), onChiudi)
            }
        }
    }
}
