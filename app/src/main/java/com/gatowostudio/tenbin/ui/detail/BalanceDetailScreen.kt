package com.gatowostudio.tenbin.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gatowostudio.tenbin.data.BarStyle
import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.Transaction
import com.gatowostudio.tenbin.domain.balanceToState
import com.gatowostudio.tenbin.ui.AppViewModelProvider
import com.gatowostudio.tenbin.ui.balanceColor
import com.gatowostudio.tenbin.ui.balanceLabel
import com.gatowostudio.tenbin.ui.components.AdBannerPlaceholder
import com.gatowostudio.tenbin.ui.components.BalanceScale
import com.gatowostudio.tenbin.ui.components.OpposingBar
import com.gatowostudio.tenbin.ui.components.TugOfWarBar
import com.gatowostudio.tenbin.util.formatDate
import com.gatowostudio.tenbin.util.formatYen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceDetailScreen(
    onBack: () -> Unit,
    onAddTransaction: (personId: Long) -> Unit,
    onEditTransaction: (personId: Long, transactionId: Long) -> Unit,
    onEditPerson: (personId: Long) -> Unit,
    viewModel: BalanceDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val person = state.person
    var menuExpanded by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(person?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                    }
                },
                actions = {
                    if (person != null) {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "メニュー")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            BarStyleItem("バー: 綱引き", BarStyle.TUG, state.barStyle) {
                                viewModel.setBarStyle(it)
                                menuExpanded = false
                            }
                            BarStyleItem("バー: 対向2本", BarStyle.OPPOSING, state.barStyle) {
                                viewModel.setBarStyle(it)
                                menuExpanded = false
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("相手を編集") },
                                onClick = {
                                    menuExpanded = false
                                    onEditPerson(person.id)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("アーカイブ") },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.archivePerson(onBack)
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (person != null) {
                FloatingActionButton(onClick = { onAddTransaction(person.id) }) {
                    Icon(Icons.Default.Add, contentDescription = "取引を追加")
                }
            }
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            val otherName = person?.name ?: "相手"
            BalanceScale(
                balance = state.balance,
                selfLabel = "自分",
                otherLabel = otherName,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
            )
            Text(
                text = balanceLabel(state.balance, otherName),
                style = MaterialTheme.typography.headlineSmall,
                color = balanceColor(balanceToState(state.balance)),
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            when (state.barStyle) {
                BarStyle.OPPOSING ->
                    OpposingBar(
                        selfTotalYen = state.selfTotalYen,
                        otherTotalYen = state.otherTotalYen,
                        selfLabel = "自分",
                        otherLabel = otherName,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                    )
                BarStyle.TUG ->
                    TugOfWarBar(
                        selfTotalYen = state.selfTotalYen,
                        otherTotalYen = state.otherTotalYen,
                        selfLabel = "自分",
                        otherLabel = otherName,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                    )
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider()

            if (state.transactions.isEmpty()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "まだ取引がありません。\n右下の＋から記録してください。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                ) {
                    items(state.transactions, key = { it.id }) { t ->
                        val payerText =
                            when (t.payer) {
                                Payer.SELF -> "自分が支払い"
                                Payer.OTHER -> "相手が支払い"
                            }
                        val emoji = t.categoryEmoji?.takeIf { it.isNotBlank() }
                        // サブタイトル＝種別名＋メモ（あるものだけを「・」で連結）
                        val subtitle =
                            listOfNotNull(t.categoryName?.takeIf { it.isNotBlank() }, t.memo)
                                .joinToString(" ・ ")
                        ListItem(
                            leadingContent =
                                emoji?.let {
                                    {
                                        Text(
                                            it,
                                            style = MaterialTheme.typography.titleLarge,
                                            modifier =
                                                Modifier.semantics {
                                                    contentDescription = t.categoryName ?: "種別"
                                                },
                                        )
                                    }
                                },
                            overlineContent = { Text(formatDate(t.occurredAt)) },
                            headlineContent = { Text("$payerText ${formatYen(t.amountYen)}") },
                            supportingContent =
                                subtitle.takeIf { it.isNotBlank() }?.let {
                                    { Text(it) }
                                },
                            trailingContent = {
                                IconButton(onClick = { pendingDelete = t }) {
                                    Icon(Icons.Default.Delete, contentDescription = "削除")
                                }
                            },
                            modifier = Modifier.clickable { onEditTransaction(t.personId, t.id) },
                        )
                        HorizontalDivider()
                    }
                }
            }

            AdBannerPlaceholder()
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("取引を削除") },
            text = {
                Text("${formatDate(target.occurredAt)} の ${formatYen(target.amountYen)} を削除しますか？")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTransaction(target)
                    pendingDelete = null
                }) { Text("削除") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("キャンセル") }
            },
        )
    }
}

/** バー表示スタイルの選択項目。現在の選択にチェックを付ける。 */
@Composable
private fun BarStyleItem(
    label: String,
    style: BarStyle,
    current: BarStyle,
    onSelect: (BarStyle) -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = {
            if (style == current) {
                Icon(Icons.Default.Check, contentDescription = "選択中")
            }
        },
        onClick = { onSelect(style) },
    )
}
