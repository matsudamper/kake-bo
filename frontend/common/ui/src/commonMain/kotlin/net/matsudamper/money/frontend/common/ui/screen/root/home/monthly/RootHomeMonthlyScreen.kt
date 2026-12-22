package net.matsudamper.money.frontend.common.ui.screen.root.home.monthly

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import coil3.compose.SubcomposeAsyncImage
import net.matsudamper.money.frontend.common.base.ImmutableList
import net.matsudamper.money.frontend.common.base.ImmutableList.Companion.toImmutableList
import net.matsudamper.money.frontend.common.ui.base.KakeBoPullToRefreshBox
import net.matsudamper.money.frontend.common.ui.base.LoadingErrorContent
import net.matsudamper.money.frontend.common.ui.layout.graph.pie.PieChart
import net.matsudamper.money.frontend.common.ui.layout.graph.pie.PieChartItem
import net.matsudamper.money.frontend.common.ui.layout.image.ImageLoadingPlaceholder
import net.matsudamper.money.frontend.common.ui.layout.image.ZoomableImageDialog
import net.matsudamper.money.frontend.common.ui.layout.image.ZoomableImageDialogImages
import net.matsudamper.money.frontend.common.ui.screen.root.home.HomePreviewSurface
import net.matsudamper.money.frontend.common.ui.screen.root.home.SortSection
import net.matsudamper.money.frontend.common.ui.screen.root.home.SortSectionOrder
import net.matsudamper.money.frontend.common.ui.screen.root.home.SortSectionType

public data class RootHomeMonthlyScreenUiState(
    val loadingState: LoadingState,
    val event: Event,
    val currentSortType: SortSectionType,
    val sortOrder: SortSectionOrder,
) {
    public sealed interface LoadingState {
        public data object Loading : LoadingState

        public data object Error : LoadingState

        public data class Loaded(
            val yearMonth: String,
            val totalAmount: String,
            val items: ImmutableList<Item>,
            val pieChartItems: ImmutableList<PieChartItem>,
            val hasMoreItem: Boolean,
            val event: LoadedEvent,
        ) : LoadingState
    }

    public data class ImageItem(
        val thumbnailUrl: String,
        val url: String,
    )

    public data class Item(
        val title: String,
        val amount: String,
        val date: String,
        val category: String,
        val categoryColor: Color,
        val images: ImmutableList<ImageItem>,
        val event: ItemEvent,
    )

    @Immutable
    public interface ItemEvent {
        public fun onClick()
    }

    @Immutable
    public interface LoadedEvent {
        public fun loadMore()
    }

    @Immutable
    public interface Event {
        public suspend fun onViewInitialized()
        public fun onSortTypeChanged(sortType: SortSectionType)
        public fun onSortOrderChanged(order: SortSectionOrder)
        public suspend fun refresh()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun RootHomeMonthlyScreen(
    uiState: RootHomeMonthlyScreenUiState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        uiState.event.onViewInitialized()
    }
    val pullToRefreshState = rememberPullToRefreshState()
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    KakeBoPullToRefreshBox(
        modifier = modifier.fillMaxSize(),
        state = pullToRefreshState,
        isRefreshing = isRefreshing,
        onRefresh = {
            coroutineScope.launch {
                isRefreshing = true
                uiState.event.refresh()
                delay(1000.milliseconds)
                isRefreshing = false
            }
        },
    ) {
        when (val loadingState = uiState.loadingState) {
            is RootHomeMonthlyScreenUiState.LoadingState.Loaded -> {
                LoadedContent(
                    modifier = Modifier.fillMaxSize(),
                    loadingState = loadingState,
                    uiState = uiState,
                    contentPadding = contentPadding,
                )
            }

            RootHomeMonthlyScreenUiState.LoadingState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                ) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }

            RootHomeMonthlyScreenUiState.LoadingState.Error -> {
                LoadingErrorContent(
                    modifier = Modifier.fillMaxWidth().padding(contentPadding),
                    onClickRetry = {
                        // TODO
                    },
                )
            }
        }
    }
}

@Composable
private fun LoadedContent(
    loadingState: RootHomeMonthlyScreenUiState.LoadingState.Loaded,
    uiState: RootHomeMonthlyScreenUiState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val selectedImagesState: MutableState<ZoomableImageDialogImages?> = remember { mutableStateOf(null) }
    val selectedImages = selectedImagesState.value
    if (selectedImages != null) {
        ZoomableImageDialog(
            images = selectedImages,
            onDismissRequest = { selectedImagesState.value = null },
        )
    }

    BoxWithConstraints(
        modifier = modifier,
    ) {
        val lazyListState = rememberLazyListState()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState,
            contentPadding = PaddingValues(
                bottom = 8.dp + contentPadding.calculateBottomPadding(),
                top = 8.dp,
                start = 8.dp,
                end = 8.dp,
            ),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = loadingState.yearMonth,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = loadingState.totalAmount,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            item {
                if (loadingState.pieChartItems.isNotEmpty()) {
                    PieChart(
                        items = loadingState.pieChartItems,
                        title = "カテゴリ別支出",
                        modifier = Modifier.fillMaxWidth()
                            .padding(16.dp),
                    )
                }
            }
            item {
                SortSection(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    onSortTypeChanged = { type ->
                        uiState.event.onSortTypeChanged(type)
                    },
                    currentSortType = uiState.currentSortType,
                    onSortOrderChanged = { order ->
                        uiState.event.onSortOrderChanged(order)
                    },
                    sortOrderType = uiState.sortOrder,
                )
            }
            items(loadingState.items) { item ->
                Card(
                    modifier = Modifier.padding(vertical = 2.dp),
                    onClick = {
                        item.event.onClick()
                    },
                ) {
                    ProvideTextStyle(
                        MaterialTheme.typography.bodyMedium,
                    ) {
                        val padding = 12.dp
                        Column(
                            modifier = Modifier,
                        ) {
                            Spacer(modifier = Modifier.height(padding))
                            Column(
                                modifier = Modifier.padding(horizontal = padding),
                            ) {
                                Text(
                                    text = item.date,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row {
                                    Text(
                                        modifier = Modifier.weight(1f),
                                        text = item.title,
                                        maxLines = 3,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.Bottom)
                                            .height(IntrinsicSize.Max),
                                        horizontalAlignment = Alignment.End,
                                    ) {
                                        if (item.category.isNotEmpty()) {
                                            Text(
                                                modifier = Modifier
                                                    .background(
                                                        color = item.categoryColor,
                                                        shape = RoundedCornerShape(4.dp),
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                                text = item.category,
                                                maxLines = 1,
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                        Text(
                                            modifier = Modifier
                                                .requiredWidthIn(min = 60.dp),
                                            maxLines = 1,
                                            text = item.amount,
                                            textAlign = TextAlign.End,
                                        )
                                    }
                                }
                            }
                            if (item.images.isNotEmpty()) {
                                val imageRowScrollConnection = remember {
                                    object : NestedScrollConnection {
                                        override fun onPostScroll(
                                            consumed: Offset,
                                            available: Offset,
                                            source: NestedScrollSource,
                                        ): Offset = available.copy(y = 0f)
                                    }
                                }
                                LazyRow(
                                    modifier = Modifier.nestedScroll(imageRowScrollConnection),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(padding),
                                ) {
                                    itemsIndexed(item.images) { index, image ->
                                        SubcomposeAsyncImage(
                                            model = image.thumbnailUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(80.dp)
                                                .clickable {
                                                    selectedImagesState.value = ZoomableImageDialogImages(
                                                        imageUrls = item.images.map { it.url }.toImmutableList(),
                                                        initialIndex = index,
                                                    )
                                                },
                                            loading = { ImageLoadingPlaceholder() },
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.height(padding))
                            }
                        }
                    }
                }
            }
            if (loadingState.hasMoreItem) {
                item {
                    LaunchedEffect(Unit) {
                        loadingState.event.loadMore()
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth()
                            .padding(vertical = 16.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }
    }
}

@Composable
@Preview
private fun RootHomeMonthlyScreenPreview() {
    RootHomeMonthlyScreenPreviewContent(isDarkTheme = false)
}

@Composable
@Preview
private fun RootHomeMonthlyScreenDarkPreview() {
    RootHomeMonthlyScreenPreviewContent(isDarkTheme = true)
}

@Composable
private fun RootHomeMonthlyScreenPreviewContent(isDarkTheme: Boolean) {
    val noOpItemEvent = object : RootHomeMonthlyScreenUiState.ItemEvent {
        override fun onClick() {}
    }
    HomePreviewSurface(isDarkTheme = isDarkTheme) {
        RootHomeMonthlyScreen(
            modifier = Modifier.fillMaxSize(),
            uiState = RootHomeMonthlyScreenUiState(
                loadingState = RootHomeMonthlyScreenUiState.LoadingState.Loaded(
                    yearMonth = "2026年2月",
                    totalAmount = "¥128,450",
                    items = listOf(
                        RootHomeMonthlyScreenUiState.Item(
                            title = "Amazon.co.jp",
                            amount = "¥3,280",
                            date = "2026/02/25",
                            category = "ショッピング",
                            categoryColor = Color(0xFFE65100),
                            images = listOf<RootHomeMonthlyScreenUiState.ImageItem>().toImmutableList(),
                            event = noOpItemEvent,
                        ),
                        RootHomeMonthlyScreenUiState.Item(
                            title = "スーパーマーケット",
                            amount = "¥5,430",
                            date = "2026/02/24",
                            category = "食費",
                            categoryColor = Color(0xFF558B2F),
                            images = listOf<RootHomeMonthlyScreenUiState.ImageItem>().toImmutableList(),
                            event = noOpItemEvent,
                        ),
                        RootHomeMonthlyScreenUiState.Item(
                            title = "電気料金",
                            amount = "¥8,200",
                            date = "2026/02/20",
                            category = "光熱費",
                            categoryColor = Color(0xFF1565C0),
                            images = listOf<RootHomeMonthlyScreenUiState.ImageItem>().toImmutableList(),
                            event = noOpItemEvent,
                        ),
                    ).toImmutableList(),
                    pieChartItems = listOf(
                        PieChartItem(color = Color(0xFF558B2F), title = "食費", value = 45000),
                        PieChartItem(color = Color(0xFF1565C0), title = "光熱費", value = 25000),
                        PieChartItem(color = Color(0xFFE65100), title = "ショッピング", value = 32000),
                    ).toImmutableList(),
                    hasMoreItem = false,
                    event = object : RootHomeMonthlyScreenUiState.LoadedEvent {
                        override fun loadMore() {}
                    },
                ),
                event = object : RootHomeMonthlyScreenUiState.Event {
                    override suspend fun onViewInitialized() {}
                    override fun onSortTypeChanged(sortType: SortSectionType) {}
                    override fun onSortOrderChanged(order: SortSectionOrder) {}
                    override suspend fun refresh() {}
                },
                currentSortType = SortSectionType.Date,
                sortOrder = SortSectionOrder.Descending,
            ),
            contentPadding = PaddingValues(),
        )
    }
}
