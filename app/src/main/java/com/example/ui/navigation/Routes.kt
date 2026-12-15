package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object AgentWorkspaceRoute

@Serializable
data object StudioHomeRoute

@Serializable
data class ProjectEditorRoute(val projectId: Long)

@Serializable
data object ChromeBrowserRoute

@Serializable
data object SettingsRoute
