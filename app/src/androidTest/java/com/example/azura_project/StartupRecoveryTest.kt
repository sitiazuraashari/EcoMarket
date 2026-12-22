package com.example.azura_project

// Menguji tujuan awal aplikasi untuk pengguna baru dan penanda login yang tidak memiliki sesi sah.

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.ui.content.SplashScreenActivity
import com.example.azura_project.ui.content.TutorialMessageActivity
import com.example.azura_project.ui.user.LoginActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StartupRecoveryTest {
    // Memastikan pemasangan dengan keadaan pengguna baru menuju tutorial.
    @Test fun freshLaunchReachesTutorial() = verifyDestination(false, TutorialMessageActivity::class.java)
    // Memastikan penanda pernah login tanpa sesi sah mengarahkan pengguna ke login.
    @Test fun savedLoginFlagWithoutAuthSessionReachesLogin() = verifyDestination(true, LoginActivity::class.java)

    // Membuka splash dengan keadaan sesi yang diatur dan memeriksa activity tujuan.
    private fun verifyDestination(loggedInFlag: Boolean, expected: Class<out Activity>) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val prefs = context.getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val hadFlag = prefs.contains("isLogin")
        val originalFlag = prefs.getBoolean("isLogin", false)
        val originalSession = RetrofitClient.getSession()
        RetrofitClient.clearSession()
        prefs.edit().putBoolean("isLogin", loggedInFlag).commit()
        try {
            ActivityScenario.launch<SplashScreenActivity>(Intent(context, SplashScreenActivity::class.java)).use {
                var destination: Activity? = null
                val deadline = SystemClock.uptimeMillis() + 8000
                while (SystemClock.uptimeMillis() < deadline) {
                    instrumentation.runOnMainSync {
                        destination = ActivityLifecycleMonitorRegistry.getInstance()
                            .getActivitiesInStage(Stage.RESUMED).firstOrNull { activity -> activity.javaClass == expected }
                    }
                    if (destination != null) break
                    SystemClock.sleep(100)
                }
                try { assertEquals(expected, destination?.javaClass) }
                finally { instrumentation.runOnMainSync { destination?.finish() } }
            }
        } finally {
            if (hadFlag) prefs.edit().putBoolean("isLogin", originalFlag).commit()
            else prefs.edit().remove("isLogin").commit()
            originalSession?.let { RetrofitClient.saveSession(it) }
        }
    }
}
