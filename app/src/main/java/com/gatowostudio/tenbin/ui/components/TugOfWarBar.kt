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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp

/**
 * 綱引きバー：1本のバーを「自分が払った合計」と「相手が払った合計」の比で塗り分け、境界の位置で優勢を示す。
 * 境界が中央ならトントン、自分側（左）が広いほど自分が多く払った＝貸し。絶対額に依らず比率で見えるのが特徴。
 * 正確な貸し借り（符号・金額）は呼び出し側の残高ラベルが担保する。
 */
@Composable
fun TugOfWarBar(
    selfTotalYen: Long,
    otherTotalYen: Long,
    selfLabel: String,
    otherLabel: String,
    modifier: Modifier = Modifier,
) {
    val total = selfTotalYen + otherTotalYen
    val selfFractionTarget = if (total > 0L) (selfTotalYen.toFloat() / total).coerceIn(0f, 1f) else 0.5f
    val selfFraction by animateFloatAsState(
        targetValue = selfFractionTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tugFraction",
    )

    val selfColor = MaterialTheme.colorScheme.primary
    val otherColor = MaterialTheme.colorScheme.tertiary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val knob = MaterialTheme.colorScheme.surface
    val centerTick = MaterialTheme.colorScheme.onSurfaceVariant
    val hasData = total > 0L

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(selfLabel, style = MaterialTheme.typography.labelMedium, color = selfColor)
            Text(otherLabel, style = MaterialTheme.typography.labelMedium, color = otherColor)
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(18.dp),
        ) {
            val w = size.width
            val h = size.height
            val r = h / 2f
            val cx = w / 2f

            if (!hasData) {
                // 取引なし：ニュートラルな溝のみ（中央目盛りは下で描く）
                drawRoundRect(color = track, cornerRadius = CornerRadius(r, r))
            } else {
                // 右＝相手色を全面に敷き、左側を clip して自分色で上塗り（境界はきれいな縦の切れ目）
                val boundary = (selfFraction * w).coerceIn(0f, w)
                drawRoundRect(color = otherColor, cornerRadius = CornerRadius(r, r))
                clipRect(right = boundary) {
                    drawRoundRect(color = selfColor, cornerRadius = CornerRadius(r, r))
                }
                // 境界のグリップ（背景色の縦線で2色を切り分ける）
                drawLine(
                    color = knob,
                    start = Offset(boundary, 0f),
                    end = Offset(boundary, h),
                    strokeWidth = 3.dp.toPx(),
                )
            }
            // 中央の基準線（トントン）。境界がここに来ればトントン
            drawLine(
                color = centerTick.copy(alpha = 0.35f),
                start = Offset(cx, 0f),
                end = Offset(cx, h),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
    }
}
