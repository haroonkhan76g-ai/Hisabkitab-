package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.settings.ThemePreference
import java.util.concurrent.TimeUnit

data class SecurityLocalizedLabels(
    val lockScreenBrandTitle: String,
    val lockScreenTitle: String,
    val lockScreenSubtitle: (Int) -> String,
    val enterPinPrompt: (Int) -> String,
    val showPinLabel: String,
    val hidePinLabel: String,
    val clearLabel: String,
    val backspaceLabel: String,
    val useFingerprintButton: String,
    val usePinFallbackLabel: String,
    val biometricPromptTitle: String,
    val biometricPromptSubtitle: String,
    val biometricSetupPromptTitle: String,
    val biometricSetupPromptSubtitle: String,
    val incorrectPinMessage: (failedAttempts: Int, remainingBeforeLockout: Int) -> String,
    val lockoutActiveTitle: String,
    val lockoutActiveMessage: (formattedDuration: String) -> String,
    val biometricInvalidatedNoticeText: String,
    val biometricFailedAttemptText: String,
    val biometricHardwareChangedText: String,
    val biometricLockedOutText: String,
    val privacyShieldTitle: String,
    val privacyShieldSubtitle: String,
    // PIN Setup / Change / Disable
    val setupPinTitle: String,
    val changePinTitle: String,
    val disableLockTitle: String,
    val stepChooseLengthTitle: String,
    val stepChooseLengthSubtitle: String,
    val pinLengthOptionLabel: (Int) -> String,
    val stepEnterNewPinTitle: String,
    val stepEnterNewPinSubtitle: (Int) -> String,
    val stepConfirmPinTitle: String,
    val stepConfirmPinSubtitle: (Int) -> String,
    val stepVerifyCurrentPinTitle: String,
    val stepVerifyCurrentPinForChangeSubtitle: String,
    val stepVerifyCurrentPinForDisableSubtitle: String,
    val pinMismatchError: String,
    val pinDigitsRequiredError: (Int) -> String,
    val continueAction: String,
    val confirmAction: String,
    val cancelAction: String,
    val backLabel: String,
    val toggleLanguageLabel: String,
    // Security Settings
    val securitySettingsTitle: String,
    val securitySettingsSubtitle: String,
    val appLockStatusEnabled: String,
    val appLockStatusDisabled: String,
    val enableAppLockLabel: String,
    val disableAppLockLabel: String,
    val appLockMasterDescription: String,
    val pinProtectionTitle: String,
    val pinConfiguredSummary: (Int) -> String,
    val pinNotConfiguredSummary: String,
    val setupPinButton: String,
    val changePinButton: String,
    val biometricSectionTitle: String,
    val enableFingerprintLabel: String,
    val fingerprintEnabledSummary: String,
    val fingerprintAvailableSummary: String,
    val fingerprintNotEnrolledSummary: String,
    val fingerprintNoHardwareSummary: String,
    val fingerprintUnavailableSummary: String,
    val fingerprintRequiresPinSummary: String,
    val autoLockSectionTitle: String,
    val autoLockSectionSubtitle: String,
    val manualLockSectionTitle: String,
    val manualLockSubtitle: String,
    val lockNowButton: String,
    val lockoutPolicyTitle: String,
    val lockoutPolicySummary: String,
    val failedAttemptsCounterLabel: (Int) -> String,
    val privacyProtectionTitle: String,
    val privacyProtectionSummary: String,
    val openSecuritySettingsButton: String,
    val autoLockTimeoutLabel: (AutoLockTimeout) -> String,
    val themeNameLabel: (ThemePreference) -> String
)

object SecurityStrings {

    fun formatDuration(millis: Long, language: ReportLanguage): String {
        val clamped = millis.coerceAtLeast(0L)
        val totalSeconds = ((clamped + 999L) / 1000L).coerceAtLeast(1L)
        val hours = TimeUnit.SECONDS.toHours(totalSeconds)
        val minutes = TimeUnit.SECONDS.toMinutes(totalSeconds) % 60
        val seconds = totalSeconds % 60

        return when (language) {
            ReportLanguage.ENGLISH -> when {
                hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
                hours > 0L -> "${hours}h"
                minutes > 0L && seconds > 0L -> "${minutes}m ${seconds}s"
                minutes > 0L -> "${minutes}m"
                else -> "${seconds}s"
            }

            ReportLanguage.URDU -> when {
                hours > 0L && minutes > 0L -> "$hours گھنٹے $minutes منٹ"
                hours > 0L -> "$hours گھنٹے"
                minutes > 0L && seconds > 0L -> "$minutes منٹ $seconds سیکنڈ"
                minutes > 0L -> "$minutes منٹ"
                else -> "$seconds سیکنڈ"
            }
        }
    }

    fun forLanguage(language: ReportLanguage): SecurityLocalizedLabels = when (language) {
        ReportLanguage.ENGLISH -> SecurityLocalizedLabels(
            lockScreenBrandTitle = "HisabKitab",
            lockScreenTitle = "App Locked",
            lockScreenSubtitle = { len -> "Enter your $len-digit security PIN to access your ledger." },
            enterPinPrompt = { len -> "$len-digit PIN" },
            showPinLabel = "Show PIN",
            hidePinLabel = "Hide PIN",
            clearLabel = "Clear",
            backspaceLabel = "Delete digit",
            useFingerprintButton = "Unlock with Fingerprint",
            usePinFallbackLabel = "Use PIN",
            biometricPromptTitle = "Unlock HisabKitab",
            biometricPromptSubtitle = "Verify your fingerprint to unlock your ledger",
            biometricSetupPromptTitle = "Confirm Fingerprint",
            biometricSetupPromptSubtitle = "Verify your fingerprint to enable biometric unlock",
            incorrectPinMessage = { failed, remaining ->
                if (remaining <= 1) {
                    "Incorrect PIN ($failed attempts). Next wrong attempt will trigger a temporary lockout."
                } else {
                    "Incorrect PIN ($failed attempts). $remaining more attempts before temporary lockout."
                }
            },
            lockoutActiveTitle = "Too Many Failed Attempts",
            lockoutActiveMessage = { duration ->
                "PIN entry is locked for $duration. Try again after the timer expires."
            },
            biometricInvalidatedNoticeText =
                "Device fingerprints changed or are unavailable. Fingerprint unlock was turned off—please unlock with your PIN.",
            biometricFailedAttemptText = "Fingerprint not recognized. Try again or use your PIN.",
            biometricHardwareChangedText = "Biometric hardware or enrollment changed. Please use your PIN.",
            biometricLockedOutText = "System fingerprint sensor is temporarily locked. Please enter your PIN.",
            privacyShieldTitle = "HisabKitab Protected",
            privacyShieldSubtitle = "Financial details hidden while app is inactive.",
            setupPinTitle = "Set Up Security PIN",
            changePinTitle = "Change Security PIN",
            disableLockTitle = "Disable App Lock",
            stepChooseLengthTitle = "Choose PIN Length",
            stepChooseLengthSubtitle = "Select 4 to 8 digits for your offline security PIN.",
            pinLengthOptionLabel = { len -> "$len digits" },
            stepEnterNewPinTitle = "Enter New PIN",
            stepEnterNewPinSubtitle = { len -> "Enter a $len-digit PIN. Avoid predictable sequences." },
            stepConfirmPinTitle = "Confirm Your PIN",
            stepConfirmPinSubtitle = { len -> "Re-enter the same $len-digit PIN to confirm." },
            stepVerifyCurrentPinTitle = "Verify Current PIN",
            stepVerifyCurrentPinForChangeSubtitle = "Enter your current PIN before choosing a new one.",
            stepVerifyCurrentPinForDisableSubtitle = "Enter your current PIN to turn off App Lock.",
            pinMismatchError = "PINs do not match. Please re-enter and confirm.",
            pinDigitsRequiredError = { len -> "Please enter all $len digits." },
            continueAction = "Continue",
            confirmAction = "Confirm",
            cancelAction = "Cancel",
            backLabel = "Back",
            toggleLanguageLabel = "اردو",
            securitySettingsTitle = "Security & App Lock",
            securitySettingsSubtitle = "Offline PIN, fingerprint, auto-lock & screen privacy",
            appLockStatusEnabled = "App Lock Active",
            appLockStatusDisabled = "App Lock Off",
            enableAppLockLabel = "Enable App Lock",
            disableAppLockLabel = "Disable App Lock",
            appLockMasterDescription = "Protect wallets, transactions, budgets, and reports with an offline PIN stored in Android Keystore.",
            pinProtectionTitle = "Security PIN",
            pinConfiguredSummary = { len -> "$len-digit salted PBKDF2 PIN configured" },
            pinNotConfiguredSummary = "No security PIN configured yet",
            setupPinButton = "Set Up PIN",
            changePinButton = "Change PIN",
            biometricSectionTitle = "Fingerprint Authentication",
            enableFingerprintLabel = "Unlock with Fingerprint",
            fingerprintEnabledSummary = "Fingerprint unlock is active with PIN fallback always available.",
            fingerprintAvailableSummary = "Device biometric sensor ready. Enable for quick unlock.",
            fingerprintNotEnrolledSummary = "No fingerprint enrolled in Android device settings.",
            fingerprintNoHardwareSummary = "No biometric sensor detected on this device.",
            fingerprintUnavailableSummary = "Biometric authentication is currently unavailable.",
            fingerprintRequiresPinSummary = "Set up a security PIN first before enabling fingerprint unlock.",
            autoLockSectionTitle = "Auto-Lock Timeout",
            autoLockSectionSubtitle = "Choose how long HisabKitab stays unlocked after leaving the app.",
            manualLockSectionTitle = "Quick Lock",
            manualLockSubtitle = "Immediately lock the app and clear active unlock state.",
            lockNowButton = "Lock Now",
            lockoutPolicyTitle = "Progressive Brute-Force Protection",
            lockoutPolicySummary = "Attempts 1–4 warn only. Attempt 5+ locks progressively (30s → 1m → 5m → 15m → 1h → 4h → 12h → 24h max), persisted across restarts and reboots.",
            failedAttemptsCounterLabel = { count -> "Current failed attempts: $count" },
            privacyProtectionTitle = "Screen & Recents Privacy",
            privacyProtectionSummary = "Screenshots and Recents previews are blocked on lock/PIN screens and while App Lock is active.",
            openSecuritySettingsButton = "Open Security & App Lock",
            autoLockTimeoutLabel = { timeout ->
                when (timeout) {
                    AutoLockTimeout.IMMEDIATE -> "Immediately"
                    AutoLockTimeout.THIRTY_SECONDS -> "30 seconds"
                    AutoLockTimeout.ONE_MINUTE -> "1 minute"
                    AutoLockTimeout.FIVE_MINUTES -> "5 minutes"
                    AutoLockTimeout.FIFTEEN_MINUTES -> "15 minutes"
                }
            },
            themeNameLabel = { pref ->
                when (pref) {
                    ThemePreference.SYSTEM -> "System"
                    ThemePreference.LIGHT -> "Emerald Light"
                    ThemePreference.DARK -> "Emerald Dark"
                    ThemePreference.EMERALD_FINANCE -> "Emerald Finance"
                    ThemePreference.ROYAL_BANKING -> "Royal Banking"
                    ThemePreference.BLACK_LUXE -> "Black Luxe"
                    ThemePreference.MODERN_MINIMAL -> "Modern Minimal"
                    ThemePreference.DIGITAL_WEALTH -> "Digital Wealth"
                }
            }
        )

        ReportLanguage.URDU -> SecurityLocalizedLabels(
            lockScreenBrandTitle = "حساب کتاب",
            lockScreenTitle = "ایپ لاک ہے",
            lockScreenSubtitle = { len -> "اپنا کھاتہ کھولنے کے لیے $len ہندسوں کا سیکیورٹی پن درج کریں۔" },
            enterPinPrompt = { len -> "$len ہندسوں کا پن" },
            showPinLabel = "پن دکھائیں",
            hidePinLabel = "پن چھپائیں",
            clearLabel = "صاف کریں",
            backspaceLabel = "ہندسہ مٹائیں",
            useFingerprintButton = "فنگر پرنٹ سے کھولیں",
            usePinFallbackLabel = "پن استعمال کریں",
            biometricPromptTitle = "حساب کتاب کھولیں",
            biometricPromptSubtitle = "ایپ کھولنے کے لیے فنگر پرنٹ کی تصدیق کریں",
            biometricSetupPromptTitle = "فنگر پرنٹ کی تصدیق",
            biometricSetupPromptSubtitle = "فنگر پرنٹ ان لاک فعال کرنے کے لیے تصدیق کریں",
            incorrectPinMessage = { failed, remaining ->
                if (remaining <= 1) {
                    "غلط پن ($failed کوششیں)۔ اگلی غلط کوشش پر عارضی لاک لگ جائے گا۔"
                } else {
                    "غلط پن ($failed کوششیں)۔ عارضی لاک سے پہلے $remaining مزید کوششیں باقی ہیں۔"
                }
            },
            lockoutActiveTitle = "بہت زیادہ غلط کوششیں",
            lockoutActiveMessage = { duration ->
                "پن لاک ہے، براہ کرم $duration بعد دوبارہ کوشش کریں۔"
            },
            biometricInvalidatedNoticeText =
                "ڈیوائس کے فنگر پرنٹ تبدیل یا غیر دستیاب ہو گئے ہیں۔ فنگر پرنٹ لاک بند کر دیا گیا ہے—براہ کرم پن سے کھولیں۔",
            biometricFailedAttemptText = "فنگر پرنٹ کی شناخت نہیں ہو سکی۔ دوبارہ کوشش کریں یا پن درج کریں۔",
            biometricHardwareChangedText = "بایومیٹرک سیٹنگز تبدیل ہو گئی ہیں۔ براہ کرم اپنا پن استعمال کریں۔",
            biometricLockedOutText = "فنگر پرنٹ سینسر عارضی طور پر لاک ہے۔ براہ کرم اپنا پن درج کریں۔",
            privacyShieldTitle = "حساب کتاب محفوظ ہے",
            privacyShieldSubtitle = "ایپ غیر فعال ہونے پر مالی تفصیلات چھپا دی جاتی ہیں۔",
            setupPinTitle = "سیکیورٹی پن سیٹ کریں",
            changePinTitle = "سیکیورٹی پن تبدیل کریں",
            disableLockTitle = "ایپ لاک بند کریں",
            stepChooseLengthTitle = "پن کی لمبائی منتخب کریں",
            stepChooseLengthSubtitle = "اپنے آف لائن پن کے لیے 4 سے 8 ہندسے منتخب کریں۔",
            pinLengthOptionLabel = { len -> "$len ہندسے" },
            stepEnterNewPinTitle = "نیا پن درج کریں",
            stepEnterNewPinSubtitle = { len -> "$len ہندسوں کا محفوظ پن درج کریں۔" },
            stepConfirmPinTitle = "پن کی تصدیق کریں",
            stepConfirmPinSubtitle = { len -> "تصدیق کے لیے وہی $len ہندسوں کا پن دوبارہ درج کریں۔" },
            stepVerifyCurrentPinTitle = "موجودہ پن کی تصدیق",
            stepVerifyCurrentPinForChangeSubtitle = "نیا پن سیٹ کرنے سے پہلے اپنا موجودہ پن درج کریں۔",
            stepVerifyCurrentPinForDisableSubtitle = "ایپ لاک بند کرنے کے لیے اپنا موجودہ پن درج کریں۔",
            pinMismatchError = "دونوں پن آپس میں نہیں ملتے۔ براہ کرم دوبارہ درج کریں۔",
            pinDigitsRequiredError = { len -> "براہ کرم پورے $len ہندسے درج کریں۔" },
            continueAction = "جاری رکھیں",
            confirmAction = "تصدیق کریں",
            cancelAction = "منسوخ کریں",
            backLabel = "واپس",
            toggleLanguageLabel = "English",
            securitySettingsTitle = "سیکیورٹی اور ایپ لاک",
            securitySettingsSubtitle = "آف لائن پن، فنگر پرنٹ، آٹو لاک اور اسکرین پرائیویسی",
            appLockStatusEnabled = "ایپ لاک فعال ہے",
            appLockStatusDisabled = "ایپ لاک بند ہے",
            enableAppLockLabel = "ایپ لاک فعال کریں",
            disableAppLockLabel = "ایپ لاک بند کریں",
            appLockMasterDescription = "والٹس، لین دین، بجٹ اور رپورٹس کو اینڈرائیڈ کی اسٹور میں محفوظ آف لائن پن سے تحفظ دیں۔",
            pinProtectionTitle = "سیکیورٹی پن",
            pinConfiguredSummary = { len -> "$len ہندسوں کا محفوظ PBKDF2 پن سیٹ ہے" },
            pinNotConfiguredSummary = "ابھی کوئی سیکیورٹی پن سیٹ نہیں ہے",
            setupPinButton = "پن سیٹ کریں",
            changePinButton = "پن تبدیل کریں",
            biometricSectionTitle = "فنگر پرنٹ تصدیق",
            enableFingerprintLabel = "فنگر پرنٹ سے کھولیں",
            fingerprintEnabledSummary = "فنگر پرنٹ فعال ہے اور پن کا متبادل ہمیشہ دستیاب ہے۔",
            fingerprintAvailableSummary = "فنگر پرنٹ سینسر دستیاب ہے۔ تیز ان لاک کے لیے فعال کریں۔",
            fingerprintNotEnrolledSummary = "ڈیوائس کی سیٹنگز میں کوئی فنگر پرنٹ محفوظ نہیں ہے۔",
            fingerprintNoHardwareSummary = "اس ڈیوائس پر بایومیٹرک سینسر موجود نہیں ہے۔",
            fingerprintUnavailableSummary = "بایومیٹرک تصدیق فی الحال دستیاب نہیں ہے۔",
            fingerprintRequiresPinSummary = "فنگر پرنٹ فعال کرنے سے پہلے سیکیورٹی پن سیٹ کریں۔",
            autoLockSectionTitle = "آٹو لاک کا وقت",
            autoLockSectionSubtitle = "ایپ سے باہر جانے کے بعد کتنی دیر تک ایپ کھلی رہے۔",
            manualLockSectionTitle = "فوری لاک",
            manualLockSubtitle = "ایپ کو فوراً لاک کریں۔",
            lockNowButton = "ابھی لاک کریں",
            lockoutPolicyTitle = "غلط کوششوں سے تحفظ",
            lockoutPolicySummary = "پہلی 4 غلط کوششوں پر تنبیہ، 5ویں کوشش سے بتدریج لاک (30 سیکنڈ سے زیادہ سے زیادہ 24 گھنٹے)، جو ری اسٹارٹ پر بھی برقرار رہتا ہے۔",
            failedAttemptsCounterLabel = { count -> "موجودہ غلط کوششیں: $count" },
            privacyProtectionTitle = "اسکرین اور ریسینٹس پرائیویسی",
            privacyProtectionSummary = "لاک/پن اسکرینز اور ایپ لاک فعال ہونے پر اسکرین شاٹ اور ریسینٹس پیش منظر محفوظ رہتے ہیں۔",
            openSecuritySettingsButton = "سیکیورٹی اور ایپ لاک کھولیں",
            autoLockTimeoutLabel = { timeout ->
                when (timeout) {
                    AutoLockTimeout.IMMEDIATE -> "فوراً"
                    AutoLockTimeout.THIRTY_SECONDS -> "30 سیکنڈ"
                    AutoLockTimeout.ONE_MINUTE -> "1 منٹ"
                    AutoLockTimeout.FIVE_MINUTES -> "5 منٹ"
                    AutoLockTimeout.FIFTEEN_MINUTES -> "15 منٹ"
                }
            },
            themeNameLabel = { pref ->
                when (pref) {
                    ThemePreference.SYSTEM -> "سسٹم"
                    ThemePreference.LIGHT -> "ایمرالڈ لائٹ"
                    ThemePreference.DARK -> "ایمرالڈ ڈارک"
                    ThemePreference.EMERALD_FINANCE -> "ایمرالڈ فنانس"
                    ThemePreference.ROYAL_BANKING -> "رائل بینکنگ"
                    ThemePreference.BLACK_LUXE -> "بلیک لکس"
                    ThemePreference.MODERN_MINIMAL -> "ماڈرن منیمل"
                    ThemePreference.DIGITAL_WEALTH -> "ڈیجیٹل ویلتھ"
                }
            }
        )
    }
}
