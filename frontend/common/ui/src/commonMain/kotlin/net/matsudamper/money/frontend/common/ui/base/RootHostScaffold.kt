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
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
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

@Stable
internal class NavigationBarAreaState {
    var startPx: Int by mutableIntStateOf(0)
        private set
    var bottomPx: Int by mutableIntStateOf(0)
        private set

    fun update(startPx: Int, bottomPx: Int) {
        this.startPx = startPx
        this.bottomPx = bottomPx
    }
}

internal fun Modifier.navigationBarAreaPadding(navigationBarAreaState: NavigationBarAreaState): Modifier {
    return layout { measurable, constraints ->
        val start = navigationBarAreaState.startPx
        val bottom = navigationBarAreaState.bottomPx
        val placeable = measurable.measure(constraints.offset(horizontal = -start, vertical = -bottom))
        layout(
            width = constraints.constrainWidth(placeable.width + start),
            height = constraints.constrainHeight(placeable.height + bottom),
        ) {
            placeable.placeRelative(start, 0)
        }
    }
}

@Composable
private fun RootHostScaffoldLayout(
    isLargeScreen: Boolean,
    navigationBarAreaState: NavigationBarAreaState,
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
        if (isLargeScreen) {
            navigationBarAreaState.update(startPx = navigationBarWidth, bottomPx = 0)
        } else {
            navigationBarAreaState.update(startPx = 0, bottomPx = navigationBarHeight)
        }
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
    navigationBarAreaState: NavigationBarAreaState,
    navigationBarVisibleFraction: () -> Float,
    windowInsets: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val isLargeScreen = LocalIsLargeScreen.current
    RootHostScaffoldLayout(
        isLargeScreen = isLargeScreen,
        navigationBarAreaState = navigationBarAreaState,
        navigationBarVisibleFraction = navigationBarVisibleFraction,
        modifier = modifier,
        content = {
            val contentSides = if (isLargeScreen) {
                WindowInsetsSides.Top + WindowInsetsSides.End
            } else {
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            }
            content(
                windowInsets.asWindowInsets()
                    .only(contentSides)
                    .asPaddingValues(),
            )
        },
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
    val navigationBarAreaState = remember { NavigationBarAreaState() }
    RootHostScaffoldContent(
        selectedTab = RootScreenTab.List,
        onClickTab = {},
        navigationBarAreaState = navigationBarAreaState,
        navigationBarVisibleFraction = { 1f },
        windowInsets = PaddingValues(0.dp),
        modifier = Modifier.fillMaxSize(),
    ) { rootScreenPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarAreaPadding(navigationBarAreaState)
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
