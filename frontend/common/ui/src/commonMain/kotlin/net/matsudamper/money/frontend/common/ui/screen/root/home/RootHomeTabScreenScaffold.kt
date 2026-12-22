package net.matsudamper.money.frontend.common.ui.screen.root.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import net.matsudamper.money.frontend.common.ui.base.KakeBoTopAppBar
import net.matsudamper.money.frontend.common.ui.base.KakeboScaffoldListener
import net.matsudamper.money.frontend.common.ui.base.RootScreenScaffold

@Composable
public fun RootHomeTabScreenScaffold(
    kakeboScaffoldListener: KakeboScaffoldListener,
    modifier: Modifier = Modifier,
    menu: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
    windowInsets: PaddingValues,
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    RootScreenScaffold(
        modifier = modifier.fillMaxSize(),
        windowInsets = windowInsets,
        topBar = {
            KakeBoTopAppBar(
                windowInsets = windowInsets,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                kakeboScaffoldListener.onClickTitle()
                            },
                            text = "家計簿",
                        )
                        menu()
                    }
                },
                menu = {
                    actions()
                },
            )
        },
        content = { contentPadding ->
            content(contentPadding)
        },
    )
}
