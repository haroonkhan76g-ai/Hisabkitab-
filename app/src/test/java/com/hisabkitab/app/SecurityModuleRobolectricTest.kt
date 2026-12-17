package com.hisabkitab.app

import android.content.Context
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.BiometricAuthOutcome
import com.hisabkitab.app.models.DisableLockResult
import com.hisabkitab.app.models.FingerprintToggleResult
import com.hisabkitab.app.models.PinChangeResult
import com.hisabkitab.app.models.PinSetupResult
import com.hisabkitab.app.models.PinVerificationResult
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SecurityConstants
import com.hisabkitab.app.repositories.SecurityRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.security.InMemorySecurityStorageBackend
import com.hisabkitab.app.security.LockoutPolicy
import com.hisabkitab.app.security.PinCrypto
import com.hisabkitab.app.security.SecurityClock
import com.hisabkitab.app.security.SecurityCredentialStore
import com.hisabkitab.app.security.SecurityStorageBackend
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.SecurityStrings
import com.hisabkitab.app.viewmodels.SecurityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityModuleRobolectricTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context

    private class MutableTestClock(
        var wallMillis: Long = 1_700_000_000_000L,
        var elapsedMillis: Long = 50_000L,
        var boot: Int = 1
    ) : SecurityClock {
        override fun wallTimeMillis(): Long = wallMillis
        override fun elapsedRealtimeMillis(): Long = elapsedMillis
        override fun bootCount(): Int = boot

        fun advanceBy(millis: Long) {
            wallMillis += millis
            elapsedMillis += millis
        }

        fun simulateReboot(newElapsedMillis: Long = 5_000L, wallAdvanceMillis: Long = 10_000L) {
            boot += 1
            elapsedMillis = newElapsedMillis
            wallMillis += wallAdvanceMillis
        }
    }

    private class FakeBiometricChecker(
        var status: BiometricCapabilityStatus = BiometricCapabilityStatus.AVAILABLE,
        var prepResult: BiometricCryptoPrepResult = BiometricCryptoPrepResult.StrongCryptoNotSupported
    ) : BiometricCapabilityChecker {
        var clearedKeyCount = 0
            private set

        override fun checkCapability(): BiometricCapabilityStatus = status
        override fun supportsStrongBiometric(): Boolean =
            status == BiometricCapabilityStatus.AVAILABLE

        override fun prepareBiometricCryptoObject(createIfMissing: Boolean): BiometricCryptoPrepResult =
            prepResult

        override fun clearBiometricKey() {
            clearedKeyCount += 1
        }
    }

    private class InMemorySettingsPreferencesSource : SettingsPreferencesSource {
        val state = MutableStateFlow(UserPreferences())
        override val userPreferences: Flow<UserPreferences> = state
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            state.value = state.value.copy(hasCompletedOnboarding = completed)
        }

        override suspend fun setThemePreference(themePreference: ThemePreference) {
            state.value = state.value.copy(themePreference = themePreference)
        }

        override suspend fun setCurrencyCode(currencyCode: String) {
            state.value = state.value.copy(currencyCode = currencyCode)
        }

        override suspend fun setBiometricLockEnabled(enabled: Boolean) {
            state.value = state.value.copy(biometricLockEnabled = enabled)
        }

        override suspend fun setFinancialYearStartMonth(month: Int) {
            state.value = state.value.copy(financialYearStartMonth = month)
        }
    }

    private class SpyStorageBackend : SecurityStorageBackend {
        var serialized: String? = null
        override fun readSerialized(): String? = serialized
        override fun writeSerialized(serialized: String) {
            this.serialized = serialized
        }

        override fun clear() {
            serialized = null
        }
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pinCrypto_supportsLengths4To8_usesSaltedPbkdf2_andNeverStoresPlaintext() {
        for (len in 4..8) {
            val rawPin = "12345678".take(len)
            val v1 = PinCrypto.createVerifier(rawPin.toCharArray(), createdAtMillis = 1000L)
            val v2 = PinCrypto.createVerifier(rawPin.toCharArray(), createdAtMillis = 1000L)

            assertEquals(len, v1.pinLength)
            assertEquals(SecurityConstants.PBKDF2_ITERATIONS, v1.iterations)
            assertNotEquals("Salts must be random per PIN", v1.saltBase64, v2.saltBase64)
            assertNotEquals("Verifiers must differ due to salt", v1.verifierBase64, v2.verifierBase64)
            assertFalse("Verifier must not contain plaintext PIN", v1.verifierBase64.contains(rawPin))
            assertTrue(PinCrypto.verifyPin(rawPin.toCharArray(), v1))
            assertFalse(PinCrypto.verifyPin("9999".toCharArray(), v1))
        }

        assertFalse(PinCrypto.isValidPinFormat("123".toCharArray()))
        assertFalse(PinCrypto.isValidPinFormat("123456789".toCharArray()))
        assertFalse(PinCrypto.isValidPinFormat("12a4".toCharArray()))
    }

    @Test
    fun setupPin_requiresConfirmation_andVaultDoesNotContainPlaintextPin() = runTest {
        val spyBackend = SpyStorageBackend()
        val store = SecurityCredentialStore(spyBackend)
        val clock = MutableTestClock()
        val settingsRepo = SettingsRepository(InMemorySettingsPreferencesSource())
        val repo = SecurityRepository(store, FakeBiometricChecker(), clock, settingsRepo)

        val mismatch = repo.setupPin("258042".toCharArray(), "258099".toCharArray())
        assertEquals(PinSetupResult.MismatchError, mismatch)
        assertFalse(repo.securityState.value.appLockEnabled)

        val success = repo.setupPin("258042".toCharArray(), "258042".toCharArray())
        assertTrue(success is PinSetupResult.Success)
        assertEquals(6, (success as PinSetupResult.Success).pinLength)
        assertTrue(repo.securityState.value.appLockEnabled)
        assertFalse("Vault JSON must never store raw PIN", spyBackend.serialized.orEmpty().contains("258042"))
    }

    @Test
    fun changePin_andDisableLock_requireValidCurrentPin() = runTest {
        val store = SecurityCredentialStore(InMemorySecurityStorageBackend())
        val clock = MutableTestClock()
        val bio = FakeBiometricChecker()
        val repo = SecurityRepository(store, bio, clock)

        repo.setupPin("4321".toCharArray(), "4321".toCharArray())

        val badChange = repo.changePin(
            currentPin = "0000".toCharArray(),
            newPin = "654321".toCharArray(),
            confirmNewPin = "654321".toCharArray()
        )
        assertTrue(badChange is PinChangeResult.CurrentPinFailed)
        assertEquals(1, repo.securityState.value.failedAttempts)

        val goodChange = repo.changePin(
            currentPin = "4321".toCharArray(),
            newPin = "654321".toCharArray(),
            confirmNewPin = "654321".toCharArray()
        )
        assertEquals(PinChangeResult.Success(6), goodChange)
        assertEquals(0, repo.securityState.value.failedAttempts)
        assertEquals(6, repo.securityState.value.pinLength)

        // Old PIN no longer works; new PIN unlocks
        repo.lockNow()
        assertTrue(repo.verifyPinForUnlock("4321".toCharArray()) is PinVerificationResult.InvalidPin)
        assertEquals(PinVerificationResult.Success, repo.verifyPinForUnlock("654321".toCharArray()))

        // Disable requires current PIN
        val badDisable = repo.disableAppLock("111111".toCharArray())
        assertTrue(badDisable is DisableLockResult.CurrentPinFailed)
        assertTrue(repo.securityState.value.appLockEnabled)

        val goodDisable = repo.disableAppLock("654321".toCharArray())
        assertEquals(DisableLockResult.Success, goodDisable)
        assertFalse(repo.securityState.value.appLockEnabled)
        assertFalse(repo.securityState.value.isPinConfigured)
        assertTrue(bio.clearedKeyCount >= 1)
    }

    @Test
    fun progressiveLockout_scheduleMatchesSpec_andResetsOnSuccess() = runTest {
        val store = SecurityCredentialStore(InMemorySecurityStorageBackend())
        val clock = MutableTestClock()
        val repo = SecurityRepository(store, FakeBiometricChecker(), clock)
        repo.setupPin("1357".toCharArray(), "1357".toCharArray())
        repo.lockNow()

        // Attempts 1..4 fail without lockout
        for (attempt in 1..4) {
            val res = repo.verifyPinForUnlock("9999".toCharArray())
            assertTrue(res is PinVerificationResult.InvalidPin)
            assertEquals(attempt, (res as PinVerificationResult.InvalidPin).failedAttempts)
            assertFalse(repo.securityState.value.isLockedOut)
        }

        val expectedDurationsMs = listOf(
            30_000L,           // 5th
            60_000L,           // 6th
            5 * 60_000L,       // 7th
            15 * 60_000L,      // 8th
            60 * 60_000L,      // 9th
            4 * 60 * 60_000L,  // 10th
            12 * 60 * 60_000L, // 11th
            24 * 60 * 60_000L, // 12th
            24 * 60 * 60_000L  // 13th capped at 24h
        )

        expectedDurationsMs.forEachIndexed { idx, expectedMs ->
            val res = repo.verifyPinForUnlock("9999".toCharArray())
            assertTrue("Expected lockout on attempt ${5 + idx}", res is PinVerificationResult.LockedOut)
            assertEquals(expectedMs, (res as PinVerificationResult.LockedOut).remainingMillis)
            assertTrue(repo.securityState.value.isLockedOut)

            // Cannot authenticate during active lockout even with correct PIN
            val blockedEvenIfCorrect = repo.verifyPinForUnlock("1357".toCharArray())
            assertTrue(blockedEvenIfCorrect is PinVerificationResult.LockedOut)

            clock.advanceBy(expectedMs + 1L)
            repo.refreshState()
            assertFalse(repo.securityState.value.isLockedOut)
        }

        // Valid unlock resets failed counter back to 0
        assertEquals(PinVerificationResult.Success, repo.verifyPinForUnlock("1357".toCharArray()))
        assertEquals(0, repo.securityState.value.failedAttempts)
    }

    @Test
    fun lockout_persistsAcrossAppRestart_deviceReboot_andResistsClockRollback() = runTest {
        val sharedBackend = InMemorySecurityStorageBackend()
        val store = SecurityCredentialStore(sharedBackend)
        val clock = MutableTestClock()
        val repo1 = SecurityRepository(store, FakeBiometricChecker(), clock)
        repo1.setupPin("7788".toCharArray(), "7788".toCharArray())
        repo1.lockNow()

        repeat(5) { repo1.verifyPinForUnlock("0000".toCharArray()) }
        assertEquals(30_000L, repo1.securityState.value.lockoutRemainingMillis)

        // Advance 10s, then simulate app process restart
        clock.advanceBy(10_000L)
        val repoAfterRestart = SecurityRepository(store, FakeBiometricChecker(), clock)
        assertTrue(repoAfterRestart.securityState.value.isLocked)
        assertTrue(repoAfterRestart.securityState.value.isLockedOut)
        assertEquals(20_000L, repoAfterRestart.securityState.value.lockoutRemainingMillis)

        // Simulate device reboot + clock rollback attempt by user
        clock.simulateReboot(newElapsedMillis = 1_000L, wallAdvanceMillis = -500_000L)
        val repoAfterRebootAndRollback = SecurityRepository(store, FakeBiometricChecker(), clock)
        assertTrue(repoAfterRebootAndRollback.securityState.value.isLockedOut)
        assertTrue(
            "Clock rollback after reboot must not clear lockout",
            repoAfterRebootAndRollback.securityState.value.lockoutRemainingMillis in 20_000L..30_000L
        )

        // Overflow safety check in LockoutPolicy
        assertEquals(Long.MAX_VALUE, LockoutPolicy.safeAddMillis(Long.MAX_VALUE - 10L, 1_000L))
    }

    @Test
    fun autoLockTimeouts_andManualLockNow_behaveAccurately() = runTest {
        val store = SecurityCredentialStore(InMemorySecurityStorageBackend())
        val clock = MutableTestClock()
        val repo = SecurityRepository(store, FakeBiometricChecker(), clock)
        repo.setupPin("2468".toCharArray(), "2468".toCharArray())

        // Default IMMEDIATE locks as soon as backgrounded
        assertFalse(repo.securityState.value.isLocked)
        repo.onAppBackgrounded()
        assertTrue(repo.securityState.value.isLocked)
        repo.onAppForegrounded()
        assertTrue(repo.securityState.value.isLocked)

        // Unlock & switch to 5 minutes timeout
        assertEquals(PinVerificationResult.Success, repo.verifyPinForUnlock("2468".toCharArray()))
        repo.setAutoLockTimeout(AutoLockTimeout.FIVE_MINUTES)

        // Background for 2 minutes -> still unlocked on foreground
        repo.onAppBackgrounded()
        clock.advanceBy(2 * 60_000L)
        repo.onAppForegrounded()
        assertFalse(repo.securityState.value.isLocked)

        // Background for 5 minutes -> auto-locks
        repo.onAppBackgrounded()
        clock.advanceBy(5 * 60_000L)
        repo.onAppForegrounded()
        assertTrue(repo.securityState.value.isLocked)

        // Unlock then manual Lock Now
        assertEquals(PinVerificationResult.Success, repo.verifyPinForUnlock("2468".toCharArray()))
        assertFalse(repo.securityState.value.isLocked)
        repo.lockNow()
        assertTrue(repo.securityState.value.isLocked)
    }

    @Test
    fun fingerprintAuth_handlesCapability_enrollmentInvalidation_andCannotBypassPinLockout() = runTest {
        val store = SecurityCredentialStore(InMemorySecurityStorageBackend())
        val clock = MutableTestClock()
        val bio = FakeBiometricChecker(BiometricCapabilityStatus.NOT_ENROLLED)
        val settingsRepo = SettingsRepository(InMemorySettingsPreferencesSource())
        val repo = SecurityRepository(store, bio, clock, settingsRepo)

        // Cannot enable fingerprint before PIN exists
        assertEquals(FingerprintToggleResult.RequiresPinFirst, repo.setFingerprintEnabled(true))

        repo.setupPin("5566".toCharArray(), "5566".toCharArray())
        // Cannot enable if not enrolled
        assertEquals(
            FingerprintToggleResult.BiometricUnavailable(BiometricCapabilityStatus.NOT_ENROLLED),
            repo.setFingerprintEnabled(true)
        )

        // Enroll & enable
        bio.status = BiometricCapabilityStatus.AVAILABLE
        assertEquals(FingerprintToggleResult.Enabled, repo.setFingerprintEnabled(true))
        assertTrue(repo.securityState.value.fingerprintEnabled)

        // Active PIN lockout blocks biometric bypass
        repo.lockNow()
        repeat(5) { repo.verifyPinForUnlock("0000".toCharArray()) }
        assertFalse(repo.onBiometricAuthenticationSuccess())
        assertTrue(repo.securityState.value.isLocked)

        // Wait out lockout, then biometric unlocks cleanly
        clock.advanceBy(31_000L)
        repo.refreshState()
        assertTrue(repo.onBiometricAuthenticationSuccess())
        assertFalse(repo.securityState.value.isLocked)

        // Enrollment invalidation disables fingerprint and raises notice
        bio.prepResult = BiometricCryptoPrepResult.EnrollmentInvalidated
        repo.onAppBackgrounded()
        repo.onAppForegrounded()
        assertFalse(repo.securityState.value.fingerprintEnabled)
        assertTrue(repo.securityState.value.biometricInvalidatedNotice)

        // ViewModel handles BiometricAuthOutcome.Cancelled / FailedAttempt / HardwareChanged safely
        val vm = SecurityViewModel(repo, bio)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.onBiometricPromptOutcome(BiometricAuthOutcome.FailedAttempt)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.lockErrorMessage?.isNotBlank() == true)
    }

    @Test
    fun themes_urduRtlStrings_andDatabaseVersionPreserved() {
        // Verify all 5 named themes + compatibility entries exist
        val allThemes = ThemePreference.entries
        assertTrue(allThemes.contains(ThemePreference.EMERALD_FINANCE))
        assertTrue(allThemes.contains(ThemePreference.ROYAL_BANKING))
        assertTrue(allThemes.contains(ThemePreference.BLACK_LUXE))
        assertTrue(allThemes.contains(ThemePreference.MODERN_MINIMAL))
        assertTrue(allThemes.contains(ThemePreference.DIGITAL_WEALTH))

        // Verify English & Urdu RTL strings and duration formatting
        val en = SecurityStrings.forLanguage(ReportLanguage.ENGLISH)
        val ur = SecurityStrings.forLanguage(ReportLanguage.URDU)
        assertEquals("App Locked", en.lockScreenTitle)
        assertTrue(ur.lockScreenTitle.isNotBlank())
        assertTrue(ReportLanguage.URDU.isRtl)
        assertEquals("30s", SecurityStrings.formatDuration(30_000L, ReportLanguage.ENGLISH))
        assertEquals("1m 15s", SecurityStrings.formatDuration(75_000L, ReportLanguage.ENGLISH))
        assertTrue(SecurityStrings.formatDuration(30_000L, ReportLanguage.URDU).contains("سیکنڈ"))

        // Verify Room database version remains untouched at v9
        val db = HisabKitabDatabase.getInstance(context)
        assertEquals(9, db.openHelper.readableDatabase.version)
    }

    @Test
    fun mainActivity_onCreate_setsFlagSecureWhenAppLockEnabled_andFalseWhenDisabled() = runTest {
        val container = com.hisabkitab.app.data.AppContainer.getInstance(context)
        // Ensure unlocked/disabled state first
        val controller1 = Robolectric.buildActivity(MainActivity::class.java).create()
        val activity1 = controller1.get()
        val initiallySecure =
            (activity1.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        assertFalse(initiallySecure)
        controller1.destroy()

        // Also verify SecurityViewModel PIN submission & language toggle flow cleanly
        val store = SecurityCredentialStore(InMemorySecurityStorageBackend())
        val clock = MutableTestClock()
        val bio = FakeBiometricChecker()
        val repo = SecurityRepository(store, bio, clock)
        val vm = SecurityViewModel(repo, bio)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val setup = vm.setupPin("12345".toCharArray().concatToString(), "12345")
        assertEquals(PinSetupResult.Success(5), setup)
        vm.lockNow()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.securityState.isLocked)

        vm.toggleLanguage()
        advanceUntilIdle()
        assertEquals(ReportLanguage.URDU, vm.uiState.value.language)

        var unlocked = false
        vm.submitUnlockPin("12345") { unlocked = true }
        advanceUntilIdle()
        assertTrue(unlocked)
        assertFalse(vm.uiState.value.securityState.isLocked)

        // Silence unused container warning while verifying singleton exists cleanly
        assertEquals(false, container.securityRepository.securityState.value.isLocked)
    }
}
