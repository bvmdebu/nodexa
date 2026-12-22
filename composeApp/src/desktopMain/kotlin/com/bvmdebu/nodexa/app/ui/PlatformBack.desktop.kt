package com.bvmdebu.nodexa.app.ui

import androidx.compose.runtime.Composable

// Desktop has no system back button; edge-swipe/on-screen back handles it.
@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
