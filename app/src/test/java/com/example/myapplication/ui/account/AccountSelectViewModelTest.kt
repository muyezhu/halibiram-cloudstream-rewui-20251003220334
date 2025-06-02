package com.example.myapplication.ui.account

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@ExperimentalCoroutinesApi
class AccountSelectViewModelTest {

    private lateinit var viewModel: AccountSelectViewModel
    private val testDispatcher = UnconfinedTestDispatcher() // StandardTestDispatcher() can also be used

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher) // Set main dispatcher for ViewModel
        viewModel = AccountSelectViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain() // Reset main dispatcher
    }

    @Test
    fun `initial accounts are loaded`() = runTest {
        val accounts = viewModel.accounts.first()
        assertFalse("Accounts list should not be empty initially", accounts.isEmpty())
        // Check for specific placeholder items if necessary
        assertTrue("Should contain 'User Alpha'", accounts.any { it.displayName == "User Alpha" })
        assertTrue("Should contain 'Add New Account'", accounts.any { it.displayName == "Add New Account" })
    }

    @Test
    fun `selectAccount updates selectedAccountId`() = runTest {
        val testAccountId = "1" // Assuming "User Alpha"
        viewModel.selectAccount(testAccountId)
        val selectedId = viewModel.selectedAccountId.first()
        assertEquals("Selected account ID should be updated", testAccountId, selectedId)
    }

    @Test
    fun `selectAccount with add new account ID does not set it as selected an actual account`() = runTest {
        // This test assumes that selecting "Add New Account" triggers a different flow
        // and doesn't necessarily mean it becomes the "selected" account in the same way.
        // The ViewModel's selectAccount currently just updates _selectedAccountId.
        // A more robust implementation might have a separate event/state for "add new account".
        val addNewAccountId = "3" // Placeholder ID for "Add New Account"
        viewModel.selectAccount(addNewAccountId)
        val selectedId = viewModel.selectedAccountId.first() // It will be "3" based on current logic
        assertEquals(addNewAccountId, selectedId)
        // Further tests could check for a specific event/navigation trigger if that was implemented.
    }
}
