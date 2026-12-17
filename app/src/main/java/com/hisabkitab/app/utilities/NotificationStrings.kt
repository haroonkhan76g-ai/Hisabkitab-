package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType

data class NotificationLocalizedStrings(
    val isRtl: Boolean,
    val appDisplayName: String,
    // Channels
    val budgetChannelTitle: String,
    val budgetChannelDesc: String,
    val recurringChannelTitle: String,
    val recurringChannelDesc: String,
    val financialRemindersChannelTitle: String,
    val financialRemindersChannelDesc: String,
    val securityChannelTitle: String,
    val securityChannelDesc: String,
    // Redacted lockscreen/privacy texts
    val redactedPublicTitle: String,
    val redactedBudgetTitle: String,
    val redactedBudgetBody: String,
    val redactedRecurringTitle: String,
    val redactedRecurringBody: String,
    val redactedReminderTitle: String,
    val redactedReminderBody: String,
    val redactedReportTitle: String,
    val redactedReportBody: String,
    val redactedSecurityBody: String,
    // Notification Actions
    val snooze15Action: String,
    val snooze1HourAction: String,
    val markDoneAction: String,
    val skipAction: String,
    // Budget Alerts
    val budgetExceededTitle: (budgetName: String) -> String,
    val budgetThresholdTitle: (percent: Int, budgetName: String) -> String,
    val budgetExceededBody: (budgetName: String, spentText: String, limitText: String) -> String,
    val budgetThresholdBody: (budgetName: String, percent: Int, spentText: String, limitText: String) -> String,
    // Recurring Notifications
    val recurringAutoTitle: (type: TransactionType, title: String) -> String,
    val recurringOverdueTitle: (type: TransactionType, title: String) -> String,
    val recurringDueTitle: (type: TransactionType, title: String) -> String,
    val recurringAutoBody: (amountText: String, category: String, wallet: String, dateText: String) -> String,
    val recurringDueBody: (amountText: String, category: String, wallet: String, dateText: String) -> String,
    // Financial Reminder Notifications
    val reminderOverdueTitle: (title: String) -> String,
    val reminderDueTitle: (title: String) -> String,
    val reminderDefaultBody: (dateTimeText: String, repeatLabel: String) -> String,
    // Security Notifications (always non-sensitive)
    val securityLockoutTitle: String,
    val securityLockoutBody: (durationText: String) -> String,
    val securityBiometricResetTitle: String,
    val securityBiometricResetBody: String,
    // Notification Settings Screen
    val notifSettingsScreenTitle: String,
    val notifSettingsSubtitle: String,
    val osStatusTitle: String,
    val osPermissionMissingWarning: String,
    val osAppBlockedWarning: String,
    val osChannelBlockedWarning: String,
    val osReadyStatusText: String,
    val grantPermissionButton: String,
    val openAndroidSettingsButton: String,
    val channelSettingsButton: String,
    val masterToggleTitle: String,
    val masterToggleSubtitle: String,
    val categoriesSectionTitle: String,
    val budgetToggleTitle: String,
    val budgetToggleSubtitle: String,
    val recurringToggleTitle: String,
    val recurringToggleSubtitle: String,
    val remindersToggleTitle: String,
    val remindersToggleSubtitle: String,
    val securityToggleTitle: String,
    val securityToggleSubtitle: String,
    val behaviorSectionTitle: String,
    val soundTitle: String,
    val soundSubtitle: String,
    val vibrationTitle: String,
    val vibrationSubtitle: String,
    val privacyTitle: String,
    val privacySubtitle: String,
    val catchUpTitle: String,
    val catchUpSubtitle: String,
    val defaultSnoozeLabel: String,
    val defaultTimeLabel: String,
    val languageLabel: String,
    val channelsHealthTitle: String,
    val channelEnabledLabel: String,
    val channelBlockedLabel: String,
    val historySectionTitle: String,
    val historyEmptyText: String,
    val clearHistoryButton: String,
    val openBudgetRulesAction: String,
    val openRecurringAction: String,
    val openRemindersAction: String,
    val savedToast: String,
    // Financial Reminders Screen
    val remindersScreenTitle: String,
    val remindersBannerNote: String,
    val addReminderButton: String,
    val editReminderTitle: String,
    val newReminderTitle: String,
    val titleFieldLabel: String,
    val descriptionFieldLabel: String,
    val dateLabel: String,
    val timeLabel: String,
    val repeatLabel: String,
    val soundLabel: String,
    val saveButton: String,
    val cancelButton: String,
    val pendingTab: String,
    val pausedTab: String,
    val completedTab: String,
    val historyTab: String,
    val emptyPendingText: String,
    val emptyPausedText: String,
    val emptyCompletedText: String,
    val snoozeAction: String,
    val completeAction: String,
    val reopenAction: String,
    val pauseAction: String,
    val resumeAction: String,
    val editAction: String,
    val deleteAction: String,
    val confirmDeleteTitle: String,
    val confirmDeleteBody: (title: String) -> String,
    val checkDueNowAction: String,
    val deliveryStatusLabel: (NotificationDeliveryStatus) -> String,
    val repeatOptionLabel: (FinancialReminderRepeat) -> String,
    val reminderStatusLabel: (FinancialReminderStatus) -> String,
    val categoryLabel: (NotificationCategory) -> String
)

object NotificationStrings {
    fun forLanguage(language: ReportLanguage): NotificationLocalizedStrings = when (language) {
        ReportLanguage.ENGLISH -> english()
        ReportLanguage.URDU -> urdu()
    }

    fun formatSnoozeOption(minutes: Int, language: ReportLanguage): String {
        return when (language) {
            ReportLanguage.ENGLISH -> when (minutes) {
                15 -> "15 min"
                30 -> "30 min"
                60 -> "1 hour"
                1440 -> "1 day"
                else -> "$minutes min"
            }

            ReportLanguage.URDU -> when (minutes) {
                15 -> "15 منٹ"
                30 -> "30 منٹ"
                60 -> "1 گھنٹہ"
                1440 -> "1 دن"
                else -> "$minutes منٹ"
            }
        }
    }

    private fun english(): NotificationLocalizedStrings = NotificationLocalizedStrings(
        isRtl = false,
        appDisplayName = "HisabKitab",
        budgetChannelTitle = "Budget Alerts",
        budgetChannelDesc = "Alerts when spending reaches configured thresholds or exceeds a budget limit.",
        recurringChannelTitle = "Recurring Transaction Reminders",
        recurringChannelDesc = "Due-date reminders, overdue alerts, and auto-recorded confirmations for recurring schedules.",
        financialRemindersChannelTitle = "Financial Reminders",
        financialRemindersChannelDesc = "Custom financial reminders and scheduled summary notices without creating transactions.",
        securityChannelTitle = "Security Notifications",
        securityChannelDesc = "Non-sensitive device security alerts such as App Lock lockout and biometric status changes.",
        redactedPublicTitle = "HisabKitab Update",
        redactedBudgetTitle = "Budget Alert",
        redactedBudgetBody = "A budget threshold was reached. Unlock HisabKitab to view details.",
        redactedRecurringTitle = "Recurring Schedule Reminder",
        redactedRecurringBody = "You have a scheduled recurring update. Unlock HisabKitab to review.",
        redactedReminderTitle = "Financial Reminder",
        redactedReminderBody = "You have a pending financial reminder. Unlock HisabKitab to view.",
        redactedReportTitle = "Financial Report Ready",
        redactedReportBody = "A scheduled financial summary is ready. Unlock HisabKitab to view.",
        redactedSecurityBody = "Security status updated. Open HisabKitab Security Settings to review.",
        snooze15Action = "Snooze 15m",
        snooze1HourAction = "Snooze 1h",
        markDoneAction = "Mark Done",
        skipAction = "Skip",
        budgetExceededTitle = { name -> "Budget Exceeded: $name" },
        budgetThresholdTitle = { pct, name -> "Budget Alert ($pct%): $name" },
        budgetExceededBody = { name, spent, limit -> "$name exceeded its limit ($spent spent of $limit)." },
        budgetThresholdBody = { name, pct, spent, limit -> "$name reached $pct% ($spent of $limit)." },
        recurringAutoTitle = { type, title ->
            val kind = if (type == TransactionType.INCOME) "Income" else "Expense"
            "Recurring $kind Recorded: $title"
        },
        recurringOverdueTitle = { type, title ->
            val kind = if (type == TransactionType.INCOME) "Income" else "Expense"
            "Overdue Recurring $kind: $title"
        },
        recurringDueTitle = { type, title ->
            val kind = if (type == TransactionType.INCOME) "Income" else "Expense"
            "Recurring $kind Due: $title"
        },
        recurringAutoBody = { amt, cat, wallet, date ->
            "$amt ($cat) recorded in $wallet for $date."
        },
        recurringDueBody = { amt, cat, wallet, date ->
            "$amt • $cat • $wallet ($date). Tap to confirm, skip, or snooze."
        },
        reminderOverdueTitle = { title -> "Overdue Reminder: $title" },
        reminderDueTitle = { title -> "Reminder: $title" },
        reminderDefaultBody = { dateTime, repeat -> "$dateTime • $repeat • Reminder only (no transaction created)." },
        securityLockoutTitle = "Security Lockout Activated",
        securityLockoutBody = { dur -> "App Lock temporarily locked after repeated failed PIN attempts ($dur)." },
        securityBiometricResetTitle = "Fingerprint Unlock Disabled",
        securityBiometricResetBody = "Device fingerprint enrollment changed. Re-enable fingerprint unlock in Security Settings.",
        notifSettingsScreenTitle = "Notifications & Privacy",
        notifSettingsSubtitle = "Manage channels, sound, vibration, privacy & offline reminders",
        osStatusTitle = "Device Notification Status",
        osPermissionMissingWarning = "Android notification permission (POST_NOTIFICATIONS) is denied. Reminders are saved locally but cannot appear in the status bar until enabled.",
        osAppBlockedWarning = "Notifications for HisabKitab are turned off in Android System Settings.",
        osChannelBlockedWarning = "One or more notification channels are blocked in Android System Settings.",
        osReadyStatusText = "System notification permission and all enabled channels are active.",
        grantPermissionButton = "Grant Permission",
        openAndroidSettingsButton = "Open Android Notification Settings",
        channelSettingsButton = "Channel Settings",
        masterToggleTitle = "Enable Notifications",
        masterToggleSubtitle = "Master switch for all local notifications in HisabKitab",
        categoriesSectionTitle = "Notification Categories",
        budgetToggleTitle = "Budget Alerts",
        budgetToggleSubtitle = "Threshold and over-limit spending alerts",
        recurringToggleTitle = "Recurring Transaction Reminders",
        recurringToggleSubtitle = "Due, overdue, and auto-recorded schedule alerts",
        remindersToggleTitle = "Financial Reminders",
        remindersToggleSubtitle = "Custom standalone payment & follow-up reminders",
        securityToggleTitle = "Security Notifications",
        securityToggleSubtitle = "Lockout and biometric enrollment notices (never shows PINs or balances)",
        behaviorSectionTitle = "Sound, Privacy & Behavior",
        soundTitle = "Notification Sound",
        soundSubtitle = "Play sound when notifications arrive",
        vibrationTitle = "Vibration",
        vibrationSubtitle = "Vibrate for alerts and reminders",
        privacyTitle = "Hide Sensitive Financial Info",
        privacySubtitle = "Hide rupee amounts, wallets, and details in notification previews & lockscreen",
        catchUpTitle = "Catch Up Missed Reminders",
        catchUpSubtitle = "Deliver missed alerts after reboot or offline period",
        defaultSnoozeLabel = "Default Snooze Duration",
        defaultTimeLabel = "Default Reminder Time",
        languageLabel = "Notification & Reminder Language",
        channelsHealthTitle = "Notification Channels (4 Standardized)",
        channelEnabledLabel = "Active in Android",
        channelBlockedLabel = "Blocked in Android",
        historySectionTitle = "Notification Delivery History",
        historyEmptyText = "No notification deliveries logged yet.",
        clearHistoryButton = "Clear Log",
        openBudgetRulesAction = "Budget Threshold Rules",
        openRecurringAction = "Recurring Schedules",
        openRemindersAction = "Open Financial Reminders",
        savedToast = "Notification preferences saved.",
        remindersScreenTitle = "Financial Reminders",
        remindersBannerNote = "Offline reminders only — Financial Reminders never create transactions automatically.",
        addReminderButton = "New Reminder",
        editReminderTitle = "Edit Financial Reminder",
        newReminderTitle = "New Financial Reminder",
        titleFieldLabel = "Reminder Title",
        descriptionFieldLabel = "Optional Note / Description",
        dateLabel = "Date",
        timeLabel = "Time",
        repeatLabel = "Repeat Schedule",
        soundLabel = "Play Notification Sound",
        saveButton = "Save Reminder",
        cancelButton = "Cancel",
        pendingTab = "Pending",
        pausedTab = "Paused",
        completedTab = "Completed",
        historyTab = "History",
        emptyPendingText = "No pending financial reminders. Tap New Reminder to schedule one.",
        emptyPausedText = "No paused reminders.",
        emptyCompletedText = "No completed reminders yet.",
        snoozeAction = "Snooze",
        completeAction = "Complete",
        reopenAction = "Reopen",
        pauseAction = "Pause",
        resumeAction = "Resume",
        editAction = "Edit",
        deleteAction = "Delete",
        confirmDeleteTitle = "Delete Reminder?",
        confirmDeleteBody = { title -> "Delete \"$title\"? Scheduled reminders and active alerts for this item will be canceled." },
        checkDueNowAction = "Check Due Now",
        deliveryStatusLabel = { status ->
            when (status) {
                NotificationDeliveryStatus.POSTED -> "Delivered"
                NotificationDeliveryStatus.SKIPPED_NO_PERMISSION -> "Blocked (No Permission)"
                NotificationDeliveryStatus.SKIPPED_DISABLED -> "Skipped (Disabled / Channel Off)"
                NotificationDeliveryStatus.NOT_APPLICABLE -> "Scheduled"
            }
        },
        repeatOptionLabel = { it.labelEn },
        reminderStatusLabel = { it.labelEn },
        categoryLabel = { cat ->
            when (cat) {
                NotificationCategory.BUDGET_ALERTS -> "Budget Alerts"
                NotificationCategory.RECURRING_REMINDERS -> "Recurring"
                NotificationCategory.FINANCIAL_REMINDERS -> "Reminders"
                NotificationCategory.SECURITY_NOTIFICATIONS -> "Security"
            }
        }
    )

    private fun urdu(): NotificationLocalizedStrings = NotificationLocalizedStrings(
        isRtl = true,
        appDisplayName = "حساب کتاب",
        budgetChannelTitle = "بجٹ الرٹس",
        budgetChannelDesc = "جب اخراجات مقررہ حد تک پہنچیں یا حد سے بڑھ جائیں تو الرٹ۔",
        recurringChannelTitle = "بار بار لین دین کی یاددہانیاں",
        recurringChannelDesc = "مقررہ تاریخ کی یاددہانیاں اور خودکار اندراج کی اطلاعات۔",
        financialRemindersChannelTitle = "مالی یاددہانیاں",
        financialRemindersChannelDesc = "کسٹم مالی یاددہانیاں جو خودکار لین دین نہیں بناتیں۔",
        securityChannelTitle = "سیکیورٹی اطلاعات",
        securityChannelDesc = "ایپ لاک اور فنگر پرنٹ سیکیورٹی سے متعلق غیر حساس اطلاعات۔",
        redactedPublicTitle = "حساب کتاب اطلاع",
        redactedBudgetTitle = "بجٹ الرٹ",
        redactedBudgetBody = "بجٹ کی حد کے قریب یا تجاوز کی اطلاع۔ تفصیل کے لیے ایپ ان لاک کریں۔",
        redactedRecurringTitle = "بار بار لین دین کی یاددہانی",
        redactedRecurringBody = "ایک مقررہ لین دین کی اطلاع موجود ہے۔ دیکھنے کے لیے ان لاک کریں۔",
        redactedReminderTitle = "مالی یاددہانی",
        redactedReminderBody = "آپ کی ایک مالی یاددہانی موجود ہے۔ دیکھنے کے لیے ایپ ان لاک کریں۔",
        redactedReportTitle = "مالی رپورٹ تیار ہے",
        redactedReportBody = "شیڈول شدہ مالی خلاصہ تیار ہے۔ دیکھنے کے لیے ایپ ان لاک کریں۔",
        redactedSecurityBody = "سیکیورٹی کی صورتحال اپ ڈیٹ ہوئی۔ جائزہ لینے کے لیے سیکیورٹی ترتیبات کھولیں۔",
        snooze15Action = "15 منٹ موخر",
        snooze1HourAction = "1 گھنٹہ موخر",
        markDoneAction = "مکمل کریں",
        skipAction = "چھوڑیں",
        budgetExceededTitle = { name -> "بجٹ حد سے تجاوز: $name" },
        budgetThresholdTitle = { pct, name -> "بجٹ الرٹ ($pct%): $name" },
        budgetExceededBody = { name, spent, limit -> "$name اپنی حد سے بڑھ گیا ($spent / $limit)۔" },
        budgetThresholdBody = { name, pct, spent, limit -> "$name $pct% تک پہنچ گیا ($spent / $limit)۔" },
        recurringAutoTitle = { type, title ->
            val kind = if (type == TransactionType.INCOME) "آمدنی" else "خرچ"
            "خودکار $kind درج: $title"
        },
        recurringOverdueTitle = { type, title ->
            val kind = if (type == TransactionType.INCOME) "آمدنی" else "خرچ"
            "زائد المیعاد $kind: $title"
        },
        recurringDueTitle = { type, title ->
            val kind = if (type == TransactionType.INCOME) "آمدنی" else "خرچ"
            "واجب الادا $kind: $title"
        },
        recurringAutoBody = { amt, cat, wallet, date ->
            "$amt ($cat) والٹ $wallet میں تاریخ $date کو درج کر دیا گیا۔"
        },
        recurringDueBody = { amt, cat, wallet, date ->
            "$amt • $cat • $wallet ($date)۔ تصدیق، موخر یا چھوڑنے کے لیے ٹیپ کریں۔"
        },
        reminderOverdueTitle = { title -> "زائد المیعاد یاددہانی: $title" },
        reminderDueTitle = { title -> "یاددہانی: $title" },
        reminderDefaultBody = { dateTime, repeat -> "$dateTime • $repeat • صرف یاددہانی (کوئی لین دین نہیں بنایا گیا)۔" },
        securityLockoutTitle = "سیکیورٹی لاک آؤٹ فعال",
        securityLockoutBody = { dur -> "بار بار غلط پن درج کرنے پر ایپ لاک عارضی طور پر بند کر دیا گیا ($dur)۔" },
        securityBiometricResetTitle = "فنگر پرنٹ ان لاک بند کر دیا گیا",
        securityBiometricResetBody = "ڈیوائس کے فنگر پرنٹ میں تبدیلی کی وجہ سے بائیومیٹرک ان لاک بند ہے۔ سیکیورٹی ترتیبات چیک کریں۔",
        notifSettingsScreenTitle = "اطلاعات اور رازداری",
        notifSettingsSubtitle = "چینلز، آواز، وائبریشن، پرائیویسی اور آف لائن یاددہانیاں",
        osStatusTitle = "ڈیوائس کی اطلاعاتی حیثیت",
        osPermissionMissingWarning = "اینڈرائیڈ اطلاع کی اجازت (POST_NOTIFICATIONS) بند ہے۔ یاددہانیاں ایپ میں محفوظ ہیں مگر اسٹیٹس بار پر نہیں آئیں گی۔",
        osAppBlockedWarning = "اینڈرائیڈ سسٹم سیٹنگز میں حساب کتاب کی اطلاعات بند ہیں۔",
        osChannelBlockedWarning = "سسٹم سیٹنگز میں ایک یا زیادہ نوٹیفکیشن چینلز بند ہیں۔",
        osReadyStatusText = "اطلاعات کی اجازت اور تمام فعال چینلز درست کام کر رہے ہیں۔",
        grantPermissionButton = "اجازت دیں",
        openAndroidSettingsButton = "اینڈرائیڈ نوٹیفکیشن سیٹنگز کھولیں",
        channelSettingsButton = "چینل سیٹنگز",
        masterToggleTitle = "تمام اطلاعات فعال کریں",
        masterToggleSubtitle = "حساب کتاب کی تمام مقامی اطلاعات کا مرکزی سوئچ",
        categoriesSectionTitle = "اطلاعات کے زمرے",
        budgetToggleTitle = "بجٹ الرٹس",
        budgetToggleSubtitle = "بجٹ کی حد اور تجاوز کے الرٹس",
        recurringToggleTitle = "بار بار لین دین کی یاددہانیاں",
        recurringToggleSubtitle = "مقررہ اور خودکار لین دین کی اطلاعات",
        remindersToggleTitle = "مالی یاددہانیاں",
        remindersToggleSubtitle = "ادائیگی اور فالو اپ کی ذاتی یاددہانیاں",
        securityToggleTitle = "سیکیورٹی اطلاعات",
        securityToggleSubtitle = "لاک آؤٹ اور بائیومیٹرک تبدیلی کی غیر حساس اطلاعات",
        behaviorSectionTitle = "آواز، رازداری اور طرزِ عمل",
        soundTitle = "اطلاع کی آواز",
        soundSubtitle = "اطلاع آنے پر آواز چلائیں",
        vibrationTitle = "وائبریشن",
        vibrationSubtitle = "الرٹس اور یاددہانیوں کے لیے وائبریشن",
        privacyTitle = "حساس مالی معلومات چھپائیں",
        privacySubtitle = "لاک اسکرین اور اطلاعات میں رقم اور والٹ کی تفصیلات چھپائیں",
        catchUpTitle = "رہ جانے والی یاددہانیاں دکھائیں",
        catchUpSubtitle = "فون ری بوٹ یا آف لائن وقفے کے بعد رہ جانے والے الرٹس بھیجیں",
        defaultSnoozeLabel = "ڈیفالٹ اسنوز دورانیہ",
        defaultTimeLabel = "ڈیفالٹ یاددہانی وقت",
        languageLabel = "اطلاعات اور یاددہانی کی زبان",
        channelsHealthTitle = "اطلاعاتی چینلز (4 معیاری چینلز)",
        channelEnabledLabel = "اینڈرائیڈ میں فعال",
        channelBlockedLabel = "اینڈرائیڈ میں بند",
        historySectionTitle = "اطلاعات کی ترسیل کا ریکارڈ",
        historyEmptyText = "ابھی تک کوئی اطلاع لاگ نہیں ہوئی۔",
        clearHistoryButton = "ریکارڈ صاف کریں",
        openBudgetRulesAction = "بجٹ الرٹ قوانین",
        openRecurringAction = "بار بار شیڈولز",
        openRemindersAction = "مالی یاددہانیاں کھولیں",
        savedToast = "اطلاعات کی ترجیحات محفوظ ہو گئیں۔",
        remindersScreenTitle = "مالی یاددہانیاں",
        remindersBannerNote = "صرف آف لائن یاددہانیاں — مالی یاددہانیاں خودکار لین دین نہیں بناتیں۔",
        addReminderButton = "نئی یاددہانی",
        editReminderTitle = "یاددہانی میں ترمیم",
        newReminderTitle = "نئی مالی یاددہانی",
        titleFieldLabel = "یاددہانی کا عنوان",
        descriptionFieldLabel = "اختیاری نوٹ / تفصیل",
        dateLabel = "تاریخ",
        timeLabel = "وقت",
        repeatLabel = "تکرار کا شیڈول",
        soundLabel = "اطلاع کی آواز چلائیں",
        saveButton = "محفوظ کریں",
        cancelButton = "منسوخ کریں",
        pendingTab = "باقی",
        pausedTab = "روکی ہوئی",
        completedTab = "مکمل",
        historyTab = "ریکارڈ",
        emptyPendingText = "کوئی باقی مالی یاددہانی نہیں ہے۔ نئی یاددہانی شامل کریں۔",
        emptyPausedText = "کوئی روکی ہوئی یاددہانی نہیں۔",
        emptyCompletedText = "ابھی کوئی مکمل یاددہانی نہیں۔",
        snoozeAction = "موخر",
        completeAction = "مکمل",
        reopenAction = "دوبارہ کھولیں",
        pauseAction = "روکیں",
        resumeAction = "بحال کریں",
        editAction = "ترمیم",
        deleteAction = "حذف کریں",
        confirmDeleteTitle = "یاددہانی حذف کریں؟",
        confirmDeleteBody = { title -> "کیا آپ \"$title\" کو حذف کرنا چاہتے ہیں؟ اس کی شیڈول شدہ یاددہانیاں منسوخ ہو جائیں گی۔" },
        checkDueNowAction = "ابھی چیک کریں",
        deliveryStatusLabel = { status ->
            when (status) {
                NotificationDeliveryStatus.POSTED -> "بھیجی گئی"
                NotificationDeliveryStatus.SKIPPED_NO_PERMISSION -> "رکی ہوئی (اجازت نہیں)"
                NotificationDeliveryStatus.SKIPPED_DISABLED -> "رکی ہوئی (بند ہے)"
                NotificationDeliveryStatus.NOT_APPLICABLE -> "شیڈول شدہ"
            }
        },
        repeatOptionLabel = { it.labelUr },
        reminderStatusLabel = { it.labelUr },
        categoryLabel = { cat ->
            when (cat) {
                NotificationCategory.BUDGET_ALERTS -> "بجٹ الرٹس"
                NotificationCategory.RECURRING_REMINDERS -> "بار بار لین دین"
                NotificationCategory.FINANCIAL_REMINDERS -> "یاددہانیاں"
                NotificationCategory.SECURITY_NOTIFICATIONS -> "سیکیورٹی"
            }
        }
    )

    fun formatBudgetSummaryForLocale(
        budgetName: String,
        thresholdPercent: Int,
        spentRupees: Long,
        effectiveLimitRupees: Long,
        language: ReportLanguage
    ): Pair<String, String> {
        val strings = forLanguage(language)
        val spentText = CurrencyFormatter.formatRupees(spentRupees, CurrencyOption.PKR)
        val limitText = CurrencyFormatter.formatRupees(effectiveLimitRupees.coerceAtLeast(0L), CurrencyOption.PKR)
        val title = if (thresholdPercent >= BudgetCalculator.EXCEEDED_THRESHOLD_PERCENT) {
            strings.budgetExceededTitle(budgetName)
        } else {
            strings.budgetThresholdTitle(thresholdPercent, budgetName)
        }
        val body = if (thresholdPercent >= BudgetCalculator.EXCEEDED_THRESHOLD_PERCENT) {
            strings.budgetExceededBody(budgetName, spentText, limitText)
        } else {
            strings.budgetThresholdBody(budgetName, thresholdPercent, spentText, limitText)
        }
        return title to body
    }
}
