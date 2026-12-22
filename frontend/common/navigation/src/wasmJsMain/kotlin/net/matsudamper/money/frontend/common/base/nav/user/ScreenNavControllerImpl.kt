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

    /**
     * replaceEntryBeforeCurrent で history.back() を呼んでから popstate が届くまでの間だけ値を持つ。
     * 戻った先の履歴の項目に対応する、バックスタック上の位置。
     * この間に他の操作で履歴を書き換えると、戻った後に書き直す内容と食い違うので、履歴はここからまとめて書き直す。
     */
    private var backstackPositionOfHistoryBeingReturnedTo: Int? = null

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
                val returnedBackstackPosition = backstackPositionOfHistoryBeingReturnedTo
                if (returnedBackstackPosition != null) {
                    backstackPositionOfHistoryBeingReturnedTo = null
                    rewriteHistoryFrom(returnedBackstackPosition)
                } else {
                    navBackstack.handlePopState(delta, currentScreenStructureProvider())
                    backstackEntries = navBackstack.entries
                }
            },
        )
    }

    override fun navigateReplace(navigation: IScreenStructure) {
        navBackstack.navigateReplace(navigation)
        backstackEntries = navBackstack.entries
        if (backstackPositionOfHistoryBeingReturnedTo != null) return
        window.history.replaceState(
            data = createHistoryState(currentHistoryIndex),
            title = navigation.direction.title,
            url = navigation.createUrl(),
        )
    }

    override fun replaceEntryBeforeCurrent(navigation: IScreenStructure) {
        if (backstackEntries.size < 2) return
        navBackstack.replaceEntryBeforeCurrent(navigation)
        backstackEntries = navBackstack.entries

        // ブラウザの履歴は一つ前の項目を直接書き換えられないので、一つ戻ってから書き直す。
        // 一つ前の履歴がこのページのものでないとき（リロード直後など）は、履歴には手を付けない
        if (backstackPositionOfHistoryBeingReturnedTo != null) return
        if (currentHistoryIndex <= 0) return
        backstackPositionOfHistoryBeingReturnedTo = navBackstack.entries.lastIndex - 1
        window.history.back()
    }

    private fun rewriteHistoryFrom(backstackPosition: Int) {
        val entries = navBackstack.entries
        val startPosition = backstackPosition.coerceIn(0, entries.lastIndex)
        val startEntry = entries[startPosition]
        window.history.replaceState(
            data = createHistoryState(currentHistoryIndex),
            title = startEntry.direction.title,
            url = startEntry.createUrl(),
        )
        entries.drop(startPosition + 1).forEach { entry ->
            currentHistoryIndex++
            window.history.pushState(
                data = createHistoryState(currentHistoryIndex),
                title = entry.direction.title,
                url = entry.createUrl(),
            )
        }
    }

    override fun navigate(navigation: IScreenStructure, savedState: Boolean) {
        val result = navBackstack.navigate(navigation)
        backstackEntries = navBackstack.entries
        if (backstackPositionOfHistoryBeingReturnedTo != null) return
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

private fun createHistoryState(index: Int): JsAny = js("({ index: index })")

private fun readHistoryIndex(state: JsAny?): Int = js("(state != null && typeof state.index === 'number') ? state.index : 0")
