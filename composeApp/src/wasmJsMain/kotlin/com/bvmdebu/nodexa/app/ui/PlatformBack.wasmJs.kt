package com.bvmdebu.nodexa.app.ui

import androidx.compose.runtime.Composable

// Browser preview has no native back button wired; on-screen back handles it.
@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
