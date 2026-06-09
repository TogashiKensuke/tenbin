package com.gatowostudio.tenbin.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Insert
    suspend fun insert(person: Person): Long

    @Update
    suspend fun update(person: Person)

    /** アーカイブされていない相手を名前順で購読（HomeScreen 用）。 */
    @Query("SELECT * FROM persons WHERE isArchived = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeActive(): Flow<List<Person>>

    /** アーカイブ済みの相手を名前順で購読（解除画面用）。 */
    @Query("SELECT * FROM persons WHERE isArchived = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeArchived(): Flow<List<Person>>

    /**
     * アクティブな相手＋残高を SQL 集計で購読（HomeScreen 用）。
     * 残高式は §5 と一致: `Σ(SELF) − Σ(OTHER)`。取引ゼロの相手は LEFT JOIN + COALESCE で 0。
     * 全取引をメモリに載せて Kotlin で集計するより DB インデックス（personId）を活かせる。
     */
    @Query(
        "SELECT p.*, " +
            "COALESCE(SUM(CASE WHEN t.payer = 'SELF' THEN t.amountYen " +
            "WHEN t.payer = 'OTHER' THEN -t.amountYen ELSE 0 END), 0) AS balance " +
            "FROM persons p " +
            "LEFT JOIN transactions t ON t.personId = p.id " +
            "WHERE p.isArchived = 0 " +
            "GROUP BY p.id " +
            "ORDER BY p.name COLLATE NOCASE ASC",
    )
    fun observeActiveWithBalance(): Flow<List<PersonWithBalance>>

    @Query("SELECT * FROM persons WHERE id = :id")
    fun observeById(id: Long): Flow<Person?>

    @Query("UPDATE persons SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(
        id: Long,
        archived: Boolean,
    )
}
