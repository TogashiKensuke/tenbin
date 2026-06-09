package com.gatowostudio.tenbin.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gatowostudio.tenbin.ui.archived.ArchivedPersonsScreen
import com.gatowostudio.tenbin.ui.detail.BalanceDetailScreen
import com.gatowostudio.tenbin.ui.home.HomeScreen
import com.gatowostudio.tenbin.ui.person.AddEditPersonScreen
import com.gatowostudio.tenbin.ui.transaction.AddEditTransactionScreen

@Composable
fun TenbinNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onPersonClick = { personId -> navController.navigate(Routes.detail(personId)) },
                onAddPerson = { navController.navigate(Routes.personEdit()) },
                onShowArchived = { navController.navigate(Routes.ARCHIVED) },
            )
        }

        composable(Routes.ARCHIVED) {
            ArchivedPersonsScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.DETAIL,
            arguments =
                listOf(
                    navArgument(Routes.ARG_PERSON_ID) { type = NavType.LongType },
                ),
        ) {
            BalanceDetailScreen(
                onBack = { navController.popBackStack() },
                onAddTransaction = { personId ->
                    navController.navigate(Routes.transactionEdit(personId))
                },
                onEditTransaction = { personId, transactionId ->
                    navController.navigate(Routes.transactionEdit(personId, transactionId))
                },
                onEditPerson = { personId -> navController.navigate(Routes.personEdit(personId)) },
            )
        }

        composable(
            route = Routes.PERSON_EDIT,
            arguments =
                listOf(
                    navArgument(Routes.ARG_PERSON_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NEW_ID
                    },
                ),
        ) {
            AddEditPersonScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.TRANSACTION_EDIT,
            arguments =
                listOf(
                    navArgument(Routes.ARG_PERSON_ID) { type = NavType.LongType },
                    navArgument(Routes.ARG_TRANSACTION_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NEW_ID
                    },
                ),
        ) {
            AddEditTransactionScreen(onBack = { navController.popBackStack() })
        }
    }
}
