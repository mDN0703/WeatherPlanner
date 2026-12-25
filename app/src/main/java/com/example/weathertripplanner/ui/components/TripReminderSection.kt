package com.example.weathertripplanner.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.weathertripplanner.R
import com.example.weathertripplanner.ui.notification.canShowTripReminders

/** Сапарды еске салу қосқышы. Android 13-тен бастап алдымен рұқсат сұрайды. */
@Composable
fun TripReminderSection(
    isEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onCheckNowClick: () -> Unit,
) {
    val context = LocalContext.current
    var isAllowed by remember { mutableStateOf(canShowTripReminders(context)) }
    // Пайдаланушы телефон баптауларынан қайтып келгенде рұқсатты қайта тексереміз.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isAllowed = canShowTripReminders(context) }

    // Рұқсат берілмесе де, қосқыш қосулы қалады, ал төменде не істеу керегі жазылады.
    val permissionRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isAllowed = canShowTripReminders(context) }

    GroupedSection(
        title = stringResource(R.string.reminder_title),
        footer = stringResource(R.string.reminder_message),
    ) {
        GroupedRow(
            title = stringResource(R.string.reminder_switch),
            modifier = Modifier.toggleable(
                value = isEnabled,
                role = Role.Switch,
                onValueChange = { isOn ->
                    onEnabledChange(isOn)
                    if (isOn && context.needsNotificationPermission()) {
                        permissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            ),
            trailing = { Switch(checked = isEnabled, onCheckedChange = null) },
        )
        if (isEnabled) {
            RowDivider()
            if (isAllowed) {
                GroupedRow(
                    title = stringResource(R.string.reminder_check_now),
                    titleColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onCheckNowClick),
                )
            } else {
                GroupedRow(
                    title = stringResource(R.string.reminder_blocked),
                    subtitle = stringResource(R.string.reminder_blocked_hint),
                    titleColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.clickable { context.openNotificationSettings() },
                )
            }
        }
    }
}

private fun Context.needsNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}
