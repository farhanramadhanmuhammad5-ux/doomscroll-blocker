package com.tiktokinboxguard.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GuardInstrumentedTest {
    @Test
    fun useAppContext_matchesExpectedApplicationId() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.tiktokinboxguard.app", appContext.packageName)
        assertEquals("TikTok Inbox Guard", appContext.getString(R.string.app_name))
    }
}
