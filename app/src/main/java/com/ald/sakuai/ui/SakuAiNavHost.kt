package com.ald.sakuai.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ald.sakuai.ui.bench.EngineTestScreen
import com.ald.sakuai.ui.bench.EngineTestViewModel
import com.ald.sakuai.ui.chat.ChatHistoryScreen
import com.ald.sakuai.ui.chat.ChatScreen
import com.ald.sakuai.ui.chat.ChatViewModel
import com.ald.sakuai.ui.models.ModelManagerScreen
import com.ald.sakuai.ui.models.ModelsViewModel
import com.ald.sakuai.ui.models.RecommendationScreen
import com.ald.sakuai.ui.scan.DeviceScanScreen
import com.ald.sakuai.ui.settings.SettingsScreen
import com.ald.sakuai.ui.settings.SettingsViewModel
import com.ald.sakuai.ui.welcome.WelcomeScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private object Route {
    const val WELCOME = "welcome"
    const val SCAN = "scan"
    const val RECOMMEND = "recommend"
    const val CHAT = "chat"
    const val HISTORY = "history"
    const val MODELS = "models"
    const val SETTINGS = "settings"
    const val ENGINE_TEST = "engine-test"
}

@Composable
fun SakuAiNavHost(widgetLaunch: StateFlow<Long> = MutableStateFlow(0L)) {
    val nav = rememberNavController()
    val quickAsk by widgetLaunch.collectAsStateWithLifecycle()
    // Scoped to the activity so every screen sees the same phone profile.
    val setup: SetupViewModel = hiltViewModel()
    val setupState by setup.state.collectAsStateWithLifecycle()

    val models: ModelsViewModel = hiltViewModel()
    val modelsState by models.state.collectAsStateWithLifecycle()
    // Scoped to the activity too, so the history screen can switch the same conversation.
    val chat: ChatViewModel = hiltViewModel()
    val chatState by chat.state.collectAsStateWithLifecycle()
    val chatHistory by chat.chatHistory.collectAsStateWithLifecycle()
    val historyQuery by chat.historyQuery.collectAsStateWithLifecycle()
    val historyMatches by chat.historyMatches.collectAsStateWithLifecycle()
    val newsResults by chat.newsResults.collectAsStateWithLifecycle()
    val newsSearching by chat.newsSearching.collectAsStateWithLifecycle()
    val newsError by chat.newsError.collectAsStateWithLifecycle()
    // Files can be added or removed outside the app, and permission granted in Android settings.
    LifecycleResumeEffect(Unit) {
        models.refresh()
        setup.refresh()
        onPauseOrDispose { }
    }

    // With a model already on the phone, open straight into the conversation.
    val start = rememberSaveable { if (modelsState.active != null) Route.CHAT else Route.WELCOME }
    // Setup is finished: Back from chat should leave the app.
    // A chat already underneath is reused, so an answer being written there is not cut off.
    fun openChat() {
        if (!nav.popBackStack(Route.CHAT, inclusive = false)) {
            nav.navigate(Route.CHAT) { popUpTo(nav.graph.id) { inclusive = true } }
        }
    }

    // The widget asks a question: go to the chat if a model is ready (otherwise setup continues).
    LaunchedEffect(quickAsk) {
        if (quickAsk > 0L && modelsState.active != null) openChat()
    }

    NavHost(nav, startDestination = start) {
        composable(Route.WELCOME) {
            WelcomeScreen(
                onStart = { nav.navigate(Route.SCAN) },
                onEngineTest = { nav.navigate(Route.ENGINE_TEST) },
            )
        }
        composable(Route.SCAN) {
            DeviceScanScreen(
                state = setupState,
                onBack = { nav.popBackStack() },
                onBrand = setup::setBrand,
                onChipName = setup::setChipName,
                onRam = setup::setRam,
                onReset = setup::reset,
                onNext = { nav.navigate(Route.RECOMMEND) },
            )
        }
        composable(Route.RECOMMEND) {
            RecommendationScreen(
                state = setupState,
                models = modelsState,
                onBack = { nav.popBackStack() },
                onUse = models::use,
                onDownload = models::download,
                onCancel = models::cancelDownload,
                onManage = { nav.navigate(Route.MODELS) },
                onChat = { openChat() },
            )
        }
        composable(Route.CHAT) {
            LaunchedEffect(Unit) { chat.refresh() }
            ChatScreen(
                state = chatState,
                onModels = { nav.navigate(Route.MODELS) },
                onPickModel = { nav.navigate(Route.MODELS) },
                onSettings = { nav.navigate(Route.SETTINGS) },
                onNewChat = chat::newChat,
                onDraft = chat::setDraft,
                onThink = chat::toggleThink,
                onAttach = chat::attach,
                onRemoveDocument = chat::removeDocument,
                onAttachPhotos = chat::attachPhotos,
                onRemovePhoto = chat::removePhoto,
                onMic = chat::toggleListening,
                onStopSpeaking = chat::stopSpeaking,
                onHistory = {
                    chat.loadHistory()
                    nav.navigate(Route.HISTORY)
                },
                onRun = chat::onRunButton,
                onVoiceMode = chat::toggleVoiceMode,
                onShareText = chat::shareText,
                onSharePdf = chat::sharePdf,
                onQuickAction = chat::quickAction,
                onAttachUrl = chat::attachUrl,
                onSearchNews = chat::searchNews,
                onClearNewsResults = chat::clearNewsResults,
                onOpenNewsItem = chat::openNewsItem,
                onClearAutoNews = chat::clearAutoNewsTopic,
                newsResults = newsResults,
                newsSearching = newsSearching,
                newsError = newsError,
                focusRequest = quickAsk,
            )
        }
        composable(Route.HISTORY) {
            ChatHistoryScreen(
                chats = chatHistory,
                query = historyQuery,
                matches = historyMatches,
                onQuery = chat::searchHistory,
                onBack = { nav.popBackStack() },
                onOpen = { id ->
                    chat.openChat(id)
                    nav.popBackStack()
                },
                onDelete = chat::deleteChat,
                onToggleFavorite = chat::toggleFavorite,
            )
        }
        composable(Route.MODELS) {
            ModelManagerScreen(
                state = modelsState,
                options = listOf(setupState.recommended) + setupState.others,
                onBack = { nav.popBackStack() },
                onUse = models::use,
                onDelete = models::delete,
                onDeleteCopies = models::deleteCopies,
                onDownload = models::download,
                onDownloadPhoto = models::downloadPhotoPart,
                onCancel = models::cancelDownload,
                onImport = models::import,
                onChat = { openChat() },
                onEngineTest = { nav.navigate(Route.ENGINE_TEST) },
            )
        }
        composable(Route.ENGINE_TEST) {
            val test: EngineTestViewModel = hiltViewModel()
            val state by test.state.collectAsStateWithLifecycle()
            EngineTestScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onImport = test::import,
                onSelect = test::select,
                onThreads = test::setThreads,
                onPrompt = test::setPrompt,
                onRun = test::run,
                onStop = test::stop,
            )
        }
        composable(Route.SETTINGS) {
            val viewModel: SettingsViewModel = hiltViewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val backupStatus by chat.backupStatus.collectAsStateWithLifecycle()
            SettingsScreen(
                settings = settings,
                limits = viewModel.limits,
                onChange = viewModel::save,
                onReset = viewModel::reset,
                onBack = { nav.popBackStack() },
                backupStatus = backupStatus,
                onBackup = chat::writeBackup,
                onRestore = chat::restoreBackup,
            )
        }
    }
}
