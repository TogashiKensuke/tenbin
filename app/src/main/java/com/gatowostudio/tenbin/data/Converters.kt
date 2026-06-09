package com.gatowostudio.tenbin.data

import androidx.room.TypeConverter

/** Room 用の型変換。Payer enum を文字列で永続化する。 */
class Converters {
    @TypeConverter
    fun payerToString(payer: Payer): String = payer.name

    @TypeConverter
    fun stringToPayer(value: String): Payer = Payer.valueOf(value)
}
