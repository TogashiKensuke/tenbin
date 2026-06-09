package com.gatowostudio.tenbin

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.gatowostudio.tenbin.data.TenbinDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room マイグレーションの堅牢性テスト（ADR-0003）。
 *
 * 将来のアップデート（多言語・多通貨など）でユーザーデータを失わないことが要件。ここでは2点を機械的に担保する:
 *  1. 実在する v1 スキーマの DB にデータを入れて [TenbinDatabase.MIGRATION_1_2] を適用し、**データが残る**こと。
 *  2. マイグレーション未登録でバージョンだけ上がった場合に Room が**例外を投げる**（黙ってDBを作り直して消さない）こと。
 *
 * v1 のスキーマは app/schemas/.../2.json（書き出し済み）から categoryEmoji/categoryName を除いたもの。
 * 列定義・インデックス・外部キーを v1 当時と完全一致させる。移行後に Room で開く時点で Room 自身の
 * `validateMigration`（コンパイル済み v2 の TableInfo と実スキーマを affinity/NOT NULL/index/FK まで照合）が走るため、
 * 手書き v1＋移行が v2 と一致しなければこのテストは IllegalStateException で落ちる＝忠実性が機械的に担保される。
 *
 * sdk=[34]: Robolectric の対応 SDK 上限に合わせた固定（compile/target は 36 だが Robolectric が追従するまでの暫定）。
 * 将来 列削除/改名のような複雑移行を入れる際は、古い SQLite 挙動差のため @Config(sdk = [24, 34]) で複数 API を回すこと（ADR-0003）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun clean() = context.deleteDatabase(TEST_DB).let {}

    @After
    fun teardown() = context.deleteDatabase(TEST_DB).let {}

    @Test
    fun migrate1To2_preservesData_andAddsNullableCategoryColumns() {
        seedV1Database()

        val db =
            Room.databaseBuilder(context, TenbinDatabase::class.java, TEST_DB)
                .addMigrations(TenbinDatabase.MIGRATION_1_2)
                .allowMainThreadQueries()
                .build()
        try {
            // 相手が残っている
            db.query("SELECT name FROM persons ORDER BY id", arrayOf<Any?>()).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("田中", c.getString(0))
            }
            // 取引が残り、v1 当時の値が一致。新列は NULL で追加されている
            db.query(
                "SELECT amountYen, memo, categoryEmoji, categoryName FROM transactions ORDER BY id",
                arrayOf<Any?>(),
            ).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1500L, c.getLong(0))
                assertEquals("ランチ", c.getString(1))
                assertTrue("categoryEmoji は移行後 NULL であるべき", c.isNull(2))
                assertTrue("categoryName は移行後 NULL であるべき", c.isNull(3))
                // 2件目（memo なし）も保持
                assertTrue(c.moveToNext())
                assertEquals(3000L, c.getLong(0))
                assertTrue(c.isNull(1))
            }
            // 新列が TEXT・nullable で増えていることを PRAGMA で明示確認（型を誤った移行への退行検知）
            db.query("PRAGMA table_info(`transactions`)", arrayOf<Any?>()).use { c ->
                val nameIdx = c.getColumnIndexOrThrow("name")
                val typeIdx = c.getColumnIndexOrThrow("type")
                val notNullIdx = c.getColumnIndexOrThrow("notnull")
                var checked = 0
                while (c.moveToNext()) {
                    if (c.getString(nameIdx) in setOf("categoryEmoji", "categoryName")) {
                        assertEquals("TEXT", c.getString(typeIdx))
                        assertEquals(0, c.getInt(notNullIdx)) // 0 = nullable
                        checked++
                    }
                }
                assertEquals("category 2列が見つかるべき", 2, checked)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun missingMigration_throwsAndKeepsDataOnDisk() {
        seedV1Database()

        // マイグレーション未登録で v2 を開く → Room はデータを消さず例外を投げる契約。
        val db =
            Room.databaseBuilder(context, TenbinDatabase::class.java, TEST_DB)
                .allowMainThreadQueries()
                .build()
        var threw = false
        try {
            db.query("SELECT 1 FROM persons", arrayOf<Any?>()).close() // 強制オープン
        } catch (e: IllegalStateException) {
            threw = true
        } finally {
            db.close()
        }
        assertTrue("マイグレーション未登録なら例外を投げるべき", threw)

        // 例外後も DB ファイルは無傷：生の SQLite で開き直し、データが残っていることを確認（＝消していない）。
        val noop =
            object : SupportSQLiteOpenHelper.Callback(VERSION_1) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            }
        val config =
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(TEST_DB)
                .callback(noop)
                .build()
        val raw = FrameworkSQLiteOpenHelperFactory().create(config)
        try {
            raw.readableDatabase.use { sql ->
                sql.query("SELECT COUNT(*) FROM persons").use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(1, c.getInt(0)) // 田中 が残っている
                }
                sql.query("SELECT COUNT(*) FROM transactions").use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(2, c.getInt(0)) // 取引2件が残っている
                }
            }
        } finally {
            raw.close()
        }
    }

    /** v1 スキーマ（category 列なし）の DB を作り、サンプルデータを2件投入する。 */
    private fun seedV1Database() {
        val callback =
            object : SupportSQLiteOpenHelper.Callback(VERSION_1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `persons` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL)",
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`personId` INTEGER NOT NULL, `payer` TEXT NOT NULL, `amountYen` INTEGER NOT NULL, " +
                            "`occurredAt` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `memo` TEXT, " +
                            "FOREIGN KEY(`personId`) REFERENCES `persons`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION )",
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_transactions_personId` ON `transactions` (`personId`)",
                    )
                    // Room の整合性管理テーブル。識別ハッシュは移行時に v2 のものへ上書きされるため空で良い。
                    db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                    db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '')")

                    db.execSQL(
                        "INSERT INTO persons (name, createdAt, isArchived) VALUES ('田中', 1000, 0)",
                    )
                    db.execSQL(
                        "INSERT INTO transactions (personId, payer, amountYen, occurredAt, createdAt, memo) " +
                            "VALUES (1, 'SELF', 1500, 2000, 2000, 'ランチ')",
                    )
                    db.execSQL(
                        "INSERT INTO transactions (personId, payer, amountYen, occurredAt, createdAt, memo) " +
                            "VALUES (1, 'OTHER', 3000, 2500, 2500, NULL)",
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            }
        val config =
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(TEST_DB)
                .callback(callback)
                .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        helper.writableDatabase.close() // onCreate を発火させ user_version=1 で確定
        helper.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
        const val VERSION_1 = 1
    }
}
