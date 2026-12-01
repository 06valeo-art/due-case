package it.duecase.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate

@Composable
fun T(
    testo: String, size: TextUnit = 16.sp, peso: FontWeight = FontWeight.Bold, colore: Color = Ink,
    modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, lineHeight: TextUnit = TextUnit.Unspecified,
) = Text(testo, modifier = modifier, fontSize = size, fontWeight = peso, color = colore, fontFamily = Nunito, maxLines = maxLines, lineHeight = lineHeight)

@Composable
fun Titolo(testo: String, modifier: Modifier = Modifier) = T(testo, 26.sp, FontWeight.Black, modifier = modifier)

@Composable
fun Pannello(modifier: Modifier = Modifier, colore: Color = Color.White, bordo: Boolean = true, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colore)
            .then(if (bordo) Modifier.border(1.dp, Bordo, RoundedCornerShape(24.dp)) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun Bottone(testo: String, modifier: Modifier = Modifier, colore: Color = Ink, abilitato: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = abilitato, modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colore, contentColor = Color.White, disabledContainerColor = Bordo2),
    ) { T(testo, 15.sp, FontWeight.Black, Color.White) }
}

@Composable
fun BottoneChiaro(testo: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.heightIn(min = 52.dp), shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.5.dp, Bordo2), colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
    ) { T(testo, 15.sp, FontWeight.Black) }
}

@Composable
fun Campo(
    valore: String, onChange: (String) -> Unit, etichetta: String, modifier: Modifier = Modifier,
    righe: Int = 1, tastiera: KeyboardType = KeyboardType.Text, password: Boolean = false, suggerimento: String = "",
) {
    OutlinedTextField(
        value = valore, onValueChange = onChange, modifier = modifier.fillMaxWidth(),
        label = { Text(etichetta, fontFamily = Nunito) },
        placeholder = if (suggerimento.isNotEmpty()) ({ Text(suggerimento, fontFamily = Nunito, color = Altro) }) else null,
        singleLine = righe == 1, minLines = righe, shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = tastiera),
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Bordo2, focusedBorderColor = Ink, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
    )
}

/** Campo che apre il calendario di sistema. */
@Composable
fun CampoData(data: LocalDate?, etichetta: String, modifier: Modifier = Modifier, onChange: (LocalDate?) -> Unit) {
    val ctx = LocalContext.current
    Selettore(etichetta, data?.let { java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ITALIAN).format(it) } ?: "Scegli", modifier) {
        val d = data ?: LocalDate.now()
        DatePickerDialog(ctx, { _, y, m, g -> onChange(LocalDate.of(y, m + 1, g)) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
    }
}

@Composable
fun CampoOra(ora: String, etichetta: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val ctx = LocalContext.current
    Selettore(etichetta, ora.ifBlank { "--:--" }, modifier) {
        val p = ora.split(":")
        TimePickerDialog(ctx, { _, h, m -> onChange("%02d:%02d".format(h, m)) }, p.getOrNull(0)?.toIntOrNull() ?: 8, p.getOrNull(1)?.toIntOrNull() ?: 0, true).show()
    }
}

@Composable
private fun Selettore(etichetta: String, valore: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier) {
        T(etichetta, 13.sp, FontWeight.ExtraBold, Grigio)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                .border(1.dp, Bordo2, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) { T(valore, 16.sp, FontWeight.ExtraBold) }
    }
}

/** Riga di scelte a pillola. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Scelte(opzioni: List<Pair<String, String>>, scelto: String?, onScelta: (String) -> Unit, colori: (String) -> Color = { Ink }) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        opzioni.forEach { (k, l) ->
            val on = k == scelto
            Box(
                Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp))
                    .background(if (on) colori(k) else Color.White)
                    .border(1.5.dp, if (on) Color.Transparent else Bordo2, RoundedCornerShape(22.dp))
                    .clickable { onScelta(k) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { T(l, 15.sp, FontWeight.Black, if (on) Color.White else Ink) }
        }
    }
}

/** Sfondo di un giorno: tinta unita, strisce per «insieme», tratteggio per «da decidere». */
fun Modifier.sfondoChi(c: String, shape: Shape = RoundedCornerShape(14.dp)): Modifier = this
    .clip(shape)
    .drawBehind {
        when (c) {
            "E" -> {
                drawRect(Colori.a)
                val passo = 12.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(Colori.b, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = passo / 2)
                    x += passo
                }
            }
            "U" -> drawRoundRect(
                Bordo2, style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
            )
            else -> drawRect(coloreChi(c))
        }
    }

@Composable
fun Pallino(c: String, d: Dp = 14.dp) {
    Box(Modifier.size(d).clip(CircleShape).then(if (c == "E") Modifier.sfondoChi("E", CircleShape) else Modifier.background(coloreChi(c))))
}

/** Spazio occupato dai tasti di Android in basso, misurato nella schermata principale. */
val LocalBarraSotto = androidx.compose.runtime.staticCompositionLocalOf { 0.dp }

@Composable
fun Schermo(onChiudi: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val sotto = LocalBarraSotto.current
    Dialog(onDismissRequest = onChiudi, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
        (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)
            ?.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        Surface(Modifier.fillMaxSize(), color = Fondo) {
            Column(Modifier.fillMaxSize().padding(bottom = sotto + 8.dp), content = content)
        }
    }
}

@Composable
fun Testata(titolo: String, sopra: String = "", onIndietro: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(Color.White).border(1.dp, Bordo, CircleShape).clickable(onClick = onIndietro),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro", tint = Ink) }
        Spacer(Modifier.width(12.dp))
        Column {
            if (sopra.isNotEmpty()) T(sopra, 13.sp, FontWeight.ExtraBold, Grigio)
            T(titolo, 22.sp, FontWeight.Black, lineHeight = 26.sp)
        }
    }
}
