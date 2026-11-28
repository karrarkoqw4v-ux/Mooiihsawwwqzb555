package expo.modules.hidmouse

import expo.modules.kotlin.Promise
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class HidMouseModule : Module() {
    private var mouse: HidMouse? = null

    private fun m(): HidMouse {
        val ctx = appContext.reactContext ?: throw IllegalStateException("no context")
        return mouse ?: HidMouse(ctx.applicationContext) { st -> sendEvent("state", mapOf("state" to st)) }.also { mouse = it }
    }

    override fun definition() = ModuleDefinition {
        Name("HidMouse")
        Events("state")

        Function("isSupported") { try { m().supported() } catch (_: Exception) { false } }
        Function("isConnected") { mouse?.connected ?: false }
        Function("isRegistered") { mouse?.registered ?: false }

        AsyncFunction("start") { promise: Promise ->
            try {
                m().start { ok, msg -> if (ok) promise.resolve(msg) else promise.reject("HID", msg, null) }
            } catch (e: Exception) { promise.reject("HID", e.message ?: "error", e) }
        }
        Function("bonded") { try { m().bonded().map { mapOf("name" to it.first, "address" to it.second) } } catch (_: Exception) { emptyList<Map<String, String>>() } }
        Function("connect") { address: String -> try { m().connect(address) } catch (_: Exception) { false } }
        Function("move") { dx: Int, dy: Int -> mouse?.move(dx, dy) }
        Function("click") { button: Int -> mouse?.click(button) }
        Function("scroll") { amount: Int -> mouse?.scroll(amount) }
        Function("stop") { mouse?.stop() }
    }
}
