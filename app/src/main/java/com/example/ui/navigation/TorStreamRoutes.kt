package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class TorStreamDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CONVERT(
        route = "convert",
        labelRes = R.string.nav_convert,
        selectedIcon = Icons.Rounded.Link,
        unselectedIcon = Icons.Outlined.Link
    ),
    HISTORY(
        route = "history",
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.CollectionsBookmark,
        unselectedIcon = Icons.Outlined.CollectionsBookmark
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune
    )
}

enum class LibraryFilter(val labelRes: Int) {
    ALL(R.string.history_filter_all),
    FAVORITES(R.string.history_filter_favorites),
    DIRECT_HTTPS(R.string.history_filter_direct),
    DEBRID(R.string.history_filter_debrid)
}
