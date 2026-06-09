package com.gatowostudio.tenbin.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.gatowostudio.tenbin.domain.BalanceState
import com.gatowostudio.tenbin.domain.balanceToState
import com.gatowostudio.tenbin.util.formatYen
import kotlin.math.abs

/**
 * 残高ラベル（spec §5 / §6）。符号は必ず [balanceToState] 経由で解釈する。
 * 例: balance=+2000, name="田中" → 「田中に ¥2,000 の貸し」
 */
fun balanceLabel(
    balance: Long,
    personName: String,
): String =
    when (balanceToState(balance)) {
        BalanceState.LENT -> "${personName}に ${formatYen(abs(balance))} の貸し"
        BalanceState.BORROWED -> "${personName}に ${formatYen(abs(balance))} の借り"
        BalanceState.EVEN -> "トントン"
    }

/** 一覧行用の短縮ラベル（相手名は別途表示されるため省く）。例: 「¥2,000 貸し」 */
fun balanceShortLabel(balance: Long): String =
    when (balanceToState(balance)) {
        BalanceState.LENT -> "${formatYen(abs(balance))} 貸し"
        BalanceState.BORROWED -> "${formatYen(abs(balance))} 借り"
        BalanceState.EVEN -> "トントン"
    }

/**
 * 残高状態の意味色（施主指定 2026-06-05）:
 * 貸し（自分側が下がる）＝赤 / 借り（相手側が下がる）＝青 / トントン（平行）＝緑。
 * 「偏り＝赤青、均衡＝緑」という見立て。符号→状態は [balanceToState] 経由で一貫させる（spec §5）。
 */
@Composable
fun balanceColor(state: BalanceState): Color =
    when (state) {
        BalanceState.LENT -> Color(0xFFC0392B) // 赤
        BalanceState.BORROWED -> Color(0xFF2E63A6) // 青
        BalanceState.EVEN -> Color(0xFF1E7A5E) // 緑
    }
