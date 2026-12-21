package net.matsudamper.money.frontend.common.base.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import net.matsudamper.money.frontend.common.base.nav.user.IScreenStructure

/**
 * contentを必要に応じてBottomBar、NavigationRailと共にレイアウトする
 */
@Immutable
public fun interface NavFrameStrategy {
    /**
     * @param content 画面
     */
    @Composable
    public fun Frame(state: NavFrameState, content: @Composable () -> Unit)
}

@Immutable
public data class NavFrameState(
    val currentScreen: IScreenStructure,
    val backGesture: BackGesture?,
) {
    @Immutable
    public data class BackGesture(
        val destinationScreen: IScreenStructure,
        /** 0 から 1。1 で戻り先の画面に切り替わる */
        val progress: Float,
    )
}
