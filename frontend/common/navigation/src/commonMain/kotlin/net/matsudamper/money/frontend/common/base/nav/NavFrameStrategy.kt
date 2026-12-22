package net.matsudamper.money.frontend.common.base.nav

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import net.matsudamper.money.frontend.common.base.nav.user.IScreenStructure

/**
 * contentを必要に応じてBottomBar、NavigationRailと共にレイアウトする
 */
@Immutable
public fun interface NavFrameStrategy {
    @Composable
    public fun Frame(state: NavFrameState, content: @Composable (PaddingValues) -> Unit)
}

@Immutable
public data class NavFrameState(
    val currentScreen: IScreenStructure,
    val backGesture: BackGesture?,
) {
    @Immutable
    public data class BackGesture(
        val destinationScreen: IScreenStructure,
        val progress: Float,
    )
}
