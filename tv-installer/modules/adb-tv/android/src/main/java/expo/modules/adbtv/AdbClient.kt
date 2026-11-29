package expo.modules.adbtv

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyPair
import java.security.Signature
import java.security.interfaces.RSAPublicKey

/**
 * عميل ADB (Android Debug Bridge) عبر الشبكة (TCP 5555) بدون أي مكتبة خارجية.
 * يتصل بالتلفزيون مباشرة، يصادق بمفتاح RSA (التلفزيون يعرض رسالة «السماح بتصحيح USB؟» أول مرة فقط)،
 * ثم ينفذ أوامر shell (مثل pm / settings / cmd) ويرجع ناتجها.
 */
class AdbClient(private val keys: KeyPair, private val ident: String = "tvraymond@phone") {
    companion object {
        const val A_SYNC = 0x434e5953
        const val A_CNXN = 0x4e584e43
        const val A_AUTH = 0x48545541
        const val A_OPEN = 0x4e45504f
        const val A_OKAY = 0x59414b4f
        const val A_CLSE = 0x45534c43
        const val A_WRTE = 0x45545257
        const val VERSION = 0x01000001
        const val MAXDATA = 256 * 1024
        // DigestInfo لـSHA-1: adbd يتحقق بـRSA_sign(NID_sha1) على الـtoken (20 بايت) كأنه hash جاهز
        private val SHA1_PREFIX = byteArrayOf(0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e, 0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14)

        fun toLE(v: BigInteger, size: Int): ByteArray {
            val be = v.toByteArray()
            val out = ByteArray(size)
            for (i in 0 until minOf(size, be.size)) out[i] = be[be.size - 1 - i]
            return out
        }

        /** مفتاح عام بصيغة أندرويد (mincrypt RSAPublicKey: 2048 بت) بـbase64 + اسم + NUL */
        fun androidPublicKey(pub: RSAPublicKey, ident: String): ByteArray {
            val n = pub.modulus
            val r32 = BigInteger.ONE.shiftLeft(32)
            val n0inv = n.mod(r32).modInverse(r32).negate().mod(r32).toInt()
            val rr = BigInteger.ONE.shiftLeft(4096).mod(n)
            val bb = ByteBuffer.allocate(4 + 4 + 256 + 256 + 4).order(ByteOrder.LITTLE_ENDIAN)
            bb.putInt(64); bb.putInt(n0inv); bb.put(toLE(n, 256)); bb.put(toLE(rr, 256)); bb.putInt(pub.publicExponent.toInt())
            return (b64(bb.array()) + " " + ident + "\u0000").toByteArray(Charsets.US_ASCII)
        }

        private const val ALPHA = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        fun b64(d: ByteArray): String {
            val sb = StringBuilder()
            var i = 0
            while (i < d.size) {
                val b0 = d[i].toInt() and 0xff
                val b1 = if (i + 1 < d.size) d[i + 1].toInt() and 0xff else 0
                val b2 = if (i + 2 < d.size) d[i + 2].toInt() and 0xff else 0
                sb.append(ALPHA[b0 shr 2]).append(ALPHA[((b0 and 3) shl 4) or (b1 shr 4)])
                sb.append(if (i + 1 < d.size) ALPHA[((b1 and 15) shl 2) or (b2 shr 6)] else '=')
                sb.append(if (i + 2 < d.size) ALPHA[b2 and 63] else '=')
                i += 3
            }
            return sb.toString()
        }
    }

    class Msg(val cmd: Int, val a0: Int, val a1: Int, val data: ByteArray)

    private var sock: Socket? = null
    private var inp: DataInputStream? = null
    var banner = ""
        private set
    private var nextId = 1
    private var maxData = 4096

    private fun send(cmd: Int, a0: Int, a1: Int, data: ByteArray = ByteArray(0)) {
        var sum = 0
        for (b in data) sum += b.toInt() and 0xff
        val h = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        h.putInt(cmd).putInt(a0).putInt(a1).putInt(data.size).putInt(sum).putInt(cmd xor -1)
        val o = sock!!.getOutputStream()
        o.write(h.array()); if (data.isNotEmpty()) o.write(data); o.flush()
    }

    private fun read(): Msg {
        val i = inp!!
        val hb = ByteArray(24); i.readFully(hb)
        val h = ByteBuffer.wrap(hb).order(ByteOrder.LITTLE_ENDIAN)
        val cmd = h.int; val a0 = h.int; val a1 = h.int; val len = h.int; h.int; val magic = h.int
        if (magic != (cmd xor -1)) throw IOException("bad adb magic")
        if (len < 0 || len > MAXDATA) throw IOException("bad adb length")
        val data = ByteArray(len); if (len > 0) i.readFully(data)
        return Msg(cmd, a0, a1, data)
    }

    private fun sign(token: ByteArray): ByteArray {
        val s = Signature.getInstance("NONEwithRSA")
        s.initSign(keys.private); s.update(SHA1_PREFIX); s.update(token)
        return s.sign()
    }

    /** يتصل ويصادق. waitMs = مهلة انتظار موافقة المستخدم على التلفزيون */
    @Synchronized
    fun connect(host: String, port: Int = 5555, waitMs: Int = 60_000) {
        close()
        val s = Socket()
        s.tcpNoDelay = true
        s.connect(InetSocketAddress(host, port), 5000)
        s.soTimeout = waitMs
        sock = s; inp = DataInputStream(s.getInputStream().buffered())
        send(A_CNXN, VERSION, MAXDATA, "host::\u0000".toByteArray())
        var signed = false
        while (true) {
            val m = read()
            when (m.cmd) {
                A_CNXN -> { banner = String(m.data, Charsets.UTF_8).trimEnd('\u0000'); maxData = minOf(m.a1, 65536).coerceAtLeast(4096); s.soTimeout = 20_000; return }
                A_AUTH -> {
                    if (m.a0 != 1) continue
                    if (!signed) { signed = true; send(A_AUTH, 2, 0, sign(m.data)) }
                    else send(A_AUTH, 3, 0, androidPublicKey(keys.public as RSAPublicKey, ident))   // التلفزيون يعرض نافذة السماح
                }
                else -> {}
            }
        }
    }

    /** ينفذ أمر shell ويرجع الناتج */
    @Synchronized
    fun shell(cmd: String, timeoutMs: Int = 20_000): String {
        val s = sock ?: throw IOException("not connected")
        s.soTimeout = timeoutMs
        val local = nextId++
        send(A_OPEN, local, 0, ("shell:" + cmd + "\u0000").toByteArray())
        val out = ByteArrayOutputStream()
        var remote = 0
        while (true) {
            val m = read()
            when (m.cmd) {
                A_OKAY -> if (m.a1 == local) remote = m.a0
                A_WRTE -> if (m.a1 == local) { out.write(m.data); send(A_OKAY, local, m.a0) }
                A_CLSE -> if (m.a1 == local || m.a1 == 0) { if (remote != 0) try { send(A_CLSE, local, remote) } catch (_: Exception) {}; return out.toString("UTF-8") }
                else -> {}
            }
        }
    }


    /** ينفذ خدمة exec: ويرسل لها بيانات خام (مثل تثبيت APK بالبث: cmd package install -S <size>) ويرجع الناتج */
    @Synchronized
    fun execStream(cmd: String, src: java.io.InputStream, timeoutMs: Int = 120_000, onProgress: ((Long) -> Unit)? = null): String {
        val s = sock ?: throw IOException("not connected")
        s.soTimeout = timeoutMs
        val local = nextId++
        send(A_OPEN, local, 0, ("exec:" + cmd + "\u0000").toByteArray())
        var remote = 0
        // ننتظر OKAY الأولى من التلفزيون
        while (remote == 0) { val m = read(); if (m.cmd == A_OKAY && m.a1 == local) remote = m.a0 else if (m.cmd == A_CLSE) throw IOException("exec refused") }
        val out = ByteArrayOutputStream()
        val buf = ByteArray(maxData.coerceAtMost(16384))
        var sent = 0L
        var closed = false
        while (!closed) {
            val n = src.read(buf)
            if (n <= 0) break
            send(A_WRTE, local, remote, buf.copyOf(n))
            // لا نرسل الدفعة التالية قبل OKAY (نستقبل أي ناتج مع الانتظار)
            while (true) {
                val m = read()
                if (m.cmd == A_OKAY && m.a1 == local) break
                if (m.cmd == A_WRTE && m.a1 == local) { out.write(m.data); send(A_OKAY, local, m.a0) }
                if (m.cmd == A_CLSE && (m.a1 == local || m.a1 == 0)) { closed = true; break }
            }
            sent += n; onProgress?.invoke(sent)
        }
        // بعد آخر بايت ننتظر ناتج الأمر (Success / Failure) حتى يغلق التلفزيون القناة
        while (!closed) {
            val m = read()
            if (m.cmd == A_WRTE && m.a1 == local) { out.write(m.data); send(A_OKAY, local, m.a0) }
            if (m.cmd == A_CLSE && (m.a1 == local || m.a1 == 0)) closed = true
        }
        try { send(A_CLSE, local, remote) } catch (_: Exception) {}
        return out.toString("UTF-8")
    }

    /** يدفع ملفاً للتلفزيون عبر بروتوكول sync (مثل adb push). بديل عندما يرفض التلفزيون خدمة exec: */
    @Synchronized
    fun pushFile(path: String, src: java.io.InputStream, size: Long, mode: Int = 33188, timeoutMs: Int = 120_000, onProgress: ((Long) -> Unit)? = null) {
        val s = sock ?: throw IOException("not connected")
        s.soTimeout = timeoutMs
        val local = nextId++
        send(A_OPEN, local, 0, "sync:\u0000".toByteArray())
        var remote = 0
        while (remote == 0) { val m = read(); if (m.cmd == A_OKAY && m.a1 == local) remote = m.a0 else if (m.cmd == A_CLSE) throw IOException("sync refused") }
        val reply = ByteArrayOutputStream()
        val chunk = maxData.coerceAtMost(16384)
        var closed = false
        fun pump(untilOkay: Boolean) {
            while (true) {
                val m = read()
                if (m.cmd == A_OKAY && m.a1 == local) { if (untilOkay) return }
                else if (m.cmd == A_WRTE && m.a1 == local) { reply.write(m.data); send(A_OKAY, local, m.a0); if (!untilOkay && reply.size() >= 8) return }
                else if (m.cmd == A_CLSE && (m.a1 == local || m.a1 == 0)) { closed = true; throw IOException("sync closed") }
            }
        }
        fun writeAll(b: ByteArray) {
            var off = 0
            while (off < b.size) { val n = minOf(chunk, b.size - off); send(A_WRTE, local, remote, b.copyOfRange(off, off + n)); off += n; pump(true) }
        }
        fun le(v: Int) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()
        val spec = "$path,$mode".toByteArray()
        writeAll("SEND".toByteArray() + le(spec.size) + spec)
        val buf = ByteArray(16384)
        var sent = 0L
        while (true) {
            val n = src.read(buf); if (n <= 0) break
            writeAll("DATA".toByteArray() + le(n) + buf.copyOf(n))
            sent += n; onProgress?.invoke(sent)
        }
        writeAll("DONE".toByteArray() + le((System.currentTimeMillis() / 1000).toInt()))
        pump(false)
        val r = reply.toByteArray()
        try { if (!closed) send(A_CLSE, local, remote) } catch (_: Exception) {}
        if (String(r, 0, 4, Charsets.US_ASCII) != "OKAY") {
            val ml = if (r.size >= 8) ByteBuffer.wrap(r, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int else 0
            throw IOException("push failed: " + String(r, 8, minOf(ml, r.size - 8).coerceAtLeast(0)))
        }
    }

    /** يفتح خدمة adbd مباشرة (مثل "reboot:") ويرجع ما كتبته. الاتصال قد ينقطع مع إعادة التشغيل وهذا طبيعي. */
    @Synchronized
    fun service(name: String, timeoutMs: Int = 8000): String {
        val s = sock ?: throw IOException("not connected")
        s.soTimeout = timeoutMs
        val local = nextId++
        send(A_OPEN, local, 0, (name + "\u0000").toByteArray())
        val out = ByteArrayOutputStream()
        var remote = 0
        try {
            while (true) {
                val m = read()
                when (m.cmd) {
                    A_OKAY -> if (m.a1 == local) remote = m.a0
                    A_WRTE -> if (m.a1 == local) { out.write(m.data); send(A_OKAY, local, m.a0) }
                    A_CLSE -> if (m.a1 == local || m.a1 == 0) { return out.toString("UTF-8") }
                    else -> {}
                }
            }
        } catch (e: java.net.SocketTimeoutException) { return out.toString("UTF-8") }
        catch (e: IOException) { return out.toString("UTF-8") + "[closed]" }
    }

    val connected: Boolean get() = sock?.isConnected == true && sock?.isClosed == false

    @Synchronized
    fun close() {
        try { sock?.close() } catch (_: Exception) {}
        sock = null; inp = null
    }
}
