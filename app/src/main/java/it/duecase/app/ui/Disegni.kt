package it.duecase.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** Le due casette: il disegno dell'app. */
@Composable
fun Casette(modifier: Modifier = Modifier, sinistra: Color = Colori.a, destra: Color = Colori.b, conSole: Boolean = true) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val terra = Path().apply {
            moveTo(0f, h * 0.9f)
            quadraticTo(w * 0.32f, h * 0.76f, w * 0.62f, h * 0.86f)
            quadraticTo(w * 0.82f, h * 0.92f, w, h * 0.82f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(terra, Color.Black.copy(alpha = 0.09f))
        if (conSole) drawCircle(Sole, radius = h * 0.11f, center = Offset(w * 0.88f, h * 0.18f))
        val sentiero = Path().apply {
            moveTo(w * 0.28f, h * 0.9f)
            quadraticTo(w * 0.45f, h * 0.8f, w * 0.7f, h * 0.88f)
        }
        drawPath(sentiero, Color.White.copy(alpha = 0.85f), style = Stroke(width = h * 0.025f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(h * 0.01f, h * 0.06f))))
        casa(w * 0.08f, h * 0.88f, w * 0.3f, h * 0.5f, sinistra, Sole)
        casa(w * 0.56f, h * 0.86f, w * 0.34f, h * 0.6f, destra, Fondo)
    }
}

private fun DrawScope.casa(x: Float, base: Float, larg: Float, alt: Float, corpo: Color, finestra: Color) {
    val tetto = alt * 0.42f
    val top = base - alt
    val muro = Path().apply {
        moveTo(x, top + tetto); lineTo(x + larg / 2, top); lineTo(x + larg, top + tetto)
        lineTo(x + larg, base); lineTo(x, base); close()
    }
    drawPath(muro, corpo)
    val tettoP = Path().apply {
        moveTo(x - larg * 0.08f, top + tetto + larg * 0.05f)
        lineTo(x + larg / 2, top - larg * 0.03f)
        lineTo(x + larg * 1.08f, top + tetto + larg * 0.05f)
    }
    drawPath(tettoP, Ink, style = Stroke(width = larg * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawRoundRect(finestra, topLeft = Offset(x + larg * 0.16f, top + tetto + alt * 0.1f), size = Size(larg * 0.24f, larg * 0.24f), cornerRadius = CornerRadius(larg * 0.05f))
    drawRoundRect(Ink.copy(alpha = 0.3f), topLeft = Offset(x + larg * 0.58f, base - alt * 0.42f), size = Size(larg * 0.22f, alt * 0.42f), cornerRadius = CornerRadius(larg * 0.06f))
}
