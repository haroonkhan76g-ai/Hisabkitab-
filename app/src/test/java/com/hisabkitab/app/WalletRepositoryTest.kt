package com.hisabkitab.app

import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.WalletDeleteResult
import com.hisabkitab.app.repositories.WalletSaveResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletRepositoryTest {

    private fun createRepository(
        walletDao: FakeWalletDao = FakeWalletDao(),
        transactionDao: FakeTransactionDao = FakeTransactionDao()
    ): FinanceRepository = FinanceRepository(
        transactionDao = transactionDao,
        walletDao = walletDao,
        budgetDao = FakeBudgetDao(),
        savingsGoalDao = FakeSavingsGoalDao()
    )

    @Test
    fun `empty wallet list produces zero total balance`() = runTest {
        val repo = createRepository()
        assertEquals(emptyList<Any>(), repo.wallets.first())
        assertEquals(0L, repo.totalWalletBalanceMinor.first())
        assertEquals(0, repo.foundationOverview.first().walletCount)
    }

    @Test
    fun `create wallets of all predefined types treats opening balance as existing funds not income`() = runTest {
        val walletDao = FakeWalletDao()
        val txDao = FakeTransactionDao()
        val repo = createRepository(walletDao, txDao)

        WalletType.entries.forEachIndexed { index, type ->
            val result = repo.createWallet(
                name = "My ${type.displayName}",
                walletType = type,
                openingBalanceMinor = (index + 1) * 10000L,
                icon = type.defaultIcon,
                color = type.defaultColor
            )
            assertTrue(result is WalletSaveResult.Success)
        }

        val allWallets = repo.wallets.first()
        assertEquals(WalletType.entries.size, allWallets.size)
        // Unique IDs assigned
        assertEquals(allWallets.size, allWallets.map { it.id }.toSet().size)
        // Total balance = 10000 + 20000 + 30000 + 40000 + 50000 + 60000 = 210000
        assertEquals(210000L, repo.totalWalletBalanceMinor.first())
        // Opening balances must NOT create income transactions
        assertEquals(0, repo.transactions.first().size)
        assertEquals(0, repo.foundationOverview.first().transactionCount)
    }

    @Test
    fun `duplicate wallet ID is rejected`() = runTest {
        val repo = createRepository()
        val first = repo.createWallet(
            name = "Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 5000L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD,
            explicitId = 10L
        )
        assertTrue(first is WalletSaveResult.Success)

        val duplicate = repo.createWallet(
            name = "Another Cash",
            walletType = WalletType.CASH_IN_HAND,
            openingBalanceMinor = 1000L,
            icon = WalletIcon.CASH,
            color = WalletColor.EMERALD,
            explicitId = 10L
        )
        assertEquals(WalletSaveResult.DuplicateIdError(10L), duplicate)
    }

    @Test
    fun `validation rejects empty names and negative opening balances`() = runTest {
        val repo = createRepository()

        val blankName = repo.createWallet(
            name = "   ",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 5000L,
            icon = WalletIcon.BANK,
            color = WalletColor.TEAL
        )
        assertTrue(blankName is WalletSaveResult.ValidationError)

        val negativeAmount = repo.createWallet(
            name = "Bank",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = -1L,
            icon = WalletIcon.BANK,
            color = WalletColor.TEAL
        )
        assertTrue(negativeAmount is WalletSaveResult.ValidationError)
        assertEquals(0, repo.wallets.first().size)
    }

    @Test
    fun `editing wallet updates metadata and opening balance delta accurately`() = runTest {
        val repo = createRepository()
        val created = repo.createWallet(
            name = "JazzCash",
            walletType = WalletType.JAZZCASH,
            openingBalanceMinor = 50000L,
            icon = WalletIcon.MOBILE_WALLET,
            color = WalletColor.CRIMSON_ROSE
        ) as WalletSaveResult.Success

        val updateResult = repo.updateWallet(
            walletId = created.walletId,
            name = "JazzCash Personal",
            walletType = WalletType.JAZZCASH,
            openingBalanceMinor = 75000L,
            icon = WalletIcon.MOBILE_WALLET,
            color = WalletColor.EMERALD,
            isActive = false
        )
        assertTrue(updateResult is WalletSaveResult.Success)

        val updated = repo.observeWalletById(created.walletId).first()!!
        assertEquals("JazzCash Personal", updated.name)
        assertEquals(75000L, updated.openingBalanceMinor)
        assertEquals(75000L, updated.balanceMinor)
        assertEquals(WalletColor.EMERALD, updated.color)
        assertEquals(false, updated.isActive)
        assertEquals(75000L, repo.totalWalletBalanceMinor.first())
        // Still zero income transactions generated
        assertEquals(0, repo.transactions.first().size)
    }

    @Test
    fun `safe wallet deletion succeeds when empty and blocks when wallet has financial records`() = runTest {
        val walletDao = FakeWalletDao()
        val txDao = FakeTransactionDao()
        val repo = createRepository(walletDao, txDao)

        val emptyWallet = repo.createWallet(
            name = "Temp Wallet",
            walletType = WalletType.CUSTOM_WALLET,
            openingBalanceMinor = 1000L,
            icon = WalletIcon.WALLET,
            color = WalletColor.SLATE_NAVY
        ) as WalletSaveResult.Success

        val activeWallet = repo.createWallet(
            name = "Primary Bank",
            walletType = WalletType.BANK_ACCOUNT,
            openingBalanceMinor = 100000L,
            icon = WalletIcon.BANK,
            color = WalletColor.TEAL
        ) as WalletSaveResult.Success

        // Attach a financial record to activeWallet
        txDao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountRupees = 250L,
                walletId = activeWallet.walletId,
                categoryId = 7L,
                categoryName = "Utilities & Bills",
                transactionDateMillis = 1_700_000_000_000L,
                description = "Utility Bill"
            )
        )

        // Empty wallet deletes cleanly
        assertEquals(WalletDeleteResult.Success, repo.deleteWalletSafely(emptyWallet.walletId))
        assertEquals(null, repo.observeWalletById(emptyWallet.walletId).first())

        // Wallet with records is blocked from deletion
        val blockedResult = repo.deleteWalletSafely(activeWallet.walletId)
        assertEquals(WalletDeleteResult.BlockedHasRecords(1), blockedResult)
        // Verify wallet still exists
        assertTrue(repo.observeWalletById(activeWallet.walletId).first() != null)
    }

    @Test
    fun `wallets persist across simulated app restart using backing storage`() = runTest {
        val persistentDao = FakeWalletDao()
        val firstSessionRepo = createRepository(walletDao = persistentDao)

        firstSessionRepo.createWallet(
            name = "Easypaisa",
            walletType = WalletType.EASYPAISA,
            openingBalanceMinor = 32500L,
            icon = WalletIcon.MOBILE_WALLET,
            color = WalletColor.MINT_JADE
        )

        // Simulate app restart with fresh repository instance over persisted DAO snapshot
        val restartedDao = FakeWalletDao(initialWallets = persistentDao.snapshot())
        val restartedRepo = createRepository(walletDao = restartedDao)

        val restoredWallets = restartedRepo.wallets.first()
        assertEquals(1, restoredWallets.size)
        assertEquals("Easypaisa", restoredWallets.first().name)
        assertEquals(32500L, restoredWallets.first().balanceMinor)
        assertEquals(32500L, restartedRepo.totalWalletBalanceMinor.first())
    }
}
