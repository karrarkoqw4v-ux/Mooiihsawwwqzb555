package com.iraqweather.app

import android.graphics.*
import java.util.Random
import kotlin.math.*

/** إسقاط الخريطة (نفس ثوابت نسخة بايثون) وحدود العراق والأنهار كمسارات. */
object MapGeo {
    const val K = 88f
    val COSP = cos(Math.toRadians(33.2)).toFloat()
    const val LON0 = 38.77
    const val LAT1 = 37.38
    val RECT = RectF(22f, 212f, 22f + ((48.56 - LON0) * K * COSP).toFloat(), 212f + ((LAT1 - 29.06) * K).toFloat())

    fun x(lon: Double) = RECT.left + ((lon - LON0) * K * COSP).toFloat()
    fun y(lat: Double) = RECT.top + ((LAT1 - lat) * K).toFloat()

    private fun poly(a: DoubleArray, close: Boolean): Path = Path().apply {
        for (i in 0 until a.size / 2) { val px = x(a[2 * i]); val py = y(a[2 * i + 1]); if (i == 0) moveTo(px, py) else lineTo(px, py) }
        if (close) close()
    }

    val border: Path by lazy { poly(GeoData.BORDER, true) }
    val tigris: Path by lazy { poly(GeoData.TIGRIS, false) }
    val euphrates: Path by lazy { poly(GeoData.EUPHRATES, false) }
    val shatt: Path by lazy { poly(GeoData.SHATT, false) }
    val dots: Map<String, PointF> by lazy { CITIES.associate { it.key to PointF(x(it.lon), y(it.lat)) } }
}

class TerrainMaps(val land: Bitmap, val outside: Bitmap, val clouds: Bitmap, val clouds2: Bitmap)

object Terrain {
    private fun noise(h: Int, w: Int, cells: Int, rnd: Random): FloatArray {
        val g = Array(cells + 2) { FloatArray(cells + 2) { rnd.nextFloat() } }
        val out = FloatArray(h * w)
        for (yy in 0 until h) {
            val fy0 = yy.toFloat() / h * cells; val y0 = fy0.toInt(); var fy = fy0 - y0; fy = fy * fy * (3 - 2 * fy)
            for (xx in 0 until w) {
                val fx0 = xx.toFloat() / w * cells; val x0 = fx0.toInt(); var fx = fx0 - x0; fx = fx * fx * (3 - 2 * fx)
                val a = g[y0][x0]; val b = g[y0][x0 + 1]; val c2 = g[y0 + 1][x0]; val d = g[y0 + 1][x0 + 1]
                val top = a + (b - a) * fx; val bot = c2 + (d - c2) * fx
                out[yy * w + xx] = top + (bot - top) * fy
            }
        }
        return out
    }

    private fun fbm(h: Int, w: Int, rnd: Random, base: Int, octaves: Int): FloatArray {
        val out = FloatArray(h * w); var amp = 1f; var tot = 0f
        for (o in 0 until octaves) {
            val n = noise(h, w, base * (1 shl o), rnd)
            for (i in out.indices) out[i] += amp * n[i]
            tot += amp; amp *= 0.5f
        }
        for (i in out.indices) out[i] /= tot
        return out
    }

    private fun smooth(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
    private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

    fun build(): TerrainMaps {
        val rect = MapGeo.RECT
        val step = 2
        val H = (rect.height() / step).toInt(); val W = (rect.width() / step).toInt()
        val rnd = Random(7)
        val n1 = fbm(H, W, rnd, 3, 7); val n2 = fbm(H, W, rnd, 9, 4); val rd = fbm(H, W, rnd, 6, 5)
        val elev = FloatArray(H * W); val lonA = FloatArray(W); val latA = FloatArray(H)
        for (xx in 0 until W) lonA[xx] = (MapGeo.LON0 + ((rect.left + (xx + 0.5f) * step) - MapGeo.RECT.left) / (MapGeo.K * MapGeo.COSP)).toFloat()
        for (yy in 0 until H) latA[yy] = (MapGeo.LAT1 - ((rect.top + (yy + 0.5f) * step) - MapGeo.RECT.top) / MapGeo.K).toFloat()
        // نقاط الأنهار
        val pts = ArrayList<FloatArray>()
        for (line in listOf(GeoData.TIGRIS, GeoData.EUPHRATES, GeoData.SHATT)) {
            for (i in 0 until line.size / 2 - 1) {
                val x0 = line[2 * i]; val y0 = line[2 * i + 1]; val x1 = line[2 * i + 2]; val y1 = line[2 * i + 3]
                val m = max(2, (hypot(x1 - x0, y1 - y0) / 0.04).toInt())
                for (k in 0..m) pts.add(floatArrayOf((x0 + (x1 - x0) * k / m).toFloat(), (y0 + (y1 - y0) * k / m).toFloat()))
            }
        }
        val px = FloatArray(pts.size) { pts[it][0] }; val py = FloatArray(pts.size) { pts[it][1] }
        val cosp = MapGeo.COSP
        val pix = IntArray(H * W)
        for (yy in 0 until H) for (xx in 0 until W) {
            val i = yy * W + xx; val lon = lonA[xx]; val lat = latA[yy]
            val mx = smooth(41.8f, 45.8f, lon); val my = smooth(33.6f, 36.9f, lat)
            var mount = (mx * my).toDouble().pow(0.55).toFloat()
            mount += 0.6f * smooth(36.2f, 37.2f, lat) * smooth(41.4f, 44.0f, lon)
            val plateau = 0.2f * smooth(0f, 1f, (42.4f - lon) / 3.4f) * smooth(30f, 32.6f, lat)
            val e = (0.5f * mount + plateau + 0.8f * (0.2f + 0.8f * mount.coerceIn(0f, 1f)) * (0.45f * n1[i] + 0.55f * (1 - abs(2 * rd[i] - 1))) + 0.04f * n2[i]).coerceIn(0f, 1f)
            elev[i] = e
        }
        for (yy in 0 until H) for (xx in 0 until W) {
            val i = yy * W + xx; val lon = lonA[xx]; val lat = latA[yy]; val e = elev[i]
            var d2 = 81f
            for (k in px.indices) { val dx = (lon - px[k]) * cosp; val dy = lat - py[k]; val dd = dx * dx + dy * dy; if (dd < d2) d2 = dd }
            val dist = sqrt(d2)
            var veg = exp(-(dist / 0.075f).pow(2)) * (0.7f + 0.3f * n2[i])
            veg += 0.28f * smooth(0.15f, 0.4f, e) * (1 - smooth(0.55f, 0.8f, e)) * (0.5f + n1[i])
            veg = veg.coerceIn(0f, 1f)
            val marsh = exp(-(((lon - 47.1f) * cosp / 0.5f).pow(2) + ((lat - 31.0f) / 0.42f).pow(2)))
            val st = (n1[i] * 1.4f - 0.2f).coerceIn(0f, 1f)
            val sr = mix(78f, 96f, st); val sg = mix(66f, 82f, st); val sb = mix(46f, 58f, st)
            val rt = smooth(0.55f, 0.95f, e)
            val rr = mix(74f, 118f, rt); val rg = mix(80f, 126f, rt); val rb = mix(78f, 130f, rt)
            val k = smooth(0.22f, 0.6f, e)
            var r = mix(sr, rr, k); var g = mix(sg, rg, k); var b = mix(sb, rb, k)
            r = r * (1 - 0.8f * veg) + 38f * 0.8f * veg; g = g * (1 - 0.8f * veg) + 84f * 0.8f * veg; b = b * (1 - 0.8f * veg) + 54f * 0.8f * veg
            r = r * (1 - 0.85f * marsh) + 26f * 0.85f * marsh; g = g * (1 - 0.85f * marsh) + 78f * 0.85f * marsh; b = b * (1 - 0.85f * marsh) + 80f * 0.85f * marsh
            val eL = elev[i - (if (xx > 0) 1 else 0)]; val eR = elev[i + (if (xx < W - 1) 1 else 0)]
            val eU = elev[i - (if (yy > 0) W else 0)]; val eD = elev[i + (if (yy < H - 1) W else 0)]
            val gx = (eR - eL) * 60f; val gy = (eD - eU) * 60f
            val shade = (1f + (-(gx * 0.7f) - (gy * 0.7f)) * 0.9f).coerceIn(0.5f, 1.7f) * 0.78f
            val grain = (rnd.nextFloat() - 0.5f) * 9f
            pix[i] = c((r * shade + grain).toInt().coerceIn(0, 255), (g * shade + grain).toInt().coerceIn(0, 255), (b * shade + grain).toInt().coerceIn(0, 255))
        }
        val raw = Bitmap.createBitmap(pix, W, H, Bitmap.Config.ARGB_8888)
        val S = 1.5f
        val bw = (rect.width() * S).toInt(); val bh = (rect.height() * S).toInt()
        val flt = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val land = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        Canvas(land).apply {
            scale(S, S); translate(-rect.left, -rect.top); clipPath(MapGeo.border)
            drawBitmap(raw, null, rect, flt)
        }
        val out = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        Canvas(out).apply {
            drawBitmap(raw, null, RectF(0f, 0f, bw.toFloat(), bh.toFloat()), flt)
            val mask = Paint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                shader = RadialGradient(bw / 2f, bh / 2f, bh * 0.5f, intArrayOf(c(0, 0, 0, 255), c(0, 0, 0, 140), c(0, 0, 0, 0)), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
            }
            drawRect(0f, 0f, bw.toFloat(), bh.toFloat(), mask)
        }
        return TerrainMaps(land, out, clouds(1), clouds(11))
    }

    private fun clouds(seed: Int): Bitmap {
        val W = 330; val H = 264
        val n = fbm(H, W, Random(seed.toLong()), 3, 6)
        val pix = IntArray(W * H) { i -> c(228, 238, 250, (smooth(0.5f, 0.78f, n[i]) * 215).toInt()) }
        return Bitmap.createBitmap(pix, W, H, Bitmap.Config.ARGB_8888)
    }
}
