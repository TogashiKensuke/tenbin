package com.gatowostudio.tenbin

import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.Transaction
import com.gatowostudio.tenbin.domain.BalanceState
import com.gatowostudio.tenbin.domain.balanceMagnitudeRatio
import com.gatowostudio.tenbin.domain.balanceToState
import com.gatowostudio.tenbin.domain.beamTiltDegrees
import com.gatowostudio.tenbin.domain.calculateBalance
import com.gatowostudio.tenbin.domain.payerTotals
import com.gatowostudio.tenbin.ui.balanceLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * spec §5 の残高定義の検証。1円単位の正確性と符号一貫性が最重要要件なので最初に固める。
 */
class BalanceTest {
    private fun tx(
        payer: Payer,
        amount: Long,
        personId: Long = 1L,
    ): Transaction =
        Transaction(
            personId = personId,
            payer = payer,
            amountYen = amount,
            occurredAt = 0L,
            createdAt = 0L,
            memo = null,
        )

    @Test
    fun emptyList_isZero() {
        assertEquals(0L, calculateBalance(emptyList()))
    }

    @Test
    fun onlySelf_isPositive() {
        val txs = listOf(tx(Payer.SELF, 1000), tx(Payer.SELF, 500))
        assertEquals(1500L, calculateBalance(txs))
    }

    @Test
    fun onlyOther_isNegative() {
        val txs = listOf(tx(Payer.OTHER, 1000), tx(Payer.OTHER, 500))
        assertEquals(-1500L, calculateBalance(txs))
    }

    @Test
    fun mixed_selfMinusOther() {
        // 自分 3000、相手 1000 → +2000（spec §5 の例）
        val txs = listOf(tx(Payer.SELF, 3000), tx(Payer.OTHER, 1000))
        assertEquals(2000L, calculateBalance(txs))
    }

    @Test
    fun mixed_balancesToZero() {
        val txs = listOf(tx(Payer.SELF, 1234), tx(Payer.OTHER, 1234))
        assertEquals(0L, calculateBalance(txs))
    }

    @Test
    fun yenPrecision_oneYenDifference() {
        val txs = listOf(tx(Payer.SELF, 1000), tx(Payer.OTHER, 999))
        assertEquals(1L, calculateBalance(txs))
    }

    @Test
    fun largeAmounts_noOverflow() {
        val txs = listOf(tx(Payer.SELF, 1_000_000_000L), tx(Payer.OTHER, 999_999_999L))
        assertEquals(1L, calculateBalance(txs))
    }

    @Test
    fun balanceToState_positiveIsLent() {
        assertEquals(BalanceState.LENT, balanceToState(2000L))
        assertEquals(BalanceState.LENT, balanceToState(1L))
    }

    @Test
    fun balanceToState_negativeIsBorrowed() {
        assertEquals(BalanceState.BORROWED, balanceToState(-2000L))
        assertEquals(BalanceState.BORROWED, balanceToState(-1L))
    }

    @Test
    fun balanceToState_zeroIsEven() {
        assertEquals(BalanceState.EVEN, balanceToState(0L))
    }

    // --- 残高ラベル（符号→文言の取り違え防止の最終防壁） ---

    @Test
    fun balanceLabel_lent() {
        assertEquals("田中に ¥2,000 の貸し", balanceLabel(2000L, "田中"))
    }

    @Test
    fun balanceLabel_borrowed() {
        assertEquals("田中に ¥2,000 の借り", balanceLabel(-2000L, "田中"))
    }

    @Test
    fun balanceLabel_even() {
        assertEquals("トントン", balanceLabel(0L, "田中"))
    }

    // --- 天秤の傾き（spec §7・残高の絶対額・対数） ---

    @Test
    fun tilt_zeroIsFlat() {
        assertEquals(0f, beamTiltDegrees(0L), 0.0001f)
    }

    @Test
    fun tilt_lentIsPositive_borrowedIsNegative() {
        assertTrue(beamTiltDegrees(1000L) > 0f)
        assertTrue(beamTiltDegrees(-1000L) < 0f)
    }

    @Test
    fun tilt_isCappedAtMaxAngle() {
        assertTrue(beamTiltDegrees(1_000_000_000L) <= 15f)
        assertTrue(beamTiltDegrees(-1_000_000_000L) >= -15f)
    }

    @Test
    fun tilt_growsWithAbsoluteBalance() {
        // 絶対額が大きいほど傾きが大きい（総取引量には依存しない）
        assertTrue(beamTiltDegrees(10_000L) > beamTiltDegrees(1_000L))
    }

    @Test
    fun tilt_smallBalanceIsVisible() {
        // ¥1,000 でも天秤が視認できる程度に動く（≧2°）。絶対額ベース（立方根）なので少額でも傾く
        assertTrue(beamTiltDegrees(1000L) >= 2f)
    }

    @Test
    fun tilt_delegatesToMagnitudeRatio() {
        // 傾き＝符号 × 絶対額尺度 × 上限角。委譲の不変条件を固定し、片方だけ変わる退行を検知する
        assertEquals(balanceMagnitudeRatio(3000L) * 15f, beamTiltDegrees(3000L), 0.0001f)
        assertEquals(-balanceMagnitudeRatio(3000L) * 15f, beamTiltDegrees(-3000L), 0.0001f)
    }

    // --- 残高の大きさ（絶対額・対数尺度, spec §7） ---

    @Test
    fun magnitudeRatio_zeroIsZero() {
        assertEquals(0f, balanceMagnitudeRatio(0L), 0.0001f)
    }

    @Test
    fun magnitudeRatio_isWithinUnitRange() {
        assertTrue(balanceMagnitudeRatio(1L) in 0f..1f)
        assertTrue(balanceMagnitudeRatio(1_000_000_000L) in 0f..1f)
    }

    @Test
    fun magnitudeRatio_growsWithAmount() {
        assertTrue(balanceMagnitudeRatio(1000L) < balanceMagnitudeRatio(10_000L))
    }

    @Test
    fun magnitudeRatio_isSignAgnostic() {
        assertEquals(balanceMagnitudeRatio(3000L), balanceMagnitudeRatio(-3000L), 0.0001f)
    }

    @Test
    fun magnitudeRatio_saturatesNearReference() {
        assertTrue(balanceMagnitudeRatio(1_000_000_000L) >= 0.99f)
    }

    // --- 集計（payerTotals） ---

    @Test
    fun payerTotals_splitsBySide() {
        val txs = listOf(tx(Payer.SELF, 3000), tx(Payer.OTHER, 1000), tx(Payer.SELF, 500))
        val totals = payerTotals(txs)
        assertEquals(3500L, totals.selfYen)
        assertEquals(1000L, totals.otherYen)
    }
}
