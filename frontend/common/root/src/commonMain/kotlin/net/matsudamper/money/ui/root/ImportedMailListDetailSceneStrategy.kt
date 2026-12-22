package net.matsudamper.money.ui.root

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import kotlin.math.roundToInt
import net.matsudamper.money.frontend.common.base.nav.ContentKeyWrapper
import net.matsudamper.money.frontend.common.base.nav.user.IScreenStructure
import net.matsudamper.money.frontend.common.base.nav.user.ScreenStructure

internal fun isImportedMailListDetail(
    isLargeScreen: Boolean,
    previousScreen: IScreenStructure?,
    currentScreen: IScreenStructure?,
): Boolean {
    return isLargeScreen &&
        previousScreen is ScreenStructure.Root.Add.Imported &&
        currentScreen is ScreenStructure.ImportedMail
}

internal class ImportedMailListDetailSceneStrategy(
    private val isLargeScreen: Boolean,
) : SceneStrategy<IScreenStructure> {
    private val listDetailVisibility = ListDetailVisibility()

    override fun SceneStrategyScope<IScreenStructure>.calculateScene(
        entries: List<NavEntry<IScreenStructure>>,
    ): Scene<IScreenStructure>? {
        val currentEntry = entries.lastOrNull() ?: return null
        val previousEntry = entries.getOrNull(entries.lastIndex - 1)
        return when {
            previousEntry != null &&
                isImportedMailListDetail(isLargeScreen, previousEntry.screenStructure, currentEntry.screenStructure) -> {
                ListDetailScene(
                    listEntry = previousEntry,
                    detailEntry = currentEntry,
                    previousEntries = entries.dropLast(1),
                    listDetailVisibility = listDetailVisibility,
                )
            }

            isLargeScreen && currentEntry.screenStructure is ScreenStructure.Root.Add.Imported -> {
                ListScene(
                    listEntry = currentEntry,
                    previousEntries = entries.dropLast(1),
                    listDetailVisibility = listDetailVisibility,
                )
            }

            else -> null
        }
    }

    private val NavEntry<IScreenStructure>.screenStructure: IScreenStructure?
        get() = (contentKey as? ContentKeyWrapper)?.key
}

private class ListDetailVisibility {
    var isVisible: Boolean = false
}

private data class ListScene(
    private val listEntry: NavEntry<IScreenStructure>,
    override val previousEntries: List<NavEntry<IScreenStructure>>,
    private val listDetailVisibility: ListDetailVisibility,
) : Scene<IScreenStructure> {
    override val key: Any = listEntry.contentKey
    override val entries: List<NavEntry<IScreenStructure>> = listOf(listEntry)

    override val content: @Composable () -> Unit = {
        val expandsFromListDetail = remember { listDetailVisibility.isVisible }
        val widthFraction by LocalNavAnimatedContentScope.current.transition.animateFloat(
            transitionSpec = { listExpandAnimationSpec() },
            label = "ListWidthFraction",
        ) { state ->
            if (state == EnterExitState.PreEnter && expandsFromListDetail) LIST_PANE_WIDTH_FRACTION else 1f
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth(widthFraction).fillMaxHeight()) {
                listEntry.Content()
            }
        }
    }
}

private data class ListDetailScene(
    private val listEntry: NavEntry<IScreenStructure>,
    private val detailEntry: NavEntry<IScreenStructure>,
    override val previousEntries: List<NavEntry<IScreenStructure>>,
    private val listDetailVisibility: ListDetailVisibility,
) : Scene<IScreenStructure> {
    override val key: Any = listEntry.contentKey
    override val entries: List<NavEntry<IScreenStructure>> = listOf(listEntry, detailEntry)

    override val metadata: Map<String, Any> =
        NavDisplay.popTransitionSpec {
            if (targetState is ListScene) pushDetailOut() else null
        } + NavDisplay.predictivePopTransitionSpec {
            if (targetState is ListScene) pushDetailOut() else null
        }

    override val content: @Composable () -> Unit = {
        DisposableEffect(listDetailVisibility) {
            listDetailVisibility.isVisible = true
            onDispose { listDetailVisibility.isVisible = false }
        }
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(LIST_PANE_WIDTH_FRACTION).fillMaxHeight()) {
                listEntry.Content()
            }
            VerticalDivider()
            Box(modifier = Modifier.weight(1f - LIST_PANE_WIDTH_FRACTION).fillMaxHeight()) {
                detailEntry.Content()
            }
        }
    }

    private fun pushDetailOut(): ContentTransform {
        return EnterTransition.None togetherWith slideOutHorizontally(
            animationSpec = listExpandAnimationSpec(),
            targetOffsetX = { sceneWidth -> (sceneWidth * (1f - LIST_PANE_WIDTH_FRACTION)).roundToInt() },
        )
    }
}

private const val LIST_PANE_WIDTH_FRACTION = 0.5f

private fun <T> listExpandAnimationSpec(): FiniteAnimationSpec<T> = tween(durationMillis = 300)
