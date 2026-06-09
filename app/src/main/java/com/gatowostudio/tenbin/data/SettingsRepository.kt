package com.gatowostudio.tenbin.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 残高バーの表示スタイル（施主が切替可能, 2026-06-05）。中央発散は分かりにくいため撤去（施主判断）。 */
enum class BarStyle { OPPOSING, TUG }

/**
 * アプリ設定の永続化。MVP の設定は1項目のみのため、DataStore は導入せず SharedPreferences で軽量に実装する。
 * 値は [StateFlow] で公開し、書き込み時に prefs と Flow を同時更新する（アプリ内シングルトン: [com.gatowostudio.tenbin.di.AppContainer]）。
 */
class SettingsRepository(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("tenbin_settings", Context.MODE_PRIVATE)

    private val mutableBarStyle = MutableStateFlow(readBarStyle())
    val barStyle: StateFlow<BarStyle> = mutableBarStyle.asStateFlow()

    fun setBarStyle(style: BarStyle) {
        prefs.edit().putString(KEY_BAR_STYLE, style.name).apply()
        mutableBarStyle.value = style
    }

    private fun readBarStyle(): BarStyle =
        prefs.getString(KEY_BAR_STYLE, null)
            ?.let { runCatching { BarStyle.valueOf(it) }.getOrNull() }
            ?: BarStyle.TUG

    private companion object {
        const val KEY_BAR_STYLE = "bar_style"
    }
}
