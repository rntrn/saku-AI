package com.ald.sakuai.ui.chat

import android.content.ClipData
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.core.content.FileProvider
import com.ald.sakuai.domain.usecase.SendMessage
import java.io.File
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ClipEntry
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.domain.NewsItem
import com.ald.sakuai.domain.QuickAction
import com.ald.sakuai.domain.Segment
import com.ald.sakuai.domain.quickActions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import com.ald.sakuai.domain.plainMath
import com.ald.sakuai.domain.segments
import com.ald.sakuai.ui.components.IconSquare
import com.ald.sakuai.ui.components.PrimaryButton
import com.ald.sakuai.ui.theme.Saku
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    state: ChatState,
    onModels: () -> Unit,
    onPickModel: () -> Unit,
    onSettings: () -> Unit,
    onNewChat: () -> Unit,
    onDraft: (String) -> Unit,
    onThink: () -> Unit,
    onAttach: (Uri) -> Unit,
    onRemoveDocument: () -> Unit,
    onAttachPhotos: (List<Uri>) -> Unit,
    onRemovePhoto: (Photo) -> Unit,
    onMic: () -> Unit,
    onStopSpeaking: () -> Unit,
    onHistory: () -> Unit,
    onRun: () -> Unit,
    onVoiceMode: () -> Unit,
    onShareText: () -> Unit,
    onSharePdf: () -> Unit,
    onQuickAction: (QuickAction) -> Unit,
    onAttachUrl: (String) -> Unit,
    onSearchNews: (String) -> Unit,
    onClearNewsResults: () -> Unit,
    onOpenNewsItem: (NewsItem) -> Unit,
    onClearAutoNews: () -> Unit,
    newsResults: List<NewsItem>? = null,
    newsSearching: Boolean = false,
    newsError: String? = null,
    /** Changes when the home-screen widget opened the app: the input then gets the keyboard. */
    focusRequest: Long = 0L,
) {
    // Keep the screen on while an answer is written, or while talking hands-free:
    // Android slows the CPU down when it is off.
    val view = LocalView.current
    val awake = state.running || state.voiceMode
    DisposableEffect(awake) {
        view.keepScreenOn = awake
        onDispose { view.keepScreenOn = false }
    }
    val context = LocalContext.current
    val voicePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onVoiceMode()
    }
    // Asked once, quietly: without it a reminder set from chat (e.g. "ingatkan aku jam 8") can't notify.
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    fun startVoiceMode() {
        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (state.voiceMode || hasPermission) onVoiceMode() else voicePermission.launch(Manifest.permission.RECORD_AUDIO)
    }
    var menu by remember { mutableStateOf(false) }
    var urlDialog by remember { mutableStateOf(false) }
    var newsDialog by remember { mutableStateOf(false) }
    var newsDialogTopic by remember { mutableStateOf("") }
    // The user typed something like "carikan berita pajak terkini": open the dialog for them,
    // already searching, instead of leaving them stuck with the model's "saya cuma tahu sampai 2024".
    LaunchedEffect(state.autoNewsTopic) {
        state.autoNewsTopic?.let { topic ->
            newsDialogTopic = topic
            newsDialog = true
            onClearAutoNews()
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(painterResource(R.drawable.logo_saku), contentDescription = null, modifier = Modifier.size(34.dp))
            Column(Modifier.weight(1f)) {
                Text("Saku AI", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${state.modelName ?: "Belum ada model"} ▾", Modifier.clickable(onClick = onModels),
                    color = Saku.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.speaking) {
                IconSquare(R.drawable.ic_speaker, "Hentikan bacaan", background = Saku.Violet, onClick = onStopSpeaking)
            }
            IconSquare(R.drawable.ic_history, "Riwayat chat", onClick = onHistory)
            IconSquare(R.drawable.ic_add, "Chat baru", onClick = onNewChat)
            Box {
                IconSquare(R.drawable.ic_more, "Menu lain") { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    val hasChat = state.messages.isNotEmpty()
                    DropdownMenuItem(
                        text = { Text(if (state.voiceMode) "Matikan mode suara" else "Mode suara (tanpa sentuh)") },
                        leadingIcon = { MenuIcon(R.drawable.ic_wave) },
                        enabled = state.modelName != null,
                        onClick = { menu = false; startVoiceMode() },
                    )
                    DropdownMenuItem(
                        text = { Text("Bagikan chat sebagai teks") },
                        leadingIcon = { MenuIcon(R.drawable.ic_file) },
                        enabled = hasChat,
                        onClick = { menu = false; onShareText() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (state.exporting) "Membuat PDF…" else "Simpan chat sebagai PDF") },
                        leadingIcon = { MenuIcon(R.drawable.ic_file) },
                        enabled = hasChat && !state.exporting,
                        onClick = { menu = false; onSharePdf() },
                    )
                    if (state.webBrowsingEnabled) {
                        DropdownMenuItem(
                            text = { Text("Baca halaman web") },
                            leadingIcon = { MenuIcon(R.drawable.ic_web) },
                            enabled = !state.reading && !state.running,
                            onClick = { menu = false; urlDialog = true },
                        )
                        DropdownMenuItem(
                            text = { Text("Cari berita") },
                            leadingIcon = { MenuIcon(R.drawable.ic_web) },
                            enabled = !state.reading && !state.running,
                            onClick = { menu = false; newsDialogTopic = ""; newsDialog = true },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Pengaturan & tema") },
                        leadingIcon = { MenuIcon(R.drawable.ic_tune) },
                        onClick = { menu = false; onSettings() },
                    )
                }
            }
        }

        StatsBar(state.stats)

        // reverseLayout puts the newest item at index 0, at the bottom. A new item there would
        // otherwise appear below the screen, since the list stays anchored on the item it showed.
        val listState = rememberLazyListState()
        LaunchedEffect(state.messages.size, state.streaming != null, state.error) {
            listState.animateScrollToItem(0)
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp),
            state = listState,
            reverseLayout = true,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Top),
        ) {
            state.error?.let { item(key = "error") { Text(it, color = Saku.Coral, fontSize = 13.sp) } }
            state.streaming?.let { item(key = "streaming") { AnswerBubble(it.answer, it.reasoning, it.status) } }
            items(state.messages.asReversed(), key = { it.id }) {
                if (it.fromUser) UserBubble(it.text, it.attachmentName) else AnswerBubble(it.text, it.reasoning)
            }
        }

        if (state.modelName == null) {
            Text(
                "Pilih dulu file model (.gguf) yang sudah ada di HP.",
                Modifier.padding(bottom = 8.dp), color = Saku.TextMuted, fontSize = 13.sp,
            )
            PrimaryButton("Pilih file model", onClick = onPickModel)
        } else {
            if (state.voiceMode) VoiceModeBar(state, onListen = onMic, onStop = onVoiceMode)
            if (!state.running && !state.voiceMode) {
                QuickActionsCarousel(
                    hasPhotos = state.photos.isNotEmpty(),
                    photoCount = state.photos.size,
                    webBrowsingEnabled = state.webBrowsingEnabled,
                    onAction = onQuickAction,
                    onOpenNewsSearch = { newsDialogTopic = ""; newsDialog = true },
                )
            }
            InputBar(state, onDraft, onThink, onAttach, onRemoveDocument, onAttachPhotos, onRemovePhoto, onMic, onRun, focusRequest)
        }
    }

    if (urlDialog) {
        UrlDialog(onDismiss = { urlDialog = false }, onConfirm = { url -> urlDialog = false; onAttachUrl(url) })
    }
    if (newsDialog) {
        NewsSearchDialog(
            initialTopic = newsDialogTopic,
            results = newsResults, searching = newsSearching, error = newsError,
            onSearch = onSearchNews,
            onDismiss = { newsDialog = false; onClearNewsResults() },
            onOpen = { item -> newsDialog = false; onClearNewsResults(); onOpenNewsItem(item) },
        )
    }
}

/** Reads a page the user types a link to; only https:// is accepted. */
@Composable
private fun UrlDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var url by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Baca halaman web") },
        text = {
            Column {
                Text(
                    "Tempel tautan artikel atau halaman berita. Permintaan dikirim langsung ke situs itu.",
                    color = Saku.TextMuted, fontSize = 13.sp,
                )
                UrlField(url, onValueChange = { url = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(url.trim()) }, enabled = url.isNotBlank()) { Text("Baca") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun UrlField(value: String, onValueChange: (String) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(shape).background(Saku.Tile)
            .padding(horizontal = 12.dp, vertical = 10.dp).semantics { contentDescription = "Tautan" },
        textStyle = TextStyle(color = Saku.Text, fontSize = 14.sp),
        cursorBrush = SolidColor(Saku.Cyan),
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Uri),
        decorationBox = { field ->
            if (value.isEmpty()) Text("https://…", color = Saku.TextFaint, fontSize = 14.sp)
            field()
        },
    )
}

/** Searches news by topic, then opens the chosen headline the same way a pasted link would. */
@Composable
private fun NewsSearchDialog(
    initialTopic: String,
    results: List<NewsItem>?,
    searching: Boolean,
    error: String?,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpen: (NewsItem) -> Unit,
) {
    // An automatic open (from a typed "carikan berita …") already started its own search in the
    // ViewModel; this just needs to show that topic, not ask for it again.
    var topic by rememberSaveable(initialTopic) { mutableStateOf(initialTopic) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cari berita") },
        text = {
            Column {
                Text(
                    "Cari lewat Google News. Memilih berita akan membuka halamannya untuk dibaca model.",
                    color = Saku.TextMuted, fontSize = 13.sp,
                )
                UrlField(topic, onValueChange = { topic = it })
                when {
                    searching -> Box(Modifier.padding(top = 14.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Saku.Violet, strokeWidth = 2.dp)
                    }
                    error != null -> Text(error, Modifier.padding(top = 10.dp), color = Saku.Coral, fontSize = 13.sp)
                    results != null && results.isEmpty() -> Text(
                        "Tidak ada berita yang ditemukan.", Modifier.padding(top = 10.dp), color = Saku.TextMuted, fontSize = 13.sp,
                    )
                    results != null -> LazyColumn(Modifier.padding(top = 10.dp).heightIn(max = 280.dp)) {
                        items(results, key = { it.link }) { item ->
                            Column(
                                Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(item) }.padding(vertical = 10.dp),
                            ) {
                                Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (item.source.isNotEmpty()) {
                                    Text(item.source, Modifier.padding(top = 2.dp), color = Saku.TextMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSearch(topic.trim()) }, enabled = topic.isNotBlank() && !searching) { Text("Cari") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
    )
}

@Composable
private fun MenuIcon(icon: Int) =
    Icon(painterResource(icon), contentDescription = null, tint = Saku.TextMuted, modifier = Modifier.size(18.dp))

/**
 * One ready instruction at a time, with arrows either side to cycle through the rest — a single
 * row no wider or taller than one chip, instead of several fighting for space.
 */
@Composable
private fun QuickActionsCarousel(
    hasPhotos: Boolean,
    photoCount: Int,
    webBrowsingEnabled: Boolean,
    onAction: (QuickAction) -> Unit,
    onOpenNewsSearch: () -> Unit,
) {
    data class Item(val label: String, val onClick: () -> Unit)
    val items = remember(hasPhotos, photoCount, webBrowsingEnabled) {
        quickActions(hasPhotos, photoCount).map { action -> Item(action.label) { onAction(action) } } +
            if (webBrowsingEnabled) listOf(Item("Cari berita terkini", onOpenNewsSearch)) else emptyList()
    }
    if (items.isEmpty()) return
    var index by rememberSaveable(items.size) { mutableIntStateOf(0) }
    val at = index.coerceIn(0, items.size - 1)
    val item = items[at]
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (items.size > 1) {
            CarouselArrow(R.drawable.ic_back, "Aksi sebelumnya") { index = (at - 1 + items.size) % items.size }
        }
        Text(
            item.label,
            Modifier.weight(1f).clip(shape).background(Saku.Card).border(1.dp, Saku.Line, shape)
                .clickable(role = Role.Button, onClick = item.onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            color = Saku.TextSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        if (items.size > 1) {
            CarouselArrow(R.drawable.ic_back, "Aksi berikutnya", flip = true) { index = (at + 1) % items.size }
        }
    }
}

@Composable
private fun CarouselArrow(icon: Int, label: String, flip: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(32.dp).clip(CircleShape).background(Saku.Tile)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon), label, tint = Saku.TextSoft,
            modifier = Modifier.size(16.dp).let { if (flip) it.rotate(180f) else it },
        )
    }
}

/** What hands-free talking is doing; each phase has its own color so it reads at a glance. */
private enum class VoicePhase(val label: String, val pulses: Boolean) {
    LISTENING("Mendengarkan… silakan bicara", true),
    THINKING("Berpikir…", true),
    ANSWERING("Menjawab…", true),
    SPEAKING("Membacakan jawaban…", true),
    WAITING("Siap. Ketuk Bicara untuk bertanya.", false),
}

private fun voicePhase(state: ChatState): VoicePhase = when {
    state.listening != null -> VoicePhase.LISTENING
    state.running && state.streaming?.answer.isNullOrEmpty() -> VoicePhase.THINKING
    state.running -> VoicePhase.ANSWERING
    state.speaking -> VoicePhase.SPEAKING
    else -> VoicePhase.WAITING
}

@Composable
private fun phaseColor(phase: VoicePhase): Color = when (phase) {
    VoicePhase.LISTENING -> Saku.Green
    VoicePhase.THINKING -> Saku.Amber
    VoicePhase.ANSWERING -> Saku.Cyan
    VoicePhase.SPEAKING -> Saku.Lavender
    VoicePhase.WAITING -> Saku.TextMuted
}

/** Says what hands-free talking is doing right now, with a way out. */
@Composable
private fun VoiceModeBar(state: ChatState, onListen: () -> Unit, onStop: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val phase = voicePhase(state)
    val color = phaseColor(phase)
    val pulse by rememberInfiniteTransition(label = "voice").animateFloat(
        initialValue = 1f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse",
    )
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth().clip(shape)
            .background(Brush.horizontalGradient(listOf(Saku.Violet.copy(alpha = 0.22f), Saku.Cyan.copy(alpha = 0.12f))))
            .border(1.dp, Saku.Violet.copy(alpha = 0.5f), shape)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(12.dp).alpha(if (phase.pulses) pulse else 1f).clip(CircleShape).background(color)
                .semantics { contentDescription = phase.label },
        )
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text("Mode suara", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Text(phase.label, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (phase == VoicePhase.WAITING) {
            Text(
                "Bicara",
                Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onListen)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                color = Saku.Lavender, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            )
        }
        Text(
            "Matikan",
            Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onStop)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            color = Saku.Coral, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        )
    }
}

private fun whole(value: Double) = value.roundToInt().toString()

@Composable
private fun StatsBar(stats: LiveStats) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().clip(shape).background(Saku.Card).border(1.dp, Saku.Line, shape).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Stat("BACA", stats.readTokensPerSecond?.let(::whole), "tok/s", Saku.Cyan, Modifier.weight(1f))
        Stat("TULIS", stats.writeTokensPerSecond?.let(::decimal), "tok/s", Saku.Lavender, Modifier.weight(1f))
        Stat("RAM", stats.ramGb?.let(::decimal), "GB", Saku.Text, Modifier.weight(1f))
        Stat("SUHU", stats.celsius?.let(::whole), "°C", Saku.Amber, Modifier.weight(1f))
    }
}

@Composable
private fun Stat(label: String, value: String?, unit: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = Saku.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        Row {
            Text(
                value ?: "–", Modifier.alignByBaseline(), color = color,
                fontFamily = Saku.Mono, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            )
            Text(" $unit", Modifier.alignByBaseline(), color = Saku.TextMuted, fontFamily = Saku.Mono, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun UserBubble(text: String, attachmentName: String = "") {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        if (attachmentName.isNotEmpty()) {
            Row(
                Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val isPhoto = SendMessage.isPhotoLabel(attachmentName)
                Icon(
                    painterResource(if (isPhoto) R.drawable.ic_photo else R.drawable.ic_file), contentDescription = "Lampiran",
                    tint = Saku.TextFaint, modifier = Modifier.size(14.dp),
                )
                Text(attachmentName, color = Saku.TextFaint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        SelectionContainer {
            Text(
                text,
                Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                    .background(Saku.Violet).padding(horizontal = 14.dp, vertical = 12.dp),
                color = Color.White, fontSize = 15.sp, lineHeight = 21.sp,
            )
        }
        CopyButton(text, Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun AnswerBubble(text: String, reasoning: String, status: String? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(painterResource(R.drawable.logo_saku), contentDescription = null, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            if (reasoning.isNotEmpty()) Reasoning(reasoning)
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    segments(text).forEach {
                        when (it) {
                            is Segment.Text -> MarkdownBlock(plainMath(it.text))
                            is Segment.Code -> CodeBlock(it.language, it.code)
                        }
                    }
                }
            }
            status?.let { Text(it, Modifier.padding(top = 8.dp), color = Saku.TextFaint, fontSize = 12.sp) }
            if (status == null && text.isNotBlank()) CopyButton(text, Modifier.padding(top = 6.dp))
        }
    }
}

/** Copies a bubble's plain text to the clipboard, with a quiet "Disalin" flash instead of a toast. */
@Composable
private fun CopyButton(text: String, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    Row(
        modifier.clickable(role = Role.Button) {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Pesan Saku AI", text)))
                copied = true
                kotlinx.coroutines.delay(1200)
                copied = false
            }
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(R.drawable.ic_copy), contentDescription = "Salin pesan", tint = Saku.TextFaint, modifier = Modifier.size(13.dp))
        Text(if (copied) "Disalin" else "Salin", color = Saku.TextFaint, fontSize = 11.sp)
    }
}

/** Renders # headings, * / - bullet lists, and inline **bold** / `code` within one answer paragraph. */
@Composable
private fun MarkdownBlock(text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val paragraph = StringBuilder()

        @Composable
        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                Text(parseInline(paragraph.toString()), fontSize = 15.sp, lineHeight = 22.sp)
                paragraph.clear()
            }
        }

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            when {
                line.isEmpty() -> flushParagraph()
                line.startsWith("### ") -> {
                    flushParagraph()
                    Text(parseInline(line.removePrefix("### ")), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                line.startsWith("## ") -> {
                    flushParagraph()
                    Text(parseInline(line.removePrefix("## ")), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                }
                line.startsWith("# ") -> {
                    flushParagraph()
                    Text(parseInline(line.removePrefix("# ")), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    flushParagraph()
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("•", fontSize = 15.sp)
                        Text(parseInline(line.drop(2)), fontSize = 15.sp, lineHeight = 22.sp)
                    }
                }
                else -> {
                    if (paragraph.isNotEmpty()) paragraph.append(" ")
                    paragraph.append(line)
                }
            }
        }
        flushParagraph()
    }
}

/** Turns **bold** and `code` markers into styled spans; everything else passes through as-is. */
private fun parseInline(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end == -1) {
                    append(text.substring(i))
                    i = text.length
                } else {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(i + 2, end)) }
                    i = end + 2
                }
            }
            // A single star reads as italic *only* with no space just inside either marker
            // (CommonMark's own rule): "*catatan*" is italic, "3 * 5" stays as typed multiplication.
            text[i] == '*' -> {
                val opens = i + 1 < text.length && !text[i + 1].isWhitespace()
                var end = -1
                if (opens) {
                    var j = i + 1
                    while (j < text.length) {
                        if (text[j] == '*' && !text.startsWith("**", j) && !text[j - 1].isWhitespace()) {
                            end = j
                            break
                        }
                        j++
                    }
                }
                if (end == -1) {
                    append("*")
                    i += 1
                } else {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }
                    i = end + 1
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end == -1) {
                    append(text.substring(i))
                    i = text.length
                } else {
                    withStyle(SpanStyle(fontFamily = Saku.Mono, background = Saku.CodeBackground)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                }
            }
            else -> {
                val boldAt = text.indexOf("**", i)
                val italicAt = text.indexOf('*', i)
                val codeAt = text.indexOf('`', i)
                val next = listOf(boldAt, italicAt, codeAt).filter { it >= 0 }.minOrNull() ?: text.length
                append(text.substring(i, next))
                i = next
            }
        }
    }
}

@Composable
private fun PhotoThumb(photo: Photo, number: Int, onRemove: () -> Unit) {
    val preview = remember(photo) { BitmapFactory.decodeByteArray(photo.jpeg, 0, photo.jpeg.size)?.asImageBitmap() }
    Box(Modifier.size(54.dp)) {
        if (preview != null) {
            Image(
                preview, contentDescription = "Foto $number",
                Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop,
            )
        } else {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Saku.Card))
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(2.dp).size(20.dp).clip(RoundedCornerShape(10.dp))
                .background(Saku.Background.copy(alpha = 0.8f))
                .clickable(role = Role.Button, onClick = onRemove)
                .semantics { contentDescription = "Hapus foto $number" },
            contentAlignment = Alignment.Center,
        ) {
            Text("×", color = Saku.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Closed by default; the answer matters more than how the model got there. */
@Composable
private fun Reasoning(text: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(bottom = 6.dp)) {
        Text(
            if (open) "Pemikiran ▾" else "Pemikiran ▸", Modifier.clickable { open = !open }.padding(vertical = 4.dp),
            color = Saku.TextFaint, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        )
        if (open) Text(text, color = Saku.TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun CodeBlock(language: String, code: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Saku.CodeBackground).border(1.dp, Saku.Line, shape)) {
        Row(
            Modifier.fillMaxWidth().background(Saku.Card).padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(language, Modifier.weight(1f), color = Saku.TextMuted, fontFamily = Saku.Mono, fontSize = 12.sp)
            Text(
                "Salin",
                Modifier.clip(RoundedCornerShape(8.dp)).background(Saku.Tile)
                    .clickable(role = Role.Button) {
                        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(language, code))) }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                fontSize = 12.sp, fontWeight = FontWeight.Bold,
            )
        }
        Text(code, Modifier.padding(12.dp), color = Saku.CodeText, fontFamily = Saku.Mono, fontSize = 12.5.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun InputBar(
    state: ChatState,
    onDraft: (String) -> Unit,
    onThink: () -> Unit,
    onAttach: (Uri) -> Unit,
    onRemoveDocument: () -> Unit,
    onAttachPhotos: (List<Uri>) -> Unit,
    onRemovePhoto: (Photo) -> Unit,
    onMic: () -> Unit,
    onRun: () -> Unit,
    focusRequest: Long,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0L) {
            // Asked from the widget: ready to type straight away.
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onMic()
    }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(onAttach) }
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) cameraUri?.let { onAttachPhotos(listOf(it)) }
    }
    // The ViewModel keeps only as many as still fit, and says so.
    val gallery = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(SendMessage.MAX_PHOTOS),
    ) { onAttachPhotos(it) }
    val photoRoom = SendMessage.MAX_PHOTOS - state.photos.size
    var photoMenu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(shape).background(Saku.Card).border(1.dp, Saku.Line, shape).padding(10.dp)) {
        if (state.listening != null) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp))
                    .background(Saku.Violet.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_mic), contentDescription = null, tint = Saku.Lavender, modifier = Modifier.size(16.dp))
                Text(
                    state.listening.ifEmpty { "Mendengarkan…" }, Modifier.weight(1f).padding(start = 8.dp),
                    color = Saku.TextSoft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        state.document?.let { document ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp))
                    .background(Saku.Tile).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_file), contentDescription = null, tint = Saku.Cyan, modifier = Modifier.size(16.dp))
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(document.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${document.words} kata" + if (document.truncated) " \u00b7 panjang, akan dibaca bertahap" else "",
                        color = if (document.truncated) Saku.Amber else Saku.TextMuted, fontSize = 11.sp,
                    )
                }
                Text(
                    "Hapus", Modifier.clickable(onClick = onRemoveDocument).padding(6.dp),
                    color = Saku.Coral, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
        if (state.photos.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp))
                    .background(Saku.Tile).padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.photos.forEachIndexed { index, photo ->
                        PhotoThumb(photo, index + 1, onRemove = { onRemovePhoto(photo) })
                    }
                }
                Text(
                    "${state.photos.size}/${SendMessage.MAX_PHOTOS} foto · dijawab tanpa riwayat chat sebelumnya",
                    Modifier.padding(top = 6.dp), color = Saku.TextMuted, fontSize = 11.sp,
                )
            }
        }
        BasicTextField(
            value = state.draft,
            onValueChange = onDraft,
            modifier = Modifier.fillMaxWidth().padding(8.dp).focusRequester(focus).semantics { contentDescription = "Pesan" },
            textStyle = TextStyle(color = Saku.Text, fontSize = 15.sp),
            cursorBrush = SolidColor(Saku.Cyan),
            maxLines = 5,
            decorationBox = { field ->
                if (state.draft.isEmpty()) Text("Tanya apa saja…", color = Saku.TextFaint, fontSize = 15.sp)
                field()
            },
        )
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val chip = RoundedCornerShape(14.dp)
            Box(
                Modifier.height(44.dp).clip(chip)
                    .background(if (state.think) Saku.Violet.copy(alpha = 0.2f) else Saku.Tile)
                    .border(1.dp, if (state.think) Saku.Violet else Saku.Line, chip)
                    .clickable(role = Role.Switch, onClick = onThink).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Think", color = if (state.think) Saku.Text else Saku.TextSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            IconSquare(
                R.drawable.ic_mic, if (state.listening != null) "Berhenti mendengarkan" else "Bicara",
                background = if (state.listening != null) Saku.Violet else Saku.Tile,
            ) {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) onMic() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
            IconSquare(R.drawable.ic_file, "Lampirkan file", background = Saku.Tile) {
                if (!state.reading && !state.running) picker.launch(arrayOf("*/*"))
            }
            if (state.photoSupported) {
                Box {
                    IconSquare(R.drawable.ic_photo, "Lampirkan foto", background = Saku.Tile) {
                        if (!state.reading && !state.running) photoMenu = true
                    }
                    DropdownMenu(expanded = photoMenu, onDismissRequest = { photoMenu = false }) {
                        DropdownMenuItem(text = { Text("Ambil foto") }, enabled = photoRoom > 0, onClick = {
                            photoMenu = false
                            val file = File(File(context.cacheDir, "photos").apply { mkdirs() }, "camera.jpg")
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                            cameraUri = uri
                            // A phone without a camera app simply does nothing.
                            runCatching { camera.launch(uri) }
                        })
                        DropdownMenuItem(text = { Text("Pilih dari galeri (sisa $photoRoom)") }, enabled = photoRoom > 0, onClick = {
                            photoMenu = false
                            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        })
                    }
                }
            }
            if (state.reading) {
                Text("Membaca…", color = Saku.TextMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            val brush: Brush =
                if (state.running) SolidColor(Saku.Coral) else Brush.linearGradient(listOf(Saku.Cyan, Saku.Violet))
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(brush)
                    .clickable(role = Role.Button, onClick = onRun)
                    .semantics { contentDescription = if (state.running) "Hentikan" else "Kirim" },
                contentAlignment = Alignment.Center,
            ) {
                if (state.running) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(Saku.Background))
                } else {
                    Icon(painterResource(R.drawable.ic_send), contentDescription = null, tint = Saku.Background, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
