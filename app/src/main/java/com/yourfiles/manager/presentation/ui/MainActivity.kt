package com.yourfiles.manager.presentation.ui

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Build.VERSION.SDK_INT
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.core.app.ActivityCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.yourfiles.manager.BuildConfig
import com.yourfiles.manager.app.App
import com.yourfiles.manager.app.DarkModeSetting
import com.yourfiles.manager.app.YourFilesApp
import com.yourfiles.manager.helper.ReadFileWorker
import com.yourfiles.manager.presentation.ui.pages.PermissionRequiredComposable
import android.util.Log


@OptIn(ExperimentalFoundationApi::class)
class MainActivity : AppCompatActivity() {

    private lateinit var requestPermissionLauncher: ActivityResultLauncher<Intent>

    private val hasStoragePermissionState = mutableStateOf(false)

    companion object {
        private const val PREFS_NAME = "app_prefs"
        private const val KEY_LAST_SCAN = "last_scan_ms"
        private const val SCAN_DEBOUNCE_MS = 15 * 60 * 1000L // 15 minutes
        private const val LEGACY_REQUEST_CODE = 123
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Kill the light flash on dark themes: paint the window before the
        // first frame using the resolved dark-mode preference (FM-212).
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val dark = DarkModeSetting.resolveStatic(systemDark)
        window.decorView.setBackgroundColor(if (dark) 0xFF141317.toInt() else 0xFFFAF9F7.toInt())

        hasStoragePermissionState.value = isStoragePermissionGranted()

        requestPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { _ ->
            hasStoragePermissionState.value = isStoragePermissionGranted()
            if (hasStoragePermissionState.value) {
                onStoragePermissionGranted(force = true)
            }
        }

        setContent {
            val hasStoragePermission by hasStoragePermissionState

            LaunchedEffect(hasStoragePermission) {
                if (hasStoragePermission) {
                    onStoragePermissionGranted(force = false)
                }
            }

            if (!hasStoragePermission) {
                PermissionRequiredComposable(
                    onRequestPermission = { seekStoragePermission() },
                    onRefreshPermissionState = {
                        hasStoragePermissionState.value = isStoragePermissionGranted()
                    }
                )
            } else {
                YourFilesApp(startDestination = com.yourfiles.manager.app.Routes.HOME)
            }
        }
    }

    private fun isStoragePermissionGranted(): Boolean {
        return if (SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+: the app is a full file manager and requires
            // all-files access (MANAGE_EXTERNAL_STORAGE).
            Environment.isExternalStorageManager()
        } else {
            val read = ActivityCompat.checkSelfPermission(this, READ_EXTERNAL_STORAGE)
            val write = ActivityCompat.checkSelfPermission(this, WRITE_EXTERNAL_STORAGE)
            read == PackageManager.PERMISSION_GRANTED && write == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun seekStoragePermission() {
        if (SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+: request MANAGE_EXTERNAL_STORAGE (full file manager scope)
            val intent: Intent = try {
                val uri: Uri = Uri.parse("package:" + BuildConfig.APPLICATION_ID)
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, uri)
            } catch (ex: Exception) {
                Intent().apply {
                    action = Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                }
            }
            requestPermissionLauncher.launch(intent)
        } else {
            requestPermissions(arrayOf(WRITE_EXTERNAL_STORAGE, READ_EXTERNAL_STORAGE), LEGACY_REQUEST_CODE)
        }
    }

    /**
     * Schedule the file-index scan.
     *
     * @param force true after an explicit permission grant (always scan);
     *              false for the passive launch-time check (debounced so the
     *              index worker does not restart on every resume).
     */
    private fun onStoragePermissionGranted(force: Boolean) {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_SCAN, 0L)
        if (!force && System.currentTimeMillis() - last < SCAN_DEBOUNCE_MS) {
            Log.d("MainActivity", "Scan debounced (last run ${System.currentTimeMillis() - last}ms ago)")
            return
        }
        Log.d("MainActivity", "Storage permission granted. Starting file scan.")
        prefs.edit().putLong(KEY_LAST_SCAN, System.currentTimeMillis()).apply()
        val workManager = WorkManager.getInstance(applicationContext)
        workManager.enqueueUniqueWork(
            "file reader",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ReadFileWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .addTag("abc").build(),
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        if (requestCode == LEGACY_REQUEST_CODE && grantResults.isNotEmpty() &&
            grantResults.all { it == PackageManager.PERMISSION_GRANTED }
        ) {
            hasStoragePermissionState.value = true
            onStoragePermissionGranted(force = true)
        } else {
            hasStoragePermissionState.value = isStoragePermissionGranted()
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    override fun onResume() {
        super.onResume()
        hasStoragePermissionState.value = isStoragePermissionGranted()
    }
}
