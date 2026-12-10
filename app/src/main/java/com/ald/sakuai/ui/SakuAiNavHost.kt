package com.ald.sakuai.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ald.sakuai.ui.chat.ChatScreen
import com.ald.sakuai.ui.chat.ChatViewModel
import com.ald.sakuai.ui.models.ModelManagerScreen
import com.ald.sakuai.ui.models.RecommendationScreen
import com.ald.sakuai.ui.scan.DeviceScanScreen
import com.ald.sakuai.ui.settings.SettingsScreen
import com.ald.sakuai.ui.welcome.WelcomeScreen

private object Route {
    const val WELCOME = "welcome"
    const val SCAN = "scan"
    const val RECOMMEND = "recommend"
    const val CHAT = "chat"
    const val MODELS = "models"
    const val SETTINGS = "settings"
}

@Composable
fun SakuAiNavHost() {
    val nav = rememberNavController()
    // Scoped to the activity so every screen sees the same phone profile.
    val setup: SetupViewModel = hiltViewModel()
    val setupState by setup.state.collectAsStateWithLifecycle()

    NavHost(nav, startDestination = Route.WELCOME) {
        composable(Route.WELCOME) {
            WelcomeScreen(onStart = { nav.navigate(Route.SCAN) })
        }
        composable(Route.SCAN) {
            DeviceScanScreen(
                state = setupState,
                onBack = { nav.popBackStack() },
                onBrand = setup::setBrand,
                onChipName = setup::setChipName,
                onRam = setup::setRam,
                onNext = { nav.navigate(Route.RECOMMEND) },
            )
        }
        composable(Route.RECOMMEND) {
            RecommendationScreen(
                state = setupState,
                onBack = { nav.popBackStack() },
                onDownload = setup::toggleDownload,
                onChat = {
                    // Setup is finished: Back from chat should leave the app.
                    nav.navigate(Route.CHAT) { popUpTo(Route.WELCOME) { inclusive = true } }
                },
            )
        }
        composable(Route.CHAT) {
            val chat: ChatViewModel = hiltViewModel()
            val state by chat.state.collectAsStateWithLifecycle()
            ChatScreen(
                state = state,
                modelName = setupState.recommended.model.name,
                onModels = { nav.navigate(Route.MODELS) },
                onSettings = { nav.navigate(Route.SETTINGS) },
                onNewChat = chat::newChat,
                onDraft = chat::setDraft,
                onThink = chat::toggleThink,
                onRun = chat::onRunButton,
            )
        }
        composable(Route.MODELS) { ModelManagerScreen(setupState, onBack = { nav.popBackStack() }) }
        composable(Route.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
    }
}
