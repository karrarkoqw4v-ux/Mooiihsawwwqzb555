package com.gramly.app.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import java.util.Random

object Seed {
    private data class D(val username: String, val name: String, val bio: String, val site: String)

    private val users = listOf(
        D("nour.art", "نور الهدى", "فنانة تشكيلية\nألوان وخطوط وأحلام", "nour-art.example"),
        D("ali_travels", "علي الحسن", "مصور ومسافر\n40 دولة وما زلت أبحث", "ali-travels.example"),
        D("layla.cooks", "ليلى", "وصفات من مطبخي\nطبخ بيتي بسيط", ""),
        D("omar.fit", "عمر", "مدرب لياقة معتمد\nتمرين يومي بلا أعذار", ""),
        D("sara.designs", "سارة", "مصممة واجهات وتجربة مستخدم", "sara.example"),
        D("hassan.dev", "حسن", "مطور برمجيات\nKotlin وأنظمة موزعة", ""),
        D("mariam.books", "مريم", "قراءة وكتب ومراجعات", ""),
        D("zaid.music", "زيد", "موسيقي وعازف عود", ""),
        D("rana.photo", "رنا", "تصوير فوتوغرافي\nضوء وظل", ""),
        D("khalid.cars", "خالد", "عالم السيارات والميكانيك", ""),
    )

    private val captions = listOf(
        "صباح جديد وفرصة جديدة", "من أجمل اللحظات التي مرت علي هذا الأسبوع", "تفاصيل صغيرة تصنع الفرق",
        "عمل اليوم بعد ساعات طويلة من التجربة", "مكان يستحق الزيارة مرة أخرى", "بدون فلتر ولا تعديل",
        "الهدوء قبل العاصفة", "تجربة جديدة وأنا سعيد بالنتيجة", "رحلة قصيرة لكنها كانت كافية",
        "ما رأيكم بهذه الألوان؟", "العمل الجاد دائما يؤتي ثماره", "لحظة تأمل في نهاية اليوم",
    )
    private val places = listOf("بغداد", "دبي", "إسطنبول", "القاهرة", "عمّان", "بيروت", "الرياض", "مراكش", "")
    private val comments = listOf("رائع جدا", "عمل جميل، استمر", "أحب هذه الألوان", "أين كان هذا؟", "تصوير احترافي", "ما شاء الله", "أتمنى زيارته يوما ما")

    fun run(db: SQLiteDatabase) {
        val rnd = Random(42)
        val now = System.currentTimeMillis()
        val ids = ArrayList<Long>()
        for ((i, d) in users.withIndex()) {
            val salt = Security.newSalt()
            val cv = ContentValues().apply {
                put("username", d.username); put("email", "${d.username}@demo.gramly.local"); put("full_name", d.name)
                put("bio", d.bio); put("website", d.site); put("seed", i * 3 + 1); put("created_at", now - 86400000L * (30 + i))
                put("pass_hash", "!"); put("salt", salt); put("demo", 1)
            }
            ids.add(db.insert("users", null, cv))
        }
        val postIds = ArrayList<Long>()
        for ((i, uid) in ids.withIndex()) {
            repeat(4) { k ->
                val cv = ContentValues().apply {
                    put("user_id", uid); put("caption", captions[rnd.nextInt(captions.size)]); put("seed", i * 11 + k * 5 + 2)
                    put("location", places[rnd.nextInt(places.size)])
                    put("created_at", now - (rnd.nextInt(72) + 1) * 3600_000L - k * 7_200_000L)
                    put("reel", if (k == 3 && i < 8) 1 else 0)
                }
                postIds.add(db.insert("posts", null, cv))
            }
            db.insert("stories", null, ContentValues().apply {
                put("user_id", uid); put("seed", i * 17 + 4); put("created_at", now - 3600_000)
            })
        }
        for (p in postIds) {
            val likers = ids.shuffled(rnd).take(rnd.nextInt(8) + 1)
            likers.forEach { l -> db.insertWithOnConflict("likes", null, ContentValues().apply { put("post_id", p); put("user_id", l) }, SQLiteDatabase.CONFLICT_IGNORE) }
            repeat(rnd.nextInt(3)) {
                db.insert("comments", null, ContentValues().apply {
                    put("post_id", p); put("user_id", ids[rnd.nextInt(ids.size)]); put("text", comments[rnd.nextInt(comments.size)])
                    put("created_at", now - rnd.nextInt(40) * 60_000L)
                })
            }
        }
        // some demo users follow each other
        for (a in ids) for (b in ids) if (a != b && rnd.nextInt(3) == 0)
            db.insertWithOnConflict("follows", null, ContentValues().apply { put("follower_id", a); put("followee_id", b) }, SQLiteDatabase.CONFLICT_IGNORE)
    }

    val replies = listOf(
        "أهلا بك، كيف حالك؟", "شكرا لرسالتك", "سعيد بالتواصل معك", "دعنا نتحدث لاحقا بتفصيل أكثر",
        "فكرة ممتازة", "أوافقك الرأي تماما", "سأرد عليك قريبا", "جميل جدا",
    )
    val reactComments = listOf("منشور رائع", "أعجبني كثيرا", "استمر على هذا المستوى", "صورة جميلة")
}
