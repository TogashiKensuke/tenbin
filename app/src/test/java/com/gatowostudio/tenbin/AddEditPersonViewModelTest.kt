package com.gatowostudio.tenbin

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gatowostudio.tenbin.data.TenbinDatabase
import com.gatowostudio.tenbin.repository.TenbinRepository
import com.gatowostudio.tenbin.ui.Routes
import com.gatowostudio.tenbin.ui.person.AddEditPersonViewModel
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
class AddEditPersonViewModelTest {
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

    @Test
    fun blankName_cannotSave() {
        val vm = AddEditPersonViewModel(repository, SavedStateHandle())
        assertFalse(vm.canSave(vm.form.value))
        vm.onNameChange("   ")
        assertFalse(vm.canSave(vm.form.value))
        vm.onNameChange("田中")
        assertTrue(vm.canSave(vm.form.value))
    }

    @Test
    fun form_survivesRecreation_viaSavedStateHandle() {
        val handle = SavedStateHandle()
        val vm1 = AddEditPersonViewModel(repository, handle)
        vm1.onNameChange("佐藤")
        // 同じ SavedStateHandle で再生成（プロセス再生成の模擬）→ 入力が残る（#9）
        val vm2 = AddEditPersonViewModel(repository, handle)
        assertEquals("佐藤", vm2.form.value.name)
    }

    @Test
    fun newPerson_save_trimsAndInserts() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = AddEditPersonViewModel(repository, SavedStateHandle())
            vm.onNameChange("  田中  ")
            var done = false
            vm.save { done = true }
            advanceUntilIdle()
            assertTrue(done)
            val persons = repository.observeActivePersons().first()
            assertEquals(1, persons.size)
            assertEquals("田中", persons.first().name)
        }

    @Test
    fun editPerson_prefillsAndRenames() =
        runTest(mainRule.dispatcher.scheduler) {
            val id = repository.addPerson("田中", 0L)
            val handle = SavedStateHandle(mapOf(Routes.ARG_PERSON_ID to id))
            val vm = AddEditPersonViewModel(repository, handle)
            advanceUntilIdle()
            assertEquals("田中", vm.form.value.name)

            vm.onNameChange("田中太郎")
            vm.save {}
            advanceUntilIdle()

            val persons = repository.observeActivePersons().first()
            assertEquals(1, persons.size)
            assertEquals("田中太郎", persons.first().name)
        }
}
