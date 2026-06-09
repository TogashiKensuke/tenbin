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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.gatowostudio.tenbin.domain.BalanceState
import com.gatowostudio.tenbin.domain.balanceToState
import com.gatowostudio.tenbin.domain.beamTiltDegrees
import com.gatowostudio.tenbin.ui.balanceColor

/**
 * 残高を表す天秤ビジュアル（spec §7）。
 * 傾きは [beamTiltDegrees]（残高の絶対額・立方根カーブ・±15° で頭打ち）で算出し、変化時はバネで滑らかに settle する。
 * balance>0（貸し）→ 自分側（左）が下がる。balance<0（借り）→ 相手側（右）が下がる。
 * 下がっている方の皿を赤、上がっている方の皿を青に塗る（平行＝トントンは両皿とも緑）。水平の基準線（破線）は皿の高さに引く。
 * 角度だけでは具体額が分からないため、数値・バー（[OpposingBar]/[TugOfWarBar]）は呼び出し側で必ず併記する（§7）。
 */
@Composable
fun BalanceScale(
    balance: Long,
    selfLabel: String,
    otherLabel: String,
    modifier: Modifier = Modifier,
) {
    // Compose の rotate(度) は正＝時計回り＝右の皿が下がる（画面Yは下向きなので左端は y'=-beamHalf·sin(θ)）。
    // balance>0（貸し）は自分（左）の皿を下げたい＝反時計回り(負)が必要なので、正の傾きを反転する（spec §7）。
    val targetTilt = -beamTiltDegrees(balance)
    val tilt by animateFloatAsState(
        targetValue = targetTilt,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        label = "beamTilt",
    )

    val state = balanceToState(balance)
    val structure = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = balanceColor(state)
    // 皿の色（施主指定）: 下がっている皿=赤 / 上がっている皿=青 / 平行(トントン)=両皿とも緑。
    val red = balanceColor(BalanceState.LENT)
    val blue = balanceColor(BalanceState.BORROWED)
    val green = balanceColor(BalanceState.EVEN)
    val leftPanColor =
        when (state) {
            BalanceState.LENT -> red // 貸し: 自分(左)が下がる → 赤
            BalanceState.BORROWED -> blue // 借り: 自分(左)が上がる → 青
            BalanceState.EVEN -> green
        }
    val rightPanColor =
        when (state) {
            BalanceState.LENT -> blue // 貸し: 相手(右)が上がる → 青
            BalanceState.BORROWED -> red // 借り: 相手(右)が下がる → 赤
            BalanceState.EVEN -> green
        }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(176.dp),
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val pivotY = h * 0.22f
            val baseY = h * 0.90f
            val beamHalf = w * 0.36f
            val panDrop = h * 0.34f

            val beamWidth = 12.dp.toPx()
            val postWidth = 11.dp.toPx()
            val stringWidth = 3.dp.toPx()
            val panStroke = 5.dp.toPx()

            // --- 支柱・台座（傾かない） ---
            val baseHalf = w * 0.15f
            drawRoundRect(
                color = structure.copy(alpha = 0.22f),
                topLeft = Offset(cx - baseHalf, baseY),
                size = Size(baseHalf * 2f, 9.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
            drawLine(
                color = structure,
                start = Offset(cx, pivotY),
                end = Offset(cx, baseY),
                strokeWidth = postWidth,
                cap = StrokeCap.Round,
            )

            // 水平の基準線（level）を「皿の高さ」に引く。傾くと皿がこの線から上下にズレるので僅かな傾きも分かる（施主指示）。
            val refHalf = beamHalf * 1.18f
            val refY = pivotY + panDrop
            drawLine(
                color = structure.copy(alpha = 0.35f),
                start = Offset(cx - refHalf, refY),
                end = Offset(cx + refHalf, refY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f)),
            )

            // --- 梁＋皿（pivot を中心に傾く） ---
            rotate(degrees = tilt, pivot = Offset(cx, pivotY)) {
                val leftX = cx - beamHalf
                val rightX = cx + beamHalf
                // 梁：横グラデで金属的な質感を出す
                drawLine(
                    brush =
                        Brush.horizontalGradient(
                            colors = listOf(structure, structure.copy(alpha = 0.65f), structure),
                            startX = leftX,
                            endX = rightX,
                        ),
                    start = Offset(leftX, pivotY),
                    end = Offset(rightX, pivotY),
                    strokeWidth = beamWidth,
                    cap = StrokeCap.Round,
                )
                val panW = w * 0.20f
                val panH = panW * 0.55f
                for ((ex, panColor) in listOf(leftX to leftPanColor, rightX to rightPanColor)) {
                    // 吊り紐
                    drawLine(
                        color = structure,
                        start = Offset(ex, pivotY),
                        end = Offset(ex, pivotY + panDrop),
                        strokeWidth = stringWidth,
                        cap = StrokeCap.Round,
                    )
                    // 皿：浅いボウル（下半円を塗り＋輪郭）。下がっている方だけ残高色で塗り、傾き＋状態を同時に伝える
                    val panTopLeft = Offset(ex - panW / 2f, pivotY + panDrop - panH / 2f)
                    val panSize = Size(panW, panH)
                    drawArc(
                        color = panColor.copy(alpha = 0.18f),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = panTopLeft,
                        size = panSize,
                    )
                    drawArc(
                        color = panColor,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = panTopLeft,
                        size = panSize,
                        style = Stroke(width = panStroke, cap = StrokeCap.Round),
                    )
                }
            }

            // --- 支点（三角＋ピボットキャップ。傾かない） ---
            val triHalf = 11.dp.toPx()
            val triH = 15.dp.toPx()
            val triangle =
                Path().apply {
                    moveTo(cx, pivotY)
                    lineTo(cx - triHalf, pivotY + triH)
                    lineTo(cx + triHalf, pivotY + triH)
                    close()
                }
            drawPath(triangle, structure)
            drawCircle(color = accent, radius = 5.dp.toPx(), center = Offset(cx, pivotY))
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(selfLabel, style = MaterialTheme.typography.labelLarge, color = structure)
            Text(otherLabel, style = MaterialTheme.typography.labelLarge, color = structure)
        }
    }
}
