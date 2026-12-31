package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.Localization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name and firestore database id are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Survival World", appName)
        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue("Expected non-blank firestore_database_id", dbId.isNotBlank())
    }

    @Test
    fun `supported languages omit Russian and localize main menu`() {
        val codes = AppLanguage.entries.map { it.code }
        assertFalse(codes.contains("ru"))
        assertEquals("SURVIVAL WORLD", Localization.strings(AppLanguage.EN).title)
        assertEquals("ГРАТИ", Localization.strings(AppLanguage.UK).play)
    }
}
