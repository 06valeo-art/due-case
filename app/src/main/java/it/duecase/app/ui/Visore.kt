package it.duecase.app.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import it.duecase.app.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** Foto a tutto schermo: si sfoglia con il dito, si ingrandisce con due dita o con un doppio tocco. */
@Composable
fun VisoreFoto(vm: AppVm, foto: List<Foto>, iniziale: Int, onChiudi: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = iniziale.coerceIn(0, (foto.size - 1).coerceAtLeast(0))) { foto.size }
    var lavoro by remember { mutableStateOf(false) }
    var conferma by remember { mutableStateOf(false) }
    val sotto = LocalBarraSotto.current
    Dialog(onDismissRequest = onChiudi, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), key = { foto.getOrNull(it)?.path ?: it }) { i ->
                foto.getOrNull(i)?.let { FotoZoom(vm, it.path) }
            }
            val f = foto.getOrNull(pager.currentPage) ?: return@Box
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Tasto(Icons.Rounded.Close, "Chiudi", onChiudi)
                Spacer(Modifier.weight(1f))
                if (foto.size > 1) T("${pager.currentPage + 1} di ${foto.size}", 14.sp, FontWeight.ExtraBold, Color.White)
                Spacer(Modifier.weight(1f))
                if (lavoro) CircularProgressIndicator(Modifier.size(28.dp), color = Color.White, strokeWidth = 3.dp)
                else {
                    Tasto(Icons.Rounded.Share, "Condividi") {
                        scope.launch { lavoro = true; condividi(ctx, vm, f); lavoro = false }
                    }
                    if (Build.VERSION.SDK_INT >= 29) {
                        Spacer(Modifier.width(8.dp))
                        Tasto(Icons.Rounded.Download, "Salva nella galleria") {
                            scope.launch { lavoro = true; salva(ctx, vm, f); lavoro = false }
                        }
                    }
                }
            }
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f))
                    .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp + sotto),
            ) {
                if (f.didascalia.isNotBlank()) T(f.didascalia, 17.sp, FontWeight.Black, Color.White)
                val data = runCatching { LocalDate.parse(f.data).giornoLungo() }.getOrDefault(f.data)
                T("$data · ${vm.nomeFiglio(f.figlioId)} · caricata da ${vm.nome(f.autore)}", 13.sp, colore = Color.White.copy(alpha = 0.8f))
                if (f.autore == vm.me) {
                    T(
                        if (conferma) "Tocca di nuovo per eliminare" else "Elimina", 14.sp, FontWeight.Black,
                        if (conferma) Sole else Color.White.copy(alpha = 0.85f),
                        Modifier.padding(top = 10.dp).clickable {
                            if (conferma) { vm.eliminaFoto(f); onChiudi() } else conferma = true
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Tasto(icona: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icona, desc, tint = Color.White) }
}

@Composable
private fun FotoZoom(vm: AppVm, path: String) {
    val url by produceState<String?>(null, path) { value = vm.url(path) }
    var scala by remember { mutableFloatStateOf(1f) }
    var spost by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { p ->
                    if (scala > 1f) { scala = 1f; spost = Offset.Zero }
                    else { scala = 2.5f; spost = (Offset(size.width / 2f, size.height / 2f) - p) * 1.5f }
                })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val ev = awaitPointerEvent()
                        val zoom = ev.calculateZoom()
                        val pan = ev.calculatePan()
                        if (zoom != 1f || scala > 1f) {
                            scala = (scala * zoom).coerceIn(1f, 5f)
                            val maxX = size.width * (scala - 1) / 2f
                            val maxY = size.height * (scala - 1) / 2f
                            spost = if (scala == 1f) Offset.Zero else Offset((spost.x + pan.x).coerceIn(-maxX, maxX), (spost.y + pan.y).coerceIn(-maxY, maxY))
                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (ev.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (url == null) CircularProgressIndicator(color = Color.White)
        else AsyncImage(
            url, null,
            Modifier.fillMaxSize().graphicsLayer(scaleX = scala, scaleY = scala, translationX = spost.x, translationY = spost.y),
            contentScale = ContentScale.Fit,
        )
    }
}

private suspend fun condividi(ctx: Context, vm: AppVm, f: Foto) {
    val bytes = vm.scarica(f.path) ?: return
    val file = withContext(Dispatchers.IO) {
        File(ctx.cacheDir, "condivisi").apply { mkdirs() }.let { File(it, "foto-${f.data}.jpg") }.apply { writeBytes(bytes) }
    }
    val uri = FileProvider.getUriForFile(ctx, "it.duecase.app.file", file)
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        if (f.didascalia.isNotBlank()) putExtra(Intent.EXTRA_TEXT, f.didascalia)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(i, "Condividi la foto"))
}

private suspend fun salva(ctx: Context, vm: AppVm, f: Foto) {
    if (Build.VERSION.SDK_INT < 29) return
    val bytes = vm.scarica(f.path) ?: return
    val ok = withContext(Dispatchers.IO) {
        runCatching {
            val v = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "DueCase-${f.data}-${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Due Case")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: error("no")
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        }.isSuccess
    }
    vm.avviso = if (ok) "Foto salvata nella galleria, cartella Due Case." else "Non riesco a salvare la foto."
}
