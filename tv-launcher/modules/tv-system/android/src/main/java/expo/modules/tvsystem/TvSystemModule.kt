package expo.modules.tvsystem

import expo.modules.kotlin.Promise
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import kotlin.concurrent.thread

class TvSystemModule : Module() {
    private fun s(): TvSys = TvSys((appContext.reactContext ?: throw IllegalStateException("no context")).applicationContext)

    override fun definition() = ModuleDefinition {
        Name("TvSystem")

        AsyncFunction("apps") { promise: Promise ->
            thread { try { promise.resolve(s().apps().map { mapOf("pkg" to it.pkg, "label" to it.label, "tv" to it.tv, "system" to it.system) }) } catch (e: Exception) { promise.reject("APPS", e.message, e) } }
        }
        AsyncFunction("icon") { pkg: String, size: Int, promise: Promise ->
            thread { try { promise.resolve(s().icon(pkg, size)) } catch (e: Exception) { promise.resolve(null) } }
        }
        Function("launch") { pkg: String -> s().launch(pkg) }
        Function("uninstall") { pkg: String -> s().uninstall(pkg) }
        Function("appDetails") { pkg: String -> s().appDetails(pkg) }
        Function("openUrl") { url: String -> s().openUrl(url) }
        Function("openAction") { action: String -> s().openAction(action) }

        Function("canWriteSecure") { s().canWriteSecure() }
        Function("canWriteSystem") { s().canWriteSystem() }
        Function("requestWriteSystem") { s().requestWriteSystem() }
        Function("get") { ns: String, key: String -> s().get(ns, key) }
        Function("put") { ns: String, key: String, value: String -> s().put(ns, key, value) }

        Function("modes") { s().modes().map { mapOf("id" to it.id, "w" to it.w, "h" to it.h, "fps" to it.fps.toDouble()) } }
        Function("currentMode") { s().currentMode()?.let { mapOf("id" to it.id, "w" to it.w, "h" to it.h, "fps" to it.fps.toDouble()) } }
        Function("hdrTypes") { s().hdrTypes() }
        Function("densityDpi") { s().densityDpi() }
        Function("setMode") { id: Int -> s().setPreferredMode(appContext.currentActivity, id) }
        Function("info") { s().info() }
    }
}
