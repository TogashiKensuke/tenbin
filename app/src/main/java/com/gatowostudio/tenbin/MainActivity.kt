package com.gatowostudio.tenbin

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gatowostudio.tenbin.ui.TenbinNavHost
import com.gatowostudio.tenbin.ui.theme.TenbinTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    // アプリのロケールを日本語に固定する。これがないと端末ロケールが非日本語のとき、
    // CJK 統合漢字が中国語字形で描画される（同一コードポイントを Noto Sans CJK が中国字形で出すため）。
    override fun attachBaseContext(newBase: Context) {
        val locale = Locale.JAPAN
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TenbinTheme {
                TenbinNavHost()
            }
        }
    }
}
