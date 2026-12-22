package net.matsudamper.money.categoryfilter.matchexpression

/**
 * [And]と[Or]を二分木にすると、長い式で評価の再帰が深くなりスタックを使い切るため、被演算子をリストで持つ
 */
sealed interface MatchExpression {
    fun evaluate(isMatcherMatched: (matcherKey: String) -> Boolean): Boolean

    data class MatcherReference(val matcherKey: String) : MatchExpression {
        override fun evaluate(isMatcherMatched: (matcherKey: String) -> Boolean): Boolean {
            return isMatcherMatched(matcherKey)
        }
    }

    data class Literal(val value: Boolean) : MatchExpression {
        override fun evaluate(isMatcherMatched: (matcherKey: String) -> Boolean): Boolean {
            return value
        }
    }

    data class Not(val operand: MatchExpression) : MatchExpression {
        override fun evaluate(isMatcherMatched: (matcherKey: String) -> Boolean): Boolean {
            return !operand.evaluate(isMatcherMatched)
        }
    }

    data class And(val operands: List<MatchExpression>) : MatchExpression {
        override fun evaluate(isMatcherMatched: (matcherKey: String) -> Boolean): Boolean {
            return operands.all { it.evaluate(isMatcherMatched) }
        }
    }

    data class Or(val operands: List<MatchExpression>) : MatchExpression {
        override fun evaluate(isMatcherMatched: (matcherKey: String) -> Boolean): Boolean {
            return operands.any { it.evaluate(isMatcherMatched) }
        }
    }
}
