package com.bvmdebu.nodexa.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.CanvasBasedWindow
import kotlinx.browser.window

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val route = window.location.hash.removePrefix("#")
    val initial = when (route) {
        "onboarding" -> Screen.Contacts
        "settings" -> Screen.Settings
        "language" -> Screen.Language
        "notificationsound" -> Screen.NotificationSound
        "callringtone" -> Screen.CallRingtone
        "chats" -> Screen.Chats
        "allcontacts" -> Screen.AllContacts
        "recents" -> Screen.Recents
        "hub" -> Screen.SocialHub
        "storyeditor" -> Screen.StoryEditor
        "story" -> Screen.StoryViewer(0)
        "add" -> Screen.AddFriend
        "requests" -> Screen.Requests
        "groups" -> Screen.Groups
        "newconference" -> Screen.NewConference
        "profile" -> Screen.Profile
        "backup" -> Screen.Backup
        "about" -> Screen.About
        "bootstrap" -> Screen.BootstrapNodes
        "archive" -> Screen.Archive
        "blocked" -> Screen.Blocked
        else -> Screen.Contacts
    }
    window.document.title = "nodexa-$route"
    window.document.body?.setAttribute("data-route", route)

    CanvasBasedWindow("Nodexa") {
        App(
            initialScreen = initial,
            startLocked = route == "lock",
            startOnboarding = route == "onboarding",
        )
    }
}
