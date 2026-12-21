package net.matsudamper.money.frontend.common.base.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import net.matsudamper.money.frontend.common.base.nav.user.IScreenStructure

/**
 * BottomBar や NavigationRail のように、画面の遷移アニメーションに巻き込みたくない UI を [content] の外側に置く。
 * [content] には画面を切り替える NavDisplay が渡される。
 */
@Immutable
public fun interface NavFrameStrategy {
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
