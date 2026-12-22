package net.matsudamper.money.frontend.common.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.roundToInt

@Stable
public class StickyHeaderState(
    internal val enterAlways: Boolean,
) {
    internal var headerHeight by mutableStateOf(0)
    internal var scrolled by mutableStateOf(0f)

    /** 表示の切り替え中は前後の一覧が一時的に両方登録されるため、最後に登録されたものを使う */
    private var attachedLists: List<ScrollableState> by mutableStateOf(listOf())

    internal val headerScrollableState: ScrollableState = ScrollableState { delta ->
        val list = attachedLists.lastOrNull()
        val isExpanding = delta > 0
        if (isExpanding && !enterAlways) {
            val listConsumed = scrollList(list, delta)
            listConsumed + scrollHeader(delta - listConsumed)
        } else {
            val headerConsumed = scrollHeader(delta)
            headerConsumed + scrollList(list, delta - headerConsumed)
        }
    }

    internal fun attachList(list: ScrollableState) {
        attachedLists = attachedLists + list
    }

    internal fun detachList(list: ScrollableState) {
        attachedLists = attachedLists - list
    }

    private fun scrollHeader(delta: Float): Float {
        val newScrolled = (scrolled + delta)
            .coerceAtLeast(-headerHeight.toFloat())
            .coerceAtMost(0f)
        val consume = newScrolled - scrolled
        scrolled = newScrolled
        return consume
    }

    /** ヘッダー側は指の移動方向、一覧側は内容の進む方向が正なので符号を反転して渡す */
    private fun scrollList(list: ScrollableState?, delta: Float): Float {
        if (list == null || delta == 0f) return 0f
        return -list.dispatchRawDelta(-delta)
    }
}

@Composable
public fun rememberSaveableStickyHeaderState(enterAlways: Boolean): StickyHeaderState {
    return rememberSaveable(
        enterAlways,
        saver = Saver(
            save = { state -> state.scrolled },
            restore = { scrolled ->
                StickyHeaderState(enterAlways = enterAlways).also { state ->
                    state.scrolled = scrolled
                }
            },
        ),
    ) {
        StickyHeaderState(enterAlways = enterAlways)
    }
}

private class NestedScrollConnectionImpl(
    private val listState: ScrollableState,
    private val stickyHeaderState: StickyHeaderState,
) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val listState = listState
        if (!stickyHeaderState.enterAlways) {
            if (listState.canScrollBackward && available.y > 0) {
                return Offset.Zero
            }
        }

        val newScrolled = (stickyHeaderState.scrolled + available.y)
            .coerceAtLeast(-stickyHeaderState.headerHeight.toFloat())
            .coerceAtMost(0f)
        val consume = newScrolled - stickyHeaderState.scrolled
        stickyHeaderState.scrolled = newScrolled

        return Offset(0f, consume)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        return Velocity.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        return onPreScroll(available, source)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        return Velocity.Zero
    }
}

public fun Modifier.stickyHeader(state: StickyHeaderState): Modifier {
    return this.scrollable(
        state = state.headerScrollableState,
        orientation = Orientation.Vertical,
    ) then StickyHeaderModifierNodeElement(
        scrolled = state.scrolled,
        updateHeight = { height ->
            state.headerHeight = height
        },
    )
}

public fun Modifier.stickyHeaderScrollable(
    listState: ScrollableState,
    state: StickyHeaderState,
    receivesHeaderScroll: Boolean,
): Modifier {
    return this.composed {
        DisposableEffect(listState, state, receivesHeaderScroll) {
            if (receivesHeaderScroll) {
                state.attachList(listState)
            }
            onDispose { state.detachList(listState) }
        }
        nestedScroll(
            remember(listState, state) {
                NestedScrollConnectionImpl(
                    listState = listState,
                    stickyHeaderState = state,
                )
            },
        )
    }
}

internal class StickyHeaderModifierNodeElement(
    internal var scrolled: Float,
    internal var updateHeight: (Int) -> Unit,
) : ModifierNodeElement<StickyHeaderModifierNode>() {
    override fun create(): StickyHeaderModifierNode {
        return StickyHeaderModifierNode(
            scrolled = scrolled,
            updateHeight = updateHeight,
        )
    }

    override fun update(node: StickyHeaderModifierNode) {
        node.scrolled = scrolled
        node.updateHeight = updateHeight
    }

    override fun hashCode(): Int = scrolled.hashCode()

    override fun equals(other: Any?): Boolean {
        if (other !is StickyHeaderModifierNodeElement) return false
        return other.scrolled == scrolled
    }
}

internal class StickyHeaderModifierNode(
    internal var scrolled: Float,
    internal var updateHeight: (Int) -> Unit,
) : LayoutModifierNode, Modifier.Node() {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        updateHeight(placeable.height)
        val containerHeight = (placeable.height + scrolled).roundToInt().coerceAtLeast(0)
        return layout(
            width = placeable.width,
            height = containerHeight,
        ) {
            placeable.place(0, Alignment.Bottom.align(placeable.height, containerHeight))
        }
    }
}
