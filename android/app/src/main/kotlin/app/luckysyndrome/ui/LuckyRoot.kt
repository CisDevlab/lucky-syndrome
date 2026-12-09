package app.luckysyndrome.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.luckysyndrome.AppContainer
import app.luckysyndrome.R
import app.luckysyndrome.ui.event.EventScreen
import app.luckysyndrome.ui.home.HomeScreen
import app.luckysyndrome.ui.log.LogScreen
import app.luckysyndrome.ui.onboarding.OnboardingScreen
import app.luckysyndrome.ui.patrons.PatronsScreen
import app.luckysyndrome.ui.settings.SettingsScreen
import app.luckysyndrome.ui.theme.LocalTheme
import app.luckysyndrome.ui.theme.LuckyTheme
import app.luckysyndrome.ui.theme.Themes
import app.luckysyndrome.ui.treasury.TreasuryScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object TreasuryRoute
@Serializable data object PatronsRoute
@Serializable data object LogRoute
@Serializable data object SettingsRoute
@Serializable data class EventRoute(val occurrenceId: String, val ceremony: Boolean)

private data class Tab(val route: Any, val label: String, val icon: Int)

private val tabs = listOf(
    Tab(HomeRoute, "สวรรค์", R.drawable.ic_heavenly_gate),
    Tab(TreasuryRoute, "ท้องพระคลัง", R.drawable.ic_treasure_chest),
    Tab(PatronsRoute, "ผู้คุ้มครอง", R.drawable.ic_divine_eye),
    Tab(LogRoute, "พงศาวดาร", R.drawable.ic_scroll),
)

@Composable
fun LuckyRoot(container: AppContainer, pending: MutableStateFlow<PendingDestination?>) {
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val s = settings
    if (s == null) {
        Box(Modifier.fillMaxSize().background(Color(0xFF100D0A)))
        return
    }
    LuckyTheme(Themes.of(s.theme), s.motion) {
        if (!s.onboarded) OnboardingScreen(container) else MainNav(container, pending)
    }
}

@Composable
private fun MainNav(container: AppContainer, pending: MutableStateFlow<PendingDestination?>) {
    val nav = rememberNavController()
    val destination by pending.collectAsStateWithLifecycle()
    val unread by container.database.fortuneDao().observeUnreadCount().collectAsStateWithLifecycle(initialValue = 0)
    LaunchedEffect(destination) {
        when (val d = destination) {
            is PendingDestination.Event -> nav.navigate(EventRoute(d.occurrenceId, ceremony = true)) { launchSingleTop = true }
            PendingDestination.Log -> nav.navigateTab(LogRoute)
            null -> return@LaunchedEffect
        }
        pending.value = null
    }

    val openEvent: (String, Boolean) -> Unit = { id, ceremony -> nav.navigate(EventRoute(id, ceremony)) { launchSingleTop = true } }
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val showBar = tabs.any { tab -> current?.hasRoute(tab.route::class) == true }
    val p = LocalTheme.current.palette

    Scaffold(
        containerColor = p.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBar) {
                Column {
                    HorizontalDivider(color = p.line)
                    NavigationBar(containerColor = p.background, tonalElevation = 0.dp) {
                        tabs.forEach { tab ->
                            val selected = current?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { nav.navigateTab(tab.route) },
                                icon = {
                                    BadgedBox(badge = {
                                        if (tab.route == LogRoute && unread > 0) Badge { Text(if (unread > 99) "99+" else "$unread") }
                                    }) {
                                        Image(
                                            painterResource(tab.icon),
                                            contentDescription = null,
                                            modifier = Modifier.size(26.dp).alpha(if (selected) 1f else 0.55f),
                                        )
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedTextColor = p.accent,
                                    unselectedTextColor = p.muted,
                                    indicatorColor = p.accent.copy(alpha = 0.12f),
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = HomeRoute, modifier = Modifier.fillMaxWidth().padding(padding)) {
            composable<HomeRoute> {
                HomeScreen(
                    container = container,
                    onOpenEvent = openEvent,
                    onOpenLog = { nav.navigateTab(LogRoute) },
                    onOpenSettings = { nav.navigate(SettingsRoute) { launchSingleTop = true } },
                )
            }
            composable<TreasuryRoute> { TreasuryScreen(container, onOpenEvent = { openEvent(it, false) }) }
            composable<PatronsRoute> { PatronsScreen(container) }
            composable<LogRoute> { LogScreen(container, onOpenEvent = { openEvent(it, false) }) }
            composable<SettingsRoute> { SettingsScreen(container, onBack = { nav.popBackStack() }) }
            composable<EventRoute> { entry ->
                val route = entry.toRoute<EventRoute>()
                EventScreen(container, route.occurrenceId, route.ceremony, onClose = {
                    if (!nav.popBackStack()) nav.navigateTab(HomeRoute)
                })
            }
        }
    }
}

private fun NavHostController.navigateTab(route: Any) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
