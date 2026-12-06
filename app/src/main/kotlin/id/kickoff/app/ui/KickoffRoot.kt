package id.kickoff.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.kickoff.app.ui.favorites.FavoritesScreen
import id.kickoff.app.ui.live.LiveScreen
import id.kickoff.app.ui.schedule.ScheduleScreen
import id.kickoff.app.ui.settings.SettingsScreen
import id.kickoff.app.ui.standings.StandingsScreen

const val ROUTE_SETTINGS = "settings"

enum class Tab(val route: String, val label: String, val glyph: String) {
    Schedule("schedule", "Jadwal", "📅"),
    Live("live", "Live", "🔴"),
    Standings("standings", "Klasemen", "🏆"),
    Favorites("favorites", "Favorit", "★"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KickoffRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val inSettings = backStack?.destination?.route == ROUTE_SETTINGS

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (inSettings) "Pengaturan" else "Kickoff", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (inSettings) {
                        IconButton(onClick = { nav.popBackStack() }) { Text("←", fontSize = 22.sp) }
                    }
                },
                actions = {
                    if (!inSettings) {
                        IconButton(onClick = { nav.navigate(ROUTE_SETTINGS) }) { Text("⚙", fontSize = 22.sp) }
                    }
                },
            )
        },
        bottomBar = {
            if (!inSettings) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = backStack?.destination?.hierarchy?.any { it.route == tab.route } == true,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Text(tab.glyph, fontSize = 20.sp) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.Schedule.route, modifier = Modifier.padding(0.dp)) {
            composable(Tab.Schedule.route) { ScheduleScreen(padding) }
            composable(Tab.Live.route) { LiveScreen(padding) }
            composable(Tab.Standings.route) { StandingsScreen(padding) }
            composable(Tab.Favorites.route) { FavoritesScreen(padding) }
            composable(ROUTE_SETTINGS) { SettingsScreen(padding) }
        }
    }
}
