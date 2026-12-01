package it.duecase.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import it.duecase.app.*
import java.time.LocalDate

@Composable
fun FotoRemota(vm: AppVm, path: String, modifier: Modifier = Modifier, scala: ContentScale = ContentScale.Crop) {
    val url by produceState<String?>(null, path) { value = vm.url(path) }
    Box(modifier.background(Sabbia)) {
        if (url != null) AsyncImage(model = url, contentDescription = null, contentScale = scala, modifier = Modifier.matchParentSize())
    }
}

@Composable
fun TabAlbum(vm: AppVm) {
    var filtro by remember { mutableStateOf("*") }
    var scelte by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var aperta by remember { mutableStateOf<Foto?>(null) }
    val scegli = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { scelte = it }
    val lista = vm.foto.filter { filtro == "*" || it.figlioId == filtro || it.figlioId == null }
    LazyVerticalGrid(
        GridCells.Adaptive(108.dp), Modifier.fillMaxSize().padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(16.dp))
                Row {
                    Titolo("Album", Modifier.weight(1f))
                    Bottone("Aggiungi foto") { scegli.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                }
                Spacer(Modifier.height(12.dp))
                Scelte(listOf("*" to "Tutti") + vm.figli.map { (it.id ?: "") to it.nome }, filtro, { filtro = it })
                Spacer(Modifier.height(10.dp))
                if (lista.isEmpty()) Pannello { T("Nessuna foto. Condividete i momenti passati con i figli: le vedete tutti e due.", 15.sp, colore = Grigio2) }
            }
        }
        items(lista, key = { it.id ?: it.path }) { f ->
            FotoRemota(vm, f.path, Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).clickable { aperta = f })
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(24.dp)) }
    }
    if (scelte.isNotEmpty()) SchermoNuoveFoto(vm, scelte) { scelte = emptyList() }
    aperta?.let { f ->
        Schermo({ aperta = null }) {
            Testata(f.didascalia.ifBlank { "Foto" }, runCatching { LocalDate.parse(f.data).giornoLungo() }.getOrDefault(""), { aperta = null })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FotoRemota(vm, f.path, Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(20.dp)), ContentScale.Fit)
                T("${vm.nomeFiglio(f.figlioId)} · caricata da ${vm.nome(f.autore)}", 14.sp, colore = Grigio2)
                if (f.autore == vm.me) BottoneChiaro("Elimina", Modifier.fillMaxWidth()) { vm.eliminaFoto(f); aperta = null }
            }
        }
    }
}

@Composable
private fun SchermoNuoveFoto(vm: AppVm, uris: List<Uri>, onChiudi: () -> Unit) {
    val ctx = LocalContext.current
    var didascalia by remember { mutableStateOf("") }
    var fig by remember { mutableStateOf("*") }
    var data by remember { mutableStateOf(LocalDate.now()) }
    Schermo(onChiudi) {
        Testata(if (uris.size == 1) "1 foto" else "${uris.size} foto", "Aggiungi all'album", onChiudi)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                uris.take(4).forEach { u -> AsyncImage(u, null, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop) }
            }
            Campo(didascalia, { didascalia = it }, "Didascalia", suggerimento = "Es. gita al lago")
            T("Chi c'è", 13.sp, FontWeight.ExtraBold, Grigio)
            Scelte(listOf("*" to "Tutti") + vm.figli.map { (it.id ?: "") to it.nome }, fig, { fig = it })
            CampoData(data, "Data") { if (it != null) data = it }
            Bottone(if (vm.occupato) "Carico…" else "Carica", Modifier.fillMaxWidth(), abilitato = !vm.occupato) {
                vm.caricaFoto(ctx, uris, didascalia.trim(), fig.takeIf { it != "*" }, data, onChiudi)
            }
        }
    }
}
