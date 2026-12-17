package com.hisabkitab.app

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.workers.NotificationActionReceiver
import com.hisabkitab.app.workers.RecurringBootReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReleaseReadinessRobolectricTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `application id and versioning match first stable release metadata`() {
        assertEquals("com.hisabkitab.app", BuildConfig.APPLICATION_ID)
        assertEquals(1, BuildConfig.VERSION_CODE)
        assertEquals("1.0", BuildConfig.VERSION_NAME)
        assertEquals("com.hisabkitab.app", context.packageName)
    }

    @Test
    fun `manifest enforces offline minimal permissions and safe exported flags`() {
        val pm = context.packageManager
        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS
        )

        val appInfo = pkgInfo.applicationInfo!!
        assertFalse(
            "allowBackup must remain disabled to protect offline ledger and security vault",
            (appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        )
        assertTrue(
            "RTL layout support must be enabled for Urdu",
            (appInfo.flags and ApplicationInfo.FLAG_SUPPORTS_RTL) != 0
        )

        val requestedPermissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse("App must remain strictly offline without INTERNET permission", Manifest.permission.INTERNET in requestedPermissions)
        assertTrue(Manifest.permission.POST_NOTIFICATIONS in requestedPermissions)
        assertTrue(Manifest.permission.RECEIVE_BOOT_COMPLETED in requestedPermissions)
        assertTrue(Manifest.permission.USE_BIOMETRIC in requestedPermissions)

        val mainActivityInfo = pm.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
        assertTrue(mainActivityInfo.exported)

        val bootReceiverInfo = pm.getReceiverInfo(ComponentName(context, RecurringBootReceiver::class.java), 0)
        assertFalse(bootReceiverInfo.exported)

        val notifReceiverInfo = pm.getReceiverInfo(ComponentName(context, NotificationActionReceiver::class.java), 0)
        assertFalse(notifReceiverInfo.exported)

        val providerInfo = pkgInfo.providers?.firstOrNull { it.authority == "com.hisabkitab.app.fileprovider" }
        assertNotNull("FileProvider must be registered with com.hisabkitab.app.fileprovider", providerInfo)
        assertFalse(providerInfo!!.exported)
        assertTrue(providerInfo.grantUriPermissions)
    }

    @Test
    fun `fileprovider serves report pdf excel and backup archive URIs`() {
        val reportFile = File(File(context.filesDir, "reports").apply { mkdirs() }, "release_test_report.pdf").apply {
            writeText("pdf-check")
        }
        val backupFile = File(File(context.cacheDir, "backups").apply { mkdirs() }, "release_test_backup.zip").apply {
            writeText("zip-check")
        }

        try {
            val reportUri = FileProvider.getUriForFile(context, "com.hisabkitab.app.fileprovider", reportFile)
            val backupUri = FileProvider.getUriForFile(context, "com.hisabkitab.app.fileprovider", backupFile)
            assertEquals("content", reportUri.scheme)
            assertEquals("content", backupUri.scheme)
            assertEquals("com.hisabkitab.app.fileprovider", reportUri.authority)
            assertEquals("com.hisabkitab.app.fileprovider", backupUri.authority)
        } finally {
            reportFile.delete()
            backupFile.delete()
        }
    }

    @Test
    fun `english and urdu xml resources resolve app branding cleanly`() {
        val enConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.ENGLISH)
        }
        val enContext = context.createConfigurationContext(enConfig)
        assertEquals("HisabKitab", enContext.getString(R.string.app_name))

        val urConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ur"))
        }
        val urContext = context.createConfigurationContext(urConfig)
        assertEquals("حساب کتاب", urContext.getString(R.string.app_name))
        assertTrue(urContext.getString(R.string.app_tagline).isNotBlank())
    }

    @Test
    fun `room database remains pinned at version 9`() {
        val db = HisabKitabDatabase.getInstance(context)
        assertEquals(9, db.openHelper.readableDatabase.version)
    }
}
