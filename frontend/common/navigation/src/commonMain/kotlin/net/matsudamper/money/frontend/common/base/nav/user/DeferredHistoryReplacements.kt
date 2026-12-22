package net.matsudamper.money.frontend.common.base.nav.user

internal class DeferredHistoryReplacements {
    private val screensByHistoryIndex = mutableMapOf<Int, IScreenStructure>()

    fun defer(historyIndex: Int, screen: IScreenStructure) {
        screensByHistoryIndex[historyIndex] = screen
    }

    fun take(historyIndex: Int): IScreenStructure? {
        return screensByHistoryIndex.remove(historyIndex)
    }

    fun discardFrom(historyIndex: Int) {
        screensByHistoryIndex.keys.removeAll { it >= historyIndex }
    }
}
