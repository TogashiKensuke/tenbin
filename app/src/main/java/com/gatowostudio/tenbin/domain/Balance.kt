package com.gatowostudio.tenbin.domain

import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.Transaction
import kotlin.math.abs
import kotlin.math.cbrt

/**
 * 残高の符号を「意味」で表す型（spec §5）。
 * 符号(+/-)を UI に直接撒くと取り違えで全画面が反転するため、必ずこの型に変換してから表示・描画する。
 */
enum class BalanceState { LENT, BORROWED, EVEN }

/**
 * 払った側ごとの支払い合計（円）。balance = self − other の素材。対向2本/綱引きバーが self/other を使う。
 * 単一の集計パスをここに集約し、[calculateBalance] はこれに委譲する（二重実装回避）。
 */
data class PayerTotals(val selfYen: Long, val otherYen: Long)

/** SELF/OTHER それぞれの支払い合計を1パスで求める（spec §5）。すべて Long の整数演算。 */
fun payerTotals(transactions: List<Transaction>): PayerTotals {
    var self = 0L
    var other = 0L
    for (t in transactions) {
        when (t.payer) {
            Payer.SELF -> self += t.amountYen
            Payer.OTHER -> other += t.amountYen
        }
    }
    return PayerTotals(self, other)
}

/**
 * ある相手に対する残高（spec §5）:
 *
 *   balance = Σ(payer == SELF の amountYen) − Σ(payer == OTHER の amountYen)
 *
 * すべて Long の整数演算。中間結果でも浮動小数点を経由させない。
 */
fun calculateBalance(transactions: List<Transaction>): Long =
    payerTotals(transactions).let { it.selfYen - it.otherYen }

/**
 * balance の符号 → 意味型（spec §5）。
 * - balance > 0：自分が多く払っている → 相手への「貸し」([BalanceState.LENT])
 * - balance < 0：相手が多く払っている → 相手への「借り」([BalanceState.BORROWED])
 * - balance == 0：「トントン」([BalanceState.EVEN])
 */
fun balanceToState(balance: Long): BalanceState =
    when {
        balance > 0L -> BalanceState.LENT
        balance < 0L -> BalanceState.BORROWED
        else -> BalanceState.EVEN
    }

/**
 * 残高の「大きさ」を 0f..1f に正規化する尺度（spec §7・天秤の傾き用）。
 * **絶対額ベースの立方根カーブ**（総取引量で割らない）：少額は控えめ・額が増えるほど傾く（施主指定 2026-06-05）。
 * [referenceYen] で 1f に飽和。例: REF=10万なら ¥1,000→約0.22(≈3°) / ¥10,000→約0.46(≈7°) / ¥100,000→1.0(±15°)。
 */
fun balanceMagnitudeRatio(
    balanceYen: Long,
    referenceYen: Long = 100_000L,
): Float {
    if (balanceYen == 0L) return 0f
    val ratio = (abs(balanceYen).toDouble() / referenceYen.toDouble()).coerceIn(0.0, 1.0)
    return cbrt(ratio).toFloat()
}

/**
 * 天秤の梁の傾き角（度, spec §7）。符号付きで返す（balance>0 → 正。描画側で「自分側が下がる」向きへ反転する）。
 * 大きさは [balanceMagnitudeRatio]（残高の絶対額・立方根）に委譲し、符号と上限角 [maxAngle]° だけを与える。
 */
fun beamTiltDegrees(
    balanceYen: Long,
    maxAngle: Float = 15f,
): Float {
    if (balanceYen == 0L) return 0f
    val sign = if (balanceYen > 0L) 1f else -1f
    return sign * balanceMagnitudeRatio(balanceYen) * maxAngle
}
