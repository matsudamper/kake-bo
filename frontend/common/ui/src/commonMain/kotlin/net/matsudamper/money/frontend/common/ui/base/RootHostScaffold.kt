package net.matsudamper.money.frontend.common.ui.base

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import net.matsudamper.money.frontend.common.base.nav.EntryDecorator
import net.matsudamper.money.frontend.common.base.nav.NavFrameState
import net.matsudamper.money.frontend.common.base.nav.NavFrameStrategy
import net.matsudamper.money.frontend.common.base.nav.user.IScreenStructure
import net.matsudamper.money.frontend.common.base.nav.user.RootHomeScreenStructure
import net.matsudamper.money.frontend.common.base.nav.user.ScreenNavController
import net.matsudamper.money.frontend.common.base.nav.user.ScreenStructure
import net.matsudamper.money.frontend.common.ui.LocalCustomColors
import net.matsudamper.money.frontend.common.ui.LocalIsLargeScreen
import net.matsudamper.money.frontend.common.ui.generated.resources.Res
import net.matsudamper.money.frontend.common.ui.generated.resources.ic_add
import net.matsudamper.money.frontend.common.ui.generated.resources.ic_home
import net.matsudamper.money.frontend.common.ui.generated.resources.ic_list
import net.matsudamper.money.frontend.common.ui.generated.resources.ic_settings
import net.matsudamper.money.frontend.common.ui.lib.asWindowInsets
import net.matsudamper.money.frontend.common.ui.rememberCustomFontFamily
import org.jetbrains.compose.resources.painterResource

public val LocalRootScaffoldPadding: ProvidableCompositionLocal<PaddingValues> =
    staticCompositionLocalOf { PaddingValues(0.dp) }

/** バーはタブ画面に重ねて描くので、バーの下に画面が潜らないようにタブ画面の外側で空ける領域 */
private val LocalNavigationAreaPadding: ProvidableCompositionLocal<PaddingValues> =
    staticCompositionLocalOf { PaddingValues(0.dp) }

/**
 * BottomBar と NavigationRail を画面の遷移アニメーションの外に置く。
 * タブの切り替えではバーを動かさず、タブ以外の画面との行き来ではバックジェスチャーの進捗に合わせてバーを出し入れする。
 */
@Stable
public class RootTabBarNavigationStrategy(
    private val navController: ScreenNavController,
) {
    private val scrollToTopHandlers = mutableMapOf<String, ScrollToTopHandler>()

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
                        .padding(LocalNavigationAreaPadding.current),
                ) {
                    content()
                }
            }
        } else {
            content()
        }
    }

    public val frameStrategy: NavFrameStrategy = NavFrameStrategy { state, content ->
        val currentScreen = state.currentScreen
        val currentTab = (currentScreen as? ScreenStructure.Root)?.toRootScreenTab()
        val backGesture = state.backGesture
        val backDestinationTab = (backGesture?.destinationScreen as? ScreenStructure.Root)?.toRootScreenTab()

        val lastTab = remember { mutableStateOf(currentTab ?: RootScreenTab.Home) }
        LaunchedEffect(currentTab) {
            if (currentTab != null) {
                lastTab.value = currentTab
            }
        }
        val navigationVisibleFraction = rememberNavigationVisibleFraction(
            currentScreenHasNavigation = currentTab != null,
            backGesture = backGesture,
            backDestinationHasNavigation = backDestinationTab != null,
        )
        RootHostScaffoldContent(
            currentScreen = currentTab ?: backDestinationTab ?: lastTab.value,
            onClickTab = { clickedTab ->
                if (clickedTab == currentTab) {
                    val scrolled = scrollToTopHandlers[currentScreen.sameScreenId]
                        ?.requestScrollToTop() ?: false
                    if (scrolled.not()) {
                        navController.navigate(clickedTab.toHomeScreenStructure())
                    }
                } else {
                    navController.navigate(clickedTab.toHomeScreenStructure())
                }
            },
            navigationVisibleFraction = { navigationVisibleFraction.value },
            windowInsets = WindowInsets.safeDrawing.asPaddingValues(),
            modifier = Modifier.fillMaxSize(),
        ) { rootScreenPadding, navigationAreaPadding ->
            CompositionLocalProvider(
                LocalRootScaffoldPadding provides rootScreenPadding,
                LocalNavigationAreaPadding provides navigationAreaPadding,
            ) {
                content()
            }
        }
    }
}

@Composable
private fun rememberNavigationVisibleFraction(
    currentScreenHasNavigation: Boolean,
    backGesture: NavFrameState.BackGesture?,
    backDestinationHasNavigation: Boolean,
): Animatable<Float, AnimationVector1D> {
    val currentFraction = if (currentScreenHasNavigation) 1f else 0f
    val fraction = remember { Animatable(currentFraction) }
    val gestureFraction = if (backGesture == null) {
        null
    } else {
        val destinationFraction = if (backDestinationHasNavigation) 1f else 0f
        currentFraction + (destinationFraction - currentFraction) * backGesture.progress
    }
    LaunchedEffect(currentFraction, gestureFraction) {
        if (gestureFraction == null) {
            fraction.animateTo(currentFraction)
        } else {
            fraction.snapTo(gestureFraction)
        }
    }
    return fraction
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

private enum class RootHostScaffoldSlot {
    Navigation,
    Content,
}

/**
 * [navigationVisibleFraction] は配置時にだけ読むので、バーの出し入れで再コンポーズも再計測も起きない
 */
@Composable
private fun RootHostScaffoldLayout(
    isLargeScreen: Boolean,
    windowInsets: PaddingValues,
    navigationVisibleFraction: () -> Float,
    navigation: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (rootScreenPadding: PaddingValues, navigationAreaPadding: PaddingValues) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val navigationPlaceables = subcompose(RootHostScaffoldSlot.Navigation, navigation)
            .map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val navigationWidth = navigationPlaceables.maxOfOrNull { it.width } ?: 0
        val navigationHeight = navigationPlaceables.maxOfOrNull { it.height } ?: 0
        val rootScreenPadding: PaddingValues
        val navigationAreaPadding: PaddingValues
        if (isLargeScreen) {
            rootScreenPadding = PaddingValues(
                top = windowInsets.calculateTopPadding(),
                end = windowInsets.calculateEndPadding(layoutDirection),
            )
            navigationAreaPadding = PaddingValues(start = navigationWidth.toDp())
        } else {
            rootScreenPadding = PaddingValues(
                start = windowInsets.calculateStartPadding(layoutDirection),
                top = windowInsets.calculateTopPadding(),
                end = windowInsets.calculateEndPadding(layoutDirection),
            )
            navigationAreaPadding = PaddingValues(bottom = navigationHeight.toDp())
        }
        val contentPlaceables = subcompose(RootHostScaffoldSlot.Content) { content(rootScreenPadding, navigationAreaPadding) }
            .map { it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            contentPlaceables.forEach { it.place(0, 0) }
            val fraction = navigationVisibleFraction()
            if (fraction > 0f) {
                navigationPlaceables.forEach { placeable ->
                    if (isLargeScreen) {
                        placeable.placeRelative(
                            x = -(placeable.width * (1f - fraction)).roundToInt(),
                            y = 0,
                        )
                    } else {
                        placeable.placeRelative(
                            x = 0,
                            y = constraints.maxHeight - (placeable.height * fraction).roundToInt(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RootHostScaffoldContent(
    currentScreen: RootScreenTab,
    onClickTab: (RootScreenTab) -> Unit,
    navigationVisibleFraction: () -> Float,
    windowInsets: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable (rootScreenPadding: PaddingValues, navigationAreaPadding: PaddingValues) -> Unit,
) {
    val isLargeScreen = LocalIsLargeScreen.current
    RootHostScaffoldLayout(
        isLargeScreen = isLargeScreen,
        windowInsets = windowInsets,
        navigationVisibleFraction = navigationVisibleFraction,
        modifier = modifier,
        content = content,
        navigation = {
            if (isLargeScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    NavigationRail(
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        NavigationRailItem(
                            selected = currentScreen == RootScreenTab.Home,
                            onClick = { onClickTab(RootScreenTab.Home) },
                            icon = {
                                Icon(painter = painterResource(Res.drawable.ic_home), contentDescription = null)
                            },
                            label = {
                                Text(
                                    "Home",
                                    fontFamily = rememberCustomFontFamily(),
                                )
                            },
                        )
                        NavigationRailItem(
                            selected = currentScreen == RootScreenTab.List,
                            onClick = { onClickTab(RootScreenTab.List) },
                            icon = {
                                Icon(painter = painterResource(Res.drawable.ic_list), contentDescription = null)
                            },
                            label = {
                                Text(
                                    "一覧",
                                    fontFamily = rememberCustomFontFamily(),
                                )
                            },
                        )
                        NavigationRailItem(
                            selected = currentScreen == RootScreenTab.Add,
                            onClick = { onClickTab(RootScreenTab.Add) },
                            icon = {
                                Icon(painter = painterResource(Res.drawable.ic_add), contentDescription = null)
                            },
                            label = {
                                Text(
                                    "追加",
                                    fontFamily = rememberCustomFontFamily(),
                                )
                            },
                        )
                        NavigationRailItem(
                            selected = currentScreen == RootScreenTab.Settings,
                            onClick = { onClickTab(RootScreenTab.Settings) },
                            icon = {
                                Icon(painter = painterResource(Res.drawable.ic_settings), contentDescription = null)
                            },
                            label = {
                                Text(
                                    "設定",
                                    fontFamily = rememberCustomFontFamily(),
                                )
                            },
                        )
                    }
                    VerticalDivider(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight(),
                        color = LocalCustomColors.current.menuDividerColor,
                    )
                }
            } else {
                NavigationBar(
                    windowInsets = windowInsets.asWindowInsets()
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                ) {
                    NavigationBarItem(
                        selected = currentScreen == RootScreenTab.Home,
                        onClick = { onClickTab(RootScreenTab.Home) },
                        icon = {
                            Icon(painter = painterResource(Res.drawable.ic_home), contentDescription = null)
                        },
                        label = {
                            Text(
                                "Home",
                                fontFamily = rememberCustomFontFamily(),
                            )
                        },
                    )
                    NavigationBarItem(
                        selected = currentScreen == RootScreenTab.List,
                        onClick = { onClickTab(RootScreenTab.List) },
                        icon = {
                            Icon(painter = painterResource(Res.drawable.ic_list), contentDescription = null)
                        },
                        label = {
                            Text(
                                "一覧",
                                fontFamily = rememberCustomFontFamily(),
                            )
                        },
                    )
                    NavigationBarItem(
                        selected = currentScreen == RootScreenTab.Add,
                        onClick = { onClickTab(RootScreenTab.Add) },
                        icon = {
                            Icon(painter = painterResource(Res.drawable.ic_add), contentDescription = null)
                        },
                        label = {
                            Text(
                                "追加",
                                fontFamily = rememberCustomFontFamily(),
                            )
                        },
                    )
                    NavigationBarItem(
                        selected = currentScreen == RootScreenTab.Settings,
                        onClick = { onClickTab(RootScreenTab.Settings) },
                        icon = {
                            Icon(painter = painterResource(Res.drawable.ic_settings), contentDescription = null)
                        },
                        label = {
                            Text(
                                "設定",
                                fontFamily = rememberCustomFontFamily(),
                            )
                        },
                    )
                }
            }
        },
    )
}
