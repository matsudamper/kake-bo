package net.matsudamper.money.frontend.common.ui.screen.root.usage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.matsudamper.money.frontend.common.base.ColorUtil
import net.matsudamper.money.frontend.common.base.ImmutableList
import net.matsudamper.money.frontend.common.base.ImmutableList.Companion.toImmutableList
import net.matsudamper.money.frontend.common.ui.AppRoot
import net.matsudamper.money.frontend.common.ui.LocalIsLargeScreen
import net.matsudamper.money.frontend.common.ui.StickyHeaderState
import net.matsudamper.money.frontend.common.ui.base.KakeBoPullToRefreshBox
import net.matsudamper.money.frontend.common.ui.stickyHeaderScrollable

public data class RootUsageCalendarScreenUiState(
    val event: Event,
    val loadingState: LoadingState,
) {
    @Immutable
    public sealed interface LoadingState {
        public data object Loading : LoadingState

        public data class Loaded(
            val calendarCells: ImmutableList<CalendarCell>,
            val event: LoadedEvent,
        ) : LoadingState
    }

    public sealed interface CalendarCell {
        public data class Day(
            val text: String,
            val isToday: Boolean,
            val items: ImmutableList<CalendarDayItem>,
            val event: DayCellEvent,
        ) : CalendarCell

        public data class DayOfWeek(
            val dayOfWeek: kotlinx.datetime.DayOfWeek,
            val text: String,
        ) : CalendarCell

        public data object Empty : CalendarCell
    }

    public data class CalendarDayItem(
        val title: String,
        val color: Color,
        val event: CalendarDayEvent,
    )

    @Immutable
    public interface DayCellEvent {
        public fun onClick()
    }

    @Immutable
    public interface CalendarDayEvent {
        public fun onClick()
    }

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
        public fun refresh()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun RootUsageCalendarScreen(
    modifier: Modifier = Modifier,
    uiState: RootUsageCalendarScreenUiState,
    stickyHeaderState: StickyHeaderState,
    isCurrentPage: Boolean,
    contentPadding: PaddingValues,
) {
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        uiState.event.onViewInitialized()
    }
    val state = rememberPullToRefreshState()
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    KakeBoPullToRefreshBox(
        isRefreshing = isRefreshing,
        modifier = modifier,
        state = state,
        onRefresh = {
            coroutineScope.launch {
                isRefreshing = true
                uiState.event.refresh()
                delay(1000)
                isRefreshing = false
            }
        },
    ) {
        BoxWithConstraints(modifier) {
            when (uiState.loadingState) {
                is RootUsageCalendarScreenUiState.LoadingState.Loaded -> {
                    var buttonSize: IntSize by remember { mutableStateOf(IntSize.Zero) }
                    val lazyListState = rememberLazyListState()
                    LoadedContent(
                        modifier = Modifier.fillMaxSize(),
                        uiState = uiState.loadingState,
                        state = lazyListState,
                        stickyHeaderState = stickyHeaderState,
                        receivesHeaderScroll = isCurrentPage,
                        contentPadding = PaddingValues(
                            top = 12.dp,
                            bottom = contentPadding.calculateBottomPadding() + with(density) { buttonSize.height.toDp() },
                        ),
                    )
                }

                is RootUsageCalendarScreenUiState.LoadingState.Loading -> {
                    LaunchedEffect(Unit) { isRefreshing = false }
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(contentPadding),
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadedContent(
    modifier: Modifier = Modifier,
    uiState: RootUsageCalendarScreenUiState.LoadingState.Loaded,
    state: LazyListState,
    stickyHeaderState: StickyHeaderState,
    receivesHeaderScroll: Boolean,
    contentPadding: PaddingValues,
) {
    val weeks = remember(uiState.calendarCells) {
        uiState.calendarCells.chunked(DAYS_OF_WEEK)
    }
    LazyColumn(
        modifier = modifier.stickyHeaderScrollable(
            state = stickyHeaderState,
            listState = state,
            receivesHeaderScroll = receivesHeaderScroll,
        ),
        state = state,
        contentPadding = contentPadding,
    ) {
        items(weeks) { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                week.forEach { cell ->
                    val cellModifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                    when (cell) {
                        is RootUsageCalendarScreenUiState.CalendarCell.Day -> {
                            CalendarCell(
                                modifier = cellModifier.heightIn(min = 100.dp),
                                uiState = cell,
                            )
                        }

                        is RootUsageCalendarScreenUiState.CalendarCell.Empty -> {
                            Spacer(cellModifier)
                        }

                        is RootUsageCalendarScreenUiState.CalendarCell.DayOfWeek -> {
                            Text(
                                modifier = cellModifier
                                    .padding(2.dp),
                                text = cell.text,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
                repeat(DAYS_OF_WEEK - week.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private const val DAYS_OF_WEEK = 7

@Composable
private fun CalendarCell(
    modifier: Modifier = Modifier,
    uiState: RootUsageCalendarScreenUiState.CalendarCell.Day,
) {
    val horizontalPadding = if (LocalIsLargeScreen.current) 2.dp else 1.dp
    val todayBackgroundColor = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .clickable { uiState.event.onClick() }
            .padding(vertical = 2.dp),
    ) {
        Text(
            modifier = Modifier
                .padding(vertical = 2.dp)
                .padding(horizontal = horizontalPadding)
                .clip(MaterialTheme.shapes.small)
                .background(
                    if (uiState.isToday) {
                        todayBackgroundColor
                    } else {
                        Color.Transparent
                    },
                )
                .padding(2.dp),
            color = if (uiState.isToday) {
                ColorUtil.contrastTextColor(todayBackgroundColor)
            } else {
                Color.Unspecified
            },
            text = uiState.text,
            style = MaterialTheme.typography.titleSmall,
        )
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .height(1.dp),
        )
        uiState.items.forEach { item ->
            Spacer(Modifier.height(2.dp))
            val textColor = ColorUtil.contrastTextColor(item.color)
            Card(
                modifier = Modifier.padding(horizontal = horizontalPadding),
                colors = CardDefaults.cardColors(
                    containerColor = item.color,
                ),
                shape = MaterialTheme.shapes.extraSmall,
            ) {
                Text(
                    modifier = Modifier.fillMaxWidth()
                        .clickable { item.event.onClick() }
                        .padding(2.dp),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = textColor,
                    text = item.title,
                    style = if (LocalIsLargeScreen.current) {
                        MaterialTheme.typography.bodyMedium
                    } else {
                        MaterialTheme.typography.bodySmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
            }
        }
    }
}

@Composable
@Preview
private fun DarkPreview() {
    Preview(isDarkTheme = true)
}

@Composable
@Preview
private fun LightPreview() {
    Preview(isDarkTheme = false)
}

@Composable
private fun Preview(isDarkTheme: Boolean) {
    val noOpDayCellEvent = object : RootUsageCalendarScreenUiState.DayCellEvent {
        override fun onClick() {}
    }
    val noOpCalendarDayEvent = object : RootUsageCalendarScreenUiState.CalendarDayEvent {
        override fun onClick() {}
    }

    fun dayItem(title: String, color: Color) = RootUsageCalendarScreenUiState.CalendarDayItem(
        title = title,
        color = color,
        event = noOpCalendarDayEvent,
    )

    val dayOfWeeks = listOf(
        kotlinx.datetime.DayOfWeek.SUNDAY to "日",
        kotlinx.datetime.DayOfWeek.MONDAY to "月",
        kotlinx.datetime.DayOfWeek.TUESDAY to "火",
        kotlinx.datetime.DayOfWeek.WEDNESDAY to "水",
        kotlinx.datetime.DayOfWeek.THURSDAY to "木",
        kotlinx.datetime.DayOfWeek.FRIDAY to "金",
        kotlinx.datetime.DayOfWeek.SATURDAY to "土",
    ).map { (dayOfWeek, text) ->
        RootUsageCalendarScreenUiState.CalendarCell.DayOfWeek(
            dayOfWeek = dayOfWeek,
            text = text,
        )
    }
    val itemsPerDay = mapOf(
        1 to listOf(dayItem("Netflix", Color(0xFFE53935))),
        5 to listOf(
            dayItem("Amazon", Color(0xFF1565C0)),
            dayItem("Spotify", Color(0xFF2E7D32)),
        ),
        10 to listOf(dayItem("電気代", Color(0xFFEF6C00))),
        15 to listOf(
            dayItem("家賃", Color(0xFF6A1B9A)),
            dayItem("水道代", Color(0xFF00695C)),
            dayItem("ガス代", Color(0xFFB71C1C)),
        ),
        20 to listOf(dayItem("スーパー", Color(0xFF1B5E20))),
        25 to listOf(dayItem("コンビニ", Color(0xFF4A148C))),
    )
    val days = (1..31).map { day ->
        RootUsageCalendarScreenUiState.CalendarCell.Day(
            text = day.toString(),
            isToday = day == 15,
            items = itemsPerDay[day].orEmpty().toImmutableList(),
            event = noOpDayCellEvent,
        )
    }
    val emptyCells = List(3) { RootUsageCalendarScreenUiState.CalendarCell.Empty }
    val calendarCells = (dayOfWeeks + emptyCells + days).toImmutableList()
    AppRoot(isDarkTheme = isDarkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            RootUsageCalendarScreen(
                contentPadding = PaddingValues(),
                modifier = Modifier.fillMaxSize(),
                uiState = RootUsageCalendarScreenUiState(
                    event = object : RootUsageCalendarScreenUiState.Event {
                        override suspend fun onViewInitialized() {}
                        override fun refresh() {}
                    },
                    loadingState = RootUsageCalendarScreenUiState.LoadingState.Loaded(
                        calendarCells = calendarCells,
                        event = object : RootUsageCalendarScreenUiState.LoadedEvent {
                            override fun loadMore() {}
                        },
                    ),
                ),
                stickyHeaderState = StickyHeaderState(enterAlways = false),
                isCurrentPage = true,
            )
        }
    }
}
