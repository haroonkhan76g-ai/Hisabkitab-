package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.ReportLanguage
import java.util.Calendar

data class RecurringLocalizedLabels(
    val language: ReportLanguage,
    val title: String,
    val subtitle: String,
    val backLabel: String,
    val addRecurringLabel: String,
    val editRecurringLabel: String,
    val saveLabel: String,
    val cancelLabel: String,
    val confirmLabel: String,
    val confirmAndRecordLabel: String,
    val skipLabel: String,
    val snoozeLabel: String,
    val pauseLabel: String,
    val resumeLabel: String,
    val editLabel: String,
    val deleteLabel: String,
    val viewDetailsLabel: String,
    val syncNowLabel: String,
    val allTabLabel: String,
    val activeLabel: String,
    val pausedLabel: String,
    val completedLabel: String,
    val upcomingTabLabel: String,
    val remindersTabLabel: String,
    val historyTabLabel: String,
    val activeSchedulesMetric: String,
    val pendingRemindersMetric: String,
    val monthlyProjectedInflow: String,
    val monthlyProjectedOutflow: String,
    val overdueRemindersTitle: String,
    val dueRemindersTitle: String,
    val upcomingOccurrencesTitle: String,
    val executionHistoryTitle: String,
    val scheduleSettingsNote: String,
    val deleteWarningTitle: String,
    val deleteWarningBody: String,
    val titleFieldLabel: String,
    val amountFieldLabel: String,
    val wholeRupeesHelper: String,
    val typeLabel: String,
    val incomeLabel: String,
    val expenseLabel: String,
    val categoryLabel: String,
    val walletLabel: String,
    val descriptionOptionalLabel: String,
    val frequencyLabel: String,
    val startDateLabel: String,
    val endDateOptionalLabel: String,
    val noEndDateLabel: String,
    val clearEndDateLabel: String,
    val nextDueDateLabel: String,
    val recordingMethodLabel: String,
    val automaticDesc: String,
    val reminderDesc: String,
    val reminderSettingsTitle: String,
    val enableReminderLabel: String,
    val reminderTimeLabel: String,
    val soundEnabledLabel: String,
    val pauseOnSaveLabel: String,
    val changeNextDueLabel: String,
    val switchMethodLabel: String,
    val selectWeekdaysLabel: String,
    val dayOfMonthLabel: String,
    val monthAndDayLabel: String,
    val customIntervalLabel: String,
    val customUnitLabel: String,
    val snoozeDialogTitle: String,
    val reminderDetailTitle: String,
    val emptySchedulesTitle: String,
    val emptySchedulesBody: String,
    val emptyHistoryTitle: String,
    val emptyHistoryBody: String,
    val retryLabel: String,
    val notificationHistoryLabel: String,
    val permissionMissingWarning: String
) {
    fun frequencyLabel(freq: RecurringFrequency): String = when (language) {
        ReportLanguage.ENGLISH -> freq.label
        ReportLanguage.URDU -> when (freq) {
            RecurringFrequency.DAILY -> "روزانہ"
            RecurringFrequency.WEEKLY -> "ہفتہ وار"
            RecurringFrequency.MONTHLY -> "ماہانہ"
            RecurringFrequency.YEARLY -> "سالانہ"
            RecurringFrequency.CUSTOM -> "مخصوص"
        }
    }

    fun customUnitLabel(unit: RecurringCustomUnit): String = when (language) {
        ReportLanguage.ENGLISH -> unit.label
        ReportLanguage.URDU -> when (unit) {
            RecurringCustomUnit.DAYS -> "دن"
            RecurringCustomUnit.WEEKS -> "ہفتے"
            RecurringCustomUnit.MONTHS -> "ماہ"
            RecurringCustomUnit.YEARS -> "سال"
        }
    }

    fun recordingMethodLabel(method: RecurringRecordingMethod): String = when (language) {
        ReportLanguage.ENGLISH -> method.label
        ReportLanguage.URDU -> when (method) {
            RecurringRecordingMethod.AUTOMATIC -> "خودکار اندراج"
            RecurringRecordingMethod.REMINDER_CONFIRMATION -> "یاددہانی اور تصدیق"
        }
    }

    fun statusLabel(status: RecurringStatus): String = when (language) {
        ReportLanguage.ENGLISH -> status.label
        ReportLanguage.URDU -> when (status) {
            RecurringStatus.ACTIVE -> "فعال"
            RecurringStatus.PAUSED -> "موقوف"
            RecurringStatus.COMPLETED -> "مکمل"
        }
    }

    fun executionStatusLabel(status: RecurringExecutionStatus): String = when (language) {
        ReportLanguage.ENGLISH -> status.label
        ReportLanguage.URDU -> when (status) {
            RecurringExecutionStatus.AUTO_RECORDED -> "خودکار درج"
            RecurringExecutionStatus.CONFIRMED_RECORDED -> "تصدیق شدہ"
            RecurringExecutionStatus.PENDING_CONFIRMATION -> "تصدیق کا منتظر"
            RecurringExecutionStatus.OVERDUE -> "تاخیر شدہ یاددہانی"
            RecurringExecutionStatus.SNOOZED -> "مؤخر شدہ"
            RecurringExecutionStatus.SKIPPED -> "چھوڑا گیا"
            RecurringExecutionStatus.FAILED -> "ناکام"
        }
    }

    fun notificationStatusLabel(status: NotificationDeliveryStatus): String = when (language) {
        ReportLanguage.ENGLISH -> status.label
        ReportLanguage.URDU -> when (status) {
            NotificationDeliveryStatus.POSTED -> "اطلاع بھیجی گئی"
            NotificationDeliveryStatus.SKIPPED_DISABLED -> "اطلاعات بند ہیں"
            NotificationDeliveryStatus.SKIPPED_NO_PERMISSION -> "اجازت درکار ہے"
            NotificationDeliveryStatus.NOT_APPLICABLE -> "اطلاع نہیں"
        }
    }

    fun weekdayShortLabel(calendarDayOfWeek: Int): String = when (language) {
        ReportLanguage.ENGLISH -> when (calendarDayOfWeek) {
            Calendar.SUNDAY -> "Sun"
            Calendar.MONDAY -> "Mon"
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            Calendar.SATURDAY -> "Sat"
            else -> ""
        }
        ReportLanguage.URDU -> when (calendarDayOfWeek) {
            Calendar.SUNDAY -> "اتوار"
            Calendar.MONDAY -> "پیر"
            Calendar.TUESDAY -> "منگل"
            Calendar.WEDNESDAY -> "بدھ"
            Calendar.THURSDAY -> "جمعرات"
            Calendar.FRIDAY -> "جمعہ"
            Calendar.SATURDAY -> "ہفتہ"
            else -> ""
        }
    }
}

object RecurringStrings {
    private val english = RecurringLocalizedLabels(
        language = ReportLanguage.ENGLISH,
        title = "Recurring Transactions",
        subtitle = "Scheduled income, bills, reminders & automation",
        backLabel = "Back",
        addRecurringLabel = "New Schedule",
        editRecurringLabel = "Edit Schedule",
        saveLabel = "Save Schedule",
        cancelLabel = "Cancel",
        confirmLabel = "Confirm",
        confirmAndRecordLabel = "Confirm & Record",
        skipLabel = "Skip",
        snoozeLabel = "Remind Later",
        pauseLabel = "Pause",
        resumeLabel = "Resume",
        editLabel = "Edit",
        deleteLabel = "Delete",
        viewDetailsLabel = "Details",
        syncNowLabel = "Check Due Now",
        allTabLabel = "Schedules",
        activeLabel = "Active",
        pausedLabel = "Paused",
        completedLabel = "Completed",
        upcomingTabLabel = "Upcoming",
        remindersTabLabel = "Reminders",
        historyTabLabel = "History",
        activeSchedulesMetric = "Active",
        pendingRemindersMetric = "Action Needed",
        monthlyProjectedInflow = "Est. Monthly In",
        monthlyProjectedOutflow = "Est. Monthly Out",
        overdueRemindersTitle = "Overdue Reminders",
        dueRemindersTitle = "Reminders Awaiting Confirmation",
        upcomingOccurrencesTitle = "Upcoming Due Dates",
        executionHistoryTitle = "Execution & Notification Log",
        scheduleSettingsNote = "Schedules do not affect balances or reports until recorded.",
        deleteWarningTitle = "Delete Recurring Schedule?",
        deleteWarningBody = "Only the future schedule will be removed. All previously recorded transactions and balances remain untouched.",
        titleFieldLabel = "Schedule Title",
        amountFieldLabel = "Amount",
        wholeRupeesHelper = "Whole rupees only (no decimals or paisa)",
        typeLabel = "Transaction Type",
        incomeLabel = "Income",
        expenseLabel = "Expense",
        categoryLabel = "Category",
        walletLabel = "Wallet",
        descriptionOptionalLabel = "Description (Optional)",
        frequencyLabel = "Recurrence Frequency",
        startDateLabel = "Start Date",
        endDateOptionalLabel = "End Date",
        noEndDateLabel = "No end date (repeats indefinitely)",
        clearEndDateLabel = "Clear",
        nextDueDateLabel = "Next Due Date",
        recordingMethodLabel = "Recording Method",
        automaticDesc = "Records automatically on due date without manual steps.",
        reminderDesc = "Sends a reminder first and records only when you confirm.",
        reminderSettingsTitle = "Reminder & Sound Preferences",
        enableReminderLabel = "Send notification reminder",
        reminderTimeLabel = "Reminder Time",
        soundEnabledLabel = "Notification sound",
        pauseOnSaveLabel = "Start paused",
        changeNextDueLabel = "Change Next Due Date",
        switchMethodLabel = "Switch Recording Method",
        selectWeekdaysLabel = "Repeat on Weekdays",
        dayOfMonthLabel = "Day of Month (1–31, clamps to month end)",
        monthAndDayLabel = "Annual Month & Day (Feb 29 clamps to Feb 28 in non-leap years)",
        customIntervalLabel = "Every",
        customUnitLabel = "Unit",
        snoozeDialogTitle = "Snooze Reminder",
        reminderDetailTitle = "Recurring Reminder Details",
        emptySchedulesTitle = "No Recurring Schedules Yet",
        emptySchedulesBody = "Create automated salaries, rent, subscriptions, or bill reminders that stay offline.",
        emptyHistoryTitle = "No Execution History Yet",
        emptyHistoryBody = "Auto-recorded transactions, confirmations, skips, and notification logs appear here.",
        retryLabel = "Retry",
        notificationHistoryLabel = "Notification",
        permissionMissingWarning = "Notifications permission is off. Enable notification permission in Settings to receive system alerts."
    )

    private val urdu = RecurringLocalizedLabels(
        language = ReportLanguage.URDU,
        title = "مسلسل لین دین",
        subtitle = "مقررہ آمدنی، بل، یاددہانیاں اور خودکار اندراج",
        backLabel = "واپس",
        addRecurringLabel = "نیا شیڈول",
        editRecurringLabel = "شیڈول میں ترمیم",
        saveLabel = "شیڈول محفوظ کریں",
        cancelLabel = "منسوخ کریں",
        confirmLabel = "تصدیق کریں",
        confirmAndRecordLabel = "تصدیق اور اندراج کریں",
        skipLabel = "چھوڑ دیں",
        snoozeLabel = "بعد میں یاد دلائیں",
        pauseLabel = "موقوف کریں",
        resumeLabel = "دوبارہ چلائیں",
        editLabel = "ترمیم",
        deleteLabel = "حذف کریں",
        viewDetailsLabel = "تفصیلات",
        syncNowLabel = "ابھی جانچیں",
        allTabLabel = "شیڈولز",
        activeLabel = "فعال",
        pausedLabel = "موقوف",
        completedLabel = "مکمل",
        upcomingTabLabel = "آنے والے",
        remindersTabLabel = "یاددہانیاں",
        historyTabLabel = "ریکارڈ",
        activeSchedulesMetric = "فعال",
        pendingRemindersMetric = "توجہ درکار",
        monthlyProjectedInflow = "متوقع ماہانہ آمدنی",
        monthlyProjectedOutflow = "متوقع ماہانہ خرچ",
        overdueRemindersTitle = "تاخیر شدہ یاددہانیاں",
        dueRemindersTitle = "تصدیق کے منتظر لین دین",
        upcomingOccurrencesTitle = "آنے والی مقررہ تاریخیں",
        executionHistoryTitle = "کارروائی اور اطلاعات کا ریکارڈ",
        scheduleSettingsNote = "اندراج ہونے تک شیڈول بیلنس یا رپورٹس کو متاثر نہیں کرتے۔",
        deleteWarningTitle = "مسلسل شیڈول حذف کریں؟",
        deleteWarningBody = "صرف آئندہ شیڈول حذف ہوگا۔ پہلے سے درج شدہ لین دین اور والٹ بیلنس محفوظ رہیں گے۔",
        titleFieldLabel = "شیڈول کا نام",
        amountFieldLabel = "رقم",
        wholeRupeesHelper = "صرف مکمل روپے درج کریں (اعشاریہ کے بغیر)",
        typeLabel = "لین دین کی قسم",
        incomeLabel = "آمدنی",
        expenseLabel = "خرچ",
        categoryLabel = "زمرہ",
        walletLabel = "والٹ",
        descriptionOptionalLabel = "تفصیل (اختیاری)",
        frequencyLabel = "تکرار کی مدت",
        startDateLabel = "شروع ہونے کی تاریخ",
        endDateOptionalLabel = "ختم ہونے کی تاریخ",
        noEndDateLabel = "کوئی اختتامی تاریخ نہیں",
        clearEndDateLabel = "صاف کریں",
        nextDueDateLabel = "اگلی مقررہ تاریخ",
        recordingMethodLabel = "اندراج کا طریقہ",
        automaticDesc = "مقررہ تاریخ پر خودکار طریقے سے درج ہو جائے گا۔",
        reminderDesc = "پہلے یاددہانی بھیجے گا اور صرف آپ کی تصدیق پر درج ہوگا۔",
        reminderSettingsTitle = "یاددہانی اور آواز کی ترتیبات",
        enableReminderLabel = "اطلاع کی یاددہانی بھیجیں",
        reminderTimeLabel = "یاددہانی کا وقت",
        soundEnabledLabel = "اطلاع کی آواز",
        pauseOnSaveLabel = "موقوف حالت میں شروع کریں",
        changeNextDueLabel = "اگلی تاریخ تبدیل کریں",
        switchMethodLabel = "اندراج کا طریقہ بدلیں",
        selectWeekdaysLabel = "ہفتے کے دن منتخب کریں",
        dayOfMonthLabel = "مہینے کی تاریخ (1 تا 31)",
        monthAndDayLabel = "سالانہ مہینہ اور تاریخ",
        customIntervalLabel = "ہر",
        customUnitLabel = "مدت",
        snoozeDialogTitle = "یاددہانی مؤخر کریں",
        reminderDetailTitle = "یاددہانی کی تفصیلات",
        emptySchedulesTitle = "ابھی کوئی مسلسل شیڈول نہیں",
        emptySchedulesBody = "تنخواہ، کرایہ، بل یا سبسکرپشن کے آف لائن شیڈول بنائیں۔",
        emptyHistoryTitle = "ابھی تک کوئی ریکارڈ نہیں",
        emptyHistoryBody = "خودکار اندراج، تصدیق، چھوڑے گئے اور اطلاعات کے ریکارڈ یہاں نظر آئیں گے۔",
        retryLabel = "دوبارہ کوشش",
        notificationHistoryLabel = "اطلاع",
        permissionMissingWarning = "اطلاعات کی اجازت بند ہے۔ سسٹم یاددہانیوں کے لیے سیٹنگز سے اجازت فعال کریں۔"
    )

    fun forLanguage(language: ReportLanguage): RecurringLocalizedLabels = when (language) {
        ReportLanguage.ENGLISH -> english
        ReportLanguage.URDU -> urdu
    }

    fun formatTime(hour: Int, minute: Int): String =
        String.format("%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
