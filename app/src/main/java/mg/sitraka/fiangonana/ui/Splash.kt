package mg.sitraka.fiangonana.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mg.sitraka.fiangonana.R

/** Splash mihetsika: logo mitsoka, taratra volamena mihodina, ary soratra "AMAF Imamo Tech" */
@Composable
fun AnimatedSplash(onDone: () -> Unit) {
    val scale = remember { Animatable(0.4f) }
    val appear = remember { Animatable(0f) }
    val textA = remember { Animatable(0f) }
    val lineW = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }
    val infinite = rememberInfiniteTransition(label = "rays")
    val angle by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "angle"
    )
    LaunchedEffect(Unit) {
        launch { appear.animateTo(1f, tween(450)) }
        launch { scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 140f)) }
        delay(550)
        launch { lineW.animateTo(1f, tween(600)) }
        textA.animateTo(1f, tween(600))
        delay(900)
        exit.animateTo(0f, tween(450))
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exit.value }
            .background(Brush.verticalGradient(listOf(Pal.Navy, Color(0xFF123BA8), Pal.Royal)))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * 0.44f)
            rotate(angle, c) {
                for (i in 0 until 16) {
                    rotate(i * 22.5f, c) {
                        drawLine(
                            Color(0x33FFD666),
                            Offset(c.x, c.y - 150.dp.toPx()), Offset(c.x, c.y - 360.dp.toPx()),
                            strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round
                        )
                    }
                }
            }
            drawCircle(Color(0x22FFFFFF), 175.dp.toPx(), c)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.app_logo), null,
                Modifier.size(170.dp).graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    alpha = appear.value
                }
            )
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.app_name), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.graphicsLayer {
                    alpha = textA.value
                    translationY = (1f - textA.value) * 40f
                }
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .width((190 * lineW.value).dp)
                    .height(3.dp)
                    .background(Brush.horizontalGradient(listOf(Pal.Gold, Pal.GoldLight, Pal.Gold)))
            )
        }
    }
}
