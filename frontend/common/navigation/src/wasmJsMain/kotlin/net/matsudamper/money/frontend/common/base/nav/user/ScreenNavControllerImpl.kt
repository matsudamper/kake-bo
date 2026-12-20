package net.matsudamper.money.frontend.common.base.nav.user

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.browser.window
import org.w3c.dom.PopStateEvent

@Stable
internal class ScreenNavControllerImpl(
    private val initial: IScreenStructure,
    private val currentScreenStructureProvider: () -> IScreenStructure,
) : ScreenNavController {
    private val navBackstack = BrowserNavBackstack(initial)
    private var currentHistoryIndex = 0
    private var pendingHistoryReplaceBeforeCurrent: PendingHistoryReplaceBeforeCurrent? = null

    override val savedScopeKeys: Set<String>
        get() = backstackEntries.map { it.scopeKey }.toSet()
    override var backstackEntries: List<IScreenStructure> by mutableStateOf(listOf(initial))
        private set
    override val currentBackstackEntry: IScreenStructure?
        get() {
            return backstackEntries.lastOrNull()
        }
    override val canGoBack: Boolean = true

    init {
        window.history.replaceState(
            data = createHistoryState(0),
            title = "",
            url = window.location.href,
        )
        navBackstack.addScreen(currentScreenStructureProvider())
        backstackEntries = navBackstack.entries

        window.addEventListener(
            "popstate",
            callback = { event ->
                val popStateEvent = event.unsafeCast<PopStateEvent>()
                val newIndex = readHistoryIndex(popStateEvent.state)
                val delta = newIndex - currentHistoryIndex
                currentHistoryIndex = newIndex
                val pendingReplace = pendingHistoryReplaceBeforeCurrent
                if (pendingReplace != null) {
                    pendingHistoryReplaceBeforeCurrent = null
                    restoreCurrentAfterReplacingPrevious(pendingReplace)
                } else {
                    navBackstack.handlePopState(delta, currentScreenStructureProvider())
                    backstackEntries = navBackstack.entries
                }
            },
        )
    }

    override fun navigateReplace(navigation: IScreenStructure) {
        val url = navigation.createUrl()
        window.history.replaceState(
            data = createHistoryState(currentHistoryIndex),
            title = navigation.direction.title,
            url = url,
        )
        navBackstack.navigateReplace(navigation)
        backstackEntries = navBackstack.entries
    }

    override fun replaceEntryBeforeCurrent(navigation: IScreenStructure) {
        val current = currentBackstackEntry ?: return
        if (backstackEntries.size < 2) return
        navBackstack.replaceEntryBeforeCurrent(navigation)
        backstackEntries = navBackstack.entries

        // ブラウザの履歴は一つ前の項目を直接書き換えられないので、一つ戻ってから URL を置き換え、現在の画面を積み直す。
        // 一つ前の履歴がこのページのものでないとき（リロード直後など）は、履歴には手を付けない
        if (currentHistoryIndex <= 0) return
        pendingHistoryReplaceBeforeCurrent = PendingHistoryReplaceBeforeCurrent(
            replacement = navigation,
            current = current,
        )
        window.history.back()
    }

    private fun restoreCurrentAfterReplacingPrevious(pendingReplace: PendingHistoryReplaceBeforeCurrent) {
        window.history.replaceState(
            data = createHistoryState(currentHistoryIndex),
            title = pendingReplace.replacement.direction.title,
            url = pendingReplace.replacement.createUrl(),
        )
        currentHistoryIndex++
        window.history.pushState(
            data = createHistoryState(currentHistoryIndex),
            title = pendingReplace.current.direction.title,
            url = pendingReplace.current.createUrl(),
        )
    }

    override fun navigate(navigation: IScreenStructure, savedState: Boolean) {
        val result = navBackstack.navigate(navigation)
        backstackEntries = navBackstack.entries
        when (result) {
            is BrowserNavBackstack.NavigationResult.Push -> {
                currentHistoryIndex++
                window.history.pushState(
                    data = createHistoryState(currentHistoryIndex),
                    title = result.screen.direction.title,
                    url = result.screen.createUrl(),
                )
            }
            is BrowserNavBackstack.NavigationResult.Replace -> {
                window.history.replaceState(
                    data = createHistoryState(currentHistoryIndex),
                    title = result.screen.direction.title,
                    url = result.screen.createUrl(),
                )
            }
        }
    }

    override fun navigateToHome() {
        val steps = navBackstack.stepsToHome()
        if (steps < 0) {
            window.history.go(steps)
        }
    }

    override fun navigateToLogin() {
        navBackstack.navigateToLogin(ScreenStructure.Login)
        backstackEntries = navBackstack.entries
        currentHistoryIndex = 0
        window.history.replaceState(
            data = createHistoryState(0),
            title = ScreenStructure.Login.direction.title,
            url = ScreenStructure.Login.createUrl(),
        )
    }

    override fun back() {
        window.history.back()
    }
}

private class PendingHistoryReplaceBeforeCurrent(
    val replacement: IScreenStructure,
    val current: IScreenStructure,
)

private fun createHistoryState(index: Int): JsAny = js("({ index: index })")

private fun readHistoryIndex(state: JsAny?): Int = js("(state != null && typeof state.index === 'number') ? state.index : 0")
