package com.btremote.app.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager as AndroidBluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.btremote.app.MainActivity
import com.btremote.app.R
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.btremote.app.data.PreferencesRepository

@AndroidEntryPoint
class HidService : Service() {

    @Inject lateinit var reportSender: HidReportSender
    @Inject lateinit var preferencesRepository: PreferencesRepository

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var isForeground = false
    @Volatile
    private var lastNotificationText = ""

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _appRegistered = MutableStateFlow(false)
    val appRegistered: StateFlow<Boolean> = _appRegistered.asStateFlow()

    private var bluetoothAdapter: BluetoothAdapter? = null
    @Volatile private var hidDevice: BluetoothHidDevice? = null
    @Volatile private var pendingTarget: BluetoothDevice? = null

    // BUG 2 — Auto-reconnect: track last connected address and whether disconnect was user-initiated
    @Volatile private var lastConnectedAddress: String? = null
    @Volatile private var userInitiatedDisconnect = false
    private var reconnectAttempts = 0
    private val maxReconnectAttempts = 5
    private var reconnectJob: Job? = null
    private var connectTimeoutJob: Job? = null

    private val executor = Executors.newSingleThreadExecutor()

    private var btStateReceiverRegistered = false

    private val btStateReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                        BluetoothAdapter.STATE_ON -> {
                            Log.i(TAG, "BT STATE_ON — registering HID proxy")
                            if (hidDevice == null) registerHidProxy()
                        }
                        BluetoothAdapter.STATE_OFF, BluetoothAdapter.STATE_TURNING_OFF -> {
                            _appRegistered.value = false
                            _connectionState.value = ConnectionState.Disconnected
                            reportSender.attach(null, null)
                            hidDevice = null
                        }
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device ?: return
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)
                    val prevBondState = intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, BluetoothDevice.ERROR)
                    Log.i(TAG, "Bond state changed for ${device.address}: prev=$prevBondState new=$bondState")

                    if (bondState == BluetoothDevice.BOND_BONDED) {
                        val state = _connectionState.value
                        if (state is ConnectionState.Connecting && state.device.address == device.address) {
                            Log.i(TAG, "Device bonded successfully. Connecting HID...")
                            val proxy = hidDevice
                            if (proxy != null && _appRegistered.value) {
                                try {
                                    proxy.connect(device)
                                } catch (t: Throwable) {
                                    _connectionState.value = ConnectionState.Error("connect post-bond: ${t.message}")
                                }
                            }
                        }
                    } else if (bondState == BluetoothDevice.BOND_NONE && prevBondState == BluetoothDevice.BOND_BONDING) {
                        val state = _connectionState.value
                        if (state is ConnectionState.Connecting && state.device.address == device.address) {
                            _connectionState.value = ConnectionState.Disconnected
                        }
                    }
                }
                // BUG 6 — ACTION_ACL_DISCONNECTED for immediate disconnect detection
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device ?: return
                    val connState = _connectionState.value
                    if (connState is ConnectionState.Connected && connState.device.address == device.address) {
                        Log.i(TAG, "ACL_DISCONNECTED from ${device.address} — immediate disconnect")
                        _connectionState.value = ConnectionState.Disconnected
                        reportSender.attach(null, null)
                        updateNotification(getString(R.string.notification_text_disconnected))
                        // BUG 2 — Trigger auto-reconnect if not user-initiated
                        if (!userInitiatedDisconnect) {
                            scheduleAutoReconnect(device)
                        }
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as? AndroidBluetoothManager
        bluetoothAdapter = manager?.adapter
        createNotificationChannel()
        if (!hasBluetoothConnectPermission()) {
            Log.w(TAG, "BLUETOOTH_CONNECT not granted; stopping HidService")
            stopSelf()
            return
        }

        lastNotificationText = getString(R.string.notification_text_disconnected)

        // Observe preference and connection state to manage foreground service status
        // BUG 23 — Only promote to foreground when actually connected to avoid ForegroundServiceStartNotAllowedException
        serviceScope.launch(Dispatchers.Main) {
            combine(
                preferencesRepository.preferences.map { it.backgroundServiceNotification }.distinctUntilChanged(),
                _connectionState
            ) { bgNotification, connState ->
                // Only run foreground when connected OR backgroundServiceNotification enabled
                bgNotification || connState is ConnectionState.Connected
            }.distinctUntilChanged().collect { shouldBeForeground ->
                if (shouldBeForeground) {
                    promoteToForeground()
                } else {
                    demoteFromForeground()
                }
            }
        }

        // BUG 11 — Keep lastConnectedAddress mirrored from DataStore for auto-reconnect
        serviceScope.launch {
            preferencesRepository.preferences
                .map { it.lastConnectedDeviceAddress }
                .distinctUntilChanged()
                .collect { addr ->
                    if (lastConnectedAddress == null && addr.isNotBlank()) {
                        lastConnectedAddress = addr
                        Log.i(TAG, "Loaded last connected address: $lastConnectedAddress — will auto-connect")
                    }
                }
        }

        // Dead-link detection. HidReportSender raises this after N consecutive send
        // failures, which means the L2CAP channel is gone even though no ACL disconnect
        // arrived (common on Windows sniff-mode drops). Tear the link down explicitly so
        // the normal auto-reconnect backoff takes over instead of silently losing input.
        reportSender.onConsecutiveFailures = {
            serviceScope.launch {
                val state = _connectionState.value
                if (state is ConnectionState.Connected) {
                    val device = state.device
                    Log.w(TAG, "Consecutive send failures — dropping link to ${device.address}")
                    _connectionState.value = ConnectionState.Disconnected
                    reportSender.attach(null, null)
                    updateNotification(getString(R.string.notification_text_disconnected))
                    disconnectSafely(device)
                    if (!userInitiatedDisconnect) scheduleAutoReconnect(device)
                }
            }
        }

        registerBtStateReceiver()
        if (bluetoothAdapter?.isEnabled == true) {
            registerHidProxy()
        } else {
            Log.i(TAG, "Bluetooth off — waiting for STATE_ON")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasBluetoothConnectPermission()) {
            stopSelf()
            return START_NOT_STICKY
        }
        // Fulfill startForegroundService() contract immediately before DataStore emits
        if (intent?.getBooleanExtra(EXTRA_REQUIRE_FOREGROUND, false) == true) {
            promoteToForeground()
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        if (isForeground) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(lastNotificationText),
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, buildNotification(lastNotificationText))
            }
            isForeground = true
            Log.i(TAG, "Promoted to foreground service")
        } catch (t: Throwable) {
            Log.e(TAG, "startForeground failed: ${t.message}")
        }
    }

    private fun demoteFromForeground() {
        if (!isForeground) return
        stopForeground(STOP_FOREGROUND_REMOVE)
        isForeground = false
        Log.i(TAG, "Demoted from foreground service")
    }

    override fun onBind(intent: Intent?): IBinder = binder

    @SuppressLint("MissingPermission")
    private fun disconnectSafely(device: BluetoothDevice) {
        try {
            hidDevice?.disconnect(device)
        } catch (t: Throwable) {
            Log.w(TAG, "forced disconnect: ${t.message}")
        }
    }

    @SuppressLint("MissingPermission")
    override fun onDestroy() {
        // Drop the callback before cancelling the scope — HidReportSender is a @Singleton
        // and outlives this service, so a stale lambda would retain a destroyed instance.
        reportSender.onConsecutiveFailures = null
        reconnectJob?.cancel()
        connectTimeoutJob?.cancel()
        serviceScope.cancel()
        try {
            hidDevice?.unregisterApp()
        } catch (t: Throwable) {
            Log.w(TAG, "unregisterApp: ${t.message}")
        }
        try {
            bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice)
        } catch (t: Throwable) {
            Log.w(TAG, "closeProfileProxy: ${t.message}")
        }
        if (btStateReceiverRegistered) {
            try { unregisterReceiver(btStateReceiver) } catch (_: Throwable) {}
            btStateReceiverRegistered = false
        }
        hidDevice = null
        executor.shutdownNow()
        super.onDestroy()
    }

    inner class LocalBinder : Binder() {
        fun getService(): HidService = this@HidService
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(device: BluetoothDevice, resetBackoff: Boolean = true) {
        if (!hasBluetoothConnectPermission()) {
            _connectionState.value = ConnectionState.Error("Missing BLUETOOTH_CONNECT permission")
            return
        }
        reconnectJob?.cancel()
        reconnectJob = null
        connectTimeoutJob?.cancel()
        connectTimeoutJob = null
        userInitiatedDisconnect = false
        if (resetBackoff) reconnectAttempts = 0
        val bond = device.bondState
        if (bond != BluetoothDevice.BOND_BONDED) {
            ensureDiscoverable()
        }
        val proxy = hidDevice
        if (proxy == null) {
            pendingTarget = device
            _connectionState.value = ConnectionState.Connecting(device)
            if (bluetoothAdapter?.isEnabled == true) registerHidProxy()
            return
        }
        if (!_appRegistered.value) {
            pendingTarget = device
            _connectionState.value = ConnectionState.Connecting(device)
            return
        }
        serviceScope.launch {
            try {
                Log.i(TAG, "connectToDevice: addr=${device.address} bond=$bond")
                _connectionState.value = ConnectionState.Connecting(device)
                if (bond != BluetoothDevice.BOND_BONDED) {
                    Log.i(TAG, "Device not bonded. Creating bond first...")
                    val success = device.createBond()
                    if (!success) {
                        _connectionState.value = ConnectionState.Error("createBond returned false")
                    }
                } else {
                    // Fire connect — result arrives via onConnectionStateChanged callback (async)
                    proxy.connect(device)
                    // Watch state flow for 15s; if still Connecting, surface a timeout error
                    connectTimeoutJob = serviceScope.launch {
                        delay(15_000L)
                        val cur = _connectionState.value
                        if (cur is ConnectionState.Connecting && cur.device.address == device.address) {
                            Log.w(TAG, "Connection timed out for ${device.address}")
                            if (pendingTarget?.address == device.address) pendingTarget = null
                            _connectionState.value = ConnectionState.Error("Connection timed out")
                        }
                    }
                }
            } catch (t: Throwable) {
                _connectionState.value = ConnectionState.Error("connect: ${t.message}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnectCurrent() {
        reconnectJob?.cancel()
        reconnectJob = null
        connectTimeoutJob?.cancel()
        connectTimeoutJob = null
        pendingTarget = null
        userInitiatedDisconnect = true
        val proxy = hidDevice
        val state = _connectionState.value
        when (state) {
            is ConnectionState.Connected -> {
                try {
                    proxy?.disconnect(state.device)
                } catch (t: Throwable) {
                    Log.w(TAG, "disconnect: ${t.message}")
                }
            }
            is ConnectionState.Connecting -> {
                try {
                    proxy?.disconnect(state.device)
                } catch (_: Throwable) { }
                _connectionState.value = ConnectionState.Disconnected
            }
            else -> Unit
        }
    }

    // BUG 2 — Auto-reconnect with exponential backoff
    private fun scheduleAutoReconnect(device: BluetoothDevice) {
        if (reconnectAttempts >= maxReconnectAttempts) {
            Log.i(TAG, "Max reconnect attempts reached for ${device.address}")
            return
        }
        val delayMs = when (reconnectAttempts) {
            0 -> 3_000L
            1 -> 6_000L
            2 -> 12_000L
            3 -> 24_000L
            else -> 48_000L
        }
        reconnectAttempts++
        Log.i(TAG, "Scheduling auto-reconnect attempt $reconnectAttempts in ${delayMs}ms")
        reconnectJob?.cancel()
        reconnectJob = serviceScope.launch {
            delay(delayMs)
            if (_connectionState.value !is ConnectionState.Connected &&
                _connectionState.value !is ConnectionState.Connecting &&
                !userInitiatedDisconnect) {
                Log.i(TAG, "Auto-reconnecting to ${device.address}")
                connectToDevice(device, resetBackoff = false)
            }
        }
    }

    private fun registerBtStateReceiver() {
        if (btStateReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            // BUG 6 — Listen for immediate ACL disconnect
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(btStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(btStateReceiver, filter)
        }
        btStateReceiverRegistered = true
    }

    @SuppressLint("MissingPermission")
    private fun ensureDiscoverable() {
        val adapter = bluetoothAdapter ?: return
        try {
            if (adapter.scanMode != BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE) {
                val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                    putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "ensureDiscoverable: ${t.message}")
        }
    }

    private fun registerHidProxy() {
        val adapter = bluetoothAdapter ?: run {
            _connectionState.value = ConnectionState.Error("Bluetooth not available")
            return
        }
        if (!adapter.isEnabled) {
            Log.w(TAG, "registerHidProxy: adapter disabled")
            return
        }
        if (!hasBluetoothConnectPermission()) {
            _connectionState.value = ConnectionState.Error("Missing BLUETOOTH_CONNECT permission")
            return
        }
        try {
            adapter.getProfileProxy(this, profileListener, BluetoothProfile.HID_DEVICE)
        } catch (t: Throwable) {
            _connectionState.value = ConnectionState.Error("Profile proxy failed: ${t.message}")
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            val hid = proxy as? BluetoothHidDevice ?: return
            hidDevice = hid
            registerApp(hid)
        }

        // BUG 26 — Reset state and attempt rebind on service disconnected
        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hidDevice = null
                _appRegistered.value = false
                _connectionState.value = ConnectionState.Disconnected
                reportSender.attach(null, null)
                // Attempt to rebind
                serviceScope.launch {
                    delay(2_000L)
                    Log.i(TAG, "Attempting to rebind HID profile after service disconnect")
                    if (bluetoothAdapter?.isEnabled == true) registerHidProxy()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerApp(proxy: BluetoothHidDevice) {
        // BUG 21 fix: BluetoothHidDeviceAppSdpSettings takes exactly 5 params
        // (name, description, provider, subclass, descriptor) — no COUNTRY arg in Android API
        val sdp = BluetoothHidDeviceAppSdpSettings(
            HidDescriptors.SDP_NAME,
            HidDescriptors.SDP_DESCRIPTION,
            HidDescriptors.SDP_PROVIDER,
            HidDescriptors.SUBCLASS,
            HidDescriptors.COMBINED_DESCRIPTOR
        )
        // QoS values match the commercial Bluetooth Keyboard & Mouse APK known to work
        // on Pixel/Samsung. Null QoS works on AOSP samples but some skinned Android
        // builds drop sendReport silently without populated QoS.
        val qos = BluetoothHidDeviceAppQosSettings(
            BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
            /* tokenRate */ 6000,
            /* tokenBucketSize */ 1024,
            /* peakBandwidth */ 10000,
            /* latency */ 11250,
            /* delayVariation */ 11250
        )
        try {
            proxy.registerApp(sdp, qos, qos, executor, callback)
        } catch (t: Throwable) {
            Log.e(TAG, "registerApp failed: ${t.message}", t)
            _connectionState.value = ConnectionState.Error("registerApp: ${t.message}")
        }
    }

    private val callback = object : BluetoothHidDevice.Callback() {
        @SuppressLint("MissingPermission")
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            super.onAppStatusChanged(pluggedDevice, registered)
            Log.i(TAG, "onAppStatusChanged: registered=$registered plugged=${pluggedDevice?.address}")
            _appRegistered.value = registered
            if (!registered) {
                reportSender.attach(null, null)
                return
            }
            // Prefer plugged device from system, fall back to pending target, then last device
            // BUG 3 — Only clear pendingTarget after connect succeeds (in onConnectionStateChanged)
            val target = pluggedDevice ?: pendingTarget ?: run {
                // BUG 11 — Try auto-connect to last saved device
                val lastAddr = lastConnectedAddress
                if (!lastAddr.isNullOrBlank()) {
                    try { bluetoothAdapter?.getRemoteDevice(lastAddr) } catch (_: Throwable) { null }
                } else null
            }
            if (target != null) {
                val proxy = hidDevice
                if (proxy != null) {
                    val curState = try { proxy.getConnectionState(target) } catch (_: Throwable) { BluetoothProfile.STATE_DISCONNECTED }
                    Log.i(TAG, "post-register state=$curState for ${target.address}")
                    if (curState == BluetoothProfile.STATE_CONNECTED) {
                        lastNotificationText = buildConnectedText(target)
                        _connectionState.value = ConnectionState.Connected(target)
                        reportSender.attach(proxy, target)
                        updateNotification(lastNotificationText)
                        // BUG 3 — Only null pendingTarget after confirmed connected
                        if (pendingTarget?.address == target.address) pendingTarget = null
                    } else if (curState != BluetoothProfile.STATE_CONNECTING) {
                        try {
                            proxy.connect(target)
                        } catch (t: Throwable) {
                            _connectionState.value = ConnectionState.Error("connect: ${t.message}")
                            // BUG 3 — Don't null pendingTarget here; leave for retry
                        }
                    }
                }
                // Don't null pendingTarget unconditionally here (BUG 3 fix)
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            super.onConnectionStateChanged(device, state)
            device ?: return
            Log.i(TAG, "onConnectionStateChanged: ${device.address} state=$state")
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectTimeoutJob?.cancel()
                    connectTimeoutJob = null
                    reconnectJob?.cancel()
                    reconnectJob = null
                    lastNotificationText = buildConnectedText(device)
                    _connectionState.value = ConnectionState.Connected(device)
                    reportSender.attach(hidDevice, device)
                    updateNotification(lastNotificationText)
                    reconnectAttempts = 0
                    // BUG 3 — Null pendingTarget only after confirmed STATE_CONNECTED
                    if (pendingTarget?.address == device.address) pendingTarget = null
                    // BUG 11 — Persist last connected address
                    lastConnectedAddress = device.address
                    serviceScope.launch {
                        preferencesRepository.setLastConnectedDeviceAddress(device.address)
                    }
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    _connectionState.value = ConnectionState.Connecting(device)
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    lastNotificationText = getString(R.string.notification_text_disconnected)
                    if (_connectionState.value is ConnectionState.Connected ||
                        _connectionState.value is ConnectionState.Connecting) {
                        _connectionState.value = ConnectionState.Disconnected
                        // BUG 2 — Auto-reconnect if not user-initiated
                        if (!userInitiatedDisconnect) {
                            scheduleAutoReconnect(device)
                        }
                    }
                    reportSender.attach(null, null)
                    updateNotification(lastNotificationText)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
            // BUG 5 — Return ERROR_RSP_INVALID_RPT_ID for unknown report IDs
            val size = when (id) {
                HidDescriptors.REPORT_ID_MOUSE -> 5
                HidDescriptors.REPORT_ID_KEYBOARD -> 8
                HidDescriptors.REPORT_ID_CONSUMER -> 2
                else -> {
                    try {
                        hidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
                    } catch (t: Throwable) {
                        Log.w(TAG, "reportError: ${t.message}")
                    }
                    return
                }
            }
            try {
                hidDevice?.replyReport(device, type, id, ByteArray(size))
            } catch (t: Throwable) {
                Log.w(TAG, "replyReport: ${t.message}")
            }
        }

        // BUG 4 — Acknowledge onSetReport to prevent Windows HID stall
        @SuppressLint("MissingPermission")
        override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
            try {
                hidDevice?.replyReport(device, type, id, data ?: ByteArray(0))
            } catch (t: Throwable) {
                Log.w(TAG, "onSetReport replyReport: ${t.message}")
            }
        }

        override fun onVirtualCableUnplug(device: BluetoothDevice?) {
            super.onVirtualCableUnplug(device)
            Log.i(TAG, "onVirtualCableUnplug: ${device?.address}")
            lastNotificationText = getString(R.string.notification_text_disconnected)
            _connectionState.value = ConnectionState.Disconnected
            reportSender.attach(null, null)
            updateNotification(lastNotificationText)
        }
    }

    @SuppressLint("MissingPermission")
    private fun buildConnectedText(device: BluetoothDevice): String {
        val name = runCatching { device.name }.getOrNull() ?: device.address
        return getString(R.string.notification_text_connected, name)
    }

    private fun updateNotification(text: String) {
        lastNotificationText = text
        if (isForeground) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, buildNotification(text))
        }
    }

    private fun buildNotification(text: String): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_description)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun hasBluetoothConnectPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true

    companion object {
        private const val TAG = "HidService"
        private const val CHANNEL_ID = "bt_remote_hid_channel"
        private const val NOTIFICATION_ID = 0xB7E
        const val EXTRA_REQUIRE_FOREGROUND = "extra_require_foreground"
    }
}
