package com.bvmdebu.nodexa.app.theme

import androidx.compose.runtime.Composable

/**
 * Reactive system appearance preference. "System" theme mode uses this so the
 * app follows native light/dark switches on every supported platform.
 */
@Composable
expect fun rememberSystemDarkTheme(): Boolean
