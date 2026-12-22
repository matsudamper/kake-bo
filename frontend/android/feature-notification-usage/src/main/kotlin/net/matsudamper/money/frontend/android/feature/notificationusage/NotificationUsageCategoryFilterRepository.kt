package net.matsudamper.money.frontend.android.feature.notificationusage

import net.matsudamper.money.element.MoneyUsageSubCategoryId
import net.matsudamper.money.frontend.common.usecase.FindNotificationUsageSubCategoryUseCase

internal interface NotificationUsageCategoryFilterRepository {
    suspend fun getMatchingSubCategoryId(title: String, serviceName: String): MoneyUsageSubCategoryId?
}

internal class NotificationUsageCategoryFilterRepositoryImpl(
    private val findSubCategoryUseCase: FindNotificationUsageSubCategoryUseCase,
) : NotificationUsageCategoryFilterRepository {
    override suspend fun getMatchingSubCategoryId(title: String, serviceName: String): MoneyUsageSubCategoryId? {
        return findSubCategoryUseCase.find(title = title, serviceName = serviceName)?.id
    }
}
