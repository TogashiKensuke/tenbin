package com.gatowostudio.tenbin.ui.transaction

import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.TxCategory
import com.gatowostudio.tenbin.repository.TenbinRepository
import com.gatowostudio.tenbin.ui.Routes
import com.gatowostudio.tenbin.util.startOfDayMillis
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import java.time.LocalDate

private const val KEY_FORM = "tx_form"
private const val KEY_INITIALIZED = "tx_initialized"

@Parcelize
data class TxForm(
    val amountText: String = "",
    val payer: Payer = Payer.SELF,
    val dateMillis: Long = startOfDayMillis(LocalDate.now()),
    val memo: String = "",
    val categoryEmoji: String? = null,
    val categoryName: String? = null,
) : Parcelable

class AddEditTransactionViewModel(
    private val repository: TenbinRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val personId: Long = requireNotNull(savedStateHandle.get<Long>(Routes.ARG_PERSON_ID))
    private val transactionId: Long =
        savedStateHandle.get<Long>(Routes.ARG_TRANSACTION_ID) ?: Routes.NEW_ID

    val isEdit: Boolean = transactionId != Routes.NEW_ID

    // 入力フォームは SavedStateHandle に保持し、画面回転・プロセス再生成でも消えない（#9）。
    val form: StateFlow<TxForm> = savedStateHandle.getStateFlow(KEY_FORM, TxForm())

    /** 過去に使った種別（最近使った順）。チップとして並べ、タップ1つで選択できる。 */
    val usedCategories: StateFlow<List<TxCategory>> =
        repository.observeUsedCategories().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    init {
        // 編集時、未初期化なら DB からプリフィル。プロセス再生成で復元済みなら上書きしない（入力途中を保持）。
        if (isEdit && savedStateHandle.get<Boolean>(KEY_INITIALIZED) != true) {
            viewModelScope.launch {
                repository.observeTransaction(transactionId).first()?.let { t ->
                    savedStateHandle[KEY_FORM] =
                        TxForm(
                            amountText = t.amountYen.toString(),
                            payer = t.payer,
                            dateMillis = t.occurredAt,
                            memo = t.memo.orEmpty(),
                            categoryEmoji = t.categoryEmoji,
                            categoryName = t.categoryName,
                        )
                    savedStateHandle[KEY_INITIALIZED] = true
                }
            }
        }
    }

    private fun update(transform: (TxForm) -> TxForm) {
        savedStateHandle[KEY_FORM] = transform(form.value)
    }

    fun onAmountChange(value: String) {
        // 数字以外を除き、常識的な桁数上限（9桁＝最大 999,999,999 円）に制限する（spec §6）。
        update { it.copy(amountText = value.filter(Char::isDigit).take(9)) }
    }

    fun onPayerChange(payer: Payer) = update { it.copy(payer = payer) }

    fun onDateChange(occurredAtMillis: Long) = update { it.copy(dateMillis = occurredAtMillis) }

    fun onMemoChange(value: String) = update { it.copy(memo = value) }

    /** 種別を設定（既存チップのタップ／新規追加の確定の両方）。空文字は null 化。 */
    fun onCategorySet(
        emoji: String?,
        name: String?,
    ) = update {
        it.copy(
            categoryEmoji = emoji?.takeIf { e -> e.isNotBlank() },
            categoryName = name?.takeIf { n -> n.isNotBlank() }?.trim(),
        )
    }

    /** 種別を未選択に戻す（選択中チップの再タップ等）。 */
    fun onCategoryClear() = update { it.copy(categoryEmoji = null, categoryName = null) }

    /** 1 以上の整数なら保存可（spec §6 バリデーション）。 */
    fun canSave(form: TxForm): Boolean = (form.amountText.toLongOrNull() ?: 0L) >= 1L

    fun save(onDone: () -> Unit) {
        val f = form.value
        val amount = f.amountText.toLongOrNull() ?: return
        if (amount < 1L) return
        val memo = f.memo.takeIf { it.isNotBlank() }?.trim()
        val catEmoji = f.categoryEmoji?.takeIf { it.isNotBlank() }
        val catName = f.categoryName?.takeIf { it.isNotBlank() }?.trim()

        viewModelScope.launch {
            if (isEdit) {
                // 編集対象を再取得して id/createdAt を保持しつつ更新（プロセス再生成にも耐える）。
                repository.observeTransaction(transactionId).first()?.let { o ->
                    repository.updateTransaction(
                        o.copy(
                            payer = f.payer,
                            amountYen = amount,
                            occurredAt = f.dateMillis,
                            memo = memo,
                            categoryEmoji = catEmoji,
                            categoryName = catName,
                        ),
                    )
                }
            } else {
                repository.addTransaction(
                    personId = personId,
                    payer = f.payer,
                    amountYen = amount,
                    occurredAt = f.dateMillis,
                    memo = memo,
                    categoryEmoji = catEmoji,
                    categoryName = catName,
                    now = System.currentTimeMillis(),
                )
            }
            onDone()
        }
    }
}
