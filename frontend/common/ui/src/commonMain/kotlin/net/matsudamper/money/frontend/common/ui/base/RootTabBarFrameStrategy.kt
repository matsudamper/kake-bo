package net.matsudamper.money.frontend.common.ui.base

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.matsudamper.money.frontend.common.base.nav.EntryDecorator
import net.matsudamper.money.frontend.common.base.nav.NavFrameState
import net.matsudamper.money.frontend.common.base.nav.NavFrameStrategy
import net.matsudamper.money.frontend.common.base.nav.user.IScreenStructure
import net.matsudamper.money.frontend.common.base.nav.user.RootHomeScreenStructure
import net.matsudamper.money.frontend.common.base.nav.user.ScreenNavController
import net.matsudamper.money.frontend.common.base.nav.user.ScreenStructure

/** バーはタブ画面に重ねて描くので、バーの下に画面が潜らないようにタブ画面の外側で空ける領域 */
private val LocalTabBarAreaPadding: ProvidableCompositionLocal<PaddingValues> =
    staticCompositionLocalOf { PaddingValues(0.dp) }

/**
 * BottomBar と NavigationRail を画面の遷移アニメーションの外に置く。
 * タブの切り替えではバーを動かさず、タブ以外の画面との行き来ではバックジェスチャーの進捗に合わせてバーを出し入れする。
 */
@Stable
public class RootTabBarFrameStrategy(
    private val navController: ScreenNavController,
) : NavFrameStrategy {
    private val scrollToTopHandlers = mutableMapOf<String, ScrollToTopHandler>()

    /** タブ画面ごとのスクロールTOPの受け口と、バーの下に潜らないための余白を付ける。NavHost に一緒に渡す */
    public val entryDecorator: EntryDecorator = EntryDecorator { structure, content ->
        if (structure is ScreenStructure.Root) {
            val scrollToTopHandler = remember { ScrollToTopHandler() }
            DisposableEffect(structure.sameScreenId, scrollToTopHandler) {
                val sameScreenId = structure.sameScreenId
                scrollToTopHandlers[sameScreenId] = scrollToTopHandler
                onDispose {
                    if (scrollToTopHandlers[sameScreenId] === scrollToTopHandler) {
                        scrollToTopHandlers.remove(sameScreenId)
                    }
                }
            }
            CompositionLocalProvider(LocalScrollToTopHandler provides scrollToTopHandler) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(LocalTabBarAreaPadding.current),
                ) {
                    content()
                }
            }
        } else {
            content()
        }
    }

    @Composable
    override fun Frame(state: NavFrameState, content: @Composable () -> Unit) {
        val currentScreen = state.currentScreen
        val currentTab = (currentScreen as? ScreenStructure.Root)?.toRootScreenTab()
        val backGesture = state.backGesture
        val backDestinationTab = (backGesture?.destinationScreen as? ScreenStructure.Root)?.toRootScreenTab()

        val lastSelectedTab = remember { mutableStateOf(currentTab ?: RootScreenTab.Home) }
        LaunchedEffect(currentTab) {
            if (currentTab != null) {
                lastSelectedTab.value = currentTab
            }
        }
        val tabBarVisibleFraction = rememberTabBarVisibleFraction(
            currentScreenHasTabBar = currentTab != null,
            backGesture = backGesture,
            backDestinationHasTabBar = backDestinationTab != null,
        )
        RootHostScaffoldContent(
            selectedTab = currentTab ?: backDestinationTab ?: lastSelectedTab.value,
            onClickTab = { clickedTab ->
                if (clickedTab == currentTab) {
                    val scrolledToTop = scrollToTopHandlers[currentScreen.sameScreenId]
                        ?.requestScrollToTop() ?: false
                    if (scrolledToTop.not()) {
                        navController.navigate(clickedTab.toHomeScreenStructure())
                    }
                } else {
                    navController.navigate(clickedTab.toHomeScreenStructure())
                }
            },
            tabBarVisibleFraction = { tabBarVisibleFraction.value },
            windowInsets = WindowInsets.safeDrawing.asPaddingValues(),
            modifier = Modifier.fillMaxSize(),
        ) { rootScreenPadding, tabBarAreaPadding ->
            CompositionLocalProvider(
                LocalRootScaffoldPadding provides rootScreenPadding,
                LocalTabBarAreaPadding provides tabBarAreaPadding,
            ) {
                content()
            }
        }
    }
}

@Composable
private fun rememberTabBarVisibleFraction(
    currentScreenHasTabBar: Boolean,
    backGesture: NavFrameState.BackGesture?,
    backDestinationHasTabBar: Boolean,
): Animatable<Float, AnimationVector1D> {
    val currentFraction = if (currentScreenHasTabBar) 1f else 0f
    val visibleFraction = remember { Animatable(currentFraction) }
    val gestureFraction = if (backGesture == null) {
        null
    } else {
        val destinationFraction = if (backDestinationHasTabBar) 1f else 0f
        currentFraction + (destinationFraction - currentFraction) * backGesture.progress
    }
    LaunchedEffect(currentFraction, gestureFraction) {
        if (gestureFraction == null) {
            visibleFraction.animateTo(currentFraction)
        } else {
            visibleFraction.snapTo(gestureFraction)
        }
    }
    return visibleFraction
}

private fun ScreenStructure.Root.toRootScreenTab(): RootScreenTab {
    return when (this) {
        is RootHomeScreenStructure -> RootScreenTab.Home
        is ScreenStructure.Root.Add -> RootScreenTab.Add
        is ScreenStructure.Root.Settings -> RootScreenTab.Settings
        is ScreenStructure.Root.Usage -> RootScreenTab.List
    }
}

private fun RootScreenTab.toHomeScreenStructure(): IScreenStructure {
    return when (this) {
        RootScreenTab.Home -> RootHomeScreenStructure.Home
        RootScreenTab.List -> ScreenStructure.Root.Usage.Calendar()
        RootScreenTab.Add -> ScreenStructure.Root.Add.Root
        RootScreenTab.Settings -> ScreenStructure.Root.Settings.Root
    }
}
