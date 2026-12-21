package net.matsudamper.money.frontend.common.ui.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import net.matsudamper.money.frontend.common.ui.AppRoot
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

@Stable
internal class RootScaffoldPaddingState : PaddingValues {
    private var windowInsets: PaddingValues by mutableStateOf(PaddingValues(0.dp))
    private var navigationBarStart: Dp by mutableStateOf(0.dp)
    private var navigationBarBottom: Dp by mutableStateOf(0.dp)

    fun update(
        windowInsets: PaddingValues,
        navigationBarStart: Dp,
        navigationBarBottom: Dp,
    ) {
        this.windowInsets = windowInsets
        this.navigationBarStart = navigationBarStart
        this.navigationBarBottom = navigationBarBottom
    }

    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp {
        val navigationBarLeft = if (layoutDirection == LayoutDirection.Ltr) navigationBarStart else 0.dp
        return windowInsets.calculateLeftPadding(layoutDirection) + navigationBarLeft
    }

    override fun calculateTopPadding(): Dp = windowInsets.calculateTopPadding()

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp {
        val navigationBarRight = if (layoutDirection == LayoutDirection.Rtl) navigationBarStart else 0.dp
        return windowInsets.calculateRightPadding(layoutDirection) + navigationBarRight
    }

    override fun calculateBottomPadding(): Dp = windowInsets.calculateBottomPadding() + navigationBarBottom
}

@Composable
private fun RootHostScaffoldLayout(
    isLargeScreen: Boolean,
    windowInsets: PaddingValues,
    rootScaffoldPaddingState: RootScaffoldPaddingState,
    navigationBarVisibleFraction: () -> Float,
    navigationBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(navigationBar, content),
        modifier = modifier,
    ) { (navigationBarMeasurables, contentMeasurables), constraints ->
        val navigationBarPlaceables = navigationBarMeasurables
            .map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val navigationBarWidth = navigationBarPlaceables.maxOfOrNull { it.width } ?: 0
        val navigationBarHeight = navigationBarPlaceables.maxOfOrNull { it.height } ?: 0
        rootScaffoldPaddingState.update(
            windowInsets = windowInsets,
            navigationBarStart = if (isLargeScreen) navigationBarWidth.toDp() else 0.dp,
            navigationBarBottom = if (isLargeScreen) 0.dp else navigationBarHeight.toDp(),
        )
        val contentPlaceables = contentMeasurables.map { it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            contentPlaceables.forEach { it.place(0, 0) }
            val visibleFraction = navigationBarVisibleFraction()
            if (visibleFraction > 0f) {
                navigationBarPlaceables.forEach { placeable ->
                    if (isLargeScreen) {
                        placeable.placeRelative(
                            x = -(placeable.width * (1f - visibleFraction)).roundToInt(),
                            y = 0,
                        )
                    } else {
                        placeable.placeRelative(
                            x = 0,
                            y = constraints.maxHeight - (placeable.height * visibleFraction).roundToInt(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RootHostScaffoldContent(
    selectedTab: RootScreenTab,
    onClickTab: (RootScreenTab) -> Unit,
    rootScaffoldPaddingState: RootScaffoldPaddingState,
    navigationBarVisibleFraction: () -> Float,
    windowInsets: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isLargeScreen = LocalIsLargeScreen.current
    val contentSides = if (isLargeScreen) {
        WindowInsetsSides.Top + WindowInsetsSides.End
    } else {
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    }
    RootHostScaffoldLayout(
        isLargeScreen = isLargeScreen,
        windowInsets = windowInsets.asWindowInsets()
            .only(contentSides)
            .asPaddingValues(),
        rootScaffoldPaddingState = rootScaffoldPaddingState,
        navigationBarVisibleFraction = navigationBarVisibleFraction,
        modifier = modifier,
        content = content,
        navigationBar = {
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
                            selected = selectedTab == RootScreenTab.Home,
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
                            selected = selectedTab == RootScreenTab.List,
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
                            selected = selectedTab == RootScreenTab.Add,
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
                            selected = selectedTab == RootScreenTab.Settings,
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
                        selected = selectedTab == RootScreenTab.Home,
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
                        selected = selectedTab == RootScreenTab.List,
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
                        selected = selectedTab == RootScreenTab.Add,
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
                        selected = selectedTab == RootScreenTab.Settings,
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

@Preview
@Composable
private fun RootHostScaffoldBottomBarPreview() {
    AppRoot(isDarkTheme = true) {
        CompositionLocalProvider(LocalIsLargeScreen provides false) {
            RootHostScaffoldPreviewContent()
        }
    }
}

@Preview
@Composable
private fun RootHostScaffoldNavigationRailPreview() {
    AppRoot(isDarkTheme = true) {
        CompositionLocalProvider(LocalIsLargeScreen provides true) {
            RootHostScaffoldPreviewContent()
        }
    }
}

@Composable
private fun RootHostScaffoldPreviewContent() {
    val rootScaffoldPaddingState = remember { RootScaffoldPaddingState() }
    RootHostScaffoldContent(
        selectedTab = RootScreenTab.List,
        onClickTab = {},
        rootScaffoldPaddingState = rootScaffoldPaddingState,
        navigationBarVisibleFraction = { 1f },
        windowInsets = PaddingValues(0.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(rootScaffoldPaddingState)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Text(
                modifier = Modifier.padding(16.dp),
                text = "タブ画面",
            )
        }
    }
}
