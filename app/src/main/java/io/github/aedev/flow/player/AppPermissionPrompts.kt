package io.github.aedev.flow.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.notification.BackgroundWorkPolicy
import kotlinx.coroutines.launch

/**
 * Lightweight persisted flags for explicit user permission decisions around background downloads
 * and Picture-in-Picture mode.
 */
object AppPermissionPrefs {
    private const val PREFS_NAME = "flow_permission_prompts"
    private const val KEY_BG_DOWNLOADS_ASKED = "bg_downloads_asked"
    private const val KEY_PIP_DECISION = "pip_decision"

    const val PIP_PENDING = "pending"
    const val PIP_ALLOWED = "allowed"
    const val PIP_DENIED = "denied"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasAskedBackgroundDownloads(context: Context): Boolean = prefs(context).getBoolean(KEY_BG_DOWNLOADS_ASKED, false)

    fun markAskedBackgroundDownloads(context: Context) {
        prefs(context).edit { putBoolean(KEY_BG_DOWNLOADS_ASKED, true) }
    }

    fun getPipDecision(context: Context): String = prefs(context).getString(KEY_PIP_DECISION, PIP_PENDING) ?: PIP_PENDING

    fun setPipDecision(
        context: Context,
        decision: String,
    ) {
        prefs(context).edit { putString(KEY_PIP_DECISION, decision) }
    }

    fun isPipConsentGranted(context: Context): Boolean =
        getPipDecision(context) == PIP_ALLOWED && PictureInPictureHelper.isPipAllowed(context)
}

/**
 * Handles the one-time startup permission flow:
 * 1. Requests notification permission (Android 13+) for active download progress notifications.
 * 2. Prompts to exempt Flow from battery optimizations so downloads continue reliably in the background.
 * 3. Prompts for Picture-in-Picture consent; if denied, pressing Home will never enter PiP mode.
 */
@Composable
fun StartupPermissionPrompts(activity: Activity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { PlayerPreferences(context.applicationContext) }

    var showBgDownloadsDialog by remember { mutableStateOf(false) }
    var showPipDialog by remember { mutableStateOf(false) }

    val advanceToPipCheck = {
        if (
            PictureInPictureHelper.isPipSupported(context) &&
            AppPermissionPrefs.getPipDecision(context) == AppPermissionPrefs.PIP_PENDING
        ) {
            showPipDialog = true
        }
    }

    val advanceAfterNotifications = {
        if (
            !BackgroundWorkPolicy.isBackgroundWorkUnrestricted(context) &&
            !AppPermissionPrefs.hasAskedBackgroundDownloads(context)
        ) {
            showBgDownloadsDialog = true
        } else {
            advanceToPipCheck()
        }
    }

    val notificationsLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            advanceAfterNotifications()
        }

    LaunchedEffect(Unit) {
        val needsNotifications =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsNotifications && !AppPermissionPrefs.hasAskedBackgroundDownloads(context)) {
            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            advanceAfterNotifications()
        }
    }

    if (showBgDownloadsDialog) {
        AlertDialog(
            onDismissRequest = {
                AppPermissionPrefs.markAskedBackgroundDownloads(context)
                showBgDownloadsDialog = false
                advanceToPipCheck()
            },
            title = { Text("Allow background downloads") },
            text = {
                Text(
                    "To keep downloads running smoothly after you leave the app, allow Flow to run without battery restrictions.",
                )
            },
            confirmButton = {
                TextButton(
                    modifier = Modifier.testTag("allow_bg_downloads_button"),
                    onClick = {
                        AppPermissionPrefs.markAskedBackgroundDownloads(context)
                        showBgDownloadsDialog = false
                        BackgroundWorkPolicy.requestUnrestrictedBackgroundWork(activity)
                        advanceToPipCheck()
                    },
                ) { Text("Allow") }
            },
            dismissButton = {
                TextButton(
                    modifier = Modifier.testTag("deny_bg_downloads_button"),
                    onClick = {
                        AppPermissionPrefs.markAskedBackgroundDownloads(context)
                        showBgDownloadsDialog = false
                        advanceToPipCheck()
                    },
                ) { Text("Not now") }
            },
        )
    }

    if (showPipDialog) {
        AlertDialog(
            onDismissRequest = {
                AppPermissionPrefs.setPipDecision(context, AppPermissionPrefs.PIP_DENIED)
                scope.launch { preferences.setAutoPipEnabled(false) }
                showPipDialog = false
            },
            title = { Text("Allow Picture-in-Picture?") },
            text = {
                Text(
                    "Allow videos to shrink into a floating Picture-in-Picture window when you press Home. If you deny, pressing Home will not enter PiP mode.",
                )
            },
            confirmButton = {
                TextButton(
                    modifier = Modifier.testTag("allow_pip_button"),
                    onClick = {
                        AppPermissionPrefs.setPipDecision(context, AppPermissionPrefs.PIP_ALLOWED)
                        scope.launch { preferences.setAutoPipEnabled(true) }
                        showPipDialog = false
                        if (!PictureInPictureHelper.isPipAllowed(context)) {
                            PictureInPictureHelper.openPipSettings(activity)
                        }
                    },
                ) { Text("Allow") }
            },
            dismissButton = {
                TextButton(
                    modifier = Modifier.testTag("deny_pip_button"),
                    onClick = {
                        AppPermissionPrefs.setPipDecision(context, AppPermissionPrefs.PIP_DENIED)
                        scope.launch { preferences.setAutoPipEnabled(false) }
                        showPipDialog = false
                    },
                ) { Text("Deny") }
            },
        )
    }
}
