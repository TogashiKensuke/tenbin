package com.gatowostudio.tenbin.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gatowostudio.tenbin.data.BarStyle
import com.gatowostudio.tenbin.data.Person
import com.gatowostudio.tenbin.data.SettingsRepository
import com.gatowostudio.tenbin.data.Transaction
import com.gatowostudio.tenbin.domain.payerTotals
import com.gatowostudio.tenbin.repository.TenbinRepository
import com.gatowostudio.tenbin.ui.Routes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val person: Person? = null,
    val transactions: List<Transaction> = emptyList(),
    val balance: Long = 0L,
    val selfTotalYen: Long = 0L,
    val otherTotalYen: Long = 0L,
    val barStyle: BarStyle = BarStyle.TUG,
)

class BalanceDetailViewModel(
    private val repository: TenbinRepository,
    private val settings: SettingsRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val personId: Long = requireNotNull(savedStateHandle.get<Long>(Routes.ARG_PERSON_ID))

    val uiState: StateFlow<DetailUiState> =
        combine(
            repository.observePerson(personId),
            repository.observeTransactions(personId),
            settings.barStyle,
        ) { person, transactions, barStyle ->
            val totals = payerTotals(transactions)
            DetailUiState(
                person = person,
                transactions = transactions,
                balance = totals.selfYen - totals.otherYen,
                selfTotalYen = totals.selfYen,
                otherTotalYen = totals.otherYen,
                barStyle = barStyle,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DetailUiState(),
        )

    fun setBarStyle(style: BarStyle) = settings.setBarStyle(style)

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { repository.deleteTransaction(transaction) }
    }

    fun archivePerson(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.setArchived(personId, true)
            onDone()
        }
    }
}
