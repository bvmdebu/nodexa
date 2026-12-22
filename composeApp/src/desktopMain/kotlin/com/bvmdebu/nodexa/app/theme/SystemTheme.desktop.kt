package com.bvmdebu.nodexa.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Compose Desktop exposes the native theme through Skiko. On Linux desktops the
 * detection can be unavailable under some compositors, so we additionally
 * poll the XDG/GTK settings and fall back to Compose's value when unknown.
 */
@Composable
actual fun rememberSystemDarkTheme(): Boolean {
    val composeDark = isSystemInDarkTheme()
    if (!isLinux()) return composeDark

    // Compose's desktop hook reads the native theme once per composition; poll
    // the Linux desktop preference off the main thread so live theme switches
    // are picked up without blocking frames.
    var linuxDark by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            val detected = withContext(Dispatchers.IO) { readLinuxDarkTheme() }
            if (detected != null) linuxDark = detected
            delay(3_000)
        }
    }
    return linuxDark ?: composeDark
}

private fun isLinux(): Boolean =
    System.getProperty("os.name").orEmpty().lowercase().contains("linux")

private fun readLinuxDarkTheme(): Boolean? {
    envTheme()?.let { return it }
    gsettings("org.gnome.desktop.interface", "color-scheme")?.let { scheme ->
        val value = scheme.trim().trim('\'', '"').lowercase()
        if (value.isEmpty()) return@let
        if (value.contains("prefer-dark")) return true
        if (value.contains("prefer-light")) return false
        // "default" means the color-scheme key is unset; fall through to gtk-theme.
    }
    gsettings("org.gnome.desktop.interface", "gtk-theme")?.let { theme ->
        val value = theme.trim().trim('\'', '"').lowercase()
        if (value.isNotEmpty()) return value.contains("dark")
    }
    kdeColorScheme()?.let { scheme ->
        val value = scheme.lowercase()
        if (value.isNotEmpty()) return value.contains("dark")
    }
    return null
}

private fun envTheme(): Boolean? {
    val gtkTheme = System.getenv("GTK_THEME")?.lowercase().orEmpty()
    if (gtkTheme.isEmpty()) return null
    return gtkTheme.contains("dark")
}

private fun gsettings(schema: String, key: String): String? = try {
    val process = ProcessBuilder("gsettings", "get", schema, key)
        .redirectErrorStream(true)
        .start()
    if (!process.waitFor(900, TimeUnit.MILLISECONDS)) {
        process.destroyForcibly()
        null
    } else if (process.exitValue() == 0) {
        process.inputStream.bufferedReader().use { it.readText() }.trim().ifEmpty { null }
    } else {
        null
    }
} catch (_: Throwable) {
    null
}

private fun kdeColorScheme(): String? = try {
    val config = File(System.getProperty("user.home"), ".config/kdeglobals")
    if (!config.canRead()) {
        null
    } else {
        var inGeneral = false
        var scheme: String? = null
        config.forEachLine { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("[") -> inGeneral = trimmed == "[General]"
                inGeneral && trimmed.startsWith("ColorScheme=") ->
                    scheme = trimmed.substringAfter("ColorScheme=").trim()
            }
        }
        scheme
    }
} catch (_: Throwable) {
    null
}
