package com.hisabkitab.app

import androidx.sqlite.db.SupportSQLiteDatabase
import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.database.HisabKitabDatabase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class DatabaseMigrationTest {

    @Test
    fun `migration 2 to 3 preserves wallets creates categories and upgrades transactions with indexes`() {
        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
                null
            } else {
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        HisabKitabDatabase.MIGRATION_2_3.migrate(dbProxy)

        val joined = executedSql.joinToString("\n")
        // Preserves existing wallets table without dropping it
        assertFalse(joined.contains("DROP TABLE wallets", ignoreCase = true))

        // Creates categories and seeds all predefined categories
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS categories") })
        DefaultCategories.predefined.forEach { cat ->
            assertTrue(
                "Expected seed SQL for ${cat.name}",
                executedSql.any { it.contains("INSERT OR IGNORE INTO categories") && it.contains(cat.name) }
            )
        }

        // Creates transactions_new with FKs, migrates legacy rows, swaps tables, and adds 5 indexes
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS transactions_new") })
        assertTrue(executedSql.any { it.contains("FOREIGN KEY(walletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT") })
        assertTrue(executedSql.any { it.contains("FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE SET NULL") })
        assertTrue(executedSql.any { it.contains("INSERT INTO transactions_new") && it.contains("FROM transactions t") })
        assertTrue(executedSql.any { it.contains("DROP TABLE transactions") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE transactions_new RENAME TO transactions") })
        assertTrue(executedSql.any { it.contains("index_transactions_walletId") })
        assertTrue(executedSql.any { it.contains("index_transactions_categoryId") })
        assertTrue(executedSql.any { it.contains("index_transactions_transactionDateMillis") })
        assertTrue(executedSql.any { it.contains("index_transactions_type") })
        assertTrue(executedSql.any { it.contains("index_transactions_isDeleted") })
    }

    @Test
    fun `migration 3 to 4 preserves wallets and transactions upgrades savings_goals and adds savings tables`() {
        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
                null
            } else {
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        HisabKitabDatabase.MIGRATION_3_4.migrate(dbProxy)

        val joined = executedSql.joinToString("\n")
        assertFalse(joined.contains("DROP TABLE wallets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE transactions", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE categories", ignoreCase = true))

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS savings_goals_new") })
        assertTrue(executedSql.any { it.contains("INSERT INTO savings_goals_new") && it.contains("FROM savings_goals") })
        assertTrue(executedSql.any { it.contains("DROP TABLE savings_goals") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE savings_goals_new RENAME TO savings_goals") })
        assertTrue(executedSql.any { it.contains("index_savings_goals_status") })

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS savings_settings") })
        assertTrue(executedSql.any { it.contains("INSERT OR IGNORE INTO savings_settings") })
        assertTrue(executedSql.any { it.contains("index_savings_settings_defaultGoalId") })

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS savings_activities") })
        assertTrue(executedSql.any { it.contains("FOREIGN KEY(sourceWalletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT") })
        assertTrue(executedSql.any { it.contains("FOREIGN KEY(destinationWalletId) REFERENCES wallets(id) ON UPDATE NO ACTION ON DELETE RESTRICT") })
        assertTrue(executedSql.any { it.contains("index_savings_activities_activityType") })
        assertTrue(executedSql.any { it.contains("index_savings_activities_goalId") })
        assertTrue(executedSql.any { it.contains("index_savings_activities_activityDateMillis") })
        assertTrue(executedSql.any { it.contains("index_savings_activities_sourceWalletId") })
        assertTrue(executedSql.any { it.contains("index_savings_activities_destinationWalletId") })
        assertTrue(executedSql.any { it.contains("index_savings_activities_sourceTransactionId") })
    }

    @Test
    fun `migration 4 to 5 preserves existing data upgrades budgets and creates budget support tables`() {
        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
                null
            } else {
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        HisabKitabDatabase.MIGRATION_4_5.migrate(dbProxy)

        val joined = executedSql.joinToString("\n")
        assertFalse(joined.contains("DROP TABLE wallets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE transactions", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE categories", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE savings_goals", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE savings_activities", ignoreCase = true))

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS budgets_new") })
        assertTrue(executedSql.any { it.contains("INSERT INTO budgets_new") && it.contains("FROM budgets b") })
        assertTrue(executedSql.any { it.contains("DROP TABLE budgets") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE budgets_new RENAME TO budgets") })
        assertTrue(executedSql.any { it.contains("index_budgets_status") })
        assertTrue(executedSql.any { it.contains("index_budgets_budgetType") })
        assertTrue(executedSql.any { it.contains("index_budgets_periodType") })

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS budget_periods") })
        assertTrue(executedSql.any { it.contains("index_budget_periods_budgetId_periodKey") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS budget_settings") })
        assertTrue(executedSql.any { it.contains("INSERT OR IGNORE INTO budget_settings") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS budget_alert_logs") })
        assertTrue(executedSql.any { it.contains("index_budget_alert_logs_budgetId_periodKey_thresholdPercent") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS budget_expense_assignments") })
    }

    @Test
    fun `migration 5 to 6 preserves all prior tables and creates report tables indexes and preferences`() {
        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
                null
            } else {
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        HisabKitabDatabase.MIGRATION_5_6.migrate(dbProxy)

        val joined = executedSql.joinToString("\n")
        assertFalse(joined.contains("DROP TABLE wallets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE transactions", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE budgets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE savings_goals", ignoreCase = true))

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS saved_report_configurations") })
        assertTrue(executedSql.any { it.contains("index_saved_report_configurations_updatedAtMillis") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS generated_report_history") })
        assertTrue(executedSql.any { it.contains("index_generated_report_history_periodKey") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS report_preferences") })
        assertTrue(executedSql.any { it.contains("INSERT OR IGNORE INTO report_preferences") })
    }

    @Test
    fun `migration 6 to 7 preserves all prior tables and creates pocket money tables indexes and seeds`() {
        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
                null
            } else {
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        HisabKitabDatabase.MIGRATION_6_7.migrate(dbProxy)

        val joined = executedSql.joinToString("\n")
        assertFalse(joined.contains("DROP TABLE wallets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE transactions", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE budgets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE savings_goals", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE saved_report_configurations", ignoreCase = true))

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS pocket_money_account") })
        assertTrue(executedSql.any { it.contains("INSERT OR IGNORE INTO pocket_money_account") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS pocket_money_sub_wallets") })
        assertTrue(executedSql.any { it.contains("index_pocket_money_sub_wallets_name") })
        assertTrue(executedSql.any { it.contains("Daily Spending") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS pocket_money_settings") })
        assertTrue(executedSql.any { it.contains("INSERT OR IGNORE INTO pocket_money_settings") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS pocket_money_activities") })
        assertTrue(executedSql.any { it.contains("index_pocket_money_activities_activityDateMillis") })
        assertTrue(executedSql.any { it.contains("index_pocket_money_activities_sourceTransactionId") })
    }

    @Test
    fun `migration 7 to 8 preserves all prior tables and creates recurring tables indexes and default settings`() {
        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
                null
            } else {
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        HisabKitabDatabase.MIGRATION_7_8.migrate(dbProxy)

        val joined = executedSql.joinToString("\n")
        assertFalse(joined.contains("DROP TABLE wallets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE transactions", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE budgets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE savings_goals", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE pocket_money_account", ignoreCase = true))

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS recurring_transactions") })
        assertTrue(executedSql.any { it.contains("index_recurring_transactions_status") })
        assertTrue(executedSql.any { it.contains("index_recurring_transactions_nextDueDateMillis") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS recurring_executions") })
        assertTrue(executedSql.any { it.contains("index_recurring_executions_recurringId_scheduledDateMillis") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS recurring_settings") })
        assertTrue(executedSql.any { it.contains("INSERT OR IGNORE INTO recurring_settings") })
    }

    @Test
    fun `migration 8 to 9 preserves all prior tables upgrades categories creates income sources and updates FKs`() {
        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
                null
            } else {
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        HisabKitabDatabase.MIGRATION_8_9.migrate(dbProxy)

        val joined = executedSql.joinToString("\n")
        assertFalse(joined.contains("DROP TABLE wallets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE categories", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE budgets", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE savings_goals", ignoreCase = true))
        assertFalse(joined.contains("DROP TABLE pocket_money_account", ignoreCase = true))

        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS income_sources") })
        assertTrue(executedSql.any { it.contains("INSERT OR IGNORE INTO income_sources") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS transactions_new") })
        assertTrue(executedSql.any { it.contains("FOREIGN KEY(incomeSourceId) REFERENCES income_sources(id) ON UPDATE NO ACTION ON DELETE SET NULL") })
        assertTrue(executedSql.any { it.contains("index_transactions_incomeSourceId") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS recurring_transactions_new") })
        assertTrue(executedSql.any { it.contains("index_recurring_transactions_incomeSourceId") })
        assertTrue(executedSql.any { it.contains("saved_report_configurations ADD COLUMN incomeSourceIdsCsv") })
    }
}
