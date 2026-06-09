package com.gatowostudio.tenbin

import com.gatowostudio.tenbin.domain.summarizeBalances
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * ホームのダッシュボード集計（summarizeBalances）の検証。
 * 貸し合計・借り合計が 1円単位で正確であること、件数の内訳が「相手 N人」と整合することを固める。
 * 相手をまたいだ相殺（ネット）は持たない設計なので、貸しと借りが独立に積まれることを担保する。
 */
class HomeSummaryTest {
    @Test
    fun empty_isAllZero() {
        val s = summarizeBalances(emptyList())
        assertEquals(0L, s.totalLentYen)
        assertEquals(0L, s.totalBorrowedYen)
        assertEquals(0, s.peopleCount)
        assertEquals(0, s.lentCount)
        assertEquals(0, s.borrowedCount)
        assertEquals(0, s.evenCount)
    }

    @Test
    fun mixed_totalsAndCounts() {
        // 貸し: +5000, +3000 / 借り: -2000 / トントン: 0
        val s = summarizeBalances(listOf(5000L, 3000L, -2000L, 0L))
        assertEquals(8000L, s.totalLentYen)
        assertEquals(2000L, s.totalBorrowedYen)
        assertEquals(4, s.peopleCount)
        assertEquals(2, s.lentCount)
        assertEquals(1, s.borrowedCount)
        assertEquals(1, s.evenCount)
    }

    @Test
    fun countsReconcileWithPeopleCount() {
        // 件数の内訳（貸し＋借り＋トントン）が peopleCount と必ず一致すること（UI の人数表示の前提）
        val balances = listOf(100L, -200L, 0L, 0L, 4000L, -5L)
        val s = summarizeBalances(balances)
        assertEquals(s.peopleCount, s.lentCount + s.borrowedCount + s.evenCount)
        assertEquals(balances.size, s.peopleCount)
    }

    @Test
    fun notNetted_lentAndBorrowedAreIndependent() {
        // +5000 と -5000 は相殺されず、貸し合計と借り合計が両方 5000 のまま残る（pairwise 思想）
        val s = summarizeBalances(listOf(5000L, -5000L))
        assertEquals(5000L, s.totalLentYen)
        assertEquals(5000L, s.totalBorrowedYen)
        assertEquals(1, s.lentCount)
        assertEquals(1, s.borrowedCount)
        assertEquals(0, s.evenCount)
    }

    @Test
    fun allEven_hasZeroTotalsButCountsPeople() {
        // 全員トントン：合計は 0 だが peopleCount/evenCount は人数を数える（カードのトントン人数補足表示の境界）
        val s = summarizeBalances(listOf(0L, 0L, 0L))
        assertEquals(0L, s.totalLentYen)
        assertEquals(0L, s.totalBorrowedYen)
        assertEquals(3, s.peopleCount)
        assertEquals(3, s.evenCount)
        assertEquals(0, s.lentCount)
        assertEquals(0, s.borrowedCount)
    }

    @Test
    fun allBorrowed_lentIsZero() {
        val s = summarizeBalances(listOf(-1000L, -2000L))
        assertEquals(0L, s.totalLentYen)
        assertEquals(3000L, s.totalBorrowedYen)
        assertEquals(2, s.borrowedCount)
    }

    @Test
    fun yenPrecision_isExact() {
        val s = summarizeBalances(listOf(1L, -1L))
        assertEquals(1L, s.totalLentYen)
        assertEquals(1L, s.totalBorrowedYen)
    }
}
