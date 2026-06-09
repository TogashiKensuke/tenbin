package com.gatowostudio.tenbin.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 取引記録（spec §4）。金額は Long（円）整数。Double 等は使わない（spec §9）。
 *
 * Person は論理削除（アーカイブ）のため FK は NO_ACTION とし、CASCADE 物理削除は使わない（D-2）。
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Person::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
    indices = [Index("personId")],
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val personId: Long,
    val payer: Payer,
    /** 金額（円、整数）。1 以上。 */
    val amountYen: Long,
    /** 取引が起きた日（端末ローカルのその日 00:00 を epoch millis 化。spec §4 補足規約）。 */
    val occurredAt: Long,
    /** 記録した時刻（epoch millis）。同一 occurredAt の安定ソート用。 */
    val createdAt: Long,
    val memo: String? = null,
    /** 種別（任意）= 何の貸し借りか。絵文字アイコン＋自由名。過去に使った種別は一覧でタップ再選択できる（施主指示 2026-06-05）。 */
    val categoryEmoji: String? = null,
    val categoryName: String? = null,
)
