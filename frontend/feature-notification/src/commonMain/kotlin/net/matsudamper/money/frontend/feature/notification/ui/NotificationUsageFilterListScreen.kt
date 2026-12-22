package net.matsudamper.money.frontend.feature.notification.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.matsudamper.money.frontend.common.base.ImmutableList
import net.matsudamper.money.frontend.common.base.immutableListOf
import net.matsudamper.money.frontend.common.ui.AppRoot
import net.matsudamper.money.frontend.common.ui.base.KakeBoTopAppBar
import net.matsudamper.money.frontend.common.ui.base.KakeboScaffoldListener
import net.matsudamper.money.frontend.common.ui.base.RootScreenScaffold

public data class NotificationUsageFilterListScreenUiState(
    val filters: ImmutableList<FilterItem>,
    val kakeboScaffoldListener: KakeboScaffoldListener,
) {
    public data class FilterItem(
        val title: String,
        val description: String,
        val autoAddEnabled: Boolean,
        val listener: FilterItemListener,
    )

    @Immutable
    public interface FilterItemListener {
        public fun onToggleAutoAdd(value: Boolean)
    }
}

@Composable
public fun NotificationUsageFilterListScreen(
    uiState: NotificationUsageFilterListScreenUiState,
    windowInsets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    RootScreenScaffold(
        modifier = modifier,
        windowInsets = windowInsets,
        topBar = {
            KakeBoTopAppBar(
                title = {
                    Text(
                        modifier = Modifier.clickable { uiState.kakeboScaffoldListener.onClickTitle() },
                        text = "通知フィルター",
                    )
                },
                windowInsets = windowInsets,
            )
        },
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = 16.dp + contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.filters.isEmpty()) {
                item {
                    Text(
                        text = "利用できる通知フィルターはありません。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                items(uiState.filters) { filter ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    modifier = Modifier.weight(1f),
                                    text = filter.title,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "自動追加",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Switch(
                                    checked = filter.autoAddEnabled,
                                    onCheckedChange = { value ->
                                        filter.listener.onToggleAutoAdd(value)
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = filter.description,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun FilterListPreview() {
    AppRoot(isDarkTheme = true) {
        NotificationUsageFilterListScreen(
            uiState = NotificationUsageFilterListScreenUiState(
                filters = immutableListOf(
                    createPreviewFilterItem(
                        title = "ダミー決済サービス",
                        description = "ダミー決済サービスの支払い通知を解析します。",
                        autoAddEnabled = true,
                    ),
                    createPreviewFilterItem(
                        title = "ダミーカード",
                        description = "ダミーカードの利用通知を解析します。",
                        autoAddEnabled = false,
                    ),
                ),
                kakeboScaffoldListener = object : KakeboScaffoldListener {
                    override fun onClickTitle() = Unit
                },
            ),
            windowInsets = PaddingValues(),
        )
    }
}

private fun createPreviewFilterItem(
    title: String,
    description: String,
    autoAddEnabled: Boolean,
): NotificationUsageFilterListScreenUiState.FilterItem {
    return NotificationUsageFilterListScreenUiState.FilterItem(
        title = title,
        description = description,
        autoAddEnabled = autoAddEnabled,
        listener = object : NotificationUsageFilterListScreenUiState.FilterItemListener {
            override fun onToggleAutoAdd(value: Boolean) = Unit
        },
    )
}
