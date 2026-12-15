package com.elkrrai.feather.feature.tasklist

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.view.TaskScope
import com.elkrrai.feather.ui.DisplayPrefs
import com.elkrrai.feather.ui.LocalPermanentMenu

/** What the drawer can ask the screen to do. */
class DrawerActions(
    val onSelect: (TaskScope) -> Unit,
    val onOpenTrash: () -> Unit,
    val onOpenRhythm: () -> Unit = {},
    val onOpenHabits: () -> Unit = {},
    val onOpenNest: () -> Unit = {},
    val onOpenSettings: () -> Unit,
    val onOpenTips: () -> Unit = {},
    val onClose: () -> Unit = {},
)

/** Each view of the tasks: its name, its picture in the menu, and the view itself. */
private class DrawerView(@StringRes val label: Int, @DrawableRes val icon: Int, val scope: TaskScope)

private val smartViews: List<DrawerView> = listOf(
    DrawerView(R.string.scope_today, R.drawable.menu_today, TaskScope.Today),
    DrawerView(R.string.scope_upcoming, R.drawable.menu_upcoming, TaskScope.Upcoming),
    DrawerView(R.string.scope_overdue, R.drawable.menu_overdue, TaskScope.Overdue),
    DrawerView(R.string.scope_no_date, R.drawable.menu_goals, TaskScope.NoDate),
    DrawerView(R.string.scope_completed, R.drawable.menu_completed, TaskScope.Completed),
)

/** How wide the menu is when it shows only its pictures. */
val ICON_MENU_WIDTH = 96.dp

/** Narrows the sheet of the menu when its titles are hidden. */
fun Modifier.menuWidth(): Modifier = if (DisplayPrefs.hideMenuTitles) width(ICON_MENU_WIDTH) else this

@Composable
fun TaskDrawerContent(
    state: TaskListUiState,
    actions: DrawerActions,
    modifier: Modifier = Modifier,
    /** A quiet dot on Your nest: something new has come to it. */
    nestDot: Boolean = false,
    /** Whether tips are possible (the amounts loaded from Google Play); the item is hidden when not. */
    tipsVisible: Boolean = false,
    /** False on a screen that is not one of the task views: no view is marked as the current one. */
    highlightScope: Boolean = true,
    /** True on the Habits screen. */
    habitsSelected: Boolean = false,
) {
    val titles = !DisplayPrefs.hideMenuTitles

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
    ) {
        DrawerHeader(titles, actions.onClose)

        smartViews.forEach { view ->
            MenuItem(
                label = stringResource(view.label),
                icon = view.icon,
                selected = highlightScope && state.scope == view.scope,
                count = state.counts[view.scope],
                onClick = { actions.onSelect(view.scope) },
            )
        }

        // Habits are a screen of their own, not a view of the tasks.
        MenuItem(stringResource(R.string.habits_title), R.drawable.menu_habits, habitsSelected, actions.onOpenHabits)

        HorizontalDivider(Modifier.padding(horizontal = if (titles) 28.dp else 20.dp, vertical = 8.dp))
        MenuItem(stringResource(R.string.rhythm_title), R.drawable.menu_rhythm, selected = false, onClick = actions.onOpenRhythm)
        // A quiet dot says there is something new in the nest; it goes when the nest has been looked at.
        MenuItem(stringResource(R.string.nest_title), R.drawable.menu_nest, selected = false, onClick = actions.onOpenNest, dot = nestDot)
        MenuItem(stringResource(R.string.trash), R.drawable.menu_trash, selected = false, onClick = actions.onOpenTrash)
        MenuItem(stringResource(R.string.settings), R.drawable.menu_settings, selected = false, onClick = actions.onOpenSettings)
        if (tipsVisible) {
            MenuItem(stringResource(R.string.settings_support), R.drawable.menu_support, selected = false, onClick = actions.onOpenTips)
        }
    }
}

/** The app's name and the round close button; with the titles hidden, only the button. Not closable on a tablet, where the menu stays. */
@Composable
private fun DrawerHeader(titles: Boolean, onClose: () -> Unit) {
    val closable = !LocalPermanentMenu.current
    if (!titles) {
        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
            if (closable) {
                IconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.action_close_menu),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 28.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        )
        // A round, quiet close button: the drawer can be dismissed without reaching for the scrim.
        if (closable) {
            FilledTonalIconButton(
                onClick = onClose,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.action_close_menu),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** A line of the menu: its picture and name, or with the titles hidden the picture alone, the count riding on its corner. */
@Composable
private fun MenuItem(
    label: String,
    @DrawableRes icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    count: Int? = null,
    dot: Boolean = false,
) {
    val shownCount = count?.takeIf { it > 0 }
    val newDescription = stringResource(R.string.nest_new_dot)
    val newDot: @Composable (Modifier) -> Unit = { modifier ->
        Box(
            modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .semantics { contentDescription = newDescription },
        )
    }

    if (!DisplayPrefs.hideMenuTitles) {
        NavigationDrawerItem(
            icon = { Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(34.dp)) },
            label = {
                Text(
                    label,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.Bold else null,
                )
            },
            badge = when {
                shownCount != null -> {
                    { Text(shownCount.toString()) }
                }
                dot -> {
                    { newDot(Modifier) }
                }
                else -> null
            },
            selected = selected,
            onClick = onClick,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color.Transparent),
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        contentAlignment = Alignment.Center,
    ) {
        // the count rides on the picture's corner: in the corner of the line the round highlight would cut it
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            // the picture carries the name, for those who cannot see it
            Image(painterResource(icon), contentDescription = label, modifier = Modifier.size(40.dp))
            if (shownCount != null) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(shownCount.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                }
            } else if (dot) {
                newDot(Modifier.align(Alignment.TopEnd))
            }
        }
    }
}
