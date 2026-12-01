package it.duecase.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.duecase.app.*
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val ORA = DateTimeFormatter.ofPattern("HH:mm")
private val DATAORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

@Composable
fun TabMessaggi(vm: AppVm) {
    val ctx = LocalContext.current
    var testo by remember { mutableStateOf("") }
    val stato = rememberLazyListState()
    val zona = ZoneId.systemDefault()
    val altro = vm.altro
    val lettoAltro = vm.letture[altro]?.let { runCatching { Instant.parse(it) }.getOrNull() }
    val msgs = vm.messaggi
    val ultimoMio = msgs.indexOfLast { it.autore == vm.me }

    LaunchedEffect(Unit) {
        while (true) {
            vm.ricaricaMessaggi()
            delay(15_000)
        }
    }
    LaunchedEffect(msgs.size) {
        vm.segnaLetti()
        if (msgs.isNotEmpty()) stato.animateScrollToItem(msgs.size)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.padding(18.dp, 16.dp, 18.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(coloreChi(altro)), contentAlignment = Alignment.Center) {
                T(vm.nome(altro).take(1), 18.sp, FontWeight.Black, Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(vm.nome(altro), 22.sp, FontWeight.Black)
                T(if (vm.collegati < 2) "Non ancora collegato" else "Messaggi datati, non modificabili", 13.sp, colore = Grigio)
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White).border(1.dp, Bordo, CircleShape).clickable {
                    val txt = msgs.joinToString("\n") { m ->
                        val t = m.createdAt?.let { runCatching { Instant.parse(it).atZone(zona).format(DATAORA) }.getOrNull() } ?: ""
                        "[$t] ${vm.nome(m.autore)}: ${m.testo}"
                    }
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, txt) }, "Esporta la conversazione"))
                },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Share, "Esporta la conversazione", tint = Ink) }
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 18.dp), state = stato, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (msgs.isEmpty()) item {
                Pannello { T("Scrivi qui le comunicazioni importanti sui figli: restano in ordine, con data e ora, e nessuno può cancellarle.", 15.sp, colore = Grigio2) }
            }
            var prec = ""
            msgs.forEachIndexed { i, m ->
                val quando = m.createdAt?.let { runCatching { Instant.parse(it).atZone(zona) }.getOrNull() }
                val giorno = quando?.toLocalDate()?.giornoLungo() ?: ""
                if (giorno != prec) {
                    prec = giorno
                    item(key = "d$i") {
                        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                            T(giorno, 12.sp, FontWeight.Black, Altro, Modifier.clip(RoundedCornerShape(10.dp)).background(Sabbia).padding(12.dp, 3.dp))
                        }
                    }
                }
                item(key = m.id ?: i) {
                    val mio = m.autore == vm.me
                    Box(Modifier.fillMaxWidth(), contentAlignment = if (mio) Alignment.CenterEnd else Alignment.CenterStart) {
                        Column(
                            Modifier.fillMaxWidth(0.8f).wrapContentWidth(if (mio) Alignment.End else Alignment.Start)
                                .clip(RoundedCornerShape(20.dp, 20.dp, if (mio) 6.dp else 20.dp, if (mio) 20.dp else 6.dp))
                                .background(if (mio) coloreChi(m.autore) else Color.White)
                                .then(if (mio) Modifier else Modifier.border(1.dp, Bordo, RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)))
                                .padding(14.dp, 10.dp),
                        ) {
                            T(m.testo, 15.sp, colore = if (mio) Color.White else Ink, lineHeight = 20.sp)
                            val letto = mio && i == ultimoMio && quando != null && lettoAltro != null && !lettoAltro.isBefore(quando.toInstant())
                            T((quando?.format(ORA) ?: "") + if (letto) " · Letto" else "", 11.sp, FontWeight.ExtraBold, if (mio) Color.White.copy(alpha = 0.85f) else Altro, Modifier.align(Alignment.End))
                        }
                    }
                }
            }
        }
        Row(Modifier.padding(18.dp, 8.dp, 18.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                testo, { testo = it.take(4000) }, Modifier.weight(1f),
                placeholder = { Text("Scrivi a ${vm.nome(altro)}…", fontFamily = Nunito) },
                shape = RoundedCornerShape(26.dp), maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Bordo2, focusedBorderColor = Ink, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(if (testo.isBlank()) Bordo2 else Ink).clickable(enabled = testo.isNotBlank() && !vm.occupato) {
                    vm.invia(testo); testo = ""
                },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.Send, "Invia", tint = Color.White) }
        }
    }
}
