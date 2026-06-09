package com.gatowostudio.tenbin

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gatowostudio.tenbin.data.Payer
import com.gatowostudio.tenbin.data.TenbinDatabase
import com.gatowostudio.tenbin.repository.TenbinRepository
import com.gatowostudio.tenbin.ui.Routes
import com.gatowostudio.tenbin.ui.transaction.AddEditTransactionViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AddEditTransactionViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private lateinit var db: TenbinDatabase
    private lateinit var repository: TenbinRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db =
            Room.inMemoryDatabaseBuilder(context, TenbinDatabase::class.java)
                .setQueryExecutor(mainRule.dispatcher.asExecutor())
                .setTransactionExecutor(mainRule.dispatcher.asExecutor())
                .allowMainThreadQueries()
                .build()
        repository = TenbinRepository(db.personDao(), db.transactionDao())
    }

    @After
    fun teardown() = db.close()

    private fun handleFor(
        personId: Long,
        transactionId: Long? = null,
    ): SavedStateHandle {
        val map = mutableMapOf<String, Any?>(Routes.ARG_PERSON_ID to personId)
        if (transactionId != null) map[Routes.ARG_TRANSACTION_ID] = transactionId
        return SavedStateHandle(map)
    }

    @Test
    fun amountValidation_filtersDigitsAndCaps() {
        val vm = AddEditTransactionViewModel(repository, handleFor(1L))
        assertFalse(vm.canSave(vm.form.value)) // 空

        vm.onAmountChange("12a3")
        assertEquals("123", vm.form.value.amountText) // 数字以外を除去

        vm.onAmountChange("0")
        assertFalse(vm.canSave(vm.form.value)) // 0 は不可

        vm.onAmountChange("100")
        assertTrue(vm.canSave(vm.form.value))

        vm.onAmountChange("1234567890123")
        assertEquals("123456789", vm.form.value.amountText) // 9桁上限
    }

    @Test
    fun form_survivesRecreation_viaSavedStateHandle() {
        val handle = handleFor(1L)
        val vm1 = AddEditTransactionViewModel(repository, handle)
        vm1.onAmountChange("500")
        vm1.onPayerChange(Payer.OTHER)
        vm1.onMemoChange("ランチ")
        // 同じ SavedStateHandle で再生成 → 入力途中が残る（#9）
        val vm2 = AddEditTransactionViewModel(repository, handle)
        assertEquals("500", vm2.form.value.amountText)
        assertEquals(Payer.OTHER, vm2.form.value.payer)
        assertEquals("ランチ", vm2.form.value.memo)
    }

    @Test
    fun newTransaction_save_inserts() =
        runTest(mainRule.dispatcher.scheduler) {
            val personId = repository.addPerson("田中", 0L)
            val vm = AddEditTransactionViewModel(repository, handleFor(personId))
            vm.onAmountChange("1500")
            vm.onPayerChange(Payer.SELF)
            vm.save {}
            advanceUntilIdle()

            val txs = repository.observeTransactions(personId).first()
            assertEquals(1, txs.size)
            assertEquals(1500L, txs.first().amountYen)
            assertEquals(Payer.SELF, txs.first().payer)
        }

    @Test
    fun editTransaction_prefills_andUpdatePreservesCreatedAt() =
        runTest(mainRule.dispatcher.scheduler) {
            val personId = repository.addPerson("田中", 0L)
            val txId = repository.addTransaction(personId, Payer.SELF, 1000L, 0L, "old", categoryEmoji = null, categoryName = null, now = 12345L)
            val vm = AddEditTransactionViewModel(repository, handleFor(personId, txId))
            advanceUntilIdle() // init プリフィル
            assertEquals("1000", vm.form.value.amountText)
            assertEquals("old", vm.form.value.memo)

            vm.onAmountChange("2000")
            vm.save {}
            advanceUntilIdle()

            val tx = repository.observeTransaction(txId).first()!!
            assertEquals(2000L, tx.amountYen)
            assertEquals(12345L, tx.createdAt) // createdAt は不変（編集で更新しない）
            assertEquals(1, repository.observeTransactions(personId).first().size) // 新規でなく更新
        }

    @Test
    fun category_set_trimsBlankToNull_andClear() {
        val vm = AddEditTransactionViewModel(repository, handleFor(1L))
        vm.onCategorySet("☕", "  カフェ  ")
        assertEquals("☕", vm.form.value.categoryEmoji)
        assertEquals("カフェ", vm.form.value.categoryName) // 前後空白は trim

        vm.onCategorySet("  ", "") // 空文字は null 化
        assertEquals(null, vm.form.value.categoryEmoji)
        assertEquals(null, vm.form.value.categoryName)

        vm.onCategorySet("🍽️", "ランチ")
        vm.onCategoryClear()
        assertEquals(null, vm.form.value.categoryEmoji)
        assertEquals(null, vm.form.value.categoryName)
    }

    @Test
    fun newTransaction_savesCategory() =
        runTest(mainRule.dispatcher.scheduler) {
            val personId = repository.addPerson("田中", 0L)
            val vm = AddEditTransactionViewModel(repository, handleFor(personId))
            vm.onAmountChange("800")
            vm.onCategorySet("☕", "カフェ")
            vm.save {}
            advanceUntilIdle()

            val tx = repository.observeTransactions(personId).first().first()
            assertEquals("☕", tx.categoryEmoji)
            assertEquals("カフェ", tx.categoryName)
        }

    @Test
    fun editTransaction_prefillsCategory() =
        runTest(mainRule.dispatcher.scheduler) {
            val personId = repository.addPerson("田中", 0L)
            val txId = repository.addTransaction(personId, Payer.SELF, 500L, 0L, null, categoryEmoji = "🍽️", categoryName = "ランチ", now = 1L)
            val vm = AddEditTransactionViewModel(repository, handleFor(personId, txId))
            advanceUntilIdle()

            assertEquals("🍽️", vm.form.value.categoryEmoji)
            assertEquals("ランチ", vm.form.value.categoryName)
        }
}
