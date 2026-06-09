package com.gatowostudio.tenbin

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.Person
import com.gatowostudio.tenbin.data.TenbinDatabase
import com.gatowostudio.tenbin.data.Transaction
import com.gatowostudio.tenbin.domain.calculateBalance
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
 * SQL 集計（[com.gatowostudio.tenbin.data.PersonDao.observeActiveWithBalance]）が
 * 純粋関数 [calculateBalance] と一致することを検証する（残高の二経路不整合を防ぐ）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersonBalanceDaoTest {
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

    @Test
    fun sqlAggregation_matchesCalculateBalance() =
        runBlocking {
            val personDao = db.personDao()
            val txDao = db.transactionDao()
            val id = personDao.insert(Person(name = "田中", createdAt = 0L))
            val txs =
                listOf(
                    Transaction(personId = id, payer = Payer.SELF, amountYen = 3000, occurredAt = 0L, createdAt = 0L),
                    Transaction(personId = id, payer = Payer.OTHER, amountYen = 1000, occurredAt = 0L, createdAt = 0L),
                    Transaction(personId = id, payer = Payer.SELF, amountYen = 250, occurredAt = 0L, createdAt = 0L),
                )
            txs.forEach { txDao.insert(it) }

            val rows = personDao.observeActiveWithBalance().first()
            assertEquals(1, rows.size)
            // SQL 集計 == 純粋関数 == 期待値
            assertEquals(calculateBalance(txs), rows.first().balance)
            assertEquals(2250L, rows.first().balance)
        }

    @Test
    fun personWithNoTransactions_isZero() =
        runBlocking {
            db.personDao().insert(Person(name = "佐藤", createdAt = 0L))
            val rows = db.personDao().observeActiveWithBalance().first()
            assertEquals(1, rows.size)
            assertEquals(0L, rows.first().balance)
        }

    @Test
    fun archivedPerson_isExcludedFromActiveBalances() =
        runBlocking {
            val dao = db.personDao()
            val id = dao.insert(Person(name = "鈴木", createdAt = 0L))
            dao.setArchived(id, true)
            val rows = dao.observeActiveWithBalance().first()
            assertEquals(0, rows.size)
        }

    @Test
    fun multiplePersons_balancesAreNotMixedAcrossJoin() =
        runBlocking {
            val personDao = db.personDao()
            val txDao = db.transactionDao()

            // GROUP BY p.id が相手ごとに取引を正しく分離することを検証（JOIN の取り違え防止）。
            val aId = personDao.insert(Person(name = "Aさん", createdAt = 0L))
            val bId = personDao.insert(Person(name = "Bさん", createdAt = 0L))
            personDao.insert(Person(name = "Cさん（取引なし）", createdAt = 0L))

            val aTxs =
                listOf(
                    Transaction(personId = aId, payer = Payer.SELF, amountYen = 3000, occurredAt = 0L, createdAt = 0L),
                    Transaction(personId = aId, payer = Payer.OTHER, amountYen = 1000, occurredAt = 0L, createdAt = 0L),
                )
            val bTxs =
                listOf(
                    Transaction(personId = bId, payer = Payer.OTHER, amountYen = 5000, occurredAt = 0L, createdAt = 0L),
                    Transaction(personId = bId, payer = Payer.SELF, amountYen = 500, occurredAt = 0L, createdAt = 0L),
                )
            (aTxs + bTxs).forEach { txDao.insert(it) }

            val byId = personDao.observeActiveWithBalance().first().associateBy { it.person.id }
            assertEquals(3, byId.size)
            // 各相手の SQL 集計が、その相手の取引のみの calculateBalance と一致する
            assertEquals(calculateBalance(aTxs), byId.getValue(aId).balance) // +2000
            assertEquals(2000L, byId.getValue(aId).balance)
            assertEquals(calculateBalance(bTxs), byId.getValue(bId).balance) // -4500
            assertEquals(-4500L, byId.getValue(bId).balance)
        }
}
