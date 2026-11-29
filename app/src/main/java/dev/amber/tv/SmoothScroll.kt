@file:OptIn(ExperimentalFoundationApi::class)

package dev.amber.tv

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Frame-driven, velocity-preserving scroller for the Home panel.
 *
 * Why this is smoother than animateScrollToItem / animateScrollBy:
 *  - Those restart a fresh animation (velocity = 0) on every D-pad press, which is what makes a held
 *    key look like a series of small stutters.
 *  - Here ONE long-lived spring chases a moving target. A new focus change only moves the target;
 *    the current velocity is kept, so rapid presses blend into one continuous glide.
 *  - [dampingRatio] = 1 is critically damped (no bounce at all). Lower values add overshoot, which is
 *    how the "Dock bounce intensity" setting is applied.
 */
@Stable
internal class SmoothListScroller(private val state: LazyListState, private val scope: CoroutineScope) {
    var dampingRatio: Float = 1f
    var stiffness: Float = 420f

    /** True while the list is gliding; used to pause heavy background animation (Ken Burns). */
    val isMoving = mutableStateOf(false)

    /** Scroll velocity normalised to -1..1; drives the subtle "liquid" stretch of items. */
    val stretch = mutableFloatStateOf(0f)

    private var remaining = 0f // px still to travel (positive = towards the end of the list)
    private var velocity = 0f  // px/s
    private var job: Job? = null

    /** Glide so that the item with [key] ends up in the middle of the viewport. */
    fun centerOn(key: Any, fallbackIndex: Int) {
        val info = state.layoutInfo
        val items = info.visibleItemsInfo
        if (items.isEmpty()) return
        val exact = items.firstOrNull { it.key == key }
        val first = items.first()
        val pitch = if (items.size >= 2) (items[1].offset - first.offset).toFloat() else first.size.toFloat()
        val itemCenter = if (exact != null) {
            exact.offset + exact.size / 2f
        } else {
            first.offset + (fallbackIndex - first.index) * pitch + first.size / 2f
        }
        val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
        retarget(itemCenter - viewportCenter)
    }

    /**
     * Gentle follow: leaves the list alone while the focused item stays inside the middle [zone] of the
     * viewport, and only glides by the minimum needed once it drifts outside. Holding a D-pad key
     * therefore produces one continuous glide instead of a series of jumps.
     */
    fun follow(key: Any, fallbackIndex: Int, zone: Float) {
        val info = state.layoutInfo
        val items = info.visibleItemsInfo
        if (items.isEmpty()) return
        val exact = items.firstOrNull { it.key == key }
        val first = items.first()
        val pitch = if (items.size >= 2) (items[1].offset - first.offset).toFloat() else first.size.toFloat()
        val itemCenter = if (exact != null) {
            exact.offset + exact.size / 2f
        } else {
            first.offset + (fallbackIndex - first.index) * pitch + first.size / 2f
        }
        val half = (info.viewportEndOffset - info.viewportStartOffset) / 2f
        val fromCenter = itemCenter - (info.viewportStartOffset + half)
        val limit = half * zone
        if (abs(fromCenter) <= limit) return
        retarget(fromCenter - (if (fromCenter > 0f) limit else -limit))
    }

    private fun retarget(distance: Float) {
        remaining = distance // replace, don't add: the distance is measured from where the list is right now
        if (job?.isActive != true) job = scope.launch { run() }
    }

    private suspend fun run() {
        isMoving.value = true
        try {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0.004f, 0.032f)
                last = now
                val damping = 2f * dampingRatio * sqrt(stiffness)
                velocity += (stiffness * remaining - damping * velocity) * dt
                val move = velocity * dt
                val consumed = state.scrollBy(move)
                remaining -= consumed
                stretch.floatValue = (velocity / 2400f).coerceIn(-1f, 1f)
                if (abs(consumed - move) > 0.5f) break // hit the start or end of the list
                if (abs(remaining) < 0.6f && abs(velocity) < 10f) break
            }
        } finally {
            remaining = 0f
            velocity = 0f
            stretch.floatValue = 0f
            isMoving.value = false
        }
    }
}

/** Disables Compose's automatic "bring focused item into view" so only [SmoothListScroller] moves the list. */
private object NoAutoBringIntoView : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = spring()
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

@Composable
internal fun WithoutAutoBringIntoView(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBringIntoViewSpec provides NoAutoBringIntoView, content = content)
}

/** App-wide: focus-driven scrolling (grids, settings, wallpaper list) uses a quick, critically damped spring. */
private object SmoothBringIntoView : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 520f)
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val trailingEdge = offset + size
        return when {
            offset >= 0f && trailingEdge <= containerSize -> 0f
            offset < 0f && trailingEdge > containerSize -> 0f
            abs(offset) < abs(trailingEdge - containerSize) -> offset
            else -> trailingEdge - containerSize
        }
    }
}

@Composable
internal fun ProvideSmoothFocusScrolling(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBringIntoViewSpec provides SmoothBringIntoView, content = content)
}
