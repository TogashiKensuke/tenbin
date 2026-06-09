package com.gatowostudio.tenbin

import com.gatowostudio.tenbin.ui.balanceShortLabel
import com.gatowostudio.tenbin.util.formatYen
import org.junit.Assert.assertEquals
import org.junit.Test

/** 金額整形と一覧用ラベルの検証。 */
class FormattingTest {
    @Test
    fun formatYen_groupsThousands() {
        assertEquals("¥0", formatYen(0))
        assertEquals("¥1,234", formatYen(1234))
        assertEquals("¥1,000,000", formatYen(1_000_000))
    }

    @Test
    fun balanceShortLabel_reflectsSign() {
        assertEquals("¥2,000 貸し", balanceShortLabel(2000))
        assertEquals("¥2,000 借り", balanceShortLabel(-2000))
        assertEquals("トントン", balanceShortLabel(0))
    }
}
