package net.matsudamper.money.frontend.common.ui.screen.root.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import net.matsudamper.money.frontend.common.ui.AppRoot
import net.matsudamper.money.frontend.common.ui.base.KakeBoTopAppBar
import net.matsudamper.money.frontend.common.ui.base.KakeboScaffoldListener
import net.matsudamper.money.frontend.common.ui.base.LocalScrollToTopHandler
import net.matsudamper.money.frontend.common.ui.base.RootScreenScaffold
import net.matsudamper.money.frontend.common.ui.generated.resources.Res
import net.matsudamper.money.frontend.common.ui.generated.resources.ic_open_in_new
import org.jetbrains.compose.resources.painterResource

public data class RootSettingScreenUiState(
    val kotlinVersion: String,
    val adminMenuVisible: Boolean,
    val kakeboScaffoldListener: KakeboScaffoldListener,
    val event: Event,
) {
    public interface Event {
        public fun onResume()

        public fun onClickImapButton()

        public fun onClickCategoryButton()

        public fun onClickMailFilter()

        public fun onClickGitHub()

        public fun onClickLoginSetting()
        public fun onClickApiSetting()
        public fun onClickTextFieldTest()
        public fun onClickUploadQueueDebug()
        public fun onClickTimezoneSetting()
        public fun onClickAiSetting()
        public fun onClickAdmin()
    }
}

@Composable
public fun SettingRootScreen(
    modifier: Modifier = Modifier,
    uiState: RootSettingScreenUiState,
    windowInsets: PaddingValues,
) {
    LaunchedEffect(Unit) {
        uiState.event.onResume()
    }

    RootScreenScaffold(
        modifier = modifier.fillMaxSize(),
        windowInsets = windowInsets,
        topBar = {
            KakeBoTopAppBar(
                title = {
                    Text(
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            uiState.kakeboScaffoldListener.onClickTitle()
                        },
                        text = "設定",
                    )
                },
                windowInsets = windowInsets,
            )
        },
        content = { contentPadding ->
            SettingScaffold(
                contentPadding = contentPadding,
                modifier = Modifier.fillMaxSize(),
            ) { paddingValues ->
                MainContent(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = paddingValues,
                    uiState = uiState,
                )
            }
        },
    )
}

@Composable
private fun MainContent(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    uiState: RootSettingScreenUiState,
) {
    Box(
        modifier = modifier,
    ) {
        val scrollState = rememberScrollState()
        val coroutineScope = rememberCoroutineScope()
        val scrollToTopHandler = LocalScrollToTopHandler.current
        DisposableEffect(scrollToTopHandler, scrollState) {
            val handler = {
                if (scrollState.value > 0) {
                    coroutineScope.launch { scrollState.animateScrollTo(0) }
                    true
                } else {
                    false
                }
            }
            scrollToTopHandler.register(handler)
            onDispose { scrollToTopHandler.unregister() }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(contentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickImapButton() },
                ) {
                    Text("IMAP接続設定")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickCategoryButton() },
                ) {
                    Text("カテゴリ編集")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickMailFilter() },
                ) {
                    Text("メールフィルター")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickTimezoneSetting() },
                ) {
                    Text("タイムゾーン")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickAiSetting() },
                ) {
                    Text("AI設定")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickLoginSetting() },
                ) {
                    Text("ログイン設定")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickApiSetting() },
                ) {
                    Text("API設定")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickGitHub() },
                    trailingContent = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_open_in_new),
                            contentDescription = "外部アプリで開く",
                        )
                    },
                ) {
                    Text("GitHub")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickTextFieldTest() },
                ) {
                    Text("TextFieldテスト")
                }
                SettingListMenuItemButton(
                    onClick = { uiState.event.onClickUploadQueueDebug() },
                ) {
                    Text("画像アップロードキュー")
                }
                if (uiState.adminMenuVisible) {
                    SettingListMenuItemButton(
                        onClick = { uiState.event.onClickAdmin() },
                    ) {
                        Text("管理画面")
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Kotlin version: ${uiState.kotlinVersion}",
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
@Preview
private fun Preview() {
    AppRoot(isDarkTheme = false) {
        SettingRootScreen(
            uiState = RootSettingScreenUiState(
                kotlinVersion = "preview",
                adminMenuVisible = true,
                kakeboScaffoldListener = object : KakeboScaffoldListener {
                    override fun onClickTitle() {}
                },
                event = object : RootSettingScreenUiState.Event {
                    override fun onResume() {}
                    override fun onClickImapButton() {}
                    override fun onClickCategoryButton() {}
                    override fun onClickMailFilter() {}
                    override fun onClickGitHub() {}
                    override fun onClickLoginSetting() {}
                    override fun onClickApiSetting() {}
                    override fun onClickTextFieldTest() {}
                    override fun onClickUploadQueueDebug() {}
                    override fun onClickTimezoneSetting() {}
                    override fun onClickAiSetting() {}
                    override fun onClickAdmin() {}
                },
            ),
            windowInsets = PaddingValues(),
        )
    }
}
