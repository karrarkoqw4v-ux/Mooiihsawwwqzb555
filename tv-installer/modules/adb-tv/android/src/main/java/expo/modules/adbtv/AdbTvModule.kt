package expo.modules.adbtv

import expo.modules.kotlin.Promise
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.io.File
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import kotlin.concurrent.thread

class AdbTvModule : Module() {
    private var client: AdbClient? = null

    // مفتاح RSA ثابت للجهاز (يُحفظ): التلفزيون يتذكره بعد «السماح دائماً» فما يطلب الموافقة كل مرة
    private fun keys(): KeyPair {
        val dir = appContext.reactContext?.filesDir ?: throw IllegalStateException("no context")
        val pf = File(dir, "adb_key.pk8"); val uf = File(dir, "adb_key.x509")
        try {
            if (pf.exists() && uf.exists()) {
                val kf = KeyFactory.getInstance("RSA")
                return KeyPair(kf.generatePublic(X509EncodedKeySpec(uf.readBytes())), kf.generatePrivate(PKCS8EncodedKeySpec(pf.readBytes())))
            }
        } catch (_: Exception) {}
        val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        pf.writeBytes(kp.private.encoded); uf.writeBytes(kp.public.encoded)
        return kp
    }

    override fun definition() = ModuleDefinition {
        Name("AdbTv")
        Events("onInstall")

        AsyncFunction("connect") { host: String, port: Int, promise: Promise ->
            thread(name = "adb-connect") {
                try {
                    client?.close()
                    val c = AdbClient(keys())
                    c.connect(host, port, 60_000)   // ننتظر حتى دقيقة لموافقة المستخدم على التلفزيون
                    client = c
                    promise.resolve(c.banner)
                } catch (e: java.net.SocketTimeoutException) {
                    promise.reject("TIMEOUT", "ما وافقت على التلفزيون خلال دقيقة، أو التلفزيون ما رد.", e)
                } catch (e: java.net.ConnectException) {
                    promise.reject("REFUSED", "التلفزيون رفض الاتصال. فعّل تصحيح الأخطاء (ADB) من خيارات المطور.", e)
                } catch (e: Exception) {
                    promise.reject("ADB", e.message ?: "تعذر الاتصال", e)
                }
            }
        }

        AsyncFunction("shell") { cmd: String, promise: Promise ->
            thread(name = "adb-shell") {
                try {
                    val c = client ?: throw IllegalStateException("NOT_CONNECTED")
                    promise.resolve(c.shell(cmd))
                } catch (e: Exception) {
                    if (e is java.io.IOException) { try { client?.close() } catch (_: Exception) {}; client = null }
                    promise.reject("ADB", e.message ?: "error", e)
                }
            }
        }


        // يحمّل APK من رابط على الجوال ثم يبثه للتلفزيون ويثبته (cmd package install -S)
        AsyncFunction("installFromUrl") { url: String, promise: Promise ->
            thread(name = "adb-install") {
                try {
                    val c = client ?: throw IllegalStateException("NOT_CONNECTED")
                    val ctx = appContext.reactContext ?: throw IllegalStateException("no context")
                    val f = File(ctx.cacheDir, "install.apk")
                    var conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                    conn.instanceFollowRedirects = true; conn.connectTimeout = 15000; conn.readTimeout = 30000
                    var hops = 0
                    while (conn.responseCode in 301..308 && hops++ < 5) {
                        val loc = conn.getHeaderField("Location"); conn.disconnect()
                        conn = java.net.URL(loc).openConnection() as java.net.HttpURLConnection
                        conn.connectTimeout = 15000; conn.readTimeout = 30000
                    }
                    if (conn.responseCode != 200) throw java.io.IOException("download " + conn.responseCode)
                    val total = conn.contentLengthLong
                    if (total > 0) {
                        // بث مباشر: ننزّل ونرسل للتلفزيون في نفس الوقت (بدون ملف مؤقت) = أسرع
                        var lastS = 0L
                        val progS: (Long) -> Unit = { d -> if (d - lastS > 524288 || d == total) { lastS = d; sendEvent("onInstall", mapOf("stage" to "install", "done" to d, "total" to total)) } }
                        sendEvent("onInstall", mapOf("stage" to "install", "done" to 0L, "total" to total))
                        val inp = conn.inputStream
                        val res0 = try {
                            c.execStream("cmd package install -S $total -r", inp, 300_000) { d -> progS(d) }
                        } catch (e: java.io.IOException) {
                            if (e.message != "exec refused") throw e
                            val rp = "/data/local/tmp/tvraymond.apk"
                            lastS = 0L
                            c.pushFile(rp, inp, total, 33188, 300_000) { d -> progS(d) }
                            val o = c.shell("pm install -r $rp", 120_000)
                            try { c.shell("rm -f $rp") } catch (_: Exception) {}
                            o
                        }
                        try { inp.close() } catch (_: Exception) {}
                        promise.resolve(res0.trim())
                        return@thread
                    }
                    sendEvent("onInstall", mapOf("stage" to "download", "done" to 0L, "total" to total))
                    var lastEv = 0L
                    conn.inputStream.use { i -> f.outputStream().use { o ->
                        val b = ByteArray(32768); var d = 0L
                        while (true) {
                            val n = i.read(b); if (n <= 0) break
                            o.write(b, 0, n); d += n
                            if (d - lastEv > 262144) { lastEv = d; sendEvent("onInstall", mapOf("stage" to "download", "done" to d, "total" to total)) }
                        }
                    } }
                    val size = f.length()
                    sendEvent("onInstall", mapOf("stage" to "install", "done" to 0L, "total" to size))
                    var lastI = 0L
                    val prog: (Long) -> Unit = { d -> if (d - lastI > 262144 || d == size) { lastI = d; sendEvent("onInstall", mapOf("stage" to "install", "done" to d, "total" to size)) } }
                    val res = try {
                        f.inputStream().use { c.execStream("cmd package install -S $size -r", it, 180_000) { d -> prog(d) } }
                    } catch (e: java.io.IOException) {
                        if (e.message != "exec refused") throw e
                        // التلفزيون يرفض exec: فندفع الملف بـsync ثم نثبته بـpm
                        val rp = "/data/local/tmp/tvraymond.apk"
                        lastI = 0L
                        f.inputStream().use { c.pushFile(rp, it, size, 33188, 180_000) { d -> prog(d) } }
                        val o = c.shell("pm install -r $rp", 120_000)
                        try { c.shell("rm -f $rp") } catch (_: Exception) {}
                        o
                    }
                    f.delete()
                    promise.resolve(res.trim())
                } catch (e: Exception) {
                    if (e is java.io.IOException) { try { client?.close() } catch (_: Exception) {}; client = null }
                    promise.reject("ADB", e.message ?: "error", e)
                }
            }
        }


        // فحص سريع: هل المنفذ مفتوح على التلفزيون؟ (يميّز «ADB مغلق» عن «ننتظر الموافقة»)
        AsyncFunction("probe") { host: String, port: Int, promise: Promise ->
            thread(name = "adb-probe") {
                try {
                    java.net.Socket().use { it.connect(java.net.InetSocketAddress(host, port), 2500) }
                    promise.resolve(true)
                } catch (e: Exception) { promise.resolve(false) }
            }
        }


        // خدمة مباشرة من adbd (مثل reboot:) — تعمل حتى لو منع النظام أمر reboot من shell
        AsyncFunction("service") { name: String, promise: Promise ->
            thread(name = "adb-service") {
                try {
                    val c = client ?: throw IllegalStateException("NOT_CONNECTED")
                    promise.resolve(c.service(name))
                } catch (e: Exception) { promise.reject("ADB", e.message ?: "error", e) }
            }
        }


        // معلومات الواي فاي الحالية للجوال: قوة الإشارة وسرعة الارتباط والتردد
        Function("wifi") {
            val ctx = appContext.reactContext
            val wm = ctx?.applicationContext?.getSystemService(android.content.Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
            @Suppress("DEPRECATION") val i = wm?.connectionInfo
            if (i == null) mapOf("ok" to false) else mapOf("ok" to true, "rssi" to i.rssi, "link" to i.linkSpeed, "freq" to (if (android.os.Build.VERSION.SDK_INT >= 21) i.frequency else 0), "ssid" to (i.ssid ?: ""))
        }

        Function("isConnected") { client?.connected ?: false }
        Function("disconnect") { try { client?.close() } catch (_: Exception) {}; client = null }
    }
}
