package com.jusoor.app

import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap

/** Image keys: "s1..s12" (photos), "a1..a8" (portraits), "f:<path>" (user file). */
object Imgs {
    val ids: Map<String, Int> = mapOf(
        "s1" to R.drawable.s1, "s2" to R.drawable.s2, "s3" to R.drawable.s3, "s4" to R.drawable.s4,
        "s5" to R.drawable.s5, "s6" to R.drawable.s6, "s7" to R.drawable.s7, "s8" to R.drawable.s8,
        "s9" to R.drawable.s9, "s10" to R.drawable.s10, "s11" to R.drawable.s11, "s12" to R.drawable.s12,
        "a1" to R.drawable.a1, "a2" to R.drawable.a2, "a3" to R.drawable.a3, "a4" to R.drawable.a4,
        "a5" to R.drawable.a5, "a6" to R.drawable.a6, "a7" to R.drawable.a7, "a8" to R.drawable.a8,
    )
    val rx: Map<String, Int> = mapOf(
        "❤️" to R.drawable.rx_heart, "😂" to R.drawable.rx_laugh, "😮" to R.drawable.rx_wow,
        "😢" to R.drawable.rx_sad, "🔥" to R.drawable.rx_fire, "👍" to R.drawable.rx_like,
        "👏" to R.drawable.rx_clap, "😍" to R.drawable.rx_love,
    )
    val scenes = (1..12).map { "s$it" }
}

class Person(
    val id: String, val name: String, val handle: String, val av: String,
    val verified: Boolean = false, val bio: String = "مصور هاوي | عاشق بغداد 📷",
    val online: Boolean = false, val seen: String = "آخر ظهور اليوم",
    val followers: Int = 1200, val following: Int = 180, val posts: Int = 40,
) {
    val first get() = name.substringBefore("|").trim().substringBefore(" ")
    val short get() = name.substringBefore("|").trim()
}

val DEMO_PEOPLE = listOf(
    Person("ahmed", "أحمد علي", "ahmed_ali", "a1", online = true, followers = 3400, following = 410, posts = 88),
    Person("noor", "نور الهدى", "noor_alhuda", "a2", online = true, followers = 8100, following = 290, posts = 134),
    Person("sara", "سارة محمود", "sara_mahmoud", "a3", online = true, followers = 5600, following = 350, posts = 97),
    Person("mohammed", "محمد الكعبي", "m_alkaabi", "a5", seen = "آخر ظهور منذ ٢٠ دقيقة", followers = 2100, following = 500, posts = 51),
    Person("mustafa", "مصطفى حسن", "mustafa_h", "a7", seen = "آخر ظهور منذ ساعة", followers = 1700, following = 260, posts = 39),
    Person("ali", "علي حسين", "ali_hussain", "a6", seen = "آخر ظهور أمس", followers = 980, following = 300, posts = 22),
    Person("karar", "كرار | مصور فوتوغرافي 📸", "karar_photography", "a8", verified = true, online = true,
        bio = "بغداد، العراق 🇮🇶 | التقاط اللحظات الحية\nللتعاون والتواصل 📩", followers = 52800, following = 419, posts = 284),
    Person("yasmin", "ياسمين كريم", "yasmin_art", "a4", seen = "آخر ظهور منذ ٣ ساعات", followers = 4300, following = 220, posts = 76),
    Person("zain", "زين العابدين", "zain_lens", "a6", seen = "آخر ظهور منذ ٥ ساعات", followers = 2900, following = 340, posts = 64),
)
val PEOPLE: androidx.compose.runtime.snapshots.SnapshotStateList<Person> = mutableStateListOf()
fun person(id: String) = PEOPLE.firstOrNull { it.id == id } ?: Person(id, "مستخدم", "user", "a${(Math.abs(id.hashCode()) % 8) + 1}", bio = "", followers = 0, following = 0, posts = 0)

class Cmt(val user: String, val text: String)

class Post(
    val id: String, val user: String, val img: String, caption: String, val place: String,
    likes: Int, val time: String, val cat: String, val views: Int, val ratio: Float,
    val cm: List<Cmt> = emptyList(), filter: Int = 0, bright: Float = 1f, contrast: Float = 1f, sat: Float = 1f,
) {
    var caption by mutableStateOf(caption)
    var likes by mutableIntStateOf(likes)
    var filter by mutableIntStateOf(filter)
    var bright by mutableFloatStateOf(bright)
    var contrast by mutableFloatStateOf(contrast)
    var sat by mutableFloatStateOf(sat)
}

val CAPS = listOf(
    "شوارع بغداد القديمة بعدسة الصباح 📸✨\n#baghdad #streetphotography #vibe", "غروب على دجلة، اللحظة اللي ما تتكرر 🌅 #دجلة #غروب",
    "عمارة بغداد الحديثة وسط الزحمة 🏙️", "نخيل وقبّة، هذا العراق ❤️🇮🇶 #العراق #baghdad", "زقاق قديم بروح حكاية 🏮",
    "ليل المدينة بنيونها الهادئ 🌃", "وين ما تروح بغداد تبقى بالقلب", "رحلة تصوير مع الشباب 📷🔥",
)
val PLACES = listOf("شارع المتنبي، بغداد", "كورنيش الكاظمية", "المنصور، بغداد", "النجف الأشرف", "أربيل", "البصرة", "الموصل القديمة", "الجادرية")
val CATS = listOf("تصوير", "تقنية", "تصميم", "فن")
val TIMES = listOf("منذ 9 ساعات", "منذ ساعتين", "أمس", "منذ 3 أيام", "منذ أسبوع")
val RATIOS = listOf(1.25f, 1f, 1.5f, 1.1f, 1.35f, .9f)
val FEED_USERS = listOf("karar", "ahmed", "noor", "sara", "mohammed", "mustafa", "ali", "yasmin", "zain")

val POSTS: androidx.compose.runtime.snapshots.SnapshotStateList<Post> = mutableStateListOf()
fun demoPosts(): List<Post> = (0 until 24).map { i ->
    Post(
        "p$i", FEED_USERS[i % FEED_USERS.size], "s${(i * 5 + i / 3) % 12 + 1}", CAPS[i % CAPS.size], PLACES[i % PLACES.size],
        600 + (i * 977) % 8000, TIMES[i % 5], CATS[i % 4], 500 + (i * 613) % 2400, RATIOS[i % 6],
        listOf(Cmt("ahmed", "روعة الإضاءة!"), Cmt("karar", "أبدعت كرار 🔥"), Cmt("noor", "ما شاء الله")).take(1 + i % 3),
    )
}

val TOPICS = listOf(
    "📸" to "تصوير فوتوغرافي", "🌿" to "طبيعة وهواء طلق", "👗" to "أزياء وستايل", "✈️" to "سفر وثقافة",
    "☕" to "كافيهات ونمط حياة", "🌆" to "شوارع ومدن", "🚗" to "سيارات كلاسيكية", "🏛️" to "عمارة",
    "🎨" to "فن رقمي", "🌅" to "غروب ومناظر", "🎬" to "سينما وريلز", "🍽️" to "طعام وجماليات",
    "🐾" to "حيوانات", "🎞️" to "فيلم 35مم", "🌃" to "ليل ونيون", "🛹" to "شباب ورياضة",
    "🖌️" to "رسم وتوضيح", "🎶" to "موسيقى وحفلات",
)
val REACTIONS = listOf("❤️", "😂", "😮", "😢", "🔥", "👍")
val EMOJI_PANEL = listOf("😂", "❤️", "😍", "🔥", "😮", "😢", "👏", "🙏", "😎", "🥰", "😅", "👍", "🎉", "💯", "🤝", "✨")

class Msg(
    val id: String, val me: Boolean, text: String = "", val ts: Long = System.currentTimeMillis(),
    status: Int = 2, val img: String = "", val replyTo: String = "", val fwd: Boolean = false,
    val callKind: String = "", val callDur: Int = 0,
) {
    var text by mutableStateOf(text)
    var status by mutableIntStateOf(status)   // 0 sending 1 sent 2 read 3 failed
    var edited by mutableStateOf(false)
    var deleted by mutableStateOf(false)
    var reaction by mutableStateOf("")
    val isCall get() = callKind.isNotEmpty()
}

class Meta {
    var unread by mutableIntStateOf(0)
    var muted by mutableStateOf(false)
    var fav by mutableStateOf(false)
    var bg by mutableStateOf("dark")
    var older by mutableStateOf(false)
}

class Settings {
    var theme by mutableStateOf("midnight")
    var layout by mutableStateOf("cards")
    val flags: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    fun on(k: String, def: Boolean = true) = flags[k] ?: def
}

class Acc(
    handle: String, name: String, val email: String, pw: String,
) {
    var handle by mutableStateOf(handle)
    var pw by mutableStateOf(pw)
    val extra: SnapshotStateMap<String, String> = mutableStateMapOf()
    var name by mutableStateOf(name)
    var bio by mutableStateOf("")
    var link by mutableStateOf("")
    var avatar by mutableStateOf("a5")
    var onboarded by mutableStateOf(false)
    var reqs by mutableIntStateOf(25)
    val topics: SnapshotStateList<Int> = mutableStateListOf()
    val follows: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    val likes: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    val saves: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    val hidden: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    val blocked: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    val reqDone: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    val posts: SnapshotStateList<Post> = mutableStateListOf()
    val cmts: SnapshotStateMap<String, List<Cmt>> = mutableStateMapOf()
    val chats: SnapshotStateMap<String, SnapshotStateList<Msg>> = mutableStateMapOf()
    val meta: SnapshotStateMap<String, Meta> = mutableStateMapOf()
    val settings = Settings()
    val verified get() = handle == "user_iraq"
}

fun seedDemoData() { if (PEOPLE.isEmpty()) PEOPLE.addAll(DEMO_PEOPLE); if (POSTS.isEmpty()) POSTS.addAll(demoPosts()) }
