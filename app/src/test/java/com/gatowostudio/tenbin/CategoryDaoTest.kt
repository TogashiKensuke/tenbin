package com.gatowostudio.tenbin

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.Person
import com.gatowostudio.tenbin.data.TenbinDatabase
import com.gatowostudio.tenbin.data.Transaction
import com.gatowostudio.tenbin.data.TxCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 種別チップの素材（[com.gatowostudio.tenbin.data.TransactionDao.observeUsedCategories]）の検証：
 * 重複なし・最近使った順・種別なし（NULL）は除外。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategoryDaoTest {
    private lateinit var db: TenbinDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db =
            Room.inMemoryDatabaseBuilder(context, TenbinDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun teardown() = db.close()

    private fun tx(
        personId: Long,
        createdAt: Long,
        emoji: String?,
        name: String?,
    ) = Transaction(
        personId = personId,
        payer = Payer.SELF,
        amountYen = 100,
        occurredAt = 0L,
        createdAt = createdAt,
        categoryEmoji = emoji,
        categoryName = name,
    )

    @Test
    fun usedCategories_distinct_recencyOrdered_excludesNull() =
        runBlocking {
            val personDao = db.personDao()
            val txDao = db.transactionDao()
            val pid = personDao.insert(Person(name = "A", createdAt = 0L))

            txDao.insert(tx(pid, createdAt = 1L, emoji = null, name = null)) // 種別なし → 除外
            txDao.insert(tx(pid, createdAt = 2L, emoji = "☕", name = "カフェ"))
            txDao.insert(tx(pid, createdAt = 3L, emoji = "🍽️", name = "ランチ"))
            txDao.insert(tx(pid, createdAt = 5L, emoji = "☕", name = "カフェ")) // カフェを最新で再使用

            val cats = txDao.observeUsedCategories().first()

            // 重複なし（カフェ/ランチの2件）・カフェが最新(createdAt=5)なので先頭・種別なしは除外
            assertEquals(2, cats.size)
            assertEquals(TxCategory("☕", "カフェ"), cats[0])
            assertEquals(TxCategory("🍽️", "ランチ"), cats[1])
        }
}
