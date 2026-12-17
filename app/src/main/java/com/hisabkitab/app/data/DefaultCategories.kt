package com.hisabkitab.app.data

import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor

object DefaultCategories {
    val predefined: List<CategoryEntity> = listOf(
        // Predefined Income Categories (IDs 1..5 preserved)
        CategoryEntity(
            id = 1L,
            name = "Salary",
            type = TransactionType.INCOME,
            iconKey = "work",
            color = WalletColor.EMERALD,
            isDefault = true,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 2L,
            name = "Business & Freelance",
            type = TransactionType.INCOME,
            iconKey = "briefcase",
            color = WalletColor.TEAL,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 3L,
            name = "Bonus & Commission",
            type = TransactionType.INCOME,
            iconKey = "trending_up",
            color = WalletColor.CHAMPAGNE_GOLD,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 4L,
            name = "Profit & Returns",
            type = TransactionType.INCOME,
            iconKey = "savings",
            color = WalletColor.MINT_JADE,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 5L,
            name = "Other Income",
            type = TransactionType.INCOME,
            iconKey = "payments",
            color = WalletColor.SLATE_NAVY,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 15L,
            name = "Investments",
            type = TransactionType.INCOME,
            iconKey = "trending_up",
            color = WalletColor.WARM_BRONZE,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 16L,
            name = "Gifts",
            type = TransactionType.INCOME,
            iconKey = "gift",
            color = WalletColor.CHAMPAGNE_GOLD,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),

        // Predefined Expense Categories (IDs 6..14 preserved)
        CategoryEntity(
            id = 6L,
            name = "Food & Groceries",
            type = TransactionType.EXPENSE,
            iconKey = "groceries",
            color = WalletColor.EMERALD,
            isDefault = true,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 7L,
            name = "Utilities & Bills",
            type = TransactionType.EXPENSE,
            iconKey = "bills",
            color = WalletColor.WARM_BRONZE,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 8L,
            name = "Transport & Fuel",
            type = TransactionType.EXPENSE,
            iconKey = "transport",
            color = WalletColor.SLATE_NAVY,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 9L,
            name = "Rent & Housing",
            type = TransactionType.EXPENSE,
            iconKey = "home",
            color = WalletColor.TEAL,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 10L,
            name = "Healthcare & Pharmacy",
            type = TransactionType.EXPENSE,
            iconKey = "health",
            color = WalletColor.CRIMSON_ROSE,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 11L,
            name = "Shopping & Clothing",
            type = TransactionType.EXPENSE,
            iconKey = "shopping",
            color = WalletColor.CHAMPAGNE_GOLD,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 12L,
            name = "Education",
            type = TransactionType.EXPENSE,
            iconKey = "education",
            color = WalletColor.SLATE_NAVY,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 13L,
            name = "Dining & Tea",
            type = TransactionType.EXPENSE,
            iconKey = "dining",
            color = WalletColor.WARM_BRONZE,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 14L,
            name = "Other Expense",
            type = TransactionType.EXPENSE,
            iconKey = "category",
            color = WalletColor.MINT_JADE,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 17L,
            name = "Entertainment",
            type = TransactionType.EXPENSE,
            iconKey = "entertainment",
            color = WalletColor.CRIMSON_ROSE,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        CategoryEntity(
            id = 18L,
            name = "Personal Care",
            type = TransactionType.EXPENSE,
            iconKey = "personal_care",
            color = WalletColor.MINT_JADE,
            isDefault = false,
            isPredefined = true,
            isActive = true,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        )
    )
}

