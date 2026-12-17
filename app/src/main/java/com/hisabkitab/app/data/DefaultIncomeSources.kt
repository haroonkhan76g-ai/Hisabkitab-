package com.hisabkitab.app.data

import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.WalletColor

object DefaultIncomeSources {
    val predefined: List<IncomeSourceEntity> = listOf(
        IncomeSourceEntity(
            id = 1L,
            name = "Monthly Salary",
            iconKey = "work",
            color = WalletColor.EMERALD,
            description = "Regular employment paycheck",
            isDefault = true,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        IncomeSourceEntity(
            id = 2L,
            name = "Freelance Client",
            iconKey = "briefcase",
            color = WalletColor.TEAL,
            description = "Client projects, consulting, and contracts",
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        IncomeSourceEntity(
            id = 3L,
            name = "Business Revenue",
            iconKey = "store",
            color = WalletColor.WARM_BRONZE,
            description = "Shop, trading, or business sales",
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        IncomeSourceEntity(
            id = 4L,
            name = "Rental Income",
            iconKey = "home",
            color = WalletColor.SLATE_NAVY,
            description = "Property or asset rental returns",
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        IncomeSourceEntity(
            id = 5L,
            name = "Bank Profit",
            iconKey = "bank",
            color = WalletColor.MINT_JADE,
            description = "Savings account return or dividend",
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        IncomeSourceEntity(
            id = 6L,
            name = "Other Source",
            iconKey = "payments",
            color = WalletColor.CHAMPAGNE_GOLD,
            description = "Gifts, refunds, or miscellaneous inflows",
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        )
    )
}
