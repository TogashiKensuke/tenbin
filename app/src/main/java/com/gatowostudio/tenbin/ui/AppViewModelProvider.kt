package com.gatowostudio.tenbin.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gatowostudio.tenbin.TenbinApplication
import com.gatowostudio.tenbin.ui.archived.ArchivedPersonsViewModel
import com.gatowostudio.tenbin.ui.detail.BalanceDetailViewModel
import com.gatowostudio.tenbin.ui.home.HomeViewModel
import com.gatowostudio.tenbin.ui.person.AddEditPersonViewModel
import com.gatowostudio.tenbin.ui.transaction.AddEditTransactionViewModel

/**
 * 手動 DI: Application が保持する [com.gatowostudio.tenbin.di.AppContainer] から
 * Repository を取り出して各 ViewModel を生成する。引数が要る ViewModel は
 * [createSavedStateHandle] でナビゲーション引数を受け取る。
 */
object AppViewModelProvider {
    val Factory =
        viewModelFactory {
            initializer { HomeViewModel(tenbinApp().container.repository) }
            initializer { ArchivedPersonsViewModel(tenbinApp().container.repository) }
            initializer {
                BalanceDetailViewModel(
                    tenbinApp().container.repository,
                    tenbinApp().container.settings,
                    createSavedStateHandle(),
                )
            }
            initializer { AddEditTransactionViewModel(tenbinApp().container.repository, createSavedStateHandle()) }
            initializer { AddEditPersonViewModel(tenbinApp().container.repository, createSavedStateHandle()) }
        }
}

private fun CreationExtras.tenbinApp(): TenbinApplication =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TenbinApplication
