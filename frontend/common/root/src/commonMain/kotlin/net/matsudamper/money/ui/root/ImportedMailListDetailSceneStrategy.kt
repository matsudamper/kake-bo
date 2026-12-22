package net.matsudamper.money.ui.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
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
    override fun SceneStrategyScope<IScreenStructure>.calculateScene(
        entries: List<NavEntry<IScreenStructure>>,
    ): Scene<IScreenStructure>? {
        val detailEntry = entries.lastOrNull() ?: return null
        val listEntry = entries.getOrNull(entries.lastIndex - 1) ?: return null
        if (isImportedMailListDetail(isLargeScreen, listEntry.screenStructure, detailEntry.screenStructure).not()) return null

        return ListDetailScene(
            key = ListDetailSceneKey(listContentKey = listEntry.contentKey),
            listEntry = listEntry,
            detailEntry = detailEntry,
            previousEntries = entries.dropLast(1),
        )
    }

    private val NavEntry<IScreenStructure>.screenStructure: IScreenStructure?
        get() = (contentKey as? ContentKeyWrapper)?.key

    private data class ListDetailSceneKey(
        val listContentKey: Any,
    )

    private class ListDetailScene(
        override val key: Any,
        private val listEntry: NavEntry<IScreenStructure>,
        private val detailEntry: NavEntry<IScreenStructure>,
        override val previousEntries: List<NavEntry<IScreenStructure>>,
    ) : Scene<IScreenStructure> {
        override val entries: List<NavEntry<IScreenStructure>> = listOf(listEntry, detailEntry)

        override val content: @Composable () -> Unit = {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    listEntry.Content()
                }
                VerticalDivider()
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    detailEntry.Content()
                }
            }
        }
    }
}
