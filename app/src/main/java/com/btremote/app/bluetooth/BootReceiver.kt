package com.btremote.app.bluetooth

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.btremote.app.data.PreferencesRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Boot receiver: restarts HidService after device reboot only when the user has enabled
 * background service mode and granted Bluetooth permissions, keeping Android 14/15 FGS
 * startup rules safe.
 */
class BootReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootEntryPoint {
        fun preferencesRepository(): PreferencesRepository
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val hasBtPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasBtPerm) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(appContext, BootEntryPoint::class.java)
                val bgRun = entryPoint.preferencesRepository().preferences.first().backgroundServiceNotification
                if (!bgRun) return@launch

                Log.i(TAG, "Boot/update received — starting HidService in background mode")
                val serviceIntent = Intent(appContext, HidService::class.java).apply {
                    putExtra(HidService.EXTRA_REQUIRE_FOREGROUND, true)
                }
                appContext.startForegroundService(serviceIntent)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to start HidService from boot: ${t.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
