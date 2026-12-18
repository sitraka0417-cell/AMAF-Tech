package mg.sitraka.fiangonana.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mg.sitraka.fiangonana.R

object Pal {
    val Navy = Color(0xFF0B2A78)
    val Royal = Color(0xFF1546C8)
    val Sky = Color(0xFF3E8BFF)
    val Gold = Color(0xFFF2B632)
    val GoldLight = Color(0xFFFFE08A)
}

/** Ny vala ambany miendrika onja (manga + tsipika volamena) */
private fun DrawScope.bottomWave() {
    val w = size.width
    val h = size.height
    val blue = Path().apply {
        moveTo(0f, h * 0.58f)
        cubicTo(w * 0.25f, h * 0.28f, w * 0.60f, h * 0.95f, w, h * 0.46f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(blue, Brush.verticalGradient(listOf(Pal.Royal, Pal.Navy)))
    val gold = Path().apply {
        moveTo(0f, h * 0.52f)
        cubicTo(w * 0.25f, h * 0.22f, w * 0.60f, h * 0.89f, w, h * 0.40f)
    }
    drawPath(gold, Brush.horizontalGradient(listOf(Pal.GoldLight, Pal.Gold, Pal.GoldLight)), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
}

/** Background mpanerana ny pejy rehetra: lanitra mazava + onja any ambany */
@Composable
fun ScreenBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = isDark()
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (dark) listOf(Color(0xFF0A1530), Color(0xFF0C1D45), Color(0xFF081029))
                    else listOf(Color(0xFFD8E8FF), Color(0xFFF2F7FF), Color(0xFFE4EEFF))
                )
            )
    ) {
        Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(96.dp)) { bottomWave() }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

/** Vala ambony: gradient manga + onja volamena */
private fun DrawScope.headerShape() {
    val w = size.width
    val h = size.height
    val body = Path().apply {
        moveTo(0f, 0f); lineTo(w, 0f)
        lineTo(w, h * 0.80f)
        cubicTo(w * 0.72f, h * 1.00f, w * 0.34f, h * 0.60f, 0f, h * 0.90f)
        close()
    }
    drawPath(body, Brush.linearGradient(listOf(Pal.Navy, Pal.Royal, Color(0xFF0E2F8C)), Offset(0f, 0f), Offset(w, h)))
    drawCircle(Color(0x22FFFFFF), radius = h * 0.9f, center = Offset(w * 0.92f, -h * 0.1f))
    val gold = Path().apply {
        moveTo(0f, h * 0.95f)
        cubicTo(w * 0.34f, h * 0.65f, w * 0.72f, h * 1.05f, w, h * 0.85f)
    }
    drawPath(gold, Brush.horizontalGradient(listOf(Pal.Gold, Pal.GoldLight, Pal.Gold)), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
}

@Composable
fun ProTopBar(
    title: String,
    navigation: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Box(Modifier.fillMaxWidth().drawBehind { headerShape() }) {
        Column {
            Row(
                Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navigation()
                Text(
                    title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(start = 6.dp), maxLines = 1
                )
                actions()
            }
            Spacer(Modifier.height(26.dp))
        }
    }
}

@Composable
fun LogoMark(size: Int = 36) {
    Image(painterResource(R.drawable.app_logo), null, Modifier.size(size.dp))
}

@Composable
fun primaryTextColor(): Color = MaterialTheme.colorScheme.onSurface

/** Bandeau miendrika onja (ampiasaina ao amin'ny drawer) */
@Composable
fun WaveHeader(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().drawBehind { headerShape() }) {
        Column {
            content()
            Spacer(Modifier.height(26.dp))
        }
    }
}
