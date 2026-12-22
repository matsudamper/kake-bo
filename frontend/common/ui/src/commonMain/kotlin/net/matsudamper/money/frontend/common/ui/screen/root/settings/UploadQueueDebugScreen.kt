package net.matsudamper.money.frontend.common.ui.screen.root.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.matsudamper.money.frontend.common.ui.AppRoot
import net.matsudamper.money.frontend.common.ui.base.DropDownMenuButton
import net.matsudamper.money.frontend.common.ui.base.KakeBoTopAppBar
import net.matsudamper.money.frontend.common.ui.base.RootScreenScaffold

@Composable
public fun UploadQueueDebugScreen(
    modifier: Modifier = Modifier,
    uiState: UploadQueueDebugScreenUiState,
    windowInsets: PaddingValues,
) {
    RootScreenScaffold(
        modifier = modifier.fillMaxSize(),
        windowInsets = windowInsets,
        topBar = {
            KakeBoTopAppBar(
                title = { Text("画像アップロードキュー") },
                windowInsets = windowInsets,
            )
        },
        content = { contentPadding ->
            Column(modifier = Modifier.fillMaxSize()) {
                StatusFilterRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    uiState = uiState,
                )
                if (uiState.items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("一致はありません")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = contentPadding,
                    ) {
                        itemsIndexed(
                            items = uiState.items,
                            key = { _, item -> item.id },
                        ) { index, item ->
                            if (index > 0) {
                                HorizontalDivider()
                            }
                            QueueItemRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { uiState.event.onClickItem(item) },
                                item = item,
                            )
                        }
                    }
                }
            }
        },
    )

    val dialogItem = uiState.errorDialogItem
    if (dialogItem != null) {
        ErrorDetailDialog(
            item = dialogItem,
            onDismiss = { uiState.event.onDismissErrorDialog() },
        )
    }

    if (uiState.showClearAllDialog) {
        ClearAllConfirmDialog(
            onConfirm = { uiState.event.onConfirmClearAll() },
            onDismiss = { uiState.event.onDismissClearAllDialog() },
        )
    }
}

@Composable
private fun ClearAllConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("キューをクリア") },
        text = { Text("すべてのアップロードキューを削除します。この操作は元に戻せません。") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("クリア")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },
    )
}

@Composable
private fun ErrorDetailDialog(
    item: UploadQueueDebugScreenUiState.Item,
    onDismiss: () -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    val errorText = buildString {
        if (item.errorMessage != null) {
            appendLine(item.errorMessage)
        }
        if (item.stackTrace != null) {
            appendLine()
            append(item.stackTrace)
        }
    }.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("エラー詳細") },
        text = {
            Text(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                text = errorText.ifEmpty { "エラー情報はありません" },
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(errorText))
                },
            ) {
                Text("コピー")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる")
            }
        },
    )
}

@Composable
private fun StatusFilterRow(
    modifier: Modifier = Modifier,
    uiState: UploadQueueDebugScreenUiState,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            DropDownMenuButton(
                onClick = { uiState.event.onClickStatusFilter() },
            ) {
                Text(
                    text = when (uiState.selectedStatusFilter) {
                        UploadQueueDebugScreenUiState.StatusFilter.All -> "すべて"
                        UploadQueueDebugScreenUiState.StatusFilter.Pending -> "PENDING"
                        UploadQueueDebugScreenUiState.StatusFilter.Uploading -> "UPLOADING"
                        UploadQueueDebugScreenUiState.StatusFilter.Completed -> "COMPLETED"
                        UploadQueueDebugScreenUiState.StatusFilter.Failed -> "FAILED"
                    },
                )
            }
            DropdownMenu(
                expanded = uiState.statusFilterExpanded,
                onDismissRequest = { uiState.event.onDismissStatusFilter() },
            ) {
                UploadQueueDebugScreenUiState.StatusFilter.entries.forEach { filter ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = when (filter) {
                                    UploadQueueDebugScreenUiState.StatusFilter.All -> "すべて"
                                    UploadQueueDebugScreenUiState.StatusFilter.Pending -> "PENDING"
                                    UploadQueueDebugScreenUiState.StatusFilter.Uploading -> "UPLOADING"
                                    UploadQueueDebugScreenUiState.StatusFilter.Completed -> "COMPLETED"
                                    UploadQueueDebugScreenUiState.StatusFilter.Failed -> "FAILED"
                                },
                            )
                        },
                        onClick = { uiState.event.onSelectStatusFilter(filter) },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(onClick = { uiState.event.onClickClearAll() }) {
            Text("クリア")
        }
    }
}

@Composable
private fun QueueItemRow(
    modifier: Modifier = Modifier,
    item: UploadQueueDebugScreenUiState.Item,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(status = item.status)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "moneyUsageId: ${item.moneyUsageId}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "id: ${item.id.take(16)}…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "作成日時: ${item.createdAtLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "epochMillis: ${item.createdAtEpochMillis}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (item.errorMessage != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "error: ${item.errorMessage}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.workManagerId != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "workManagerId: ${item.workManagerId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusBadge(
    modifier: Modifier = Modifier,
    status: UploadQueueDebugScreenUiState.Status,
) {
    val (label, color) = when (status) {
        UploadQueueDebugScreenUiState.Status.Pending -> "PENDING" to MaterialTheme.colorScheme.primary
        UploadQueueDebugScreenUiState.Status.Uploading -> "UPLOADING" to MaterialTheme.colorScheme.tertiary
        UploadQueueDebugScreenUiState.Status.Completed -> "COMPLETED" to MaterialTheme.colorScheme.secondary
        is UploadQueueDebugScreenUiState.Status.Failed -> "FAILED" to MaterialTheme.colorScheme.error
    }
    Text(
        modifier = modifier,
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = color,
    )
}

@Composable
@Preview
private fun UploadQueueDebugPreview() {
    AppRoot {
        UploadQueueDebugScreen(
            uiState = UploadQueueDebugScreenUiState(
                items = listOf(
                    UploadQueueDebugScreenUiState.Item(
                        id = "01234567-89ab-cdef-0123-456789abcdef",
                        moneyUsageId = 42,
                        status = UploadQueueDebugScreenUiState.Status.Failed("ネットワークエラー"),
                        errorMessage = "ネットワークエラー",
                        stackTrace = null,
                        createdAtEpochMillis = 1_728_244_800_123L,
                        createdAtLabel = "2024/10/7(月) 09:00:00.123",
                        workManagerId = "work-001",
                    ),
                    UploadQueueDebugScreenUiState.Item(
                        id = "fedcba98-7654-3210-fedc-ba9876543210",
                        moneyUsageId = 7,
                        status = UploadQueueDebugScreenUiState.Status.Pending,
                        errorMessage = null,
                        stackTrace = null,
                        createdAtEpochMillis = 1_728_244_801_000L,
                        createdAtLabel = "2024/10/7(月) 09:00:01.000",
                        workManagerId = null,
                    ),
                ),
                selectedStatusFilter = UploadQueueDebugScreenUiState.StatusFilter.All,
                statusFilterExpanded = false,
                errorDialogItem = null,
                showClearAllDialog = false,
                event = object : UploadQueueDebugScreenUiState.Event {
                    override fun onClickStatusFilter() {}
                    override fun onDismissStatusFilter() {}
                    override fun onSelectStatusFilter(filter: UploadQueueDebugScreenUiState.StatusFilter) {}
                    override fun onClickItem(item: UploadQueueDebugScreenUiState.Item) {}
                    override fun onDismissErrorDialog() {}
                    override fun onClickClearAll() {}
                    override fun onConfirmClearAll() {}
                    override fun onDismissClearAllDialog() {}
                },
            ),
            windowInsets = PaddingValues(),
        )
    }
}
