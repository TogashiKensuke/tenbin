package com.gatowostudio.tenbin.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 取引相手（spec §4）。利用者「自分」は Person として持たない。
 * 削除は物理削除せず [isArchived] による論理削除のみ（spec §4, D-2）。
 */
@Entity(tableName = "persons")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long,
    val isArchived: Boolean = false,
)
