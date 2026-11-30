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
    data object Settings : Route
    data object Reels : Route
    data object Saved : Route
    data class Chat(val userId: Long) : Route
    data class Profile(val userId: Long) : Route
    data class Story(val userId: Long) : Route
    data class PostDetail(val postId: Long) : Route
    data class People(val userId: Long, val followers: Boolean) : Route
}

class AppVM(app: Application) : AndroidViewModel(app) {
    val repo = Repo(app)
    private val prefs = app.getSharedPreferences("gramly", 0)

    var ready by mutableStateOf(false)
    var me by mutableStateOf<User?>(null)
    var dark by mutableStateOf(prefs.getBoolean("dark", false))
    var version by mutableIntStateOf(0)
    var tab by mutableIntStateOf(0)
    var commentsFor by mutableStateOf<Long?>(null)
    val stack = mutableStateListOf<Route>()
    val viewedStories = mutableStateListOf<Long>()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.seedIfNeeded()
            val id = prefs.getLong("uid", -1L)
            val u = if (id > 0) repo.user(id) else null
            withContext(Dispatchers.Main) { me = u; ready = true }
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

    private fun applyMe(u: User?) {
        me = u
        prefs.edit().putLong("uid", u?.id ?: -1L).apply()
        stack.clear(); tab = 0; commentsFor = null
    }

    suspend fun login(identifier: String, password: String): String? {
        val (u, err) = withContext(Dispatchers.IO) { repo.login(identifier, password) }
        if (u != null) applyMe(u)
        return err
    }

    suspend fun register(username: String, email: String, phone: String, fullName: String, password: String): String? {
        val (u, err) = withContext(Dispatchers.IO) { repo.register(username, email, phone, fullName, password) }
        if (u != null) applyMe(u)
        return err
    }

    suspend fun reset(username: String, email: String, pass: String): String? =
        withContext(Dispatchers.IO) { repo.resetPassword(username, email, pass) }

    fun logout() = applyMe(null)

    fun changeDark(v: Boolean) { dark = v; prefs.edit().putBoolean("dark", v).apply() }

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
