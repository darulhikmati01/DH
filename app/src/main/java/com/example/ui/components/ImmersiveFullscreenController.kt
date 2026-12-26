package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Applies or clears true immersive fullscreen on [window] using [WindowInsetsControllerCompat]
 * with [WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE], hiding both
 * the status bar (including notification icons) and system navigation bars.
 */
fun applyImmersiveFullscreen(window: Window?, enabled: Boolean) {
    if (window == null) return
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (enabled) {
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

/**
 * Keeps [windowOverride] (or the host Activity window) in immersive fullscreen mode while [enabled]
 * is true, automatically re-applying on `ON_RESUME` and restoring system bars on disposal when
 * [restoreOnDispose] is true.
 */
@Composable
fun ImmersiveFullscreenEffect(
    enabled: Boolean,
    windowOverride: Window? = null,
    restoreOnDispose: Boolean = true
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val window = remember(context, view, windowOverride) {
        windowOverride ?: context.findActivity()?.window
    }

    DisposableEffect(window, enabled, lifecycleOwner, restoreOnDispose) {
        applyImmersiveFullscreen(window, enabled)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                applyImmersiveFullscreen(window, enabled)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (restoreOnDispose && enabled) {
                applyImmersiveFullscreen(window, false)
            }
        }
    }
}

/**
 * Temporarily locks the host Activity screen orientation when [lockOrientation] is non-null,
 * and restores the previous orientation when leaving composition or changing back to null.
 */
@Composable
fun ScreenOrientationEffect(lockOrientation: Int?) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity, lockOrientation) {
        val prev = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (activity != null && lockOrientation != null) {
            activity.requestedOrientation = lockOrientation
        }
        onDispose {
            if (activity != null && lockOrientation != null) {
                activity.requestedOrientation = prev
            }
        }
    }
}
