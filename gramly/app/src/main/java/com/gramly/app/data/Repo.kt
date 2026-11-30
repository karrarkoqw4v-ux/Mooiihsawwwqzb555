package com.gramly.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor

class Repo(ctx: Context) {
    private val helper = Db(ctx.applicationContext)
    private val db get() = helper.writableDatabase

    private val userCols =
        "id,username,email,phone,full_name,bio,website,avatar,seed,private,created_at,demo"

    private fun user(c: Cursor) = User(
        id = c.getLong(0), username = c.getString(1), email = c.getString(2), phone = c.getString(3),
        fullName = c.getString(4), bio = c.getString(5), website = c.getString(6),
        avatar = if (c.isNull(7)) null else c.getString(7), seed = c.getInt(8),
        isPrivate = c.getInt(9) == 1, createdAt = c.getLong(10), isDemo = c.getInt(11) == 1,
    )

    private fun <T> query(sql: String, args: Array<String> = emptyArray(), map: (Cursor) -> T): List<T> {
        db.rawQuery(sql, args).use { c ->
            val out = ArrayList<T>()
            while (c.moveToNext()) out.add(map(c))
            return out
        }
    }

    private fun scalar(sql: String, args: Array<String> = emptyArray()): Long =
        db.rawQuery(sql, args).use { if (it.moveToFirst()) it.getLong(0) else 0L }

    // ---------- users / auth ----------

    fun user(id: Long): User? =
        query("SELECT $userCols FROM users WHERE id=?", arrayOf(id.toString())) { user(it) }.firstOrNull()

    fun userByName(username: String): User? =
        query("SELECT $userCols FROM users WHERE username=?", arrayOf(username)) { user(it) }.firstOrNull()

    fun register(username: String, email: String, phone: String, fullName: String, password: String): Pair<User?, String?> {
        val u = username.trim().lowercase()
        val e = email.trim().lowercase()
        if (scalar("SELECT COUNT(*) FROM users WHERE username=?", arrayOf(u)) > 0) return null to "اسم المستخدم مستخدم بالفعل"
        if (scalar("SELECT COUNT(*) FROM users WHERE email=?", arrayOf(e)) > 0) return null to "هذا البريد الإلكتروني مسجل بالفعل"
        val salt = Security.newSalt()
        val cv = ContentValues().apply {
            put("username", u); put("email", e); put("phone", phone.trim()); put("full_name", fullName.trim())
            put("seed", (u.hashCode() and 0x7fffffff) % 1000); put("created_at", System.currentTimeMillis())
            put("pass_hash", Security.hash(password, salt)); put("salt", salt)
        }
        val id = db.insert("users", null, cv)
        if (id < 0) return null to "تعذر إنشاء الحساب"
        // follow the demo accounts so that the feed is not empty
        query("SELECT id FROM users WHERE demo=1 ORDER BY id LIMIT 7") { it.getLong(0) }.forEach { follow(id, it, notify = false) }
        return user(id) to null
    }

    fun login(identifier: String, password: String): Pair<User?, String?> {
        val i = identifier.trim().lowercase()
        if (i.isEmpty() || password.isEmpty()) return null to "أدخل بيانات الدخول كاملة"
        val row = db.rawQuery(
            "SELECT id,pass_hash,salt FROM users WHERE username=? OR email=? OR (phone<>'' AND phone=?) LIMIT 1",
            arrayOf(i, i, identifier.trim())
        ).use { if (it.moveToFirst()) Triple(it.getLong(0), it.getString(1), it.getString(2)) else null }
            ?: return null to "لم نعثر على حساب بهذه البيانات"
        if (!Security.verify(password, row.third, row.second)) return null to "كلمة السر غير صحيحة"
        return user(row.first) to null
    }

    fun resetPassword(username: String, email: String, newPassword: String): String? {
        val u = userByName(username.trim().lowercase()) ?: return "بيانات الاسترداد غير صحيحة"
        if (!u.email.equals(email.trim(), true) || u.isDemo) return "بيانات الاسترداد غير صحيحة"
        setPassword(u.id, newPassword)
        return null
    }

    fun setPassword(id: Long, newPassword: String) {
        val salt = Security.newSalt()
        val cv = ContentValues().apply { put("pass_hash", Security.hash(newPassword, salt)); put("salt", salt) }
        db.update("users", cv, "id=?", arrayOf(id.toString()))
    }

    fun checkPassword(id: Long, password: String): Boolean {
        val row = db.rawQuery("SELECT pass_hash,salt FROM users WHERE id=?", arrayOf(id.toString()))
            .use { if (it.moveToFirst()) it.getString(0) to it.getString(1) else null } ?: return false
        return Security.verify(password, row.second, row.first)
    }

    fun updateProfile(id: Long, fullName: String, username: String, bio: String, website: String, phone: String, avatar: String?): String? {
        val u = username.trim().lowercase()
        if (scalar("SELECT COUNT(*) FROM users WHERE username=? AND id<>?", arrayOf(u, id.toString())) > 0)
            return "اسم المستخدم مستخدم بالفعل"
        val cv = ContentValues().apply {
            put("full_name", fullName.trim()); put("username", u); put("bio", bio.trim())
            put("website", website.trim()); put("phone", phone.trim())
            if (avatar != null) put("avatar", avatar)
        }
        db.update("users", cv, "id=?", arrayOf(id.toString()))
        return null
    }

    fun setPrivate(id: Long, value: Boolean) {
        db.update("users", ContentValues().apply { put("private", if (value) 1 else 0) }, "id=?", arrayOf(id.toString()))
    }

    fun searchUsers(q: String, me: Long): List<User> {
        val like = "%${q.trim().replace("%", "")}%"
        return query(
            "SELECT $userCols FROM users WHERE id<>? AND (username LIKE ? OR full_name LIKE ?) ORDER BY username LIMIT 40",
            arrayOf(me.toString(), like, like)
        ) { user(it) }
    }

    fun suggestions(me: Long): List<User> = query(
        "SELECT $userCols FROM users WHERE id<>? AND id NOT IN (SELECT followee_id FROM follows WHERE follower_id=?) ORDER BY demo DESC, id LIMIT 12",
        arrayOf(me.toString(), me.toString())
    ) { user(it) }

    // ---------- follows ----------

    fun follow(me: Long, other: Long, notify: Boolean = true) {
        val cv = ContentValues().apply { put("follower_id", me); put("followee_id", other) }
        val r = db.insertWithOnConflict("follows", null, cv, android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE)
        if (r >= 0 && notify) addNotif(other, me, "follow", null, "")
    }

    fun unfollow(me: Long, other: Long) {
        db.delete("follows", "follower_id=? AND followee_id=?", arrayOf(me.toString(), other.toString()))
    }

    fun stats(userId: Long, me: Long) = ProfileStats(
        posts = scalar("SELECT COUNT(*) FROM posts WHERE user_id=? AND reel=0", arrayOf(userId.toString())).toInt() +
            scalar("SELECT COUNT(*) FROM posts WHERE user_id=? AND reel=1", arrayOf(userId.toString())).toInt(),
        followers = scalar("SELECT COUNT(*) FROM follows WHERE followee_id=?", arrayOf(userId.toString())).toInt(),
        following = scalar("SELECT COUNT(*) FROM follows WHERE follower_id=?", arrayOf(userId.toString())).toInt(),
        likes = scalar("SELECT COUNT(*) FROM likes WHERE post_id IN (SELECT id FROM posts WHERE user_id=?)", arrayOf(userId.toString())).toInt(),
        iFollow = scalar("SELECT COUNT(*) FROM follows WHERE follower_id=? AND followee_id=?", arrayOf(me.toString(), userId.toString())) > 0,
    )

    fun followers(userId: Long): List<User> = query(
        "SELECT $userCols FROM users WHERE id IN (SELECT follower_id FROM follows WHERE followee_id=?)", arrayOf(userId.toString())
    ) { user(it) }

    fun following(userId: Long): List<User> = query(
        "SELECT $userCols FROM users WHERE id IN (SELECT followee_id FROM follows WHERE follower_id=?)", arrayOf(userId.toString())
    ) { user(it) }

    // ---------- posts ----------

    private val postSelect = """SELECT p.id,p.user_id,p.caption,p.image,p.seed,p.location,p.created_at,p.reel,
        (SELECT COUNT(*) FROM likes l WHERE l.post_id=p.id),
        (SELECT COUNT(*) FROM comments c WHERE c.post_id=p.id),
        EXISTS(SELECT 1 FROM likes l WHERE l.post_id=p.id AND l.user_id=?),
        EXISTS(SELECT 1 FROM saves s WHERE s.post_id=p.id AND s.user_id=?)
        FROM posts p"""

    private fun postViews(where: String, args: List<String>, me: Long, tail: String = "ORDER BY p.created_at DESC LIMIT 60"): List<PostView> {
        val all = listOf(me.toString(), me.toString()) + args
        val cache = HashMap<Long, User?>()
        return query("$postSelect $where $tail", all.toTypedArray()) { c ->
            val uid = c.getLong(1)
            val author = cache.getOrPut(uid) { user(uid) }
            if (author == null) null else PostView(
                Post(c.getLong(0), uid, c.getString(2), if (c.isNull(3)) null else c.getString(3), c.getInt(4),
                    c.getString(5), c.getLong(6), c.getInt(7) == 1),
                author, c.getInt(8), c.getInt(9), c.getInt(10) == 1, c.getInt(11) == 1,
            )
        }.filterNotNull()
    }

    fun feed(me: Long) = postViews(
        "WHERE p.reel=0 AND (p.user_id=? OR p.user_id IN (SELECT followee_id FROM follows WHERE follower_id=?))",
        listOf(me.toString(), me.toString()), me
    )

    fun explore(me: Long) = postViews("WHERE p.user_id<>?", listOf(me.toString()), me, "ORDER BY p.seed*7919 % 1013, p.id DESC LIMIT 90")
    fun reels(me: Long) = postViews("WHERE p.reel=1", emptyList(), me)
    fun userPosts(userId: Long, me: Long, reels: Boolean) =
        postViews("WHERE p.user_id=? AND p.reel=?", listOf(userId.toString(), if (reels) "1" else "0"), me)

    fun saved(me: Long) = postViews("WHERE p.id IN (SELECT post_id FROM saves WHERE user_id=?)", listOf(me.toString()), me)
    fun post(id: Long, me: Long) = postViews("WHERE p.id=?", listOf(id.toString()), me).firstOrNull()

    fun createPost(me: Long, caption: String, image: String?, location: String, reel: Boolean): Long {
        val cv = ContentValues().apply {
            put("user_id", me); put("caption", caption.trim()); put("image", image)
            put("seed", (System.nanoTime() and 0xffff).toInt()); put("location", location.trim())
            put("created_at", System.currentTimeMillis()); put("reel", if (reel) 1 else 0)
        }
        return db.insert("posts", null, cv)
    }

    fun deletePost(id: Long, me: Long) {
        db.delete("posts", "id=? AND user_id=?", arrayOf(id.toString(), me.toString()))
    }

    fun toggleLike(me: Long, postId: Long) {
        val n = db.delete("likes", "post_id=? AND user_id=?", arrayOf(postId.toString(), me.toString()))
        if (n == 0) {
            db.insert("likes", null, ContentValues().apply { put("post_id", postId); put("user_id", me) })
            val owner = scalar("SELECT user_id FROM posts WHERE id=?", arrayOf(postId.toString()))
            if (owner != me) addNotif(owner, me, "like", postId, "")
        }
    }

    fun addLike(userId: Long, postId: Long) {
        db.insertWithOnConflict("likes", null, ContentValues().apply { put("post_id", postId); put("user_id", userId) },
            android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun toggleSave(me: Long, postId: Long) {
        val n = db.delete("saves", "post_id=? AND user_id=?", arrayOf(postId.toString(), me.toString()))
        if (n == 0) db.insert("saves", null, ContentValues().apply { put("post_id", postId); put("user_id", me) })
    }

    fun comments(postId: Long): List<Comment> {
        val cache = HashMap<Long, User?>()
        return query("SELECT id,user_id,text,created_at FROM comments WHERE post_id=? ORDER BY created_at", arrayOf(postId.toString())) { c ->
            val uid = c.getLong(1)
            val u = cache.getOrPut(uid) { user(uid) }
            if (u == null) null else Comment(c.getLong(0), postId, u, c.getString(2), c.getLong(3))
        }.filterNotNull()
    }

    fun addComment(me: Long, postId: Long, text: String) {
        db.insert("comments", null, ContentValues().apply {
            put("post_id", postId); put("user_id", me); put("text", text.trim()); put("created_at", System.currentTimeMillis())
        })
        val owner = scalar("SELECT user_id FROM posts WHERE id=?", arrayOf(postId.toString()))
        if (owner != me) addNotif(owner, me, "comment", postId, text.trim())
    }

    // ---------- stories ----------

    fun stories(me: Long): List<StoryItem> {
        val since = System.currentTimeMillis() - 24L * 3600 * 1000
        val cache = HashMap<Long, User?>()
        return query(
            """SELECT id,user_id,seed,image,created_at FROM stories WHERE created_at>? AND
            (user_id=? OR user_id IN (SELECT followee_id FROM follows WHERE follower_id=?)) ORDER BY created_at""",
            arrayOf(since.toString(), me.toString(), me.toString())
        ) { c ->
            val uid = c.getLong(1)
            val u = cache.getOrPut(uid) { user(uid) }
            if (u == null) null else StoryItem(c.getLong(0), u, c.getInt(2), if (c.isNull(3)) null else c.getString(3), c.getLong(4))
        }.filterNotNull()
    }

    fun createStory(me: Long, image: String?) {
        db.insert("stories", null, ContentValues().apply {
            put("user_id", me); put("seed", (System.nanoTime() and 0xffff).toInt()); put("image", image)
            put("created_at", System.currentTimeMillis())
        })
    }

    // ---------- messages ----------

    fun conversations(me: Long): List<Conversation> {
        val ids = query(
            """SELECT CASE WHEN from_id=? THEN to_id ELSE from_id END AS other, MAX(id)
            FROM messages WHERE from_id=? OR to_id=? GROUP BY other ORDER BY MAX(id) DESC""",
            arrayOf(me.toString(), me.toString(), me.toString())
        ) { it.getLong(0) to it.getLong(1) }
        return ids.mapNotNull { (otherId, msgId) ->
            val other = user(otherId) ?: return@mapNotNull null
            val m = query("SELECT id,from_id,to_id,text,created_at FROM messages WHERE id=?", arrayOf(msgId.toString())) { message(it) }.first()
            val unread = scalar("SELECT COUNT(*) FROM messages WHERE from_id=? AND to_id=? AND read=0", arrayOf(otherId.toString(), me.toString())).toInt()
            Conversation(other, m, unread)
        }
    }

    private fun message(c: Cursor) = Message(c.getLong(0), c.getLong(1), c.getLong(2), c.getString(3), c.getLong(4))

    fun messages(me: Long, other: Long): List<Message> {
        db.update("messages", ContentValues().apply { put("read", 1) }, "from_id=? AND to_id=?", arrayOf(other.toString(), me.toString()))
        return query(
            "SELECT id,from_id,to_id,text,created_at FROM messages WHERE (from_id=? AND to_id=?) OR (from_id=? AND to_id=?) ORDER BY id",
            arrayOf(me.toString(), other.toString(), other.toString(), me.toString())
        ) { message(it) }
    }

    fun sendMessage(from: Long, to: Long, text: String) {
        db.insert("messages", null, ContentValues().apply {
            put("from_id", from); put("to_id", to); put("text", text.trim()); put("created_at", System.currentTimeMillis())
        })
    }

    fun unreadMessages(me: Long) = scalar("SELECT COUNT(*) FROM messages WHERE to_id=? AND read=0", arrayOf(me.toString())).toInt()

    // ---------- notifications ----------

    fun addNotif(user: Long, actor: Long, type: String, postId: Long?, text: String) {
        db.insert("notifications", null, ContentValues().apply {
            put("user_id", user); put("actor_id", actor); put("type", type); put("post_id", postId)
            put("text", text); put("created_at", System.currentTimeMillis())
        })
    }

    fun notifications(me: Long): List<Notif> {
        val cache = HashMap<Long, User?>()
        return query("SELECT id,actor_id,type,post_id,text,created_at FROM notifications WHERE user_id=? ORDER BY created_at DESC LIMIT 100", arrayOf(me.toString())) { c ->
            val uid = c.getLong(1)
            val u = cache.getOrPut(uid) { user(uid) }
            if (u == null) null else Notif(c.getLong(0), u, c.getString(2), if (c.isNull(3)) null else c.getLong(3), c.getString(4), c.getLong(5))
        }.filterNotNull()
    }

    // ---------- demo content ----------

    fun demoUsers(): List<User> = query("SELECT $userCols FROM users WHERE demo=1") { user(it) }

    fun seedIfNeeded() {
        if (scalar("SELECT COUNT(*) FROM users") == 0L) Seed.run(db)
        // keep demo stories fresh
        val now = System.currentTimeMillis()
        db.execSQL("UPDATE stories SET created_at=? WHERE user_id IN (SELECT id FROM users WHERE demo=1)", arrayOf<Any>(now - 3600_000))
    }
}
