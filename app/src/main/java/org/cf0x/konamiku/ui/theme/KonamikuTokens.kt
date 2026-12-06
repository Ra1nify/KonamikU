package org.cf0x.konamiku.ui.theme

import androidx.compose.animation.core.DurationBasedAnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing scale aligned to a 4dp rhythm. */
object KonamikuSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val groupItemGap: Dp = 2.dp
    val sectionGap: Dp = 20.dp
    val maxContentWidth: Dp = 840.dp
}

/** Unified shape roles for cards, controls, buttons, and connected list groups. */
@Immutable
data class KonamikuShapeTokens(
    val card: CornerBasedShape,
    val panel: CornerBasedShape,
    val control: CornerBasedShape,
    val button: CornerBasedShape,
    val iconBadge: CornerBasedShape,
    val groupTop: CornerBasedShape,
    val groupMiddle: CornerBasedShape,
    val groupBottom: CornerBasedShape,
    val groupSingle: CornerBasedShape,
    val materialShapes: Shapes
) {
    /** Returns the connected group shape for an item at [index] in a group of [count]. */
    fun groupItem(index: Int, count: Int): CornerBasedShape = when {
        count <= 1 -> groupSingle
        index == 0 -> groupTop
        index == count - 1 -> groupBottom
        else -> groupMiddle
    }
}

/** Motion specs respecting expressive mode and system reduced-motion setting. */
@Immutable
data class KonamikuMotionTokens(
    val isExpressive: Boolean,
    val reduceMotion: Boolean
) {
    fun <T> fast(): FiniteAnimationSpec<T> = when {
        reduceMotion -> tween(0)
        isExpressive -> spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
        else -> tween(140)
    }

    fun <T> medium(): FiniteAnimationSpec<T> = when {
        reduceMotion -> tween(0)
        isExpressive -> spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        else -> tween(220)
    }

    fun <T> slow(): FiniteAnimationSpec<T> = when {
        reduceMotion -> tween(0)
        isExpressive -> spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)
        else -> tween(300)
    }

    fun <T> contentSize(): FiniteAnimationSpec<T> = when {
        reduceMotion -> tween(0)
        isExpressive -> spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
        else -> tween(220)
    }

    /** Duration-based spec required by infiniteRepeatable. */
    fun <T> pulse(): DurationBasedAnimationSpec<T> =
        tween(if (reduceMotion) 0 else if (isExpressive) 850 else 1000)
}

@Immutable
data class KonamikuTokens(
    val shapes: KonamikuShapeTokens,
    val motion: KonamikuMotionTokens,
    val isExpressive: Boolean,
    val reduceMotion: Boolean
)

val LocalKonamikuTokens = staticCompositionLocalOf<KonamikuTokens> {
    error("KonamikuTokens not provided")
}

val LocalExpressiveMode = staticCompositionLocalOf { true }
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Convenience accessor for active theme tokens. */
object AppTokens {
    val shapes: KonamikuShapeTokens
        @Composable @ReadOnlyComposable
        get() = LocalKonamikuTokens.current.shapes

    val motion: KonamikuMotionTokens
        @Composable @ReadOnlyComposable
        get() = LocalKonamikuTokens.current.motion
}

fun buildKonamikuTokens(isExpressive: Boolean, reduceMotion: Boolean): KonamikuTokens {
    val outer = if (isExpressive) 24.dp else 12.dp
    val inner = if (isExpressive) 4.dp else 12.dp
    val controlRadius = if (isExpressive) 16.dp else 12.dp
    val iconRadius = if (isExpressive) 18.dp else 16.dp

    val shapes = KonamikuShapeTokens(
        card = RoundedCornerShape(outer),
        panel = RoundedCornerShape(28.dp),
        control = RoundedCornerShape(controlRadius),
        button = CircleShape,
        iconBadge = RoundedCornerShape(iconRadius),
        groupTop = RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner),
        groupMiddle = RoundedCornerShape(inner),
        groupBottom = RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer),
        groupSingle = RoundedCornerShape(outer),
        materialShapes = Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(if (isExpressive) 24.dp else 16.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
    )

    return KonamikuTokens(
        shapes = shapes,
        motion = KonamikuMotionTokens(isExpressive = isExpressive, reduceMotion = reduceMotion),
        isExpressive = isExpressive,
        reduceMotion = reduceMotion
    )
}
