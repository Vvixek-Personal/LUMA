package com.agon.app.data

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

enum class MediaPermissionStatus {
    Unknown,
    Granted,
    Partial,
    Denied,
}

data class MediaPermissionState(
    val status: MediaPermissionStatus,
    val request: () -> Unit,
    val openSettings: () -> Unit,
    val showSettingsHint: Boolean,
)

fun requiredMediaPermissions(): Array<String> {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

fun resolveMediaPermissionStatus(context: Context): MediaPermissionStatus {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            val images = isGranted(context, Manifest.permission.READ_MEDIA_IMAGES)
            val videos = isGranted(context, Manifest.permission.READ_MEDIA_VIDEO)
            val partial = isGranted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            when {
                images && videos -> MediaPermissionStatus.Granted
                images || videos || partial -> MediaPermissionStatus.Partial
                else -> MediaPermissionStatus.Denied
            }
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val images = isGranted(context, Manifest.permission.READ_MEDIA_IMAGES)
            val videos = isGranted(context, Manifest.permission.READ_MEDIA_VIDEO)
            when {
                images && videos -> MediaPermissionStatus.Granted
                images || videos -> MediaPermissionStatus.Partial
                else -> MediaPermissionStatus.Denied
            }
        }
        else -> {
            if (isGranted(context, Manifest.permission.READ_EXTERNAL_STORAGE)) {
                MediaPermissionStatus.Granted
            } else {
                MediaPermissionStatus.Denied
            }
        }
    }
}

fun MediaPermissionStatus.hasAccess(): Boolean {
    return this == MediaPermissionStatus.Granted || this == MediaPermissionStatus.Partial
}

private fun isGranted(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

private fun primaryPermission(): String {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
}

@Composable
fun rememberMediaPermissionState(): MediaPermissionState {
    val context = LocalContext.current
    var status by remember { mutableStateOf(resolveMediaPermissionStatus(context)) }
    var hasRequested by rememberSaveable { mutableStateOf(false) }

    fun refresh() {
        status = resolveMediaPermissionStatus(context)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasRequested = true
        refresh()
    }

    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose { }
    }

    val activity = context.findActivity()
    val rationale = activity?.shouldShowRequestPermissionRationale(primaryPermission()) == true
    val showSettingsHint = !status.hasAccess() && hasRequested && !rationale

    return MediaPermissionState(
        status = status,
        request = {
            hasRequested = true
            launcher.launch(requiredMediaPermissions())
        },
        openSettings = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        },
        showSettingsHint = showSettingsHint,
    )
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
