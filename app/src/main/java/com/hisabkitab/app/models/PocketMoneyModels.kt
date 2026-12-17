package com.hisabkitab.app.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PocketMoneySubWalletIcon(val label: String) {
    WALLET("Wallet"),
    DAILY("Daily"),
    FOOD("Food"),
    SHOPPING("Shopping"),
    TRANSPORT("Transport"),
    PERSONAL("Personal"),
    COFFEE("Refreshments"),
    BOOK("Education"),
    STAR("Custom")
}

enum class PocketMoneyActivityType(val label: String) {
    ALLOCATION("Allocation"),
    INCOME_ALLOCATION("Income Allocation"),
    ALLOCATION_REVERSAL("Allocation Reversal"),
    TRANSFER_MAIN_TO_SUB("Main to Sub-Wallet"),
    TRANSFER_SUB_TO_SUB("Sub-Wallet Transfer"),
    TRANSFER_SUB_TO_MAIN("Sub-Wallet to Main"),
    SPENDING("Pocket Money Spending"),
    RETURN_MAIN_TO_AVAILABLE("Return to Available"),
    RETURN_SUB_TO_MAIN("Return to Main"),
    RETURN_SUB_TO_AVAILABLE("Return to Available")
}

enum class PocketMoneyAllocationMode(val label: String) {
    AUTOMATIC("Automatic"),
    CONFIRMATION("Confirmation")
}

enum class PocketMoneyCalculationMethod(val label: String) {
    FIXED_AMOUNT("Fixed Amount"),
    PERCENTAGE("Percentage")
}

enum class PocketMoneyTargetScope(val label: String) {
    MAIN("Main Pocket Money"),
    SUB_WALLET("Specific Sub-Wallet")
}

@Entity(tableName = "pocket_money_account")
data class PocketMoneyAccountEntity(
    @PrimaryKey val id: Long = SINGLETON_ID,
    val mainBalanceRupees: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 1L
    }
}

@Entity(
    tableName = "pocket_money_sub_wallets",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["isActive"])
    ]
)
data class PocketMoneySubWalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isDefault: Boolean = false,
    val defaultKey: String? = null,
    val balanceRupees: Long = 0L,
    val icon: PocketMoneySubWalletIcon = PocketMoneySubWalletIcon.WALLET,
    val color: WalletColor = WalletColor.EMERALD,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pocket_money_settings",
    foreignKeys = [
        ForeignKey(
            entity = PocketMoneySubWalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["defaultSubWalletId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["defaultSubWalletId"])
    ]
)
data class PocketMoneySettingsEntity(
    @PrimaryKey val id: Long = SINGLETON_ID,
    val autoAllocationEnabled: Boolean = false,
    val allocationMode: PocketMoneyAllocationMode = PocketMoneyAllocationMode.CONFIRMATION,
    val calculationMethod: PocketMoneyCalculationMethod = PocketMoneyCalculationMethod.PERCENTAGE,
    val fixedAmountRupees: Long = 500L,
    val percentage: Int = 5,
    val defaultTargetScope: PocketMoneyTargetScope = PocketMoneyTargetScope.MAIN,
    val defaultSubWalletId: Long? = null,
    val preferredLanguage: ReportLanguage = ReportLanguage.ENGLISH,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 1L
    }
}

@Entity(
    tableName = "pocket_money_activities",
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceWalletId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PocketMoneySubWalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["subWalletId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = PocketMoneySubWalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetSubWalletId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceTransactionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["activityType"]),
        Index(value = ["activityDateMillis"]),
        Index(value = ["sourceWalletId"]),
        Index(value = ["subWalletId"]),
        Index(value = ["targetSubWalletId"]),
        Index(value = ["categoryId"]),
        Index(value = ["sourceTransactionId"])
    ]
)
data class PocketMoneyActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activityType: PocketMoneyActivityType,
    val amountRupees: Long,
    val sourceWalletId: Long? = null,
    val sourceWalletName: String? = null,
    val subWalletId: Long? = null,
    val subWalletName: String? = null,
    val targetSubWalletId: Long? = null,
    val targetSubWalletName: String? = null,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val sourceTransactionId: Long? = null,
    val activityDateMillis: Long,
    val description: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

object DefaultPocketMoneySubWallets {
    val predefined: List<PocketMoneySubWalletEntity> = listOf(
        PocketMoneySubWalletEntity(
            id = 1L,
            name = "Daily Spending",
            isDefault = true,
            defaultKey = "DAILY_SPENDING",
            balanceRupees = 0L,
            icon = PocketMoneySubWalletIcon.DAILY,
            color = WalletColor.EMERALD,
            isActive = true,
            sortOrder = 1,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        PocketMoneySubWalletEntity(
            id = 2L,
            name = "Food",
            isDefault = true,
            defaultKey = "FOOD",
            balanceRupees = 0L,
            icon = PocketMoneySubWalletIcon.FOOD,
            color = WalletColor.TEAL,
            isActive = true,
            sortOrder = 2,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        PocketMoneySubWalletEntity(
            id = 3L,
            name = "Shopping",
            isDefault = true,
            defaultKey = "SHOPPING",
            balanceRupees = 0L,
            icon = PocketMoneySubWalletIcon.SHOPPING,
            color = WalletColor.CRIMSON_ROSE,
            isActive = true,
            sortOrder = 3,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        PocketMoneySubWalletEntity(
            id = 4L,
            name = "Transport",
            isDefault = true,
            defaultKey = "TRANSPORT",
            balanceRupees = 0L,
            icon = PocketMoneySubWalletIcon.TRANSPORT,
            color = WalletColor.SLATE_NAVY,
            isActive = true,
            sortOrder = 4,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        ),
        PocketMoneySubWalletEntity(
            id = 5L,
            name = "Personal Use",
            isDefault = true,
            defaultKey = "PERSONAL_USE",
            balanceRupees = 0L,
            icon = PocketMoneySubWalletIcon.PERSONAL,
            color = WalletColor.CHAMPAGNE_GOLD,
            isActive = true,
            sortOrder = 5,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        )
    )
}
