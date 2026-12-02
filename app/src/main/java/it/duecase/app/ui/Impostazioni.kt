package it.duecase.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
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
import java.time.LocalDate

const val PRIVACY_URL = "https://claude.ai/artifact/53C14MeC76SnGzxytcegU7"

fun condividiCodice(ctx: android.content.Context, codice: String) {
    val testo = "Ti invito su Due Case, l'app per organizzarci con i figli. Installa l'app, crea un account e inserisci questo codice: $codice"
    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, testo) }, "Invia il codice"))
}

@Composable
fun DialogCodice(codice: String, onChiudi: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onChiudi, containerColor = Color.White,
        title = { T("Famiglia creata", 22.sp, FontWeight.Black) },
        text = {
            Column {
                T("Manda questo codice all'altro genitore: lo inserisce al primo accesso.", 15.sp, colore = Grigio2)
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Sabbia).padding(16.dp), contentAlignment = Alignment.Center) {
                    T(codice, 34.sp, FontWeight.Black)
                }
            }
        },
        confirmButton = { TextButton(onClick = { condividiCodice(ctx, codice) }) { T("Invia il codice", 15.sp, FontWeight.Black) } },
        dismissButton = { TextButton(onClick = onChiudi) { T("Dopo", 15.sp, FontWeight.Black, Grigio) } },
    )
}

@Composable
fun SchermoImpostazioni(vm: AppVm, onChiudi: () -> Unit) {
    val ctx = LocalContext.current
    val f0 = vm.fam ?: return
    var nomeA by remember { mutableStateOf(f0.nomeA) }
    var nomeB by remember { mutableStateOf(f0.nomeB) }
    var quota by remember { mutableStateOf(f0.quotaA.toString()) }
    var casaA by remember { mutableStateOf(f0.casaA) }
    var casaB by remember { mutableStateOf(f0.casaB) }
    var ora by remember { mutableStateOf(f0.oraCambio) }
    var chiusure by remember { mutableStateOf(f0.chiusure) }
    var colA by remember { mutableStateOf(f0.coloreA) }
    var colB by remember { mutableStateOf(f0.coloreB) }
    var dal by remember { mutableStateOf<LocalDate?>(null) }
    var al by remember { mutableStateOf<LocalDate?>(null) }
    var nomeCh by remember { mutableStateOf("") }
    var elimina by remember { mutableStateOf(false) }
    if (elimina) {
        val soli = vm.collegati < 2
        AlertDialog(
            onDismissRequest = { elimina = false }, containerColor = Color.White,
            title = { T("Eliminare l'account?", 22.sp, FontWeight.Black) },
            text = {
                T(
                    if (soli) "Verranno cancellati per sempre il tuo account e tutti i dati della famiglia: figli, calendario, spese, messaggi, foto e documenti."
                    else "Verrà cancellato per sempre il tuo account. I dati della famiglia restano a ${vm.nome(vm.altro)}, perché sono condivisi.",
                    15.sp, colore = Grigio2, lineHeight = 21.sp,
                )
            },
            confirmButton = { TextButton(onClick = { elimina = false; vm.eliminaAccount(onChiudi) }) { T("Elimina", 15.sp, FontWeight.Black, Color(0xFFC0392B)) } },
            dismissButton = { TextButton(onClick = { elimina = false }) { T("Annulla", 15.sp, FontWeight.Black) } },
        )
    }
    Schermo(onChiudi) {
        Testata("Impostazioni", "", onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Pannello {
                T("Collegamento", 17.sp, FontWeight.Black)
                T("Tu sei ${vm.nome(vm.me)}. " + if (vm.collegati >= 2) "${vm.nome(vm.altro)} è collegato." else "${vm.nome(vm.altro)} non si è ancora collegato.", 15.sp, colore = Grigio2)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T("Codice famiglia", 12.sp, FontWeight.ExtraBold, Grigio)
                        T(f0.codice, 26.sp, FontWeight.Black)
                    }
                    Bottone("Invia") { condividiCodice(ctx, f0.codice) }
                }
            }
            Pannello {
                T("Nomi", 17.sp, FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Campo(nomeA, { nomeA = it }, "Genitore 1", Modifier.weight(1f))
                    Campo(nomeB, { nomeB = it }, "Genitore 2", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Campo(casaA, { casaA = it }, "Casa di ${nomeA.ifBlank { "genitore 1" }}", suggerimento = "Es. via Tiburtina")
                Spacer(Modifier.height(8.dp))
                Campo(casaB, { casaB = it }, "Casa di ${nomeB.ifBlank { "genitore 2" }}", suggerimento = "Es. Monteverde")
            }
            Pannello {
                T("Colori", 17.sp, FontWeight.Black)
                T("Ogni genitore ha il suo colore nel calendario, nelle spese e nei messaggi.", 13.sp, colore = Grigio)
                Spacer(Modifier.height(12.dp))
                T("${nomeA.ifBlank { "Genitore 1" }}${if (vm.me == "A") " (tu)" else ""}", 15.sp, FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Tavolozza(colA, colB) { colA = it }
                Spacer(Modifier.height(14.dp))
                T("${nomeB.ifBlank { "Genitore 2" }}${if (vm.me == "B") " (tu)" else ""}", 15.sp, FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Tavolozza(colB, colA) { colB = it }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("Insieme", 13.sp, FontWeight.ExtraBold, Grigio, Modifier.width(70.dp))
                    Box(
                        Modifier.weight(1f).height(28.dp).clip(RoundedCornerShape(10.dp)).background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                0f to parseColore(colA, Papa), 0.5f to parseColore(colA, Papa), 0.5f to parseColore(colB, Mamma), 1f to parseColore(colB, Mamma),
                            ),
                        ),
                    )
                }
            }
            Pannello {
                T("Passaggi e spese", 17.sp, FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                CampoOra(ora, "Ora del passaggio nei giorni senza scuola") { ora = it }
                Spacer(Modifier.height(8.dp))
                Campo(quota, { quota = it.filter(Char::isDigit).take(3) }, "Spese: parte di ${nomeA.ifBlank { "genitore 1" }} (%)", tastiera = KeyboardType.Number)
            }
            Pannello {
                T("Scuola chiusa", 17.sp, FontWeight.Black)
                T("Vacanze e ponti: in questi giorni non c'è chi porta e chi ritira.", 13.sp, colore = Grigio)
                chiusure.forEachIndexed { i, c ->
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            T(c.nome.ifBlank { "Chiusura" }, 15.sp, FontWeight.Black)
                            val d1 = runCatching { LocalDate.parse(c.dal).giornoBreve() }.getOrDefault(c.dal)
                            val d2 = runCatching { LocalDate.parse(c.al).giornoBreve() }.getOrDefault(c.al)
                            T(if (d1 == d2) d1 else "$d1 – $d2", 13.sp, colore = Grigio)
                        }
                        T("Togli", 14.sp, FontWeight.Black, Altro, Modifier.clickable { chiusure = chiusure.filterIndexed { j, _ -> j != i } }.padding(8.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoData(dal, "Dal", Modifier.weight(1f)) { dal = it }
                    CampoData(al, "Al", Modifier.weight(1f)) { al = it }
                }
                Spacer(Modifier.height(8.dp))
                Campo(nomeCh, { nomeCh = it }, "Nome", suggerimento = "Es. vacanze di Natale")
                TextButton(onClick = {
                    val d1 = dal ?: return@TextButton
                    val d2 = al?.takeIf { !it.isBefore(d1) } ?: d1
                    chiusure = (chiusure + Chiusura(d1.toString(), d2.toString(), nomeCh.trim())).sortedBy { it.dal }
                    dal = null; al = null; nomeCh = ""
                }) { T("Aggiungi chiusura", 15.sp, FontWeight.Black) }
            }
            Bottone("Salva", Modifier.fillMaxWidth(), abilitato = !vm.occupato) {
                vm.salvaFamiglia(
                    f0.copy(
                        nomeA = nomeA.trim().ifBlank { "Papà" }, nomeB = nomeB.trim().ifBlank { "Mamma" },
                        quotaA = (quota.toIntOrNull() ?: 50).coerceIn(0, 100), casaA = casaA.trim(), casaB = casaB.trim(),
                        oraCambio = ora.takeIf(::isOra) ?: "18:00", chiusure = chiusure, coloreA = colA, coloreB = colB,
                    ),
                    onChiudi,
                )
            }
            BottoneChiaro("Esci dall'account", Modifier.fillMaxWidth()) { vm.esci(); onChiudi() }
            TextButton(onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(PRIVACY_URL))) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                T("Informativa sulla privacy", 15.sp, FontWeight.ExtraBold, Grigio2)
            }
            TextButton(onClick = { elimina = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                T("Elimina il mio account", 15.sp, FontWeight.Black, Color(0xFFC0392B))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Tavolozza(scelto: String, altro: String, onScelta: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TAVOLOZZA.forEach { hex ->
            val c = parseColore(hex, Papa)
            val on = hex.equals(scelto, true)
            val preso = hex.equals(altro, true)
            Box(
                Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.copy(alpha = if (preso) 0.25f else 1f))
                    .then(if (on) Modifier.border(3.dp, Ink, androidx.compose.foundation.shape.CircleShape) else Modifier)
                    .clickable(enabled = !preso) { onScelta(hex) },
                contentAlignment = Alignment.Center,
            ) {
                if (on) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Check, "Scelto", tint = Color.White)
            }
        }
    }
}
