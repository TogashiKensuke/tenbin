package com.gatowostudio.tenbin

import com.gatowostudio.tenbin.util.formatDate
import com.gatowostudio.tenbin.util.occurredAtToPickerMillis
import com.gatowostudio.tenbin.util.pickerMillisToOccurredAt
import com.gatowostudio.tenbin.util.startOfDayMillis
import com.gatowostudio.tenbin.util.toLocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** 日付ユーティリティ（spec §4 補足規約）。TZ 往復で日付がブレないことを検証。 */
class DateUtilTest {
    @Test
    fun startOfDay_roundTripsToSameDate() {
        val date = LocalDate.of(2026, 6, 3)
        val occurredAt = startOfDayMillis(date)
        assertEquals(date, toLocalDate(occurredAt))
    }

    @Test
    fun formatDate_isZeroPadded() {
        val occurredAt = startOfDayMillis(LocalDate.of(2026, 6, 3))
        assertEquals("2026/06/03", formatDate(occurredAt))
    }

    @Test
    fun pickerConversion_roundTripsToSameOccurredAt() {
        // occurredAt(ローカル0:00) → picker(UTC0:00) → occurredAt が一致する（日付ズレ防止）
        val occurredAt = startOfDayMillis(LocalDate.of(2026, 1, 31))
        val pickerMillis = occurredAtToPickerMillis(occurredAt)
        assertEquals(occurredAt, pickerMillisToOccurredAt(pickerMillis))
    }
}
