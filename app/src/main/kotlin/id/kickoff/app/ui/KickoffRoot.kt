package id.kickoff.app.ui

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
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
import id.kickoff.app.ui.components.LocalLeagues
import id.kickoff.app.ui.components.LocalMatchClick
import id.kickoff.app.ui.components.MatchActionsDialog
import id.kickoff.app.ui.favorites.FavoritesScreen
import id.kickoff.app.ui.live.LiveScreen
import id.kickoff.app.ui.schedule.ScheduleScreen
import id.kickoff.app.ui.search.SearchScreen
import id.kickoff.app.ui.settings.SettingsScreen
import id.kickoff.app.ui.standings.StandingsScreen
import id.kickoff.app.ui.team.TeamScreen
import id.kickoff.app.update.UpdateDialog
import id.kickoff.app.update.UpdateViewModel

const val ROUTE_SETTINGS = "settings"
const val ROUTE_SEARCH = "search"
const val ROUTE_TEAM = "team/{name}"

enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Schedule("schedule", "Jadwal", Icons.Rounded.DateRange),
    Live("live", "Live", Icons.Rounded.PlayArrow),
    Standings("standings", "Klasemen", Icons.AutoMirrored.Rounded.List),
    Favorites("favorites", "Favorit", Icons.Rounded.Favorite),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KickoffRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTab = Tab.entries.any { it.route == route }
    val main: MainViewModel = hiltViewModel()
    val updater: UpdateViewModel = hiltViewModel()
    val updateState by updater.state.collectAsStateWithLifecycle()
    val settings by main.settings.collectAsStateWithLifecycle()
    val leagues by main.leagues.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<Match?>(null) }
    val openTeam: (String) -> Unit = { nav.navigate("team/${Uri.encode(it)}") }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    val plainTitle = when (route) {
        ROUTE_SETTINGS -> "Pengaturan"
        ROUTE_SEARCH -> "Cari"
        ROUTE_TEAM -> "Detail tim"
        else -> null
    }

    CompositionLocalProvider(
        LocalMatchClick provides { match -> selected = match },
        LocalLeagues provides leagues,
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    title = {
                        if (plainTitle != null) {
                            Text(plainTitle, style = MaterialTheme.typography.titleLarge)
                        } else {
                            Text(
                                buildAnnotatedString {
                                    append("Kick")
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("off") }
                                },
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }
                    },
                    navigationIcon = {
                        if (!isTab) {
                            IconButton(onClick = { nav.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                            }
                        }
                    },
                    actions = {
                        if (isTab) {
                            IconButton(onClick = { nav.navigate(ROUTE_SETTINGS) }) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
            bottomBar = {
                if (isTab) {
                    val colors = MaterialTheme.colorScheme
                    Row(
                        Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f).height(64.dp),
                            shape = CircleShape,
                            color = colors.inverseSurface,
                        ) {
                            Row(
                                Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Tab.entries.forEach { tab ->
                                    val sel = backStack?.destination?.hierarchy?.any { it.route == tab.route } == true
                                    val bg by animateColorAsState(
                                        if (sel) colors.inversePrimary else Color.Transparent,
                                        label = "tabBg",
                                    )
                                    Box(
                                        Modifier
                                            .width(if (sel) 64.dp else 48.dp)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(bg)
                                            .clickable(role = Role.Tab) {
                                                nav.navigate(tab.route) {
                                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (sel) colors.inverseSurface else colors.inverseOnSurface,
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            onClick = { nav.navigate(ROUTE_SEARCH) },
                            modifier = Modifier.size(64.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = colors.primary,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = "Cari",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = Tab.Schedule.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)) },
                exitTransition = { fadeOut(tween(120)) },
                popEnterTransition = { fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)) },
                popExitTransition = { fadeOut(tween(140)) + scaleOut(targetScale = 0.94f, animationSpec = tween(140)) },
            ) {
                composable(Tab.Schedule.route) { ScheduleScreen(padding) }
                composable(Tab.Live.route) { LiveScreen(padding) }
                composable(Tab.Standings.route) { StandingsScreen(padding, onOpenTeam = openTeam) }
                composable(Tab.Favorites.route) { FavoritesScreen(padding) }
                composable(ROUTE_SETTINGS) { SettingsScreen(padding) }
                composable(ROUTE_SEARCH) { SearchScreen(padding, onOpenTeam = openTeam) }
                composable(
                    ROUTE_TEAM,
                    arguments = listOf(navArgument("name") { type = NavType.StringType }),
                ) { TeamScreen(padding) }
            }
        }

        UpdateDialog(
            state = updateState,
            onUpdate = updater::install,
            onDismiss = updater::dismiss,
        )

        selected?.let { match ->
            MatchActionsDialog(
                match = match,
                zone = settings.zone.toZoneId(),
                use24h = settings.use24h,
                onDismiss = { selected = null },
                onOpenTeam = { team ->
                    selected = null
                    openTeam(team)
                },
            )
        }
    }
}
