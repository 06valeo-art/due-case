package it.duecase.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.duecase.app.AppVm

@Composable
private fun Pagina(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Fondo).systemBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
fun SchermoAttesa() {
    Box(Modifier.fillMaxSize().background(Fondo), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Casette(Modifier.size(220.dp, 140.dp))
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(color = Ink)
        }
    }
}

@Composable
fun SchermoNoConfig() = Pagina {
    Casette(Modifier.fillMaxWidth().height(170.dp))
    Titolo("Manca il collegamento")
    T("Questa versione dell'app non sa ancora dove salvare i dati. Va aggiunto l'indirizzo del progetto Supabase e ricreata l'app.", 17.sp, colore = Grigio2)
}

@Composable
fun SchermoErrore(vm: AppVm) = Pagina {
    Casette(Modifier.fillMaxWidth().height(170.dp))
    Titolo("Non riesco a caricare i dati")
    T("Controlla la connessione e riprova.", 17.sp, colore = Grigio2)
    Bottone("Riprova", Modifier.fillMaxWidth()) { vm.riprova() }
    BottoneChiaro("Esci dall'account", Modifier.fillMaxWidth()) { vm.esci() }
}

@Composable
fun SchermoAccesso(vm: AppVm) {
    var registra by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    Pagina {
        Casette(Modifier.fillMaxWidth().height(190.dp))
        T("Due Case", 40.sp, FontWeight.Black, lineHeight = 44.sp)
        T("Calendario dei figli, spese, messaggi e documenti, condivisi tra i due genitori.", 17.sp, colore = Grigio2, lineHeight = 23.sp)
        Spacer(Modifier.height(6.dp))
        Campo(email, { email = it }, "Email", tastiera = KeyboardType.Email)
        Campo(pw, { pw = it }, "Password", password = true, tastiera = KeyboardType.Password)
        if (registra) T("Almeno 6 caratteri.", 13.sp, colore = Grigio)
        Bottone(
            if (registra) "Crea l'account" else "Accedi", Modifier.fillMaxWidth(),
            abilitato = !vm.occupato && email.contains("@") && pw.length >= 6,
        ) { if (registra) vm.registrati(email, pw) else vm.accedi(email, pw) }
        TextButton(onClick = { registra = !registra }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            T(if (registra) "Hai già un account? Accedi" else "Prima volta? Crea un account", 15.sp, FontWeight.ExtraBold)
        }
        val ctx = androidx.compose.ui.platform.LocalContext.current
        TextButton(onClick = { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(PRIVACY_URL))) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            T(if (registra) "Creando l'account accetti l'informativa sulla privacy" else "Informativa sulla privacy", 13.sp, FontWeight.ExtraBold, Grigio)
        }
    }
}

@Composable
fun SchermoFamiglia(vm: AppVm) {
    var modo by rememberSaveable { mutableStateOf("") }
    var nomeA by rememberSaveable { mutableStateOf("Papà") }
    var nomeB by rememberSaveable { mutableStateOf("Mamma") }
    var figli by rememberSaveable { mutableStateOf(listOf("")) }
    var codice by rememberSaveable { mutableStateOf("") }
    Pagina {
        Casette(Modifier.fillMaxWidth().height(160.dp))
        Titolo("Benvenuto")
        when (modo) {
            "" -> {
                T("Il primo genitore crea la famiglia, l'altro entra con il codice che riceve.", 17.sp, colore = Grigio2, lineHeight = 23.sp)
                Pannello {
                    T("Comincio io", 19.sp, FontWeight.Black)
                    T("Crei la famiglia e inserisci i figli.", 15.sp, colore = Grigio2)
                    Spacer(Modifier.height(10.dp))
                    Bottone("Crea la famiglia", Modifier.fillMaxWidth()) { modo = "crea" }
                }
                Pannello {
                    T("Ho un codice", 19.sp, FontWeight.Black)
                    T("L'altro genitore ti ha mandato un codice di 6 lettere.", 15.sp, colore = Grigio2)
                    Spacer(Modifier.height(10.dp))
                    BottoneChiaro("Inserisci il codice", Modifier.fillMaxWidth()) { modo = "entra" }
                }
                TextButton(onClick = { vm.esci() }) { T("Esci dall'account", 15.sp, FontWeight.ExtraBold, Grigio) }
            }
            "crea" -> {
                Campo(nomeA, { nomeA = it }, "Il tuo nome nell'app", suggerimento = "Es. Papà oppure Valerio")
                Campo(nomeB, { nomeB = it }, "Nome dell'altro genitore", suggerimento = "Es. Mamma")
                T("Figli", 17.sp, FontWeight.Black)
                figli.forEachIndexed { i, n ->
                    Campo(n, { v -> figli = figli.toMutableList().also { it[i] = v } }, "Nome")
                }
                TextButton(onClick = { figli = figli + "" }) { T("Aggiungi un altro figlio", 15.sp, FontWeight.ExtraBold) }
                T("Il calendario parte vuoto: i giorni li segnate voi.", 14.sp, colore = Grigio)
                Bottone("Crea", Modifier.fillMaxWidth(), abilitato = !vm.occupato && figli.any { it.isNotBlank() }) { vm.creaFamiglia(nomeA, nomeB, figli) }
                TextButton(onClick = { modo = "" }) { T("Indietro", 15.sp, FontWeight.ExtraBold, Grigio) }
            }
            else -> {
                Campo(codice, { codice = it.uppercase().take(6) }, "Codice famiglia", suggerimento = "Es. 7KQ2MA")
                Bottone("Entra", Modifier.fillMaxWidth(), abilitato = !vm.occupato && codice.length == 6) { vm.unisciti(codice) }
                TextButton(onClick = { modo = "" }) { T("Indietro", 15.sp, FontWeight.ExtraBold, Grigio) }
            }
        }
    }
}
