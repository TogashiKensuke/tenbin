package com.gatowostudio.tenbin.data

import androidx.room.Embedded

/**
 * 相手と、その相手に対する残高（SQL 集計の結果）。
 * 残高式は §5 と一致: `Σ(SELF) − Σ(OTHER)`。純粋関数 [com.gatowostudio.tenbin.domain.calculateBalance]
 * と同じ結果になることを `PersonBalanceDaoTest` で検証している。
 */
data class PersonWithBalance(
    @Embedded val person: Person,
    val balance: Long,
)
