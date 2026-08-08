package com.forge.gym.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.forge.gym.ui.components.AppBackdrop
import com.forge.gym.ui.screens.AddMemberSheet
import com.forge.gym.ui.screens.AddPaymentSheet
import com.forge.gym.ui.screens.AttendanceScreen
import com.forge.gym.ui.screens.HomeScreen
import com.forge.gym.ui.screens.LoginScreen
import com.forge.gym.ui.screens.MemberPortalScreen
import com.forge.gym.ui.screens.MembersScreen
import com.forge.gym.ui.screens.MoreScreen
import com.forge.gym.ui.screens.PaymentsScreen
import com.forge.gym.ui.screens.RevenueScreen
import kotlinx.coroutines.launch

private enum class MainDestination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Rounded.Home),
    Members("members", "Members", Icons.Rounded.People),
    Payments("payments", "Payments", Icons.Rounded.Payments),
    Revenue("revenue", "Revenue", Icons.Rounded.BarChart),
    More("more", "More", Icons.Rounded.MoreHoriz),
}

private enum class EntrySheet { Member, Payment }

@Composable
fun ForgeGymApp(state: GymUiState, viewModel: GymViewModel) {
    val auth by viewModel.authState.collectAsStateWithLifecycle()
    AnimatedContent(
        targetState = auth.role,
        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
        label = "auth-shell",
    ) { role ->
        when (role) {
            AppRole.Owner -> MainShell(state, viewModel, viewModel::logout)
            AppRole.Member -> {
                val member = state.members.firstOrNull { it.remoteId != null } ?: state.members.firstOrNull() ?: com.forge.gym.data.local.MemberEntity(
                    id = -1,
                    name = "Gym member",
                    age = 24,
                    phone = "",
                    planName = "Monthly",
                )
                MemberPortalScreen(
                    member = member,
                    sessions = state.attendanceSessions,
                    onCheckIn = { viewModel.checkIn(member) },
                    onCheckOut = viewModel::checkOut,
                    onLogout = viewModel::logout,
                )
            }
            null -> LoginScreen(
                configured = auth.configured,
                isLoading = auth.loading,
                authError = auth.error,
                onLogin = viewModel::signIn,
                onGoogle = viewModel::signInWithGoogle,
                onPreviewOwner = { viewModel.preview(AppRole.Owner) },
                onPreviewMember = { viewModel.preview(AppRole.Member) },
            )
        }
    }
}

@Composable
private fun MainShell(state: GymUiState, viewModel: GymViewModel, onLogout: () -> Unit) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route ?: MainDestination.Home.route
    var sheet by remember { mutableStateOf<EntrySheet?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    AppBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = .94f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    shadowElevation = 8.dp,
                ) {
                    NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
                        MainDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(destination.icon, destination.label) },
                                label = { Text(destination.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = .12f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == MainDestination.Members.route) {
                    FloatingActionButton(
                        onClick = { sheet = EntrySheet.Member },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ) { Icon(Icons.Rounded.Add, "Add member") }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = MainDestination.Home.route,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                enterTransition = { fadeIn(tween(210)) },
                exitTransition = { fadeOut(tween(120)) },
                popEnterTransition = { fadeIn(tween(210)) },
                popExitTransition = { fadeOut(tween(120)) },
            ) {
                composable(MainDestination.Home.route) {
                    HomeScreen(state, Modifier.fillMaxSize(), { sheet = EntrySheet.Member }, { sheet = EntrySheet.Payment })
                }
                composable(MainDestination.Members.route) { MembersScreen(state.members, Modifier.fillMaxSize()) }
                composable(MainDestination.Payments.route) { PaymentsScreen(state.payments, Modifier.fillMaxSize()) }
                composable(MainDestination.Revenue.route) { RevenueScreen(state, Modifier.fillMaxSize()) }
                composable(MainDestination.More.route) {
                    MoreScreen(
                        settings = state.settings,
                        members = state.members,
                        payments = state.payments,
                        modifier = Modifier.fillMaxSize(),
                        onSaveReminder = viewModel::saveReminder,
                        onSavePlans = viewModel::savePlans,
                        onDarkMode = viewModel::setDarkMode,
                        onAttendance = { navController.navigate("attendance") },
                        onLogout = onLogout,
                    )
                }
                composable("attendance") {
                    AttendanceScreen(
                        sessions = state.attendanceSessions,
                        modifier = Modifier.fillMaxSize(),
                        onBack = { navController.popBackStack() },
                        onUpdate = viewModel::ownerUpdateAttendance,
                    )
                }
            }
        }
    }

    when (sheet) {
        EntrySheet.Member -> AddMemberSheet(
            onDismiss = { sheet = null },
            onSave = { name, age, phone, plan ->
                viewModel.addMember(name, age, phone, plan)
                scope.launch { snackbar.showSnackbar("$name added") }
            },
        )
        EntrySheet.Payment -> AddPaymentSheet(
            members = state.members,
            onDismiss = { sheet = null },
            onSave = { member, amount, medium ->
                viewModel.addPayment(member, amount, medium)
                scope.launch { snackbar.showSnackbar("Payment recorded") }
            },
        )
        null -> Unit
    }
}
