package com.tawasol.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserStoreTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun signUpThenLogInThenDuplicates() {
        assertNull(UserStore.signUp(ctx, "sara", "Sara@Example.com", "Passw0rdX", "Passw0rdX"))
        assertEquals("sara", UserStore.current(ctx)?.username)
        UserStore.logOut(ctx)
        assertNull(UserStore.current(ctx))
        assertEquals("كلمة السر غير صحيحة", UserStore.logIn(ctx, "sara@example.com", "wrongpass"))
        assertNull(UserStore.logIn(ctx, "SARA@example.com", "Passw0rdX"))
        assertEquals("اسم المستخدم مأخوذ", UserStore.signUp(ctx, "Sara", "other@example.com", "Passw0rdX", "Passw0rdX"))
        assertEquals("هذا البريد مسجّل مسبقاً", UserStore.signUp(ctx, "sara2", "sara@example.com", "Passw0rdX", "Passw0rdX"))
        assertEquals("لا يوجد حساب بهذا البريد", UserStore.logIn(ctx, "nobody@example.com", "x"))
    }

    @Test fun validation() {
        assertEquals("اسم المستخدم 3 أحرف على الأقل", UserStore.signUp(ctx, "ab", "a@b.com", "Passw0rdX", "Passw0rdX"))
        assertEquals("البريد الإلكتروني غير صحيح", UserStore.signUp(ctx, "abc", "nope", "Passw0rdX", "Passw0rdX"))
        assertEquals("كلمة السر 8 أحرف على الأقل", UserStore.signUp(ctx, "abc", "a@b.com", "short", "short"))
        assertEquals("كلمتا السر غير متطابقتين", UserStore.signUp(ctx, "abc", "a@b.com", "Passw0rdX", "Passw0rdY"))
    }

    @Test fun resetPasswordLogsIn() {
        assertNull(UserStore.signUp(ctx, "noor", "noor@example.com", "OldPassw0rd", "OldPassw0rd"))
        UserStore.logOut(ctx)
        assertNull(UserStore.resetPassword(ctx, "noor@example.com", "NewPassw0rd", "NewPassw0rd"))
        assertEquals("noor", UserStore.current(ctx)?.username)
        UserStore.logOut(ctx)
        assertEquals("كلمة السر غير صحيحة", UserStore.logIn(ctx, "noor@example.com", "OldPassw0rd"))
        assertNull(UserStore.logIn(ctx, "noor@example.com", "NewPassw0rd"))
    }
}
