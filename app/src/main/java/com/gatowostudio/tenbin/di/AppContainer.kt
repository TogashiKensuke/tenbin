package com.gatowostudio.tenbin.di

import android.content.Context
import androidx.room.Room
import com.gatowostudio.tenbin.data.SettingsRepository
import com.gatowostudio.tenbin.data.TenbinDatabase
import com.gatowostudio.tenbin.repository.TenbinRepository

/**
 * 手動 DI のオブジェクトグラフ。Application が1つだけ保持する（Hilt は使わない。ADR-0001）。
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: TenbinDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            TenbinDatabase::class.java,
            "tenbin.db",
        ).addMigrations(TenbinDatabase.MIGRATION_1_2)
            .build()
    }

    val repository: TenbinRepository by lazy {
        TenbinRepository(database.personDao(), database.transactionDao())
    }

    val settings: SettingsRepository by lazy { SettingsRepository(appContext) }
}
