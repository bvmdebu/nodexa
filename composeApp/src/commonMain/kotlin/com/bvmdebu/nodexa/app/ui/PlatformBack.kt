package com.bvmdebu.nodexa.app.ui

import androidx.compose.runtime.Composable

/** Handles the platform's native back navigation where it exists (Android). */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
