package com.gatowostudio.tenbin.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// exportSchema = true: バージョンごとのスキーマを app/schemas/ に JSON で書き出して版管理する。
// これによりマイグレーションを機械検証でき、将来の更新（多言語・多通貨など）でデータを失わない土台になる（ADR-0003）。
@Database(
    entities = [Person::class, Transaction::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class TenbinDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao

    abstract fun transactionDao(): TransactionDao

    companion object {
        /** v1→v2: 取引に種別（categoryEmoji / categoryName）を追加。既存データは保持される。 */
        val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN categoryEmoji TEXT")
                    db.execSQL("ALTER TABLE transactions ADD COLUMN categoryName TEXT")
                }
            }
    }
}
