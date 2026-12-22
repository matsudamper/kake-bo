package net.matsudamper.money.categoryfilter.matchexpression

/**
 * 優先順位は `!` > `AND` > `OR`
 */
internal object MatchExpressionParser {
    fun parse(source: String, tokens: List<MatchExpressionToken>): MatchExpressionParseResult {
        if (tokens.isEmpty()) {
            return MatchExpressionParseResult.Failure(
                MatchExpressionError(
                    type = MatchExpressionError.Type.Empty,
                    range = source.indices,
                    text = source,
                ),
            )
        }
        return try {
            MatchExpressionParseResult.Success(
                TokenReader(source = source, tokens = tokens).readAll(),
            )
        } catch (e: ParseException) {
            MatchExpressionParseResult.Failure(e.error)
        }
    }

    private class TokenReader(
        private val source: String,
        private val tokens: List<MatchExpressionToken>,
    ) {
        private var position = 0

        fun readAll(): MatchExpression {
            val expression = readOr(nestingDepth = 0)
            val remaining = tokens.getOrNull(position)
            if (remaining != null) {
                throw createException(MatchExpressionError.Type.UnexpectedToken, remaining)
            }
            return expression
        }

        private fun readOr(nestingDepth: Int): MatchExpression {
            val operands = buildList {
                add(readAnd(nestingDepth))
                while (tokens.getOrNull(position) is MatchExpressionToken.Or) {
                    position++
                    add(readAnd(nestingDepth))
                }
            }
            return operands.singleOrNull() ?: MatchExpression.Or(operands)
        }

        private fun readAnd(nestingDepth: Int): MatchExpression {
            val operands = buildList {
                add(readUnary(nestingDepth))
                while (tokens.getOrNull(position) is MatchExpressionToken.And) {
                    position++
                    add(readUnary(nestingDepth))
                }
            }
            return operands.singleOrNull() ?: MatchExpression.And(operands)
        }

        private fun readUnary(nestingDepth: Int): MatchExpression {
            val token = tokens.getOrNull(position)
                ?: throw createException(MatchExpressionError.Type.MissingOperand, tokens.last())
            position++
            return when (token) {
                is MatchExpressionToken.MatcherKey -> MatchExpression.MatcherReference(token.key)
                is MatchExpressionToken.Literal -> MatchExpression.Literal(token.value)
                is MatchExpressionToken.Not -> MatchExpression.Not(readUnary(nextNestingDepth(nestingDepth, token)))
                is MatchExpressionToken.LeftParenthesis -> {
                    val expression = readOr(nextNestingDepth(nestingDepth, token))
                    if (tokens.getOrNull(position) !is MatchExpressionToken.RightParenthesis) {
                        throw createException(MatchExpressionError.Type.MissingClosingParenthesis, token)
                    }
                    position++
                    expression
                }

                is MatchExpressionToken.And,
                is MatchExpressionToken.Or,
                is MatchExpressionToken.RightParenthesis,
                -> throw createException(MatchExpressionError.Type.UnexpectedToken, token)
            }
        }

        private fun nextNestingDepth(nestingDepth: Int, token: MatchExpressionToken): Int {
            if (nestingDepth >= MatchExpressionAnalyzer.MAX_NESTING_DEPTH) {
                throw createException(MatchExpressionError.Type.TooDeepNesting, token)
            }
            return nestingDepth + 1
        }

        private fun createException(type: MatchExpressionError.Type, token: MatchExpressionToken): ParseException {
            return ParseException(
                MatchExpressionError(
                    type = type,
                    range = token.range,
                    text = source.substring(token.range),
                ),
            )
        }
    }

    private class ParseException(val error: MatchExpressionError) : Exception()
}

internal sealed interface MatchExpressionParseResult {
    data class Success(val expression: MatchExpression) : MatchExpressionParseResult

    data class Failure(val error: MatchExpressionError) : MatchExpressionParseResult
}
