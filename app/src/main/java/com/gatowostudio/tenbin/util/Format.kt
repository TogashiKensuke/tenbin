package com.gatowostudio.tenbin.util

import java.util.Locale

/** 金額（円・非負を想定）を「¥1,234」形式に整形する。 */
fun formatYen(amount: Long): String = "¥" + String.format(Locale.JAPAN, "%,d", amount)
