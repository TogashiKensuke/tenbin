package com.gatowostudio.tenbin

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.gatowostudio.tenbin.data.BarStyle
import com.gatowostudio.tenbin.data.SettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * バー表示スタイルの永続化（SharedPreferences）の検証。プロセス再生成耐性と不正値フォールバックを担保する。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsRepositoryTest {
    private fun context(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun default_isTug() {
        assertEquals(BarStyle.TUG, SettingsRepository(context()).barStyle.value)
    }

    @Test
    fun setBarStyle_updatesFlowImmediately() {
        val repo = SettingsRepository(context())
        repo.setBarStyle(BarStyle.OPPOSING)
        assertEquals(BarStyle.OPPOSING, repo.barStyle.value)
    }

    @Test
    fun setBarStyle_persistsAcrossInstances() {
        SettingsRepository(context()).setBarStyle(BarStyle.OPPOSING)
        // 別インスタンス（プロセス再生成相当）でも読み戻せる
        assertEquals(BarStyle.OPPOSING, SettingsRepository(context()).barStyle.value)
    }

    @Test
    fun unknownStoredValue_fallsBackToTug() {
        // 撤去済みの "DIVERGING" を含む不正値はフォールバック（既定 TUG）になる
        context()
            .getSharedPreferences("tenbin_settings", Context.MODE_PRIVATE)
            .edit()
            .putString("bar_style", "DIVERGING")
            .commit()
        assertEquals(BarStyle.TUG, SettingsRepository(context()).barStyle.value)
    }
}
