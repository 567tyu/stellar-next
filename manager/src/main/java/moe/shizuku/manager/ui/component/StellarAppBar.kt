package moe.shizuku.manager.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.ui.theme.LocalKsuStyle

/**
 * Flat, transparent header row that replaces the Material 3 top app bar.
 *
 * The original `TopAppBar` drew an elevated white surface across the whole top of every screen.
 * This keeps the same slots - leading navigation icon, title, trailing actions - and the same
 * watch insets, but renders them as a plain inline row with no surface, no fixed app-bar height
 * and no pill container, matching the grouped-card look of a root manager.
 *
 * Under the mask style the title drops below the action row and is set as a page heading, the way
 * their screens put it; everything above stays a row of icons. The palette and the corners that
 * complete that look are switched from the same flag, in the theme.
 */
@Composable
fun StellarAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
) {
    if (LocalKsuStyle.current) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                navigationIcon()
                Box(modifier = Modifier.weight(1f)) {}
                actions()
            }
            Box(modifier = Modifier.padding(top = 2.dp)) {
                // A plain label - the settings and tab titles - becomes the page heading here
                // without every screen having to ask which look is on; a screen that sets its
                // own style keeps it.
                CompositionLocalProvider(
                    LocalTextStyle provides MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    title()
                }
            }
        }
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(windowInsets)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        navigationIcon()
        Box(modifier = Modifier.weight(1f)) {
            title()
        }
        actions()
    }
}
