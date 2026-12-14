package com.elkrrai.feather.ui.navigation

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.elkrrai.feather.domain.support.TipResult
import com.elkrrai.feather.feature.tasklist.DayCardsViewModel
import com.elkrrai.feather.feature.tasklist.DrawerActions
import com.elkrrai.feather.feature.tasklist.ICON_MENU_WIDTH
import com.elkrrai.feather.feature.tasklist.TaskDrawerContent
import com.elkrrai.feather.feature.tasklist.UnderMenuSky
import com.elkrrai.feather.feature.tasklist.rememberMenuSky
import com.elkrrai.feather.ui.DisplayPrefs
import com.elkrrai.feather.feature.tasklist.TaskListViewModel
import com.elkrrai.feather.feature.tip.TipSheet
import com.elkrrai.feather.feature.tip.TipViewModel
import com.elkrrai.feather.feature.tip.findActivity

/**
 * The menu of a tablet: always on screen at the side. Choosing a view of the tasks shows it in the main
 * panel; the other items (Habits, Progress, the nest, Trash, Settings) replace what the main panel shows.
 * It reads the same models as the task list, so the two always agree.
 */
@Composable
internal fun TabletMenu(navController: NavController, listEntry: NavBackStackEntry, modifier: Modifier = Modifier) {
    val listViewModel: TaskListViewModel = hiltViewModel(listEntry)
    val dayCards: DayCardsViewModel = hiltViewModel(listEntry)
    val tips: TipViewModel = hiltViewModel(listEntry)
    val state by listViewModel.uiState.collectAsStateWithLifecycle()
    val nestNews by dayCards.nestNews.collectAsStateWithLifecycle()
    val tipOffers by tips.offers.collectAsStateWithLifecycle()
    val current by navController.currentBackStackEntryAsState()
    val destination = current?.destination
    val onList = destination?.hasRoute<TaskListRoute>() == true
    val onHabits = destination?.hasRoute<HabitsRoute>() == true

    var showTips by rememberSaveable { mutableStateOf(false) }
    var tipStatus by remember { mutableStateOf<TipResult?>(null) }
    var thanks by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        tips.results.collect { result ->
            tipStatus = result
            if (result == TipResult.THANKS) thanks++
        }
    }
    val context = LocalContext.current

    val actions = DrawerActions(
        onSelect = { scope ->
            listViewModel.selectScope(scope)
            navController.popBackStack<TaskListRoute>(inclusive = false)
        },
        onOpenTrash = { navController.openInMainPanel(TrashRoute) },
        onOpenHabits = { navController.openInMainPanel(HabitsRoute) },
        onOpenSettings = { navController.openInMainPanel(SettingsRoute) },
        onOpenRhythm = { navController.openInMainPanel(RhythmRoute) },
        onOpenNest = { navController.openInMainPanel(NestRoute) },
        onOpenTips = { showTips = true },
    )
    // A plain panel, not the stock drawer sheet: that one placed the menu's content off to one side on a tablet.
    Surface(
        modifier = modifier.width(if (DisplayPrefs.hideMenuTitles) ICON_MENU_WIDTH else MENU_WIDTH),
        color = DrawerDefaults.standardContainerColor,
    ) {
        UnderMenuSky(rememberMenuSky()) {
            TaskDrawerContent(
                state = state,
                actions = actions,
                nestDot = nestNews,
                tipsVisible = tipOffers.isNotEmpty(),
                highlightScope = onList,
                habitsSelected = onHabits,
                modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom)),
            )
        }
    }

    if (showTips && tipOffers.isNotEmpty()) {
        TipSheet(
            offers = tipOffers,
            status = tipStatus,
            thanks = thanks,
            onTip = { offerId ->
                tipStatus = null
                context.findActivity()?.let { tips.tip(it, offerId) }
            },
            onDismiss = {
                showTips = false
                tipStatus = null
            },
        )
    }
}

private val MENU_WIDTH = 300.dp

/** Shows [route] in the main panel in place of whatever is there, so Back goes to the task list. */
private fun NavController.openInMainPanel(route: Any) {
    navigate(route) {
        popUpTo<TaskListRoute>()
        launchSingleTop = true
    }
}
