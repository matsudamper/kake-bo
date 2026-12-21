package net.matsudamper.money.frontend.common.ui.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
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
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.tooling.preview.Preview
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

public val LocalRootScaffoldPadding: ProvidableCompositionLocal<PaddingValues> =
    staticCompositionLocalOf { PaddingValues(0.dp) }

private enum class RootHostScaffoldSlot {
    NavigationBar,
    Content,
}

/**
 * [navigationBarVisibleFraction] は配置時にだけ読むので、NavigationBarの出し入れで再コンポーズも再計測も起きない
 */
@Composable
private fun RootHostScaffoldLayout(
    isLargeScreen: Boolean,
    windowInsets: PaddingValues,
    navigationBarVisibleFraction: () -> Float,
    navigationBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (rootScreenPadding: PaddingValues, navigationBarAreaPadding: PaddingValues) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val navigationBarPlaceables = subcompose(RootHostScaffoldSlot.NavigationBar, navigationBar)
            .map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val navigationBarWidth = navigationBarPlaceables.maxOfOrNull { it.width } ?: 0
        val navigationBarHeight = navigationBarPlaceables.maxOfOrNull { it.height } ?: 0
        val rootScreenPadding: PaddingValues
        val navigationBarAreaPadding: PaddingValues
        if (isLargeScreen) {
            rootScreenPadding = PaddingValues(
                top = windowInsets.calculateTopPadding(),
                end = windowInsets.calculateEndPadding(layoutDirection),
            )
            navigationBarAreaPadding = PaddingValues(start = navigationBarWidth.toDp())
        } else {
            rootScreenPadding = PaddingValues(
                start = windowInsets.calculateStartPadding(layoutDirection),
                top = windowInsets.calculateTopPadding(),
                end = windowInsets.calculateEndPadding(layoutDirection),
            )
            navigationBarAreaPadding = PaddingValues(bottom = navigationBarHeight.toDp())
        }
        val contentPlaceables = subcompose(RootHostScaffoldSlot.Content) { content(rootScreenPadding, navigationBarAreaPadding) }
            .map { it.measure(constraints) }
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
    navigationBarVisibleFraction: () -> Float,
    windowInsets: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable (rootScreenPadding: PaddingValues, navigationBarAreaPadding: PaddingValues) -> Unit,
) {
    val isLargeScreen = LocalIsLargeScreen.current
    RootHostScaffoldLayout(
        isLargeScreen = isLargeScreen,
        windowInsets = windowInsets,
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
    RootHostScaffoldContent(
        selectedTab = RootScreenTab.List,
        onClickTab = {},
        navigationBarVisibleFraction = { 1f },
        windowInsets = PaddingValues(0.dp),
        modifier = Modifier.fillMaxSize(),
    ) { rootScreenPadding, navigationBarAreaPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(navigationBarAreaPadding)
                .padding(rootScreenPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Text(
                modifier = Modifier.padding(16.dp),
                text = "タブ画面",
            )
        }
    }
}
