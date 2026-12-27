package com.strukku.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

private sealed interface AppScreen {
    data object Cepat : AppScreen
    data object Templates : AppScreen
    data class TemplateEditor(val templateId: Long) : AppScreen
    data object Settings : AppScreen
}

@Composable
fun AppRoot(viewModel: ReceiptViewModel) {
    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Cepat) }

    BackHandler(enabled = screen != AppScreen.Cepat) {
        screen = when (screen) {
            is AppScreen.TemplateEditor -> AppScreen.Templates
            else -> AppScreen.Cepat
        }
    }

    when (val current = screen) {
        AppScreen.Cepat -> ReceiptScreen(
            viewModel = viewModel,
            onOpenTemplates = { screen = AppScreen.Templates },
            onOpenSettings = { screen = AppScreen.Settings }
        )
        AppScreen.Templates -> TemplateListScreen(
            viewModel = viewModel,
            onBack = { screen = AppScreen.Cepat },
            onEdit = { id -> screen = AppScreen.TemplateEditor(id) }
        )
        is AppScreen.TemplateEditor -> TemplateEditorScreen(
            viewModel = viewModel,
            templateId = current.templateId,
            onBack = { screen = AppScreen.Templates }
        )
        AppScreen.Settings -> SettingsScreen(
            viewModel = viewModel,
            onBack = { screen = AppScreen.Cepat }
        )
    }
}
