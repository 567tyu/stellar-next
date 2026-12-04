package moe.shizuku.manager.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.ui.theme.LocalTelevision

/**
 * The switch this app uses everywhere, restyled as an iOS toggle: a green pill when on,
 * a neutral track when off, with a white circular thumb that slides across.
 *
 * The parameters are named exactly as Material 3's are, which keeps it a drop-in
 * replacement for the call sites it was introduced for.
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusableWhenDisabled: Boolean = false,
    colors: SwitchColors = SwitchDefaults.colors()
) {
    val steadyFocus = focusableWhenDisabled && onCheckedChange != null && LocalTelevision.current
    val interactions = remember { MutableInteractionSource() }

    // Material 3's own roles: the accent track while on, the quiet container while off.
    val trackColor = if (checked) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surfaceContainerHighest
    val thumbOffset by animateDpAsState(if (checked) 22.dp else 2.dp, label = "switch-thumb")

    val toggle = if (steadyFocus) {
        Modifier
            .toggleable(
                value = checked,
                interactionSource = interactions,
                indication = ripple(),
                role = Role.Switch,
                onValueChange = { if (enabled) onCheckedChange?.invoke(it) }
            )
            .semantics { if (!enabled) disabled() }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .then(toggle)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = thumbOffset)
        ) {
            Box(
                modifier = Modifier
                    .size(27.dp)
                    .background(Color.White, CircleShape)
            )
        }
    }
}
