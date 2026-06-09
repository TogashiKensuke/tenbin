package com.gatowostudio.tenbin.ui.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.TxCategory
import com.gatowostudio.tenbin.ui.AppViewModelProvider
import com.gatowostudio.tenbin.util.formatDate
import com.gatowostudio.tenbin.util.occurredAtToPickerMillis
import com.gatowostudio.tenbin.util.pickerMillisToOccurredAt

// 新規種別で選べる絵文字パレット（タップだけで選べる＝子供でも使えるよう最小操作）。
private val CATEGORY_EMOJIS =
    listOf(
        "🍽️", "☕", "🍔", "🍰", "🍻", "🍣", "🍜", "🎁",
        "🚕", "🚆", "🛒", "🎮", "🎬", "🎟️", "📚", "💴",
        "🏠", "✈️",
    )

/** 種別チップの表示文字。絵文字と名前を並べる（どちらか欠けてもよい）。 */
fun categoryLabel(
    emoji: String?,
    name: String?,
): String = listOfNotNull(emoji?.takeIf { it.isNotBlank() }, name?.takeIf { it.isNotBlank() }).joinToString(" ")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
    onBack: () -> Unit,
    viewModel: AddEditTransactionViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val usedCategories by viewModel.usedCategories.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.isEdit) "取引を編集" else "取引を記録") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.save(onBack) },
                        enabled = viewModel.canSave(form),
                    ) { Text("保存") }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(16.dp)
                    .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = form.amountText,
                onValueChange = viewModel::onAmountChange,
                label = { Text("金額（円）") },
                prefix = { Text("¥") },
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("どちらが払った？")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = form.payer == Payer.SELF,
                    onClick = { viewModel.onPayerChange(Payer.SELF) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("自分が払った") }
                SegmentedButton(
                    selected = form.payer == Payer.OTHER,
                    onClick = { viewModel.onPayerChange(Payer.OTHER) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text("相手が払った") }
            }

            CategorySection(
                selectedEmoji = form.categoryEmoji,
                selectedName = form.categoryName,
                used = usedCategories,
                onSet = viewModel::onCategorySet,
                onClear = viewModel::onCategoryClear,
            )

            OutlinedTextField(
                value = formatDate(form.dateMillis),
                onValueChange = {},
                readOnly = true,
                label = { Text("日付") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    TextButton(onClick = { showDatePicker = true }) { Text("変更") }
                },
            )

            OutlinedTextField(
                value = form.memo,
                onValueChange = viewModel::onMemoChange,
                label = { Text("メモ（任意）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDatePicker) {
        val pickerState =
            rememberDatePickerState(
                initialSelectedDateMillis = occurredAtToPickerMillis(form.dateMillis),
            )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        viewModel.onDateChange(pickerMillisToOccurredAt(it))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("キャンセル") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/**
 * 種別（任意）。過去に使った種別をチップで並べ**タップ1つで選択**、再タップで解除。
 * 「＋ 新規」で絵文字パレット＋名前を入れて追加（保存すると次回からチップに出る）。
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CategorySection(
    selectedEmoji: String?,
    selectedName: String?,
    used: List<TxCategory>,
    onSet: (String?, String?) -> Unit,
    onClear: () -> Unit,
) {
    var showNew by rememberSaveable { mutableStateOf(false) }
    var newEmoji by rememberSaveable { mutableStateOf("") } // "" = 未選択
    var newName by rememberSaveable { mutableStateOf("") }

    val hasSelection = selectedEmoji != null || selectedName != null
    // 選択中の種別が一覧に無い（新規追加直後など）場合は先頭に出して選択状態が見えるようにする。
    val chips =
        if (hasSelection && used.none { it.emoji == selectedEmoji && it.name == selectedName }) {
            listOf(TxCategory(selectedEmoji, selectedName)) + used
        } else {
            used
        }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("種別（任意）")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            chips.forEach { c ->
                val selected = c.emoji == selectedEmoji && c.name == selectedName
                FilterChip(
                    selected = selected,
                    onClick = { if (selected) onClear() else onSet(c.emoji, c.name) },
                    label = { Text(categoryLabel(c.emoji, c.name)) },
                )
            }
            AssistChip(
                onClick = { showNew = !showNew },
                label = { Text("＋ 新規") },
            )
        }

        if (showNew) {
            Text("アイコンを選ぶ", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CATEGORY_EMOJIS.forEach { e ->
                    FilterChip(
                        selected = newEmoji == e,
                        onClick = { newEmoji = if (newEmoji == e) "" else e },
                        label = { Text(e) },
                    )
                }
            }
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("名前（任意）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    showNew = false
                    newEmoji = ""
                    newName = ""
                }) { Text("キャンセル") }
                Button(
                    onClick = {
                        onSet(newEmoji.ifBlank { null }, newName.ifBlank { null })
                        showNew = false
                        newEmoji = ""
                        newName = ""
                    },
                    enabled = newEmoji.isNotBlank() || newName.isNotBlank(),
                ) { Text("追加") }
            }
        }
    }
}
