package com.tertiaryinfotech.aiexams.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tertiaryinfotech.aiexams.ui.screens.AccountScreen
import com.tertiaryinfotech.aiexams.ui.screens.AuthScreen
import com.tertiaryinfotech.aiexams.ui.screens.ExamRunnerScreen
import com.tertiaryinfotech.aiexams.ui.screens.HistoryScreen
import com.tertiaryinfotech.aiexams.ui.screens.MyExamsScreen
import com.tertiaryinfotech.aiexams.ui.screens.ResultsScreen
import com.tertiaryinfotech.aiexams.ui.theme.BrandPrimary

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Exams("exams", "My Exams", Icons.Filled.Checklist),
    History("history", "History", Icons.AutoMirrored.Filled.ShowChart),
    Account("account", "Account", Icons.Filled.AccountCircle),
}

/** Signed out → sign-in screen. Signed in → three tabs plus the full-screen runner and score report. */
@Composable
fun AppRoot(session: SessionViewModel) {
    if (session.token == null) {
        AuthScreen(session)
        return
    }

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = Tab.entries.any { it.route == route }

    fun openAttempt(id: String) = nav.navigate("runner/$id") { launchSingleTop = true }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = Color.White) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandPrimary, selectedTextColor = BrandPrimary,
                                indicatorColor = BrandPrimary.copy(alpha = 0.12f),
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.Exams.route, modifier = Modifier.fillMaxSize().padding(padding)) {
            composable(Tab.Exams.route) { MyExamsScreen(session, openAttempt = ::openAttempt) }
            composable(Tab.History.route) {
                HistoryScreen(session, openResults = { nav.navigate("results/$it") }, openAttempt = ::openAttempt)
            }
            composable(Tab.Account.route) { AccountScreen(session) }
            composable("runner/{attemptId}") { entry ->
                val id = entry.arguments?.getString("attemptId").orEmpty()
                ExamRunnerScreen(
                    session, id,
                    onExit = { nav.popBackStack() },
                    onSubmitted = { done ->
                        nav.navigate("results/$done") { popUpTo("runner/{attemptId}") { inclusive = true } }
                    },
                )
            }
            composable("results/{attemptId}") { entry ->
                val id = entry.arguments?.getString("attemptId").orEmpty()
                ResultsScreen(
                    session, id,
                    onBack = { nav.popBackStack() },
                    onRetake = { next ->
                        nav.navigate("runner/$next") { popUpTo("results/{attemptId}") { inclusive = true } }
                    },
                )
            }
        }
    }
}
