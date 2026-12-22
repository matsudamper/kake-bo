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
    private val deferredHistoryReplacements = DeferredHistoryReplacements()

    override val savedScopeKeys: Set<String>
        get() = backstackEntries.map { it.scopeKey }.toSet()
    override var backstackEntries: List<IScreenStructure> by mutableStateOf(listOf(initial))
        private set
    override val currentBackstackEntry: IScreenStructure?
        get() {
            return backstackEntries.lastOrNull()
        }
    override val canGoBack: Boolean = true
    override val backDestinationEntry: IScreenStructure? = null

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
                deferredHistoryReplacements.take(newIndex)?.let { replaceCurrentHistory(it) }
                navBackstack.handlePopState(delta, currentScreenStructureProvider())
                backstackEntries = navBackstack.entries
            },
        )
    }

    override fun replaceEntryBeforeCurrent(navigation: IScreenStructure) {
        navBackstack.replaceEntryBeforeCurrent(navigation)
        backstackEntries = navBackstack.entries
        // ブラウザの履歴は現在の項目しか書き換えられないため、一つ前の項目に戻ってきたときに書き換える
        if (currentHistoryIndex > 0) {
            deferredHistoryReplacements.defer(historyIndex = currentHistoryIndex - 1, screen = navigation)
        }
    }

    private fun replaceCurrentHistory(screen: IScreenStructure) {
        window.history.replaceState(
            data = createHistoryState(currentHistoryIndex),
            title = screen.direction.title,
            url = screen.createUrl(),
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

    override fun navigate(navigation: IScreenStructure, savedState: Boolean) {
        val result = navBackstack.navigate(navigation)
        backstackEntries = navBackstack.entries
        when (result) {
            is BrowserNavBackstack.NavigationResult.Push -> {
                currentHistoryIndex++
                deferredHistoryReplacements.discardFrom(currentHistoryIndex)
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
        deferredHistoryReplacements.discardFrom(0)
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

private fun createHistoryState(index: Int): JsAny = js("({ index: index })")

private fun readHistoryIndex(state: JsAny?): Int = js("(state != null && typeof state.index === 'number') ? state.index : 0")
