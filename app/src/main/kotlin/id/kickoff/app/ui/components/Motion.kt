package id.kickoff.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import id.kickoff.app.domain.League

/** Peta kode liga ke data liga (untuk memilih logo terang/gelap). */
val LocalLeagues = compositionLocalOf<Map<String, League>> { emptyMap() }

@Composable
fun leagueLogo(code: String, fallback: String?): String? {
    val league = LocalLeagues.current[code]
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) {
        league?.logoDark ?: league?.logo ?: fallback
    } else {
        league?.logo ?: fallback
    }
}

/** Permukaan yang mengecil sedikit dan memantul saat ditekan (gaya expressive). */
@Composable
fun BouncySurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "press",
    )
    Surface(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = shape,
        color = color,
        border = border,
        interactionSource = source,
        content = content,
    )
}

/** Bentuk item dalam daftar bersegmen: ujung atas/bawah membulat besar, bagian tengah kecil. */
@Composable
fun groupShape(index: Int, count: Int): Shape {
    val base = MaterialTheme.shapes.large
    val small = MaterialTheme.shapes.extraSmall.topStart
    val first = index == 0
    val last = index == count - 1
    return base.copy(
        topStart = if (first) base.topStart else small,
        topEnd = if (first) base.topEnd else small,
        bottomStart = if (last) base.bottomStart else small,
        bottomEnd = if (last) base.bottomEnd else small,
    )
}

@Suppress("unused")
private val unusedShape = RoundedCornerShape(0)
