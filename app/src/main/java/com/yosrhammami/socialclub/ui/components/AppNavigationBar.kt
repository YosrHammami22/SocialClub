package com.yosrhammami.socialclub.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.yosrhammami.socialclub.R
import com.yosrhammami.socialclub.ui.theme.SocialClubTheme
import com.yosrhammami.socialclub.ui.theme.preview.ThemePreviews

/**
 * The three top-level destinations of the bottom bar.
 */
enum class AppNavigationBarItem(
    @StringRes val labelRes: Int,
    @DrawableRes val selectedIconRes: Int,
    @DrawableRes val unselectedIconRes: Int
) {
    Home(R.string.nav_home, R.drawable.ic_home_filled, R.drawable.ic_home_outlined),
    Messages(R.string.nav_messages, R.drawable.ic_chat_filled, R.drawable.ic_chat_outlined),
    Profile(
        R.string.nav_profile,
        R.drawable.ic_settings_account_filled,
        R.drawable.ic_settings_account_outlined
    )
}

/**
 * Fixed Material 3 bottom bar. Stateless: the caller owns which item is selected and what a
 * click does, so it can later be driven by the NavController's back stack.
 *
 * Focus, pressed and ripple states, plus the selected indicator pill, come from
 * [NavigationBarItem] itself.
 */
@Composable
fun AppNavigationBar(
    selectedItem: AppNavigationBarItem,
    onItemClick: (AppNavigationBarItem) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(modifier = modifier) {
        AppNavigationBarItem.entries.forEach { item ->
            val selected = item == selectedItem
            NavigationBarItem(
                selected = selected,
                onClick = { onItemClick(item) },
                icon = {
                    // Filled vs outlined adds a shape cue on top of the color change, so the
                    // selected tab is not signalled by color alone.
                    Icon(
                        painter = painterResource(
                            if (selected) item.selectedIconRes else item.unselectedIconRes
                        ),
                        // Decorative: the visible label already names the item, a description
                        // here would make TalkBack read it twice.
                        contentDescription = null
                    )
                },
                label = {
                    // One line + ellipsis: the bar has a fixed height, so at 200% font scale a
                    // wrapped label would be clipped instead of growing the bar.
                    Text(
                        text = stringResource(item.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@ThemePreviews
@Composable
fun PreviewAppNavigationBarHomeSelected() {
    SocialClubTheme(dynamicColor = false) {
        AppNavigationBar(selectedItem = AppNavigationBarItem.Home, onItemClick = {})
    }
}

@ThemePreviews
@Composable
fun PreviewAppNavigationBarProfileSelected() {
    SocialClubTheme(dynamicColor = false) {
        AppNavigationBar(selectedItem = AppNavigationBarItem.Profile, onItemClick = {})
    }
}
