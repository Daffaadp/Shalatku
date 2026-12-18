package com.example.shalatku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.shalatku.data.DatabaseProvider
import com.example.shalatku.data.LocationProvider
import com.example.shalatku.data.SalatKuSettingsRepository
import com.example.shalatku.navigation.Home
import com.example.shalatku.navigation.LogRoute
import com.example.shalatku.navigation.PrayerDetail
import com.example.shalatku.navigation.Tasbih
import com.example.shalatku.navigation.Tracker
import com.example.shalatku.ui.screen.HomeScreen
import com.example.shalatku.ui.screen.LogScreen
import com.example.shalatku.ui.screen.PrayerDetailScreen
import com.example.shalatku.ui.screen.TasbihScreen
import com.example.shalatku.ui.screen.TrackerScreen
import com.example.shalatku.ui.theme.ShalatkuTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ShalatkuTheme {
                ShalatkuApp()
            }
        }
    }
}

fun getPrayerByName(uiState: SalatKuUiState, name: String): Prayer? {
    return uiState.prayers.find { it.name.equals(name, ignoreCase = true) }
}

@Composable
fun ShalatkuApp() {
    val context = LocalContext.current.applicationContext
    val viewModel: SalatKuViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                SalatKuViewModel(
                    dao = DatabaseProvider.getDatabase(context).prayerLogDao(),
                    settingsRepository = SalatKuSettingsRepository(context),
                    locationProvider = LocationProvider(context)
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val showBottomBar = destination?.hasRoute<PrayerDetail>() != true

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = destination?.hasRoute<Home>() == true,
                        onClick = { navController.navigateToTopLevel(Home) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") }
                    )

                    NavigationBarItem(
                        selected = destination?.hasRoute<Tracker>() == true,
                        onClick = { navController.navigateToTopLevel(Tracker) },
                        icon = { Icon(Icons.Default.CheckCircle, contentDescription = "Tracker") },
                        label = { Text("Tracker") }
                    )

                    NavigationBarItem(
                        selected = destination?.hasRoute<Tasbih>() == true,
                        onClick = { navController.navigateToTopLevel(Tasbih) },
                        icon = { Icon(Icons.Default.Add, contentDescription = "Tasbih") },
                        label = { Text("Tasbih") }
                    )

                    NavigationBarItem(
                        selected = destination?.hasRoute<LogRoute>() == true,
                        onClick = { navController.navigateToTopLevel(LogRoute) },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = "Log") },
                        label = { Text("Log") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Home,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<Home> {
                HomeScreen(
                    prayers = uiState.prayers,
                    selectedDay = uiState.selectedDay,
                    onSelectDay = viewModel::selectDay,
                    prayerTimes = uiState.prayerTimes,
                    onRefreshPrayerTimes = viewModel::loadPrayerTimes,
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    reminder = uiState.reminder,
                    qiblaDirection = uiState.qiblaDirection,
                    onLoad = { viewModel.loadPrayers(shouldFail = false) },
                    onLoadWithError = { viewModel.loadPrayers(shouldFail = true) },
                    onCancel = viewModel::cancelLoading,
                    onNextReminder = viewModel::loadNextReminder,
                    modifier = Modifier
                )
            }

            composable<Tracker> {
                TrackerScreen(
                    prayers = uiState.prayers,
                    donePrayers = uiState.donePrayers.toSet(),
                    doneCount = uiState.doneCount,
                    onToggle = viewModel::togglePrayer,
                    onClear = viewModel::clearPrayers,
                    onPrayerClick = { name -> navController.navigate(PrayerDetail(name)) },
                    modifier = Modifier
                )
            }

            composable<Tasbih> {
                TasbihScreen(
                    count = uiState.tasbihCount,
                    rounds = uiState.completedRounds,
                    roundSize = uiState.roundSize,
                    onIncrement = viewModel::incrementTasbih,
                    onReset = viewModel::resetTasbih,
                    onSelectRoundSize = viewModel::setRoundSize,
                    modifier = Modifier
                )
            }

            composable<LogRoute> {
                LogScreen(
                    modifier = Modifier
                )
            }

            composable<PrayerDetail> { backStackEntry ->
                val route = backStackEntry.toRoute<PrayerDetail>()
                PrayerDetailScreen(
                    prayer = getPrayerByName(uiState, route.name),
                    onBack = { navController.popBackStack() },
                    modifier = Modifier
                )
            }
        }
    }
}

private fun NavController.navigateToTopLevel(route: Any) {
    navigate(route) {
        popUpTo(Home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewApp() {
    ShalatkuTheme {
        ShalatkuApp()
    }
}
