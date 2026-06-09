package com.gatowostudio.tenbin.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gatowostudio.tenbin.data.Person
import com.gatowostudio.tenbin.domain.HomeSummary
import com.gatowostudio.tenbin.domain.summarizeBalances
import com.gatowostudio.tenbin.repository.TenbinRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class PersonBalance(val person: Person, val balance: Long)

/** ホーム画面の状態：相手ごとの残高一覧と、その全体サマリ（ダッシュボード見出し用）。 */
data class HomeUiState(
    val persons: List<PersonBalance> = emptyList(),
    val summary: HomeSummary = HomeSummary.Empty,
)

class HomeViewModel(repository: TenbinRepository) : ViewModel() {
    // 残高は SQL 集計（observeActiveWithBalance）で算出。全取引をメモリに載せない。
    // サマリは取得済みの残高リストから純粋関数で集計する（追加クエリは発行しない）。
    val uiState: StateFlow<HomeUiState> =
        repository.observeActivePersonBalances()
            .map { rows ->
                val persons = rows.map { PersonBalance(it.person, it.balance) }
                HomeUiState(persons, summarizeBalances(persons.map { it.balance }))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HomeUiState(),
            )
}
