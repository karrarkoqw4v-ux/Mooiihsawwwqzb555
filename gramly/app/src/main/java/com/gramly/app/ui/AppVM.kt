package com.gramly.app.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gramly.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Route {
    data object Notifications : Route
    data object Inbox : Route
    data object EditProfile : Route
    data object Saved : Route
    data object Settings : Route
    data object Privacy : Route
    data object Security : Route
    data object NotifSettings : Route
    data object Appearance : Route
    data object About : Route
    data class Chat(val userId: Long) : Route
    data class Profile(val userId: Long) : Route
    data class Story(val userId: Long) : Route
    data class PostDetail(val postId: Long) : Route
    data class People(val userId: Long, val followers: Boolean) : Route
    data class Create(val kind: Int) : Route
}

enum class AuthStep { Splash, Welcome, Onboarding, Login, Signup, Verify, Setup, Forgot }

class AppVM(app: Application) : AndroidViewModel(app) {
    val repo = Repo(app)
    private val prefs = app.getSharedPreferences("gramly", 0)

    var ready by mutableStateOf(false)
    var me by mutableStateOf<User?>(null)
    var step by mutableStateOf(AuthStep.Splash)
    var pendingUser by mutableStateOf<User?>(null)
    var pendingCode by mutableStateOf("")
    var version by mutableIntStateOf(0)
    var tab by mutableIntStateOf(0)
    var createMenu by mutableStateOf(false)
    var commentsFor by mutableStateOf<Long?>(null)
    val stack = mutableStateListOf<Route>()
    val viewedStories = mutableStateListOf<Long>()

    init {
        AppTheme.light = prefs.getBoolean("light", false)
        viewModelScope.launch(Dispatchers.IO) {
            repo.seedIfNeeded()
            val id = prefs.getLong("uid", -1L)
            val u = if (id > 0) repo.user(id) else null
            delay(1300)
            withContext(Dispatchers.Main) {
                me = u
                step = if (prefs.getBoolean("onboarded", false)) AuthStep.Login else AuthStep.Welcome
                ready = true
            }
        }
    }

    fun push(r: Route) { stack.add(r) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    fun bump() { version++ }

    fun io(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            block()
            withContext(Dispatchers.Main) { version++ }
        }
    }

    // ---- settings flags / appearance ----
    fun flag(key: String, def: Boolean) = prefs.getBoolean(key, def)
    fun setFlag(key: String, v: Boolean) { prefs.edit().putBoolean(key, v).apply() }
    fun setLight(v: Boolean) { AppTheme.light = v; setFlag("light", v) }
    fun finishOnboarding() { setFlag("onboarded", true); step = AuthStep.Login }

    // ---- auth ----
    private fun applyMe(u: User?) {
        me = u
        prefs.edit().putLong("uid", u?.id ?: -1L).apply()
        stack.clear(); tab = 0; commentsFor = null; createMenu = false
        if (u == null) step = AuthStep.Login
    }

    suspend fun login(identifier: String, password: String): String? {
        val (u, err) = withContext(Dispatchers.IO) { repo.login(identifier, password) }
        if (u != null) applyMe(u)
        return err
    }

    /** Creates the account, then asks for the verification code before signing in. */
    suspend fun signup(username: String, email: String, phone: String, fullName: String, password: String): String? {
        val (u, err) = withContext(Dispatchers.IO) { repo.register(username, email, phone, fullName, password) }
        if (u != null) { pendingUser = u; newCode(); step = AuthStep.Verify }
        return err
    }

    fun newCode() { pendingCode = (100000..999999).random().toString() }

    suspend fun reset(username: String, email: String, pass: String): String? =
        withContext(Dispatchers.IO) { repo.resetPassword(username, email, pass) }

    fun finishSetup(name: String, bio: String, avatar: String?) {
        val u = pendingUser ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateProfile(u.id, name.ifBlank { u.fullName }, u.username, bio, u.website, u.phone, avatar)
            val fresh = repo.user(u.id)
            withContext(Dispatchers.Main) { pendingUser = null; applyMe(fresh) }
        }
    }

    fun logout() = applyMe(null)

    fun refreshMe() {
        val id = me?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val u = repo.user(id)
            withContext(Dispatchers.Main) { me = u; version++ }
        }
    }

    fun like(postId: Long) { val m = me ?: return; io { repo.toggleLike(m.id, postId) } }
    fun save(postId: Long) { val m = me ?: return; io { repo.toggleSave(m.id, postId) } }
    fun comment(postId: Long, text: String) { val m = me ?: return; io { repo.addComment(m.id, postId, text) } }
    fun toggleFollow(userId: Long, following: Boolean) {
        val m = me ?: return
        io { if (following) repo.unfollow(m.id, userId) else repo.follow(m.id, userId) }
    }

    fun publish(caption: String, location: String, uri: Uri?, kind: Int, onDone: () -> Unit) {
        val m = me ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val path = uri?.let { Media.import(getApplication(), it) }
            when (kind) {
                2 -> repo.createStory(m.id, path)
                else -> {
                    val id = repo.createPost(m.id, caption, path, location, kind == 1)
                    simulateReactions(m.id, id)
                }
            }
            withContext(Dispatchers.Main) { version++; onDone() }
        }
    }

    // Demo accounts react to new posts so that the activity screen has content.
    private fun simulateReactions(me: Long, postId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val demo = repo.demoUsers().shuffled()
            delay(4000)
            demo.take(3).forEach { repo.addLike(it.id, postId); repo.addNotif(me, it.id, "like", postId, "") }
            withContext(Dispatchers.Main) { version++ }
            delay(5000)
            val c = demo.last()
            val text = Seed.reactComments.random()
            repo.addComment(c.id, postId, text); repo.addNotif(me, c.id, "comment", postId, text)
            withContext(Dispatchers.Main) { version++ }
        }
    }

    fun send(to: User, text: String) {
        val m = me ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.sendMessage(m.id, to.id, text)
            withContext(Dispatchers.Main) { version++ }
            if (to.isDemo) {
                delay(1800)
                repo.sendMessage(to.id, m.id, Seed.replies.random())
                withContext(Dispatchers.Main) { version++ }
            }
        }
    }
}
