package com.jusoor.app

/**
 * طبقة تجريد للوسائط. حالياً الصور والفيديو تُخزَّن مضغوطة داخل قاعدة البيانات (InlineMedia).
 * عند ربط خدمة وسائط حقيقية (Cloudinary / Supabase Storage) تُضاف فئة جديدة تنفّذ هذه الواجهة
 * ويُبدَّل [Media.backend] فقط، بدون تغيير أي شاشة.
 */
interface MediaBackend {
    /** يحوّل مفتاح ملف محلي (f:/v:/a:) إلى قيمة قابلة للتخزين بالسحابة، أو null إن فشل/كبير */
    suspend fun upload(localKey: String): String?
    /** يحوّل القيمة المخزّنة إلى مفتاح محلي للعرض */
    suspend fun resolve(name: String, stored: String): String
}

object InlineMedia : MediaBackend {
    override suspend fun upload(localKey: String) = Cloud.packMedia(localKey)  // يرفع إلى Supabase Storage (bucket media) مع احتياط base64
    override suspend fun resolve(name: String, stored: String) = Cloud.unpackMedia(name, stored)
}

object Media { var backend: MediaBackend = InlineMedia }
