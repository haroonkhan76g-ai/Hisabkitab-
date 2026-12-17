package com.hisabkitab.app.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.data.DefaultIncomeSources
import com.hisabkitab.app.database.dao.BudgetDao
import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.IncomeSourceDao
import com.hisabkitab.app.database.dao.PocketMoneyDao
import com.hisabkitab.app.database.dao.RecurringDao
import com.hisabkitab.app.database.dao.ReportDao
import com.hisabkitab.app.database.dao.SavingsDao
import com.hisabkitab.app.database.dao.SavingsGoalDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetExpenseAssignmentEntity
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.DefaultPocketMoneySubWallets
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.RecurringTransactionEntity
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.WalletEntity

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        IncomeSourceEntity::class,
        WalletEntity::class,
        BudgetEntity::class,
        BudgetPeriodEntity::class,
        BudgetSettingsEntity::class,
        BudgetAlertLogEntity::class,
        BudgetExpenseAssignmentEntity::class,
        SavingsGoalEntity::class,
        SavingsSettingsEntity::class,
        SavingsActivityEntity::class,
        SavedReportConfigurationEntity::class,
        GeneratedReportHistoryEntity::class,
        ReportPreferencesEntity::class,
        PocketMoneyAccountEntity::class,
        PocketMoneySubWalletEntity::class,
        PocketMoneySettingsEntity::class,
        PocketMoneyActivityEntity::class,
        RecurringTransactionEntity::class,
        RecurringExecutionEntity::class,
        RecurringSettingsEntity::class
    ],
    version = 9,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class HisabKitabDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun incomeSourceDao(): IncomeSourceDao
    abstract fun walletDao(): WalletDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun savingsDao(): SavingsDao
    abstract fun reportDao(): ReportDao
    abstract fun pocketMoneyDao(): PocketMoneyDao
    abstract fun recurringDao(): RecurringDao

    companion object {
        private const val DATABASE_NAME = "hisabkitab_ledger.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wallets_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        walletType TEXT NOT NULL DEFAULT 'CUSTOM_WALLET',
                        openingBalanceMinor INTEGER NOT NULL DEFAULT 0,
                        balanceMinor INTEGER NOT NULL DEFAULT 0,
                        icon TEXT NOT NULL DEFAULT 'WALLET',
                        color TEXT NOT NULL DEFAULT 'EMERALD',
                        createdAtMillis INTEGER NOT NULL,
                        isActive INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO wallets_new (id, name, walletType, openingBalanceMinor, balanceMinor, icon, color, createdAtMillis, isActive)
                    SELECT id, name, 'CUSTOM_WALLET', balanceMinor, balanceMinor, 'WALLET', 'EMERALD', createdAtMillis, 1
                    FROM wallets
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE wallets")
                db.execSQL("ALTER TABLE wallets_new RENAME TO wallets")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                createCategoriesTableAndSeed(db)

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transactions_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        type TEXT NOT NULL,
                        amountRupees INTEGER NOT NULL,
                        walletId INTEGER NOT NULL,
                        categoryId INTEGER,
                        categoryName TEXT NOT NULL,
                        transactionDateMillis INTEGER NOT NULL,
                        description TEXT,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0,
                        deletedAtMillis INTEGER,
                        FOREIGN KEY(walletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO transactions_new (
                        id, type, amountRupees, walletId, categoryId, categoryName,
                        transactionDateMillis, description, createdAtMillis, updatedAtMillis,
                        isDeleted, deletedAtMillis
                    )
                    SELECT
                        t.id,
                        CASE WHEN t.type = 'INCOME' THEN 'INCOME' ELSE 'EXPENSE' END,
                        CASE WHEN (t.amountMinor / 100) > 0 THEN (t.amountMinor / 100) ELSE 1 END,
                        t.walletId,
                        NULL,
                        t.category,
                        t.timestampMillis,
                        NULLIF(TRIM(t.note), ''),
                        t.timestampMillis,
                        t.timestampMillis,
                        0,
                        NULL
                    FROM transactions t
                    WHERE EXISTS (SELECT 1 FROM wallets w WHERE w.id = t.walletId)
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE transactions")
                db.execSQL("ALTER TABLE transactions_new RENAME TO transactions")

                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_walletId ON transactions(walletId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_categoryId ON transactions(categoryId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_transactionDateMillis ON transactions(transactionDateMillis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_type ON transactions(type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_isDeleted ON transactions(isDeleted)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS savings_goals_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        targetAmountRupees INTEGER NOT NULL,
                        savedAmountRupees INTEGER NOT NULL DEFAULT 0,
                        deadlineMillis INTEGER,
                        icon TEXT NOT NULL DEFAULT 'SAVINGS',
                        color TEXT NOT NULL DEFAULT 'EMERALD',
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        status TEXT NOT NULL DEFAULT 'ACTIVE',
                        description TEXT
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO savings_goals_new (
                        id, name, targetAmountRupees, savedAmountRupees, deadlineMillis,
                        icon, color, createdAtMillis, updatedAtMillis, status, description
                    )
                    SELECT
                        id,
                        title,
                        CASE WHEN (targetMinor / 100) > 0 THEN (targetMinor / 100) ELSE 1 END,
                        CASE WHEN (savedMinor / 100) >= 0 THEN (savedMinor / 100) ELSE 0 END,
                        targetDateMillis,
                        'SAVINGS',
                        'EMERALD',
                        createdAtMillis,
                        createdAtMillis,
                        'ACTIVE',
                        NULL
                    FROM savings_goals
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE savings_goals")
                db.execSQL("ALTER TABLE savings_goals_new RENAME TO savings_goals")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_goals_status ON savings_goals(status)")

                createSavingsSettingsAndActivitiesTables(db)
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS budgets_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        budgetType TEXT NOT NULL,
                        amountRupees INTEGER NOT NULL,
                        periodType TEXT NOT NULL,
                        startDateMillis INTEGER NOT NULL,
                        endDateMillis INTEGER,
                        categoryIdsCsv TEXT NOT NULL,
                        excludedWalletIdsCsv TEXT NOT NULL,
                        rolloverMode TEXT NOT NULL,
                        overlapMode TEXT NOT NULL,
                        useFinancialYearForYearly INTEGER NOT NULL,
                        priorityOrder INTEGER NOT NULL,
                        icon TEXT NOT NULL,
                        color TEXT NOT NULL,
                        description TEXT,
                        status TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO budgets_new (
                        id, name, budgetType, amountRupees, periodType, startDateMillis,
                        endDateMillis, categoryIdsCsv, excludedWalletIdsCsv, rolloverMode,
                        overlapMode, useFinancialYearForYearly, priorityOrder, icon, color,
                        description, status, createdAtMillis, updatedAtMillis
                    )
                    SELECT
                        b.id,
                        b.category,
                        CASE
                            WHEN LOWER(TRIM(b.category)) LIKE '%overall%' THEN 'OVERALL'
                            ELSE 'CATEGORY'
                        END,
                        CASE
                            WHEN (b.limitMinor / 100) > 0 THEN (b.limitMinor / 100)
                            ELSE 1
                        END,
                        CASE
                            WHEN UPPER(b.periodLabel) LIKE '%DAILY%' THEN 'DAILY'
                            WHEN UPPER(b.periodLabel) LIKE '%WEEKLY%' THEN 'WEEKLY'
                            WHEN UPPER(b.periodLabel) LIKE '%YEAR%' THEN 'YEARLY'
                            ELSE 'MONTHLY'
                        END,
                        b.createdAtMillis,
                        NULL,
                        COALESCE(
                            (SELECT CAST(c.id AS TEXT)
                             FROM categories c
                             WHERE LOWER(c.name) = LOWER(b.category) AND c.type = 'EXPENSE'
                             LIMIT 1),
                            ''
                        ),
                        '',
                        'RESET',
                        'COUNT_EVERY_MATCHING',
                        1,
                        0,
                        'PIE_CHART',
                        'EMERALD',
                        NULL,
                        'ACTIVE',
                        b.createdAtMillis,
                        b.createdAtMillis
                    FROM budgets b
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE budgets")
                db.execSQL("ALTER TABLE budgets_new RENAME TO budgets")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_status ON budgets(status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_budgetType ON budgets(budgetType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_budgets_periodType ON budgets(periodType)")

                createBudgetSupportTables(db)
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                createReportTables(db)
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                createPocketMoneyTablesAndSeed(db)
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                createRecurringTablesAndSeed(db, includeIncomeSourceColumns = false)
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, "categories", "color")) {
                    db.execSQL("ALTER TABLE categories ADD COLUMN color TEXT NOT NULL DEFAULT 'EMERALD'")
                }
                if (!hasColumn(db, "categories", "isPredefined")) {
                    db.execSQL("ALTER TABLE categories ADD COLUMN isPredefined INTEGER NOT NULL DEFAULT 0")
                }
                if (!hasColumn(db, "categories", "isActive")) {
                    db.execSQL("ALTER TABLE categories ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
                }
                if (!hasColumn(db, "categories", "createdAtMillis")) {
                    db.execSQL("ALTER TABLE categories ADD COLUMN createdAtMillis INTEGER NOT NULL DEFAULT 0")
                }
                if (!hasColumn(db, "categories", "updatedAtMillis")) {
                    db.execSQL("ALTER TABLE categories ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS index_categories_isActive ON categories(isActive)")
                db.execSQL("UPDATE categories SET isPredefined = 1 WHERE id BETWEEN 1 AND 14 OR isDefault = 1")

                DefaultCategories.predefined.forEach { cat ->
                    val safeName = cat.name.replace("'", "''")
                    val safeIcon = cat.iconKey.replace("'", "''")
                    val defaultInt = if (cat.isDefault) 1 else 0
                    val activeInt = if (cat.isActive) 1 else 0
                    db.execSQL(
                        """
                        UPDATE categories
                        SET color = '${cat.color.name}', isPredefined = 1
                        WHERE id = ${cat.id}
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT OR IGNORE INTO categories (
                            id, name, type, iconKey, color, isDefault, isPredefined, isActive, createdAtMillis, updatedAtMillis
                        )
                        SELECT ${cat.id}, '$safeName', '${cat.type.name}', '$safeIcon', '${cat.color.name}', $defaultInt, 1, $activeInt, 0, 0
                        WHERE NOT EXISTS (
                            SELECT 1 FROM categories c
                            WHERE LOWER(TRIM(c.name)) = LOWER(TRIM('$safeName')) AND c.type = '${cat.type.name}'
                        )
                        """.trimIndent()
                    )
                }

                createIncomeSourcesTableAndSeed(db)

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transactions_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        type TEXT NOT NULL,
                        amountRupees INTEGER NOT NULL,
                        walletId INTEGER NOT NULL,
                        categoryId INTEGER,
                        categoryName TEXT NOT NULL,
                        incomeSourceId INTEGER,
                        incomeSourceName TEXT,
                        transactionDateMillis INTEGER NOT NULL,
                        description TEXT,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL DEFAULT 0,
                        deletedAtMillis INTEGER,
                        FOREIGN KEY(walletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(incomeSourceId) REFERENCES income_sources(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO transactions_new (
                        id, type, amountRupees, walletId, categoryId, categoryName,
                        incomeSourceId, incomeSourceName,
                        transactionDateMillis, description, createdAtMillis, updatedAtMillis,
                        isDeleted, deletedAtMillis
                    )
                    SELECT
                        id, type, amountRupees, walletId, categoryId, categoryName,
                        NULL, NULL,
                        transactionDateMillis, description, createdAtMillis, updatedAtMillis,
                        isDeleted, deletedAtMillis
                    FROM transactions
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE transactions")
                db.execSQL("ALTER TABLE transactions_new RENAME TO transactions")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_walletId ON transactions(walletId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_categoryId ON transactions(categoryId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_incomeSourceId ON transactions(incomeSourceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_transactionDateMillis ON transactions(transactionDateMillis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_type ON transactions(type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_isDeleted ON transactions(isDeleted)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recurring_transactions_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        type TEXT NOT NULL,
                        amountRupees INTEGER NOT NULL,
                        walletId INTEGER,
                        categoryId INTEGER,
                        categoryNameSnapshot TEXT NOT NULL,
                        incomeSourceId INTEGER,
                        incomeSourceNameSnapshot TEXT,
                        description TEXT,
                        frequency TEXT NOT NULL,
                        customInterval INTEGER NOT NULL,
                        customUnit TEXT NOT NULL,
                        weekdaysCsv TEXT NOT NULL,
                        dayOfMonth INTEGER NOT NULL,
                        monthOfYear INTEGER NOT NULL,
                        startDateMillis INTEGER NOT NULL,
                        endDateMillis INTEGER,
                        nextDueDateMillis INTEGER,
                        recordingMethod TEXT NOT NULL,
                        reminderEnabled INTEGER NOT NULL,
                        reminderHour INTEGER NOT NULL,
                        reminderMinute INTEGER NOT NULL,
                        soundEnabled INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        lastProcessedDueMillis INTEGER,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        FOREIGN KEY(walletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(incomeSourceId) REFERENCES income_sources(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO recurring_transactions_new (
                        id, title, type, amountRupees, walletId, categoryId, categoryNameSnapshot,
                        incomeSourceId, incomeSourceNameSnapshot, description,
                        frequency, customInterval, customUnit, weekdaysCsv, dayOfMonth, monthOfYear,
                        startDateMillis, endDateMillis, nextDueDateMillis, recordingMethod,
                        reminderEnabled, reminderHour, reminderMinute, soundEnabled, status,
                        lastProcessedDueMillis, createdAtMillis, updatedAtMillis
                    )
                    SELECT
                        id, title, type, amountRupees, walletId, categoryId, categoryNameSnapshot,
                        NULL, NULL, description,
                        frequency, customInterval, customUnit, weekdaysCsv, dayOfMonth, monthOfYear,
                        startDateMillis, endDateMillis, nextDueDateMillis, recordingMethod,
                        reminderEnabled, reminderHour, reminderMinute, soundEnabled, status,
                        lastProcessedDueMillis, createdAtMillis, updatedAtMillis
                    FROM recurring_transactions
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE recurring_transactions")
                db.execSQL("ALTER TABLE recurring_transactions_new RENAME TO recurring_transactions")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_walletId ON recurring_transactions(walletId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_categoryId ON recurring_transactions(categoryId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_incomeSourceId ON recurring_transactions(incomeSourceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_status ON recurring_transactions(status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_nextDueDateMillis ON recurring_transactions(nextDueDateMillis)")

                if (!hasColumn(db, "saved_report_configurations", "incomeSourceIdsCsv")) {
                    db.execSQL("ALTER TABLE saved_report_configurations ADD COLUMN incomeSourceIdsCsv TEXT NOT NULL DEFAULT ''")
                }
            }
        }

        private fun hasColumn(db: SupportSQLiteDatabase, tableName: String, columnName: String): Boolean {
            @Suppress("USELESS_ELVIS")
            val cursor = db.query("PRAGMA table_info($tableName)") ?: return false
            return cursor.use {
                val nameIndex = it.getColumnIndex("name")
                if (nameIndex < 0) return@use false
                while (it.moveToNext()) {
                    if (it.getString(nameIndex).equals(columnName, ignoreCase = true)) {
                        return@use true
                    }
                }
                false
            }
        }

        internal fun createRecurringTablesAndSeed(
            db: SupportSQLiteDatabase,
            includeIncomeSourceColumns: Boolean = true
        ) {
            val incomeSourceColumnSql = if (includeIncomeSourceColumns) {
                """
                    incomeSourceId INTEGER,
                    incomeSourceNameSnapshot TEXT,
                """.trimIndent()
            } else {
                ""
            }
            val incomeSourceFkSql = if (includeIncomeSourceColumns) {
                ",\n                    FOREIGN KEY(incomeSourceId) REFERENCES income_sources(id) ON UPDATE NO ACTION ON DELETE SET NULL"
            } else {
                ""
            }
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS recurring_transactions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL,
                    type TEXT NOT NULL,
                    amountRupees INTEGER NOT NULL,
                    walletId INTEGER,
                    categoryId INTEGER,
                    categoryNameSnapshot TEXT NOT NULL,
                    $incomeSourceColumnSql
                    description TEXT,
                    frequency TEXT NOT NULL,
                    customInterval INTEGER NOT NULL,
                    customUnit TEXT NOT NULL,
                    weekdaysCsv TEXT NOT NULL,
                    dayOfMonth INTEGER NOT NULL,
                    monthOfYear INTEGER NOT NULL,
                    startDateMillis INTEGER NOT NULL,
                    endDateMillis INTEGER,
                    nextDueDateMillis INTEGER,
                    recordingMethod TEXT NOT NULL,
                    reminderEnabled INTEGER NOT NULL,
                    reminderHour INTEGER NOT NULL,
                    reminderMinute INTEGER NOT NULL,
                    soundEnabled INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    lastProcessedDueMillis INTEGER,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL,
                    FOREIGN KEY(walletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE SET NULL$incomeSourceFkSql
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_walletId ON recurring_transactions(walletId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_categoryId ON recurring_transactions(categoryId)")
            if (includeIncomeSourceColumns) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_incomeSourceId ON recurring_transactions(incomeSourceId)")
            }
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_status ON recurring_transactions(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_transactions_nextDueDateMillis ON recurring_transactions(nextDueDateMillis)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS recurring_executions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    recurringId INTEGER,
                    scheduledDateMillis INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    recordingMethodSnapshot TEXT NOT NULL,
                    transactionId INTEGER,
                    amountRupeesSnapshot INTEGER NOT NULL,
                    typeSnapshot TEXT NOT NULL,
                    titleSnapshot TEXT NOT NULL,
                    walletNameSnapshot TEXT NOT NULL,
                    categoryNameSnapshot TEXT NOT NULL,
                    notificationPostedAtMillis INTEGER,
                    notificationStatus TEXT NOT NULL,
                    snoozedUntilMillis INTEGER,
                    resolvedAtMillis INTEGER,
                    failureReason TEXT,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL,
                    FOREIGN KEY(recurringId) REFERENCES recurring_transactions(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(transactionId) REFERENCES transactions(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_recurring_executions_recurringId_scheduledDateMillis ON recurring_executions(recurringId, scheduledDateMillis)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_executions_recurringId ON recurring_executions(recurringId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_executions_transactionId ON recurring_executions(transactionId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_executions_status ON recurring_executions(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_executions_scheduledDateMillis ON recurring_executions(scheduledDateMillis)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS recurring_settings (
                    id INTEGER NOT NULL PRIMARY KEY,
                    notificationsEnabled INTEGER NOT NULL,
                    defaultReminderHour INTEGER NOT NULL,
                    defaultReminderMinute INTEGER NOT NULL,
                    soundEnabled INTEGER NOT NULL,
                    preferredLanguage TEXT NOT NULL,
                    catchUpAllMissed INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO recurring_settings (
                    id, notificationsEnabled, defaultReminderHour, defaultReminderMinute,
                    soundEnabled, preferredLanguage, catchUpAllMissed, updatedAtMillis
                ) VALUES (1, 1, 9, 0, 1, 'ENGLISH', 1, 0)
                """.trimIndent()
            )
        }

        internal fun createPocketMoneyTablesAndSeed(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS pocket_money_account (
                    id INTEGER NOT NULL PRIMARY KEY,
                    mainBalanceRupees INTEGER NOT NULL DEFAULT 0,
                    updatedAtMillis INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO pocket_money_account (id, mainBalanceRupees, updatedAtMillis)
                VALUES (1, 0, 0)
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS pocket_money_sub_wallets (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    isDefault INTEGER NOT NULL DEFAULT 0,
                    defaultKey TEXT,
                    balanceRupees INTEGER NOT NULL DEFAULT 0,
                    icon TEXT NOT NULL DEFAULT 'WALLET',
                    color TEXT NOT NULL DEFAULT 'EMERALD',
                    isActive INTEGER NOT NULL DEFAULT 1,
                    sortOrder INTEGER NOT NULL DEFAULT 0,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_pocket_money_sub_wallets_name ON pocket_money_sub_wallets(name)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_sub_wallets_isActive ON pocket_money_sub_wallets(isActive)")

            DefaultPocketMoneySubWallets.predefined.forEach { sw ->
                val safeName = sw.name.replace("'", "''")
                val safeKey = sw.defaultKey?.replace("'", "''")?.let { "'$it'" } ?: "NULL"
                val defaultInt = if (sw.isDefault) 1 else 0
                val activeInt = if (sw.isActive) 1 else 0
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO pocket_money_sub_wallets (
                        id, name, isDefault, defaultKey, balanceRupees, icon, color, isActive, sortOrder, createdAtMillis, updatedAtMillis
                    ) VALUES (
                        ${sw.id}, '$safeName', $defaultInt, $safeKey, 0, '${sw.icon.name}', '${sw.color.name}', $activeInt, ${sw.sortOrder}, 0, 0
                    )
                    """.trimIndent()
                )
            }

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS pocket_money_settings (
                    id INTEGER NOT NULL PRIMARY KEY,
                    autoAllocationEnabled INTEGER NOT NULL DEFAULT 0,
                    allocationMode TEXT NOT NULL DEFAULT 'CONFIRMATION',
                    calculationMethod TEXT NOT NULL DEFAULT 'PERCENTAGE',
                    fixedAmountRupees INTEGER NOT NULL DEFAULT 500,
                    percentage INTEGER NOT NULL DEFAULT 5,
                    defaultTargetScope TEXT NOT NULL DEFAULT 'MAIN',
                    defaultSubWalletId INTEGER,
                    preferredLanguage TEXT NOT NULL DEFAULT 'ENGLISH',
                    updatedAtMillis INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(defaultSubWalletId) REFERENCES pocket_money_sub_wallets(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_settings_defaultSubWalletId ON pocket_money_settings(defaultSubWalletId)")
            db.execSQL(
                """
                INSERT OR IGNORE INTO pocket_money_settings (
                    id, autoAllocationEnabled, allocationMode, calculationMethod,
                    fixedAmountRupees, percentage, defaultTargetScope, defaultSubWalletId,
                    preferredLanguage, updatedAtMillis
                ) VALUES (1, 0, 'CONFIRMATION', 'PERCENTAGE', 500, 5, 'MAIN', NULL, 'ENGLISH', 0)
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS pocket_money_activities (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    activityType TEXT NOT NULL,
                    amountRupees INTEGER NOT NULL,
                    sourceWalletId INTEGER,
                    sourceWalletName TEXT,
                    subWalletId INTEGER,
                    subWalletName TEXT,
                    targetSubWalletId INTEGER,
                    targetSubWalletName TEXT,
                    categoryId INTEGER,
                    categoryName TEXT,
                    sourceTransactionId INTEGER,
                    activityDateMillis INTEGER NOT NULL,
                    description TEXT,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL,
                    FOREIGN KEY(sourceWalletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(subWalletId) REFERENCES pocket_money_sub_wallets(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(targetSubWalletId) REFERENCES pocket_money_sub_wallets(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(sourceTransactionId) REFERENCES transactions(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_activities_activityType ON pocket_money_activities(activityType)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_activities_activityDateMillis ON pocket_money_activities(activityDateMillis)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_activities_sourceWalletId ON pocket_money_activities(sourceWalletId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_activities_subWalletId ON pocket_money_activities(subWalletId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_activities_targetSubWalletId ON pocket_money_activities(targetSubWalletId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_activities_categoryId ON pocket_money_activities(categoryId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pocket_money_activities_sourceTransactionId ON pocket_money_activities(sourceTransactionId)")
        }

        internal fun createReportTables(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS saved_report_configurations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    sectionsCsv TEXT NOT NULL,
                    categoryIdsCsv TEXT NOT NULL,
                    incomeSourceIdsCsv TEXT NOT NULL DEFAULT '',
                    walletIdsCsv TEXT NOT NULL,
                    periodType TEXT NOT NULL,
                    customStartMillis INTEGER,
                    customEndMillis INTEGER,
                    comparisonMode TEXT NOT NULL,
                    customCompareStartMillis INTEGER,
                    customCompareEndMillis INTEGER,
                    exportFormat TEXT NOT NULL,
                    reportLanguage TEXT NOT NULL,
                    includePersonalDetails INTEGER NOT NULL,
                    statementTitle TEXT,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_report_configurations_updatedAtMillis ON saved_report_configurations(updatedAtMillis)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS generated_report_history (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    configurationId INTEGER,
                    title TEXT NOT NULL,
                    reportLanguage TEXT NOT NULL,
                    exportFormat TEXT NOT NULL,
                    sectionsCsv TEXT NOT NULL,
                    periodLabel TEXT NOT NULL,
                    periodKey TEXT NOT NULL,
                    periodStartMillis INTEGER NOT NULL,
                    periodEndMillis INTEGER NOT NULL,
                    scheduleFrequency TEXT NOT NULL,
                    isAutoGenerated INTEGER NOT NULL,
                    filePath TEXT,
                    fileSizeBytes INTEGER NOT NULL,
                    totalIncomeRupees INTEGER NOT NULL,
                    totalExpenseRupees INTEGER NOT NULL,
                    netSavingsRupees INTEGER NOT NULL,
                    healthScore INTEGER,
                    summaryNote TEXT NOT NULL,
                    generatedAtMillis INTEGER NOT NULL,
                    FOREIGN KEY(configurationId) REFERENCES saved_report_configurations(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_report_history_configurationId ON generated_report_history(configurationId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_report_history_generatedAtMillis ON generated_report_history(generatedAtMillis)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_report_history_scheduleFrequency ON generated_report_history(scheduleFrequency)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_report_history_periodKey ON generated_report_history(periodKey)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS report_preferences (
                    id INTEGER NOT NULL PRIMARY KEY,
                    defaultLanguage TEXT NOT NULL,
                    personalName TEXT NOT NULL,
                    defaultStatementTitle TEXT NOT NULL,
                    customLogoUri TEXT,
                    showPersonalDetailsByDefault INTEGER NOT NULL,
                    retentionPolicy TEXT NOT NULL,
                    dailySummaryEnabled INTEGER NOT NULL,
                    dailyHour INTEGER NOT NULL,
                    dailyMinute INTEGER NOT NULL,
                    weeklySummaryEnabled INTEGER NOT NULL,
                    weeklyDayOfWeek INTEGER NOT NULL,
                    weeklyHour INTEGER NOT NULL,
                    weeklyMinute INTEGER NOT NULL,
                    monthlySummaryEnabled INTEGER NOT NULL,
                    monthlyDayOfMonth INTEGER NOT NULL,
                    monthlyHour INTEGER NOT NULL,
                    monthlyMinute INTEGER NOT NULL,
                    yearlySummaryEnabled INTEGER NOT NULL,
                    yearlyHour INTEGER NOT NULL,
                    yearlyMinute INTEGER NOT NULL,
                    autoExportFormat TEXT,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO report_preferences (
                    id, defaultLanguage, personalName, defaultStatementTitle, customLogoUri,
                    showPersonalDetailsByDefault, retentionPolicy,
                    dailySummaryEnabled, dailyHour, dailyMinute,
                    weeklySummaryEnabled, weeklyDayOfWeek, weeklyHour, weeklyMinute,
                    monthlySummaryEnabled, monthlyDayOfMonth, monthlyHour, monthlyMinute,
                    yearlySummaryEnabled, yearlyHour, yearlyMinute,
                    autoExportFormat, updatedAtMillis
                ) VALUES (1, 'ENGLISH', '', 'HisabKitab Financial Statement', NULL, 1, 'ONE_YEAR', 0, 20, 0, 0, 1, 20, 0, 0, 1, 9, 0, 0, 9, 0, NULL, 0)
                """.trimIndent()
            )
        }

        internal fun createBudgetSupportTables(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS budget_periods (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    budgetId INTEGER NOT NULL,
                    periodKey TEXT NOT NULL,
                    periodLabel TEXT NOT NULL,
                    periodStartMillis INTEGER NOT NULL,
                    periodEndMillis INTEGER NOT NULL,
                    baseBudgetRupees INTEGER NOT NULL,
                    carriedForwardRupees INTEGER NOT NULL,
                    effectiveBudgetRupees INTEGER NOT NULL,
                    closedSpentRupees INTEGER,
                    isClosed INTEGER NOT NULL,
                    closedAtMillis INTEGER,
                    FOREIGN KEY(budgetId) REFERENCES budgets(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_budget_periods_budgetId ON budget_periods(budgetId)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_budget_periods_budgetId_periodKey ON budget_periods(budgetId, periodKey)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_budget_periods_periodStartMillis ON budget_periods(periodStartMillis)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS budget_settings (
                    id INTEGER NOT NULL PRIMARY KEY,
                    defaultRolloverMode TEXT NOT NULL,
                    defaultOverlapMode TEXT NOT NULL,
                    defaultPeriodType TEXT NOT NULL,
                    defaultExcludedWalletIdsCsv TEXT NOT NULL,
                    alertLevelsCsv TEXT NOT NULL,
                    exceededAlertsEnabled INTEGER NOT NULL,
                    notificationsEnabled INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO budget_settings (
                    id, defaultRolloverMode, defaultOverlapMode, defaultPeriodType,
                    defaultExcludedWalletIdsCsv, alertLevelsCsv, exceededAlertsEnabled,
                    notificationsEnabled, updatedAtMillis
                ) VALUES (1, 'RESET', 'COUNT_EVERY_MATCHING', 'MONTHLY', '', '50:1,75:1,90:1,100:1', 1, 1, 0)
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS budget_alert_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    budgetId INTEGER NOT NULL,
                    budgetName TEXT NOT NULL,
                    periodKey TEXT NOT NULL,
                    thresholdPercent INTEGER NOT NULL,
                    spentRupees INTEGER NOT NULL,
                    effectiveLimitRupees INTEGER NOT NULL,
                    actualPercent INTEGER NOT NULL,
                    message TEXT NOT NULL,
                    isRead INTEGER NOT NULL,
                    triggeredAtMillis INTEGER NOT NULL,
                    FOREIGN KEY(budgetId) REFERENCES budgets(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_budget_alert_logs_budgetId_periodKey_thresholdPercent ON budget_alert_logs(budgetId, periodKey, thresholdPercent)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_budget_alert_logs_budgetId ON budget_alert_logs(budgetId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_budget_alert_logs_triggeredAtMillis ON budget_alert_logs(triggeredAtMillis)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS budget_expense_assignments (
                    transactionId INTEGER NOT NULL PRIMARY KEY,
                    budgetId INTEGER NOT NULL,
                    assignedAtMillis INTEGER NOT NULL,
                    FOREIGN KEY(transactionId) REFERENCES transactions(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(budgetId) REFERENCES budgets(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_budget_expense_assignments_budgetId ON budget_expense_assignments(budgetId)")
        }

        internal fun createSavingsSettingsAndActivitiesTables(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS savings_settings (
                    id INTEGER NOT NULL PRIMARY KEY,
                    overallTargetRupees INTEGER NOT NULL DEFAULT 0,
                    autoAllocationEnabled INTEGER NOT NULL DEFAULT 0,
                    allocationMode TEXT NOT NULL DEFAULT 'CONFIRMATION',
                    calculationMethod TEXT NOT NULL DEFAULT 'PERCENTAGE',
                    fixedAmountRupees INTEGER NOT NULL DEFAULT 1000,
                    percentage INTEGER NOT NULL DEFAULT 10,
                    defaultTargetType TEXT NOT NULL DEFAULT 'GENERAL',
                    defaultGoalId INTEGER,
                    updatedAtMillis INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(defaultGoalId) REFERENCES savings_goals(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_settings_defaultGoalId ON savings_settings(defaultGoalId)")
            db.execSQL(
                """
                INSERT OR IGNORE INTO savings_settings (
                    id, overallTargetRupees, autoAllocationEnabled, allocationMode,
                    calculationMethod, fixedAmountRupees, percentage, defaultTargetType,
                    defaultGoalId, updatedAtMillis
                ) VALUES (1, 0, 0, 'CONFIRMATION', 'PERCENTAGE', 1000, 10, 'GENERAL', NULL, 0)
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS savings_activities (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    activityType TEXT NOT NULL,
                    amountRupees INTEGER NOT NULL,
                    sourceWalletId INTEGER,
                    destinationWalletId INTEGER,
                    sourceWalletName TEXT,
                    destinationWalletName TEXT,
                    goalId INTEGER,
                    goalName TEXT,
                    sourceTransactionId INTEGER,
                    activityDateMillis INTEGER NOT NULL,
                    description TEXT,
                    createdAtMillis INTEGER NOT NULL,
                    FOREIGN KEY(sourceWalletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(destinationWalletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(goalId) REFERENCES savings_goals(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(sourceTransactionId) REFERENCES transactions(id) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_activities_activityType ON savings_activities(activityType)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_activities_goalId ON savings_activities(goalId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_activities_activityDateMillis ON savings_activities(activityDateMillis)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_activities_sourceWalletId ON savings_activities(sourceWalletId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_activities_destinationWalletId ON savings_activities(destinationWalletId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_savings_activities_sourceTransactionId ON savings_activities(sourceTransactionId)")
        }

        internal fun createCategoriesTableAndSeed(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS categories (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    type TEXT NOT NULL,
                    iconKey TEXT NOT NULL DEFAULT 'category',
                    color TEXT NOT NULL DEFAULT 'EMERALD',
                    isDefault INTEGER NOT NULL DEFAULT 0,
                    isPredefined INTEGER NOT NULL DEFAULT 0,
                    isActive INTEGER NOT NULL DEFAULT 1,
                    createdAtMillis INTEGER NOT NULL DEFAULT 0,
                    updatedAtMillis INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_categories_type ON categories(type)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name_type ON categories(name, type)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_categories_isActive ON categories(isActive)")

            DefaultCategories.predefined.forEach { cat ->
                val safeName = cat.name.replace("'", "''")
                val safeIcon = cat.iconKey.replace("'", "''")
                val defaultInt = if (cat.isDefault) 1 else 0
                val predefinedInt = if (cat.isPredefined) 1 else 0
                val activeInt = if (cat.isActive) 1 else 0
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO categories (
                        id, name, type, iconKey, color, isDefault, isPredefined, isActive, createdAtMillis, updatedAtMillis
                    )
                    VALUES (
                        ${cat.id}, '$safeName', '${cat.type.name}', '$safeIcon', '${cat.color.name}',
                        $defaultInt, $predefinedInt, $activeInt, ${cat.createdAtMillis}, ${cat.updatedAtMillis}
                    )
                    """.trimIndent()
                )
            }
        }

        internal fun createIncomeSourcesTableAndSeed(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS income_sources (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    iconKey TEXT NOT NULL DEFAULT 'payments',
                    color TEXT NOT NULL DEFAULT 'EMERALD',
                    description TEXT,
                    isDefault INTEGER NOT NULL DEFAULT 0,
                    isPredefined INTEGER NOT NULL DEFAULT 0,
                    isActive INTEGER NOT NULL DEFAULT 1,
                    createdAtMillis INTEGER NOT NULL DEFAULT 0,
                    updatedAtMillis INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_income_sources_name ON income_sources(name)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_income_sources_isActive ON income_sources(isActive)")

            DefaultIncomeSources.predefined.forEach { src ->
                val safeName = src.name.replace("'", "''")
                val safeIcon = src.iconKey.replace("'", "''")
                val safeDesc = src.description?.replace("'", "''")?.let { "'$it'" } ?: "NULL"
                val defaultInt = if (src.isDefault) 1 else 0
                val predefinedInt = if (src.isPredefined) 1 else 0
                val activeInt = if (src.isActive) 1 else 0
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO income_sources (
                        id, name, iconKey, color, description, isDefault, isPredefined, isActive, createdAtMillis, updatedAtMillis
                    )
                    SELECT
                        ${src.id}, '$safeName', '$safeIcon', '${src.color.name}', $safeDesc,
                        $defaultInt, $predefinedInt, $activeInt, ${src.createdAtMillis}, ${src.updatedAtMillis}
                    WHERE NOT EXISTS (
                        SELECT 1 FROM income_sources s
                        WHERE LOWER(TRIM(s.name)) = LOWER(TRIM('$safeName'))
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: HisabKitabDatabase? = null

        fun getInstance(context: Context): HisabKitabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HisabKitabDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .addCallback(
                        object : Callback() {
                            override fun onCreate(db: SupportSQLiteDatabase) {
                                super.onCreate(db)
                                createCategoriesTableAndSeed(db)
                                createIncomeSourcesTableAndSeed(db)
                                createSavingsSettingsAndActivitiesTables(db)
                                createBudgetSupportTables(db)
                                createReportTables(db)
                                createPocketMoneyTablesAndSeed(db)
                                createRecurringTablesAndSeed(db, includeIncomeSourceColumns = true)
                            }
                        }
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
