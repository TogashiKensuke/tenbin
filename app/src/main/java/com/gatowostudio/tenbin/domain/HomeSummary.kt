package com.gatowostudio.tenbin.domain

import kotlin.math.abs

/**
 * ホーム（ダッシュボード）の全体サマリ（spec §6）。アクティブな相手の残高を集計した「見える化」用の値。
 * 各相手は独立した pairwise 天秤なので、相手をまたいだ相殺（差し引きネット）は持たない（CLAUDE.md の思想・施主判断 2026-06-08）。
 * 「貸しの合計」「借りの合計」をそれぞれ独立に保つ。すべて Long の整数演算。
 */
data class HomeSummary(
    val totalLentYen: Long,
    val totalBorrowedYen: Long,
    val peopleCount: Int,
    val lentCount: Int,
    val borrowedCount: Int,
    val evenCount: Int,
) {
    companion object {
        val Empty = HomeSummary(0L, 0L, 0, 0, 0, 0)
    }
}

/**
 * アクティブな相手ごとの残高一覧から全体サマリを集計する（純粋関数）。
 * - totalLent = Σ(balance>0 の balance)（貸し合計）
 * - totalBorrowed = Σ(balance<0 の |balance|)（借り合計）
 * 相殺はしない（貸しと借りは別概念として独立に積む）。符号→意味は [balanceToState] に委譲し一貫させる。
 */
fun summarizeBalances(balances: List<Long>): HomeSummary {
    var lent = 0L
    var borrowed = 0L
    var lentCount = 0
    var borrowedCount = 0
    var evenCount = 0
    for (b in balances) {
        when (balanceToState(b)) {
            BalanceState.LENT -> {
                lent += b // LENT 分岐＝b>0 確定なので abs 不要（borrowed 側との非対称はこのため）
                lentCount++
            }
            BalanceState.BORROWED -> {
                borrowed += abs(b) // BORROWED＝b<0。借り合計は正の絶対額で積む
                borrowedCount++
            }
            BalanceState.EVEN -> evenCount++
        }
    }
    return HomeSummary(
        totalLentYen = lent,
        totalBorrowedYen = borrowed,
        peopleCount = balances.size,
        lentCount = lentCount,
        borrowedCount = borrowedCount,
        evenCount = evenCount,
    )
}
