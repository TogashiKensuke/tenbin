package com.gatowostudio.tenbin.ui.person

import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gatowostudio.tenbin.repository.TenbinRepository
import com.gatowostudio.tenbin.ui.Routes
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize

private const val KEY_FORM = "person_form"
private const val KEY_INITIALIZED = "person_initialized"

@Parcelize
data class PersonForm(val name: String = "") : Parcelable

class AddEditPersonViewModel(
    private val repository: TenbinRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val personId: Long = savedStateHandle.get<Long>(Routes.ARG_PERSON_ID) ?: Routes.NEW_ID
    val isEdit: Boolean = personId != Routes.NEW_ID

    // 入力フォームは SavedStateHandle に保持（#9）。
    val form: StateFlow<PersonForm> = savedStateHandle.getStateFlow(KEY_FORM, PersonForm())

    init {
        if (isEdit && savedStateHandle.get<Boolean>(KEY_INITIALIZED) != true) {
            viewModelScope.launch {
                repository.observePerson(personId).first()?.let { p ->
                    savedStateHandle[KEY_FORM] = PersonForm(name = p.name)
                    savedStateHandle[KEY_INITIALIZED] = true
                }
            }
        }
    }

    fun onNameChange(value: String) {
        savedStateHandle[KEY_FORM] = form.value.copy(name = value)
    }

    fun canSave(form: PersonForm): Boolean = form.name.isNotBlank()

    fun save(onDone: () -> Unit) {
        val name = form.value.name.trim()
        if (name.isBlank()) return
        viewModelScope.launch {
            if (isEdit) {
                // 編集対象を再取得して isArchived/createdAt を保持しつつ改名（プロセス再生成にも耐える）。
                repository.observePerson(personId).first()?.let { p -> repository.renamePerson(p, name) }
            } else {
                repository.addPerson(name, System.currentTimeMillis())
            }
            onDone()
        }
    }

    fun archive(onDone: () -> Unit) {
        if (!isEdit) return
        viewModelScope.launch {
            repository.setArchived(personId, true)
            onDone()
        }
    }
}
