package com.gatowostudio.tenbin.data

/**
 * 過去に使った取引の種別（絵文字＋自由名）。[TransactionDao.observeUsedCategories] の射影。
 * emoji / name のどちらかは非 null（両方 null＝種別なし は除外される）。タップ再選択用のチップ素材。
 */
data class TxCategory(
    val emoji: String?,
    val name: String?,
)
