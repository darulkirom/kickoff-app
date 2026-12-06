package id.kickoff.app.ui

import android.net.Uri
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.kickoff.app.domain.Match
import id.kickoff.app.ui.components.LocalMatchClick
import id.kickoff.app.ui.components.MatchActionsDialog
import id.kickoff.app.ui.favorites.FavoritesScreen
import id.kickoff.app.ui.live.LiveScreen
import id.kickoff.app.ui.schedule.ScheduleScreen
import id.kickoff.app.ui.search.SearchScreen
import id.kickoff.app.ui.settings.SettingsScreen
import id.kickoff.app.ui.standings.StandingsScreen
import id.kickoff.app.ui.team.TeamScreen

const val ROUTE_SETTINGS = "settings"
const val ROUTE_SEARCH = "search"
const val ROUTE_TEAM = "team/{name}"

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
    val route = backStack?.destination?.route
    val isTab = Tab.entries.any { it.route == route }
    val main: MainViewModel = hiltViewModel()
    val settings by main.settings.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<Match?>(null) }

    val title = when (route) {
        ROUTE_SETTINGS -> "Pengaturan"
        ROUTE_SEARCH -> "Cari"
        ROUTE_TEAM -> "Detail tim"
        else -> "Kickoff"
    }

    CompositionLocalProvider(LocalMatchClick provides { match -> selected = match }) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        if (!isTab) {
                            IconButton(onClick = { nav.popBackStack() }) { Text("←", fontSize = 22.sp) }
                        }
                    },
                    actions = {
                        if (isTab) {
                            IconButton(onClick = { nav.navigate(ROUTE_SEARCH) }) { Text("🔍", fontSize = 20.sp) }
                            IconButton(onClick = { nav.navigate(ROUTE_SETTINGS) }) { Text("⚙", fontSize = 22.sp) }
                        }
                    },
                )
            },
            bottomBar = {
                if (isTab) {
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
            NavHost(nav, startDestination = Tab.Schedule.route) {
                composable(Tab.Schedule.route) { ScheduleScreen(padding) }
                composable(Tab.Live.route) { LiveScreen(padding) }
                composable(Tab.Standings.route) { StandingsScreen(padding) }
                composable(Tab.Favorites.route) { FavoritesScreen(padding) }
                composable(ROUTE_SETTINGS) { SettingsScreen(padding) }
                composable(ROUTE_SEARCH) {
                    SearchScreen(padding, onOpenTeam = { nav.navigate("team/${Uri.encode(it)}") })
                }
                composable(
                    ROUTE_TEAM,
                    arguments = listOf(navArgument("name") { type = NavType.StringType }),
                ) { TeamScreen(padding) }
            }
        }

        selected?.let { match ->
            MatchActionsDialog(
                match = match,
                zone = settings.zone.toZoneId(),
                use24h = settings.use24h,
                onDismiss = { selected = null },
                onOpenTeam = { team ->
                    selected = null
                    nav.navigate("team/${Uri.encode(team)}")
                },
            )
        }
    }
}
