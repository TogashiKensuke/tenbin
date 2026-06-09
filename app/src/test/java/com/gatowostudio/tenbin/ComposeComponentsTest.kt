package com.gatowostudio.tenbin

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.gatowostudio.tenbin.ui.components.AdBannerPlaceholder
import com.gatowostudio.tenbin.ui.components.BalanceScale
import com.gatowostudio.tenbin.ui.components.OpposingBar
import com.gatowostudio.tenbin.ui.components.TugOfWarBar
import com.gatowostudio.tenbin.ui.theme.TenbinTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** ステートレス Composable のレンダリング検証（Robolectric + Compose UI Test）。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ComposeComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun adBannerPlaceholder_showsLabel() {
        composeRule.setContent {
            TenbinTheme { AdBannerPlaceholder() }
        }
        composeRule.onNodeWithText("広告枠（MVP では非表示）").assertExists()
    }

    @Test
    fun balanceScale_showsBothPanLabels() {
        composeRule.setContent {
            TenbinTheme {
                BalanceScale(balance = 2000L, selfLabel = "自分", otherLabel = "田中")
            }
        }
        composeRule.onNodeWithText("自分").assertExists()
        composeRule.onNodeWithText("田中").assertExists()
    }

    @Test
    fun opposingBar_showsLabelsAndTotals() {
        composeRule.setContent {
            TenbinTheme {
                OpposingBar(selfTotalYen = 5000L, otherTotalYen = 3000L, selfLabel = "自分", otherLabel = "田中")
            }
        }
        composeRule.onNodeWithText("自分").assertExists()
        composeRule.onNodeWithText("田中").assertExists()
        composeRule.onNodeWithText("¥5,000").assertExists()
        composeRule.onNodeWithText("¥3,000").assertExists()
    }

    @Test
    fun tugOfWarBar_showsBothLabels() {
        composeRule.setContent {
            TenbinTheme {
                TugOfWarBar(selfTotalYen = 5000L, otherTotalYen = 3000L, selfLabel = "自分", otherLabel = "田中")
            }
        }
        composeRule.onNodeWithText("自分").assertExists()
        composeRule.onNodeWithText("田中").assertExists()
    }
}
