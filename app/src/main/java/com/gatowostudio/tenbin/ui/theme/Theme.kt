package com.gatowostudio.tenbin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import com.gatowostudio.tenbin.R

// 貸し/借りの意味色を一貫させるため Dynamic Color は使わず固定スキームにする。
private val LightColors = lightColorScheme()
private val DarkColors = darkColorScheme()

// 端末ロケールが非日本語のとき、CJK 統合漢字が中国語字形で描画されるのを防ぐ。
// MainActivity のロケール固定に加え、Compose のグリフ選択を明示的に日本語へ固定する（プラットフォーム依存を排除）。
private val JaLocale = LocaleList("ja")

// 同梱フォント Zen Maru Gothic（丸ゴシック・OFL, docs/licenses/）。Regular/Medium の2ウェイトを同梱し、
// それ以外のウェイト要求は最も近いものに解決される。これで端末非依存に洗練された日本語字形になる。
private val ZenMaruGothic =
    FontFamily(
        Font(R.font.zen_maru_gothic_regular, FontWeight.Normal),
        Font(R.font.zen_maru_gothic_medium, FontWeight.Medium),
    )

private fun TextStyle.ja(): TextStyle = copy(localeList = JaLocale, fontFamily = ZenMaruGothic)

private fun japaneseTypography(): Typography {
    val b = Typography()
    return Typography(
        displayLarge = b.displayLarge.ja(),
        displayMedium = b.displayMedium.ja(),
        displaySmall = b.displaySmall.ja(),
        headlineLarge = b.headlineLarge.ja(),
        headlineMedium = b.headlineMedium.ja(),
        headlineSmall = b.headlineSmall.ja(),
        titleLarge = b.titleLarge.ja(),
        titleMedium = b.titleMedium.ja(),
        titleSmall = b.titleSmall.ja(),
        bodyLarge = b.bodyLarge.ja(),
        bodyMedium = b.bodyMedium.ja(),
        bodySmall = b.bodySmall.ja(),
        labelLarge = b.labelLarge.ja(),
        labelMedium = b.labelMedium.ja(),
        labelSmall = b.labelSmall.ja(),
    )
}

@Composable
fun TenbinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = japaneseTypography(),
    ) {
        // style 未指定の Text（LocalTextStyle 既定）にも日本語ロケールを行き渡らせる。
        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.ja(),
            content = content,
        )
    }
}
