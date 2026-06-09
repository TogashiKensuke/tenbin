package com.gatowostudio.tenbin.ui.archived

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gatowostudio.tenbin.data.Person
import com.gatowostudio.tenbin.repository.TenbinRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArchivedPersonsViewModel(
    private val repository: TenbinRepository,
) : ViewModel() {
    val uiState: StateFlow<List<Person>> =
        repository.observeArchivedPersons().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    /** アーカイブ解除（再表示）。spec §6 / D-2。 */
    fun unarchive(personId: Long) {
        viewModelScope.launch { repository.setArchived(personId, false) }
    }
}
