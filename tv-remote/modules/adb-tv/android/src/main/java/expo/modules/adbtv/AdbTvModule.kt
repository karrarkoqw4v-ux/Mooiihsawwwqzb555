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

        Function("isConnected") { client?.connected ?: false }
        Function("disconnect") { try { client?.close() } catch (_: Exception) {}; client = null }
    }
}
