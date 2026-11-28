package expo.modules.hidmouse

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import java.util.concurrent.Executors

/**
 * ماوس بلوتوث حقيقي: الجوال يتصرف كجهاز HID (ماوس) ويتصل بالتلفزيون، فيظهر مؤشر ماوس على شاشة التلفزيون.
 * يتطلب أندرويد 9 (API 28) أو أحدث، وأن يكون التلفزيون مقترناً بالجوال عبر البلوتوث.
 */
@SuppressLint("MissingPermission")
class HidMouse(private val ctx: Context, private val onState: (String) -> Unit) {
    companion object {
        // وصف HID لماوس بـ3 أزرار + حركة X/Y + عجلة تمرير (تقرير من 4 بايت: أزرار، x، y، عجلة)
        val DESCRIPTOR = byteArrayOf(
            0x05, 0x01, 0x09, 0x02, 0xA1.toByte(), 0x01, 0x09, 0x01, 0xA1.toByte(), 0x00,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01, 0x95.toByte(), 0x03, 0x75, 0x01, 0x81.toByte(), 0x02,
            0x95.toByte(), 0x01, 0x75, 0x05, 0x81.toByte(), 0x03,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38, 0x15, 0x81.toByte(), 0x25, 0x7F,
            0x75, 0x08, 0x95.toByte(), 0x03, 0x81.toByte(), 0x06,
            0xC0.toByte(), 0xC0.toByte(),
        )
    }

    private var hid: BluetoothHidDevice? = null
    private var host: BluetoothDevice? = null
    @Volatile var registered = false
        private set
    private val exec = Executors.newSingleThreadExecutor()

    val connected: Boolean get() = host != null

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            this@HidMouse.registered = registered
            onState(if (registered) "registered" else "unregistered")
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            if (state == BluetoothProfile.STATE_CONNECTED) { host = device; onState("connected") }
            else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                if (host?.address == device.address) host = null
                onState("disconnected")
            }
        }
    }

    fun supported(): Boolean = Build.VERSION.SDK_INT >= 28 && BluetoothAdapter.getDefaultAdapter() != null

    /** يسجل التطبيق كجهاز ماوس HID */
    fun start(done: (Boolean, String) -> Unit) {
        val adapter = BluetoothAdapter.getDefaultAdapter()
        if (adapter == null) { done(false, "no_adapter"); return }
        if (Build.VERSION.SDK_INT < 28) { done(false, "api"); return }
        if (!adapter.isEnabled) { done(false, "bt_off"); return }
        if (hid != null && registered) { done(true, "ok"); return }
        var answered = false
        val ok = adapter.getProfileProxy(ctx, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile != BluetoothProfile.HID_DEVICE) return
                val h = proxy as BluetoothHidDevice
                hid = h
                val sdp = BluetoothHidDeviceAppSdpSettings("TV Raymond Mouse", "Virtual mouse", "TV Raymond", BluetoothHidDevice.SUBCLASS1_MOUSE, DESCRIPTOR)
                val r = h.registerApp(sdp, null, null, exec, callback)
                if (!answered) { answered = true; done(r, if (r) "ok" else "register_failed") }
            }

            override fun onServiceDisconnected(profile: Int) { hid = null; registered = false; host = null }
        }, BluetoothProfile.HID_DEVICE)
        if (!ok && !answered) { answered = true; done(false, "no_proxy") }
    }

    /** الأجهزة المقترنة (التلفزيون يظهر هنا بعد الاقتران) */
    fun bonded(): List<Pair<String, String>> {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return emptyList()
        return try { adapter.bondedDevices.map { (it.name ?: it.address) to it.address } } catch (_: Exception) { emptyList() }
    }

    // ---- بحث بلوتوث عن الأجهزة القريبة (التلفزيون) وإقرانها من التطبيق ----
    private var scanReceiver: BroadcastReceiver? = null

    fun startScan(onFound: (String, String) -> Unit): Boolean {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return false
        stopScan()
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (i.action != BluetoothDevice.ACTION_FOUND) return
                val d: BluetoothDevice? = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                else @Suppress("DEPRECATION") i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                if (d != null) onFound(d.name ?: "", d.address)
            }
        }
        ctx.registerReceiver(r, IntentFilter(BluetoothDevice.ACTION_FOUND))
        scanReceiver = r
        return try { adapter.startDiscovery() } catch (_: Exception) { false }
    }

    fun stopScan() {
        try { BluetoothAdapter.getDefaultAdapter()?.cancelDiscovery() } catch (_: Exception) {}
        scanReceiver?.let { try { ctx.unregisterReceiver(it) } catch (_: Exception) {} }
        scanReceiver = null
    }

    /** يطلب اقتران مع الجهاز (يظهر على التلفزيون طلب موافقة) */
    fun bond(address: String): Boolean {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return false
        return try {
            val d = adapter.getRemoteDevice(address)
            if (d.bondState == BluetoothDevice.BOND_BONDED) true else d.createBond()
        } catch (_: Exception) { false }
    }

    /** 12 = مقترن، 11 = جاري الاقتران، 10 = غير مقترن */
    fun bondState(address: String): Int {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return 10
        return try { adapter.getRemoteDevice(address).bondState } catch (_: Exception) { 10 }
    }

    fun connect(address: String): Boolean {
        val h = hid ?: return false
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return false
        return try { h.connect(adapter.getRemoteDevice(address)) } catch (_: Exception) { false }
    }

    private fun send(buttons: Int, dx: Int, dy: Int, wheel: Int): Boolean {
        val h = hid ?: return false
        val d = host ?: return false
        val rep = byteArrayOf(buttons.toByte(), dx.coerceIn(-127, 127).toByte(), dy.coerceIn(-127, 127).toByte(), wheel.coerceIn(-127, 127).toByte())
        return try { h.sendReport(d, 0, rep) } catch (_: Exception) { false }
    }

    /** حركة المؤشر (تُقسم إذا كانت كبيرة) */
    fun move(dx: Int, dy: Int) {
        var x = dx; var y = dy
        while (x != 0 || y != 0) {
            val sx = x.coerceIn(-127, 127); val sy = y.coerceIn(-127, 127)
            send(0, sx, sy, 0)
            x -= sx; y -= sy
        }
    }

    /** ضغطة: 1 = يسار، 2 = يمين، 4 = وسط */
    fun click(button: Int) { send(button, 0, 0, 0); send(0, 0, 0, 0) }

    fun scroll(amount: Int) { send(0, 0, 0, amount) }

    fun stop() {
        stopScan()
        try { hid?.unregisterApp() } catch (_: Exception) {}
        try { if (hid != null) BluetoothAdapter.getDefaultAdapter()?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid) } catch (_: Exception) {}
        hid = null; host = null; registered = false
    }
}
