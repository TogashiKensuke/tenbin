package com.gatowostudio.tenbin.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** その日の 00:00（端末ローカル TZ）を epoch millis に変換（spec §4 補足規約）。 */
fun startOfDayMillis(
    date: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): Long =
    date.atStartOfDay(zone).toInstant().toEpochMilli()

/** epoch millis を端末ローカル TZ の日付に変換。 */
fun toLocalDate(
    epochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

/** epoch millis を「2026/06/03」形式に整形。 */
fun formatDate(epochMillis: Long): String {
    val d = toLocalDate(epochMillis)
    return "%04d/%02d/%02d".format(d.year, d.monthValue, d.dayOfMonth)
}

// --- Material3 DatePicker 連携 ---
// DatePicker の selectedDateMillis は「選んだ日の UTC 0:00」。occurredAt は端末ローカルの当日 0:00。
// 両者を取り違えると日付がずれるため、変換をここに閉じ込める。

private val UTC: ZoneId = ZoneId.of("UTC")

/** DatePicker の選択値(UTC 0:00) → occurredAt(ローカル当日 0:00)。 */
fun pickerMillisToOccurredAt(utcMillis: Long): Long {
    val date = Instant.ofEpochMilli(utcMillis).atZone(UTC).toLocalDate()
    return startOfDayMillis(date)
}

/** occurredAt(ローカル当日 0:00) → DatePicker 初期値(UTC 0:00)。 */
fun occurredAtToPickerMillis(occurredAt: Long): Long {
    val date = toLocalDate(occurredAt)
    return date.atStartOfDay(UTC).toInstant().toEpochMilli()
}
