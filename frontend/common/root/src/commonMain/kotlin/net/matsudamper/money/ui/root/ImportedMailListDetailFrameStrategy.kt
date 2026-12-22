package net.matsudamper.money.ui.root

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import net.matsudamper.money.frontend.common.base.nav.NavFrameState
import net.matsudamper.money.frontend.common.base.nav.NavFrameStrategy
import net.matsudamper.money.frontend.common.base.nav.user.IScreenStructure
import net.matsudamper.money.frontend.common.base.nav.user.ScreenNavController

@Stable
internal class ImportedMailListDetailFrameStrategy(
    private val isLargeScreen: Boolean,
    private val navController: ScreenNavController,
    private val baseFrameStrategy: NavFrameStrategy,
) : NavFrameStrategy {
    @Composable
    override fun Frame(state: NavFrameState, content: @Composable (PaddingValues) -> Unit) {
        baseFrameStrategy.Frame(
            state = NavFrameState(
                currentScreen = listBesideDetailOrSelf(state.currentScreen),
                backGesture = state.backGesture?.let { backGesture ->
                    backGesture.copy(destinationScreen = listBesideDetailOrSelf(backGesture.destinationScreen))
                },
            ),
            content = content,
        )
    }

    private fun listBesideDetailOrSelf(screen: IScreenStructure): IScreenStructure {
        val backStack = navController.backstackEntries
        val previousScreen = backStack.getOrNull(backStack.lastIndexOf(screen) - 1)
        return if (previousScreen != null && isImportedMailListDetail(isLargeScreen, previousScreen, screen)) {
            previousScreen
        } else {
            screen
        }
    }
}
