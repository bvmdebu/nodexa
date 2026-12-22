package com.bvmdebu.nodexa.app.ui

/**
 * Small built-in translation map for the most visible chrome labels.
 * Full string catalogue localization ships with the dedicated i18n pass.
 */
private val chromeTranslations: Map<String, Map<String, String>> = mapOf(
    "español" to mapOf(
        "Home" to "Inicio",
        "Social" to "Social",
        "Calls" to "Llamadas",
        "Settings" to "Ajustes",
        "Chats" to "Chats",
    ),
    "deutsch" to mapOf(
        "Home" to "Start",
        "Social" to "Sozial",
        "Calls" to "Anrufe",
        "Settings" to "Einstellungen",
        "Chats" to "Chats",
    ),
    "français" to mapOf(
        "Home" to "Accueil",
        "Social" to "Social",
        "Calls" to "Appels",
        "Settings" to "Paramètres",
        "Chats" to "Discussions",
    ),
    "हिन्दी" to mapOf(
        "Home" to "होम",
        "Social" to "सोशल",
        "Calls" to "कॉल",
        "Settings" to "सेटिंग्स",
        "Chats" to "चैट",
    ),
)

fun localizeLabel(language: String, english: String): String {
    if (language.trim().equals("system", ignoreCase = true)) return english
    return chromeTranslations[language.trim().lowercase()]?.get(english) ?: english
}
