package com.example.shalatku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.shalatku.navigation.Home
import com.example.shalatku.navigation.PrayerDetail
import com.example.shalatku.ui.screen.HomeScreen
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
fun TrackerTabWithDetail(
    viewModel: SalatKuViewModel,
    uiState: SalatKuUiState,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Home,
        modifier = modifier
    ) {
        composable<Home> {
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
        composable<PrayerDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<PrayerDetail>()
            PrayerDetailScreen(
                prayer = getPrayerByName(uiState, route.name),
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun ShalatkuApp(
    viewModel: SalatKuViewModel = viewModel()
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var selected by rememberSaveable {
        mutableIntStateOf(0)
    }

    Scaffold(

        bottomBar = {

            NavigationBar {

                NavigationBarItem(
                    selected = selected == 0,
                    onClick = { selected = 0 },
                    icon = {
                        Icon(Icons.Default.Home, null)
                    },
                    label = {
                        Text("Home")
                    }
                )

                NavigationBarItem(
                    selected = selected == 1,
                    onClick = { selected = 1 },
                    icon = {
                        Icon(Icons.Default.CheckCircle, null)
                    },
                    label = {
                        Text("Tracker")
                    }
                )

                NavigationBarItem(
                    selected = selected == 2,
                    onClick = { selected = 2 },
                    icon = {
                        Icon(Icons.Default.Add, null)
                    },
                    label = {
                        Text("Tasbih")
                    }
                )
            }
        }

    ) { innerPadding ->

        val contentModifier = Modifier.padding(innerPadding)

        when (selected) {

            0 -> HomeScreen(
                prayers = uiState.prayers,
                selectedDay = uiState.selectedDay,
                onSelectDay = viewModel::selectDay,
                prayerTimes = uiState.prayerTimes,
                onRefreshPrayerTimes = viewModel::loadPrayerTimes,
                modifier = contentModifier
            )

            1 -> TrackerTabWithDetail(
                viewModel = viewModel,
                uiState = uiState,
                modifier = contentModifier
            )

            2 -> TasbihScreen(
                count = uiState.tasbihCount,
                rounds = uiState.completedRounds,
                roundSize = uiState.roundSize,
                onIncrement = viewModel::incrementTasbih,
                onReset = viewModel::resetTasbih,
                onSelectRoundSize = viewModel::setRoundSize,
                modifier = contentModifier
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewApp() {
    ShalatkuTheme {
        ShalatkuApp()
    }
}