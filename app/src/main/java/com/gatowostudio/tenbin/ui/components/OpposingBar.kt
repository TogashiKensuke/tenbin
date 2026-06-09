package com.gatowostudio.tenbin.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gatowostudio.tenbin.util.formatYen

/**
 * 対向2本バー：「自分が払った合計」と「相手が払った合計」を上下に並べ、長さで直接比較する（中央発散バーの代替案）。
 * 2本の差がそのまま貸し借り（balance = 自分合計 − 相手合計）。両者の支払い貢献量そのものが見えるのが特徴。
 * 棒は大きい方を満タンとする相対長（絶対額比較が目的なので中央発散バーとは正規化基準が異なる）。
 * 正確な貸し借り（符号）は呼び出し側の残高ラベルが担保する。
 */
@Composable
fun OpposingBar(
    selfTotalYen: Long,
    otherTotalYen: Long,
    selfLabel: String,
    otherLabel: String,
    modifier: Modifier = Modifier,
) {
    // 1L は両者0のときの0除算回避の番兵。その場合どちらの比も 0 になり、行内で描画がスキップされる。
    val maxTotal = maxOf(selfTotalYen, otherTotalYen, 1L).toFloat()
    // 状態色(貸し緑/借り赤)は使わない。対向バーは「支払い貢献量」であって貸し借り状態ではないため、
    // テーマのニュートラル2色で表す（状態色は天秤・残高ラベルに任せ、色の意味の競合を避ける）。
    val selfColor = MaterialTheme.colorScheme.primary
    val otherColor = MaterialTheme.colorScheme.tertiary

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OpposingRow(selfLabel, selfTotalYen, selfTotalYen / maxTotal, selfColor)
        OpposingRow(otherLabel, otherTotalYen, otherTotalYen / maxTotal, otherColor)
    }
}

@Composable
private fun OpposingRow(
    label: String,
    amountYen: Long,
    fraction: Float,
    color: Color,
) {
    val frac by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "opposingFrac",
    )
    val track = MaterialTheme.colorScheme.surfaceVariant

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(formatYen(amountYen), style = MaterialTheme.typography.labelMedium, color = color)
        }
        Spacer(Modifier.height(3.dp))
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(12.dp),
        ) {
            val r = size.height / 2f
            drawRoundRect(color = track, cornerRadius = CornerRadius(r, r))
            // 0 のときは描かない。0 でなければ最小ナブで必ず見せる。
            if (amountYen > 0L) {
                val len = (frac * size.width).coerceAtLeast(6.dp.toPx()).coerceAtMost(size.width)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(0f, 0f),
                    size = Size(len, size.height),
                    cornerRadius = CornerRadius(r, r),
                )
            }
        }
    }
}
