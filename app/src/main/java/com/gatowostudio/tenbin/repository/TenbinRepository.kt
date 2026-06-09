package com.gatowostudio.tenbin.repository

import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.Person
import com.gatowostudio.tenbin.data.PersonDao
import com.gatowostudio.tenbin.data.PersonWithBalance
import com.gatowostudio.tenbin.data.Transaction
import com.gatowostudio.tenbin.data.TransactionDao
import com.gatowostudio.tenbin.data.TxCategory
import kotlinx.coroutines.flow.Flow

/**
 * UI/ViewModel から見た唯一のデータ窓口。残高の計算式は [com.gatowostudio.tenbin.domain] に一元化し、
 * ここでは永続化操作のみを担う。
 */
class TenbinRepository(
    private val personDao: PersonDao,
    private val transactionDao: TransactionDao,
) {
    // --- Person ---
    fun observeActivePersons(): Flow<List<Person>> = personDao.observeActive()

    fun observeArchivedPersons(): Flow<List<Person>> = personDao.observeArchived()

    /** アクティブな相手＋残高（SQL 集計）。HomeScreen 用。 */
    fun observeActivePersonBalances(): Flow<List<PersonWithBalance>> =
        personDao.observeActiveWithBalance()

    fun observePerson(id: Long): Flow<Person?> = personDao.observeById(id)

    suspend fun addPerson(
        name: String,
        now: Long,
    ): Long =
        personDao.insert(Person(name = name.trim(), createdAt = now))

    suspend fun renamePerson(
        person: Person,
        name: String,
    ) =
        personDao.update(person.copy(name = name.trim()))

    suspend fun setArchived(
        personId: Long,
        archived: Boolean,
    ) =
        personDao.setArchived(personId, archived)

    // --- Transaction ---
    fun observeTransactions(personId: Long): Flow<List<Transaction>> =
        transactionDao.observeForPerson(personId)

    fun observeTransaction(id: Long): Flow<Transaction?> = transactionDao.observeById(id)

    /** 過去に使った種別（最近使った順）。種別チップのタップ再選択に使う。 */
    fun observeUsedCategories(): Flow<List<TxCategory>> = transactionDao.observeUsedCategories()

    suspend fun addTransaction(
        personId: Long,
        payer: Payer,
        amountYen: Long,
        occurredAt: Long,
        memo: String?,
        categoryEmoji: String?,
        categoryName: String?,
        now: Long,
    ): Long =
        transactionDao.insert(
            Transaction(
                personId = personId,
                payer = payer,
                amountYen = amountYen,
                occurredAt = occurredAt,
                createdAt = now,
                memo = memo?.takeIf { it.isNotBlank() }?.trim(),
                categoryEmoji = categoryEmoji?.takeIf { it.isNotBlank() },
                categoryName = categoryName?.takeIf { it.isNotBlank() }?.trim(),
            ),
        )

    // 種別・メモの空文字→null/trim 正規化はこのデータ窓口に集約する（呼び出し側の経路差で不整合を出さない）。
    suspend fun updateTransaction(transaction: Transaction) =
        transactionDao.update(
            transaction.copy(
                memo = transaction.memo?.takeIf { it.isNotBlank() }?.trim(),
                categoryEmoji = transaction.categoryEmoji?.takeIf { it.isNotBlank() },
                categoryName = transaction.categoryName?.takeIf { it.isNotBlank() }?.trim(),
            ),
        )

    suspend fun deleteTransaction(transaction: Transaction) =
        transactionDao.delete(transaction)
}
