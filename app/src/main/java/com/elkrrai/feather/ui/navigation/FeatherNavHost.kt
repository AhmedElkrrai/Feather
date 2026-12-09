package com.elkrrai.feather.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elkrrai.feather.feature.story.SquirrelStoryScreen
import com.elkrrai.feather.feature.tasklist.TaskListViewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.components.EmptyState
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.elkrrai.feather.feature.focus.FocusScreen
import com.elkrrai.feather.feature.habits.HabitDetailScreen
import com.elkrrai.feather.feature.habits.HabitEditScreen
import com.elkrrai.feather.feature.habits.HabitOverviewScreen
import com.elkrrai.feather.feature.habits.HabitTreeScreen
import com.elkrrai.feather.feature.habits.HabitsScreen
import com.elkrrai.feather.feature.search.SearchScreen
import com.elkrrai.feather.feature.settings.ReliabilityScreen
import com.elkrrai.feather.feature.settings.SettingsScreen
import com.elkrrai.feather.feature.taskedit.TaskEditScreen
import com.elkrrai.feather.feature.tasklist.TaskListScreen
import com.elkrrai.feather.feature.trash.TrashScreen
import com.elkrrai.feather.feature.rhythm.RhythmScreen
import com.elkrrai.feather.feature.nest.NestScreen
import com.elkrrai.feather.feature.tags.TagsScreen
import com.elkrrai.feather.ui.rememberReduceMotion

/**
 * @param openTaskId a task to open straight in the editor (from a reminder notification), or null
 * @param onOpenTaskHandled called once that request has been acted on
 */
@Composable
fun FeatherNavHost(
    modifier: Modifier = Modifier,
    openTaskId: String? = null,
    onOpenTaskHandled: () -> Unit = {},
    /** A task whose focus timer to open (from a focus notification), or null. */
    openFocusTaskId: String? = null,
    onOpenFocusHandled: () -> Unit = {},
) {
    val navController = rememberNavController()

    LaunchedEffect(openTaskId) {
        if (openTaskId != null) {
            navController.navigate(TaskEditRoute(openTaskId))
            onOpenTaskHandled()
        }
    }

    LaunchedEffect(openFocusTaskId) {
        if (openFocusTaskId != null) {
            navController.navigate(FocusRoute(openFocusTaskId))
            onOpenFocusHandled()
        }
    }

    val reduceMotion = rememberReduceMotion()
    // On a tablet (or an unfolded foldable) the task list stays on one side and every other screen opens beside it.
    val configuration = LocalConfiguration.current
    val twoPane = configuration.smallestScreenWidthDp >= TABLET_SMALLEST_DP && configuration.screenWidthDp >= TWO_PANE_MIN_DP
    val backStack by navController.currentBackStackEntryAsState()
    val listEntry = remember(backStack != null) { if (backStack != null) navController.getBackStackEntry<TaskListRoute>() else null }
    Row(modifier.fillMaxSize()) {
        if (twoPane && listEntry != null) {
            Box(Modifier.width((configuration.screenWidthDp * 0.36f).coerceIn(360f, 460f).dp).fillMaxHeight()) {
                TaskListScreen(
                    onOpenTask = { taskId -> navController.navigate(TaskEditRoute(taskId)) },
                    onOpenSearch = { navController.navigate(SearchRoute) },
                    onOpenTrash = { navController.navigate(TrashRoute) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenRhythm = { navController.navigate(RhythmRoute) },
                    onOpenHabits = { navController.navigate(HabitsRoute) },
                    onOpenNest = { navController.navigate(NestRoute) },
                    // the same model as the menu page reads, so the menu and the list agree
                    viewModel = hiltViewModel(listEntry),
                )
            }
            VerticalDivider()
        }
    NavHost(
        navController = navController,
        startDestination = TaskListRoute,
        modifier = Modifier.weight(1f).fillMaxHeight(),
        enterTransition = featherEnter(reduceMotion),
        exitTransition = featherExit(reduceMotion),
        popEnterTransition = featherPopEnter(reduceMotion),
        popExitTransition = featherPopExit(reduceMotion),
    ) {
        composable<TaskListRoute> {
            if (twoPane) {
                // the list is on the left; this side waits for something to open
                EmptyState(title = stringResource(R.string.wide_pane_empty))
                return@composable
            }
            TaskListScreen(
                onOpenTask = { taskId -> navController.navigate(TaskEditRoute(taskId)) },
                onOpenSearch = { navController.navigate(SearchRoute) },
                onOpenTrash = { navController.navigate(TrashRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onOpenRhythm = { navController.navigate(RhythmRoute) },
                onOpenHabits = { navController.navigate(HabitsRoute) },
                onOpenNest = { navController.navigate(NestRoute) },
            )
        }
        // The editor's ViewModel reads the task id from the route itself.
        composable<TaskEditRoute> {
            TaskEditScreen(
                onBack = { navController.goBack() },
                onOpenReliability = { navController.navigate(ReliabilityRoute) },
                onOpenFocus = { taskId -> navController.navigate(FocusRoute(taskId)) },
                // Replace the editor with the copy so Back returns to the list, not to the original.
                onOpenTask = { taskId ->
                    navController.navigate(TaskEditRoute(taskId)) {
                        popUpTo<TaskEditRoute> { inclusive = true }
                    }
                },
            )
        }
        composable<FocusRoute> {
            FocusScreen(onBack = { navController.goBack() })
        }
        composable<SearchRoute> {
            SearchScreen(
                onOpenTask = { taskId -> navController.navigate(TaskEditRoute(taskId)) },
                onBack = { navController.goBack() },
            )
        }
        composable<TrashRoute> {
            TrashScreen(onBack = { navController.goBack() })
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onBack = { navController.goBack() },
                onOpenReliability = { navController.navigate(ReliabilityRoute) },
                onOpenTags = { navController.navigate(TagsRoute) },
            )
        }
        composable<TagsRoute> {
            TagsScreen(onBack = { navController.goBack() })
        }
        composable<NestRoute> {
            NestScreen(onBack = { navController.goBack() })
        }
        composable<SquirrelStoryRoute> {
            SquirrelStoryScreen(onBack = { navController.goBack() })
        }
        composable<HabitEditRoute> {
            HabitEditScreen(
                onBack = { navController.goBack() },
                onOpenReliability = { navController.navigate(ReliabilityRoute) },
            )
        }
        composable<HabitOverviewRoute> {
            HabitOverviewScreen(
                onBack = { navController.goBack() },
                // a leaf in the garden opens that week on the weekly page
                onOpenWeek = { habitId, week -> navController.navigate(HabitDetailRoute(habitId, week.toString())) },
            )
        }
        composable<HabitTreeRoute> {
            HabitTreeScreen(onBack = { navController.goBack() })
        }
        composable<HabitDetailRoute> {
            HabitDetailScreen(onBack = { navController.goBack() })
        }
        composable<HabitsRoute> { entry ->
            // The menu on this screen is the task list's: its counts, and its choice of view.
            val listEntry = remember(entry) { navController.getBackStackEntry<TaskListRoute>() }
            val listViewModel: TaskListViewModel = hiltViewModel(listEntry)
            val listState by listViewModel.uiState.collectAsStateWithLifecycle()
            HabitsScreen(
                listState = listState,
                onSelectScope = { scope ->
                    listViewModel.selectScope(scope)
                    navController.goBack()
                },
                onOpenTrash = { navController.navigate(TrashRoute) { popUpTo<TaskListRoute>() } },
                onOpenRhythm = { navController.navigate(RhythmRoute) { popUpTo<TaskListRoute>() } },
                onOpenNest = { navController.navigate(NestRoute) { popUpTo<TaskListRoute>() } },
                onOpenSettings = { navController.navigate(SettingsRoute) { popUpTo<TaskListRoute>() } },
                onNewHabit = { navController.navigate(HabitEditRoute()) },
                onEditHabit = { habitId -> navController.navigate(HabitEditRoute(habitId)) },
            )
        }
        composable<RhythmRoute> {
            RhythmScreen(
                onOpenSquirrels = { navController.navigate(SquirrelStoryRoute) },
                onBack = { navController.goBack() },
                onOpenHabit = { habitId -> navController.navigate(HabitDetailRoute(habitId)) },
                onOpenHabitOverview = { habitId -> navController.navigate(HabitOverviewRoute(habitId)) },
                onOpenHabitTree = { habitId -> navController.navigate(HabitTreeRoute(habitId)) },
            )
        }
        composable<ReliabilityRoute> {
            ReliabilityScreen(onBack = { navController.goBack() })
        }
    }
    }
}

/** A screen at least this wide is a tablet's, with room for two panes side by side; a phone turned sideways is not (its short side is under 600). */
private const val TABLET_SMALLEST_DP = 600
private const val TWO_PANE_MIN_DP = 840

/**
 * Goes back one screen, unless there is none to go back to. A second tap on a back arrow during the
 * fade of the first would otherwise pop the task list itself (the arrow sits where the menu button
 * is) and leave nothing on screen.
 */
private fun NavController.goBack() {
    if (previousBackStackEntry != null) popBackStack()
}
