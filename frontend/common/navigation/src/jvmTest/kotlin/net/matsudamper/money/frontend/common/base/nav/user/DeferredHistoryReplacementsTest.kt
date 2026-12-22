package net.matsudamper.money.frontend.common.base.nav.user

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

public class DeferredHistoryReplacementsTest : DescribeSpec(
    {
        val oldList = ScreenStructure.Root.Add.Imported(isLinked = null, text = "old")
        val newList = ScreenStructure.Root.Add.Imported(isLinked = null, text = "new")

        describe("take") {
            it("最後に指定した画面を一度だけ返す") {
                val replacements = DeferredHistoryReplacements()
                replacements.defer(historyIndex = 2, screen = oldList)
                replacements.defer(historyIndex = 2, screen = newList)

                replacements.take(historyIndex = 1) shouldBe null
                replacements.take(historyIndex = 2) shouldBe newList
                replacements.take(historyIndex = 2) shouldBe null
            }
        }

        describe("discardFrom") {
            it("指定した位置以降だけを破棄する") {
                val replacements = DeferredHistoryReplacements()
                replacements.defer(historyIndex = 1, screen = oldList)
                replacements.defer(historyIndex = 2, screen = newList)
                replacements.defer(historyIndex = 3, screen = newList)
                replacements.discardFrom(historyIndex = 2)

                replacements.take(historyIndex = 1) shouldBe oldList
                replacements.take(historyIndex = 2) shouldBe null
                replacements.take(historyIndex = 3) shouldBe null
            }
        }
    },
)
