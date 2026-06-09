package com.gatowostudio.tenbin.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Insert
    suspend fun insert(transaction: Transaction): Long

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    /** 指定相手の取引を新しい順で購読（spec §4 補足規約の安定ソート）。 */
    @Query(
        "SELECT * FROM transactions WHERE personId = :personId " +
            "ORDER BY occurredAt DESC, createdAt DESC, id DESC",
    )
    fun observeForPerson(personId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeById(id: Long): Flow<Transaction?>

    /**
     * 過去に使った種別（絵文字＋名前）を重複なく、最近使った順で**最大12件**購読。種別チップのタップ再選択に使う。
     * 種別なし（両方 NULL/空）は除外。LIMIT で古い・使わなくなった種別は自然に落ち、チップ列が無限に増えない。
     */
    @Query(
        "SELECT categoryEmoji AS emoji, categoryName AS name FROM transactions " +
            "WHERE (categoryEmoji IS NOT NULL AND categoryEmoji != '') " +
            "OR (categoryName IS NOT NULL AND categoryName != '') " +
            "GROUP BY categoryEmoji, categoryName " +
            "ORDER BY MAX(createdAt) DESC " +
            "LIMIT 12",
    )
    fun observeUsedCategories(): Flow<List<TxCategory>>
}
