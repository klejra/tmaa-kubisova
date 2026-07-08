package com.example.divido

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.divido.feature.expenses.ui.AddExpenseScreen
import com.example.divido.feature.expenses.ui.ExpenseListScreen
import com.example.divido.feature.groups.ui.AddGroupScreen
import com.example.divido.feature.groups.ui.EditGroupScreen
import com.example.divido.feature.groups.ui.GroupListScreen
import com.example.divido.feature.settings.ui.SettingsScreen

sealed class Screen(val route: String) {
    object GroupList : Screen("group_list")
    object AddGroup : Screen("add_group")
    object ExpenseList : Screen("expense_list/{groupId}") {
        fun createRoute(groupId: Long) = "expense_list/$groupId"
    }
    object AddExpense : Screen("add_expense/{groupId}") {
        fun createRoute(groupId: Long) = "add_expense/$groupId"
    }
    object EditGroup : Screen("edit_group/{groupId}") {
        fun createRoute(groupId: Long) = "edit_group/$groupId"
    }
    object EditExpense : Screen("edit_expense/{expenseId}") {
        fun createRoute(expenseId: Long) = "edit_expense/$expenseId"
    }
    object Settings : Screen("settings")
}

@Composable
fun DividoNavHost(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.GroupList.route
    ) {
        composable(Screen.GroupList.route) {
            GroupListScreen(
                onGroupClick = { groupId ->
                    navController.navigate(Screen.ExpenseList.createRoute(groupId))
                },
                onAddGroupClick = {
                    navController.navigate(Screen.AddGroup.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.AddGroup.route) {
            AddGroupScreen(
                onGroupCreated = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.ExpenseList.route,
            arguments = listOf(navArgument("groupId") { type = NavType.LongType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getLong("groupId") ?: return@composable
            ExpenseListScreen(
                groupId = groupId,
                onAddExpenseClick = {
                    navController.navigate(Screen.AddExpense.createRoute(groupId))
                },
                onEditExpenseClick = { expenseId ->
                    navController.navigate(Screen.EditExpense.createRoute(expenseId))
                },
                onEditGroupClick = {
                    navController.navigate(Screen.EditGroup.createRoute(groupId))
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.EditGroup.route,
            arguments = listOf(navArgument("groupId") { type = NavType.LongType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getLong("groupId") ?: return@composable
            EditGroupScreen(
                groupId = groupId,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.EditExpense.route,
            arguments = listOf(navArgument("expenseId") { type = NavType.LongType })
        ) { backStackEntry ->
            val expenseId = backStackEntry.arguments?.getLong("expenseId") ?: return@composable
            EditExpenseLoader(
                expenseId = expenseId,
                onDone = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.AddExpense.route,
            arguments = listOf(navArgument("groupId") { type = NavType.LongType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getLong("groupId") ?: return@composable
            AddExpenseScreen(
                groupId = groupId,
                onExpenseAdded = {
                    navController.popBackStack()
                }
            )
        }
    }
}
@Composable
private fun EditExpenseLoader(
    expenseId: Long,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as DividoApplication
    // Zisti, do ktorej skupiny vydavok patri (potrebne na zostavenie obrazovky).
    var groupId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(expenseId) {
        groupId = application.database.expenseDao().getExpenseByIdOnce(expenseId)?.groupId
    }
    groupId?.let { gid ->
        AddExpenseScreen(
            groupId = gid,
            onExpenseAdded = onDone,
            editExpenseId = expenseId
        )
    }
}
