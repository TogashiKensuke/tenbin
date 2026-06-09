package com.gatowostudio.tenbin.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gatowostudio.tenbin.domain.BalanceState
import com.gatowostudio.tenbin.domain.HomeSummary
import com.gatowostudio.tenbin.ui.balanceColor
import com.gatowostudio.tenbin.util.formatYen

/**
 * ホームのダッシュボード見出し。「貸しの合計」と「借りの合計」を相手をまたいで**相殺せず**そのまま並べて示す。
 * 各相手は独立した pairwise 天秤なので、差し引きネット（A への貸しと B への借りの相殺）は出さない（施主判断 2026-06-08）。
 * 円グラフ等の比率ビジュアルも過剰として不採用。集計値は [com.gatowostudio.tenbin.domain.summarizeBalances]（純粋関数）が供給する。
 */
@Composable
fun HomeSummaryCard(
    summary: HomeSummary,
    modifier: Modifier = Modifier,
) {
    val lentColor = balanceColor(BalanceState.LENT)
    val borrowedColor = balanceColor(BalanceState.BORROWED)
    val evenColor = balanceColor(BalanceState.EVEN)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Card(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("全体のバランス", style = MaterialTheme.typography.labelLarge, color = muted)
                Text("相手 ${summary.peopleCount}人", style = MaterialTheme.typography.labelMedium, color = muted)
            }
            Spacer(Modifier.height(12.dp))
            TotalRow(
                color = lentColor,
                label = "貸し",
                amountYen = summary.totalLentYen,
                count = summary.lentCount,
                mutedColor = muted,
            )
            Spacer(Modifier.height(10.dp))
            TotalRow(
                color = borrowedColor,
                label = "借り",
                amountYen = summary.totalBorrowedYen,
                count = summary.borrowedCount,
                mutedColor = muted,
            )
            // トントンの相手は金額を持たないため、人数の内訳が「相手 N人」と一致するよう人数だけ補足表示する。
            if (summary.evenCount > 0) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(evenColor)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "トントン ${summary.evenCount}人",
                        style = MaterialTheme.typography.labelMedium,
                        color = muted,
                    )
                }
            }
        }
    }
}

/** 「貸し／借り」1行：色ドット＋ラベル（左）と、合計金額＋人数（右）。金額を主役に大きく見せる。 */
@Composable
private fun TotalRow(
    color: Color,
    label: String,
    amountYen: Long,
    count: Int,
    mutedColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(color)
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = color)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = formatYen(amountYen),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${count}人",
                style = MaterialTheme.typography.labelMedium,
                color = mutedColor,
            )
        }
    }
}

/** 8dp の色ドット。 */
@Composable
private fun Dot(color: Color) {
    Spacer(
        Modifier
            .size(8.dp)
            .background(color, CircleShape),
    )
}
