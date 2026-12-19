package com.devicecare.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.devicecare.app.game.HudData
import com.devicecare.app.game.HudView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w900dp-h400dp-xxhdpi")
class HudShotTest {
    @Test fun shot() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val out = Bitmap.createBitmap(1800, 360, Bitmap.Config.ARGB_8888)
        val c = Canvas(out); c.drawColor(Color.rgb(28, 16, 20))
        fun draw(v: android.view.View, x: Float, y: Float) {
            v.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            v.layout(0, 0, v.measuredWidth, v.measuredHeight)
            c.save(); c.translate(x, y); v.draw(c); c.restore()
        }
        draw(HudView(ctx).also { it.data = HudData(120, "39.5°", false, 32, 41, 76, 5, false) }, 40f, 40f)
        draw(com.devicecare.app.game.RedHudView(ctx).also { it.data = HudData(120, "39.5°", false, 32, 41, 76, 5, false) }, 900f, 40f)
        draw(HudView(ctx).also { it.data = HudData(120, "44.0°", true, 95, 12, 76, 5, true) }, 40f, 200f)
        draw(HudView(ctx).also { it.data = HudData(120, "39.5°", false, 32, 41, -1, 0, false) }, 900f, 200f)
        draw(HudView(ctx).also { it.collapsed = true }, 1500f, 40f)
        File("/home/user/Mooiihsawwwqzb555/devicecare/docs/screens").mkdirs()
        File("/home/user/Mooiihsawwwqzb555/devicecare/docs/screens/hud.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
