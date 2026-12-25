package net.matsudamper.money.backend.mail.parser.services

import java.time.LocalDateTime
import net.matsudamper.money.backend.base.element.MoneyUsageServiceType
import net.matsudamper.money.backend.mail.parser.MoneyUsage
import net.matsudamper.money.backend.mail.parser.MoneyUsageServices
import net.matsudamper.money.backend.mail.parser.lib.ParseUtil

internal object EPlusUsageServices : MoneyUsageServices {
    override val displayName: String = MoneyUsageServiceType.EPlus.displayName

    override fun parse(
        subject: String,
        from: String,
        html: String,
        plain: String,
        date: LocalDateTime,
    ): List<MoneyUsage> {
        val forwardedInfo = ParseUtil.parseForwarded(plain)
        val actualSubject = forwardedInfo?.subject ?: subject
        if (
            canHandle(
                from = forwardedInfo?.from ?: from,
                subject = actualSubject,
            ).not()
        ) {
            return listOf()
        }
        val lines = ParseUtil.splitByNewLine(plain)

        val price = if (isApplicationCompletionAndPaymentSubject(actualSubject)) {
            if (lines.none { it.trim() == "※ご指定のクレジットカードで決済を完了しました。" }) {
                return listOf()
            }
            lines.firstOrNull { it.trimStart().startsWith("購入合計") }
                ?.let { ParseUtil.getInt(it) }
                ?: return listOf()
        } else {
            lines.firstOrNull { it.contains("料金合計") }
                ?.let { ParseUtil.getInt(it) }
        }

        val title = "公演名.+?：(.+?)$".toRegex(RegexOption.MULTILINE)
            .find(plain)?.groupValues?.getOrNull(1)
            ?.trim()
        val place = "会場名.+?：(.+?)$".toRegex(RegexOption.MULTILINE)
            .find(plain)?.groupValues?.getOrNull(1)
            ?.trim()

        return listOf(
            MoneyUsage(
                title = title ?: "パースできませんでした",
                price = price,
                description = place.orEmpty(),
                service = MoneyUsageServiceType.EPlus,
                dateTime = forwardedInfo?.date ?: date,
            ),
        )
    }

    private fun canHandle(
        from: String,
        subject: String,
    ): Boolean {
        return from == "info@eplus.co.jp" && (subject.contains("当選") || isApplicationCompletionAndPaymentSubject(subject))
    }

    private fun isApplicationCompletionAndPaymentSubject(subject: String): Boolean {
        return subject.contains("申込み完了・決済に関するご案内")
    }
}
