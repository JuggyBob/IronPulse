package com.example.ui.screens

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.ui.components.PredefinedRoutinesSheet
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.LocalLiquidGlassEnabled
import com.example.ui.components.liquidGlass
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ChatSession
import com.example.data.model.SavedRoutine
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VioletPurple
import com.example.ui.theme.OnAccent
import com.example.ui.theme.OnDanger
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.AiUnavailableDialog
import com.example.ui.components.MarkdownView
import com.example.ui.components.parseInlineMarkdown
import com.example.ui.components.RoutineExerciseListDisplay
import com.example.data.model.Exercise
import com.example.data.model.RoutineDay
import com.example.data.model.RoutineParser
import com.example.data.ai.NewRoutineProposal
import com.example.data.ai.RoutineModificationProposal
import com.example.data.model.ChatMessageKind
import com.example.data.model.ChatMessageStatus
import com.example.ui.components.dialogs.SelectRoutineDayDialog
import com.example.data.model.Weekday
import com.example.ui.viewmodel.ChatMessage
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.components.dialogs.DeleteChatSessionDialog
import com.example.ui.components.dialogs.ExitQuickWorkoutPromptDialog
import com.example.ui.components.dialogs.DeleteRoutineConfirmDialog

@Composable
fun AiCoachScreen(
    viewModel: MainViewModel,
    onNavigateToLogWorkout: () -> Unit,
    onNavigateToSavedRoutines: () -> Unit,
    onChatDrawerOpenChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    val subTabs = listOf(
        stringResource(R.string.ai_tab_chat),
        stringResource(R.string.ai_tab_routine_generator)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        // Sub-Tab Switcher - Evenly Distributed Layout with equal weight tabs
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .border(
                    width = 1.dp,
                    color = DarkBorder,
                    shape = RoundedCornerShape(0.dp)
                )
        ) {
            val tabWidth = maxWidth / subTabs.size
            val underlineWidth = tabWidth * 0.55f
            // A single underline that slides from tab to tab, instead of one line disappearing and
            // another appearing. It is the same idea as the bottom navigation indicator.
            val underlineOffset by animateDpAsState(
                targetValue = tabWidth * selectedSubTab.toFloat() +
                    (tabWidth - underlineWidth) / 2,
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                label = "ai_tab_underline_offset"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                subTabs.forEachIndexed { index, title ->
                    val isSelected = selectedSubTab == index
                    val titleColor by animateColorAsState(
                        targetValue = if (isSelected) ElectricCyan else TextMuted,
                        animationSpec = tween(220),
                        label = "ai_tab_title_$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedSubTab = index }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = titleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = underlineOffset)
                    .width(underlineWidth)
                    .height(3.dp)
                    .background(
                        ElectricCyan,
                        RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                    )
                    .testTag("ai_tab_indicator")
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedSubTab) {
                0 -> AiChatView(
                    viewModel = viewModel,
                    onChatDrawerOpenChanged = onChatDrawerOpenChanged
                )
                1 -> AiRoutineGeneratorView(
                    viewModel = viewModel,
                    onStartRoutine = {
                        onNavigateToLogWorkout()
                    },
                    onNavigateToSavedRoutines = onNavigateToSavedRoutines
                )
            }
        }
    }

    // Shared dialog: shown instead of mocked content when Gemini cannot be used
    val aiErrorDialog by viewModel.aiErrorDialog.collectAsStateWithLifecycle()
    aiErrorDialog?.let { errorState ->
        AiUnavailableDialog(
            title = errorState.title,
            message = errorState.message,
            onDismiss = { viewModel.dismissAiError() }
        )
    }
}

@Composable
fun AiChatView(
    viewModel: MainViewModel,
    onChatDrawerOpenChanged: (Boolean) -> Unit = {}
) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    val aiDataAccessEnabled by viewModel.aiWorkoutDataAccess.collectAsStateWithLifecycle()
    val sessions by viewModel.chatSessions.collectAsStateWithLifecycle()
    val currentSession by viewModel.currentChatSession.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Let the host hide the bottom dock while the history drawer is open. The dock overlays the
    // whole app, so leaving it visible covers the last chat in a long history list.
    LaunchedEffect(drawerState.targetValue) {
        onChatDrawerOpenChanged(drawerState.targetValue == DrawerValue.Open)
    }
    DisposableEffect(Unit) {
        onDispose { onChatDrawerOpenChanged(false) }
    }

    var inputQuery by rememberSaveable { mutableStateOf("") }
    var sessionPendingDeletion by remember { mutableStateOf<ChatSession?>(null) }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    // True while the tail of the conversation is on screen (allowing for the loading row).
    val isAtBottom by remember(listState, messages.size) {
        derivedStateOf {
            val info = listState.layoutInfo
            if (info.totalItemsCount == 0 || messages.isEmpty()) {
                true
            } else {
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= info.totalItemsCount - 2
            }
        }
    }
    var previousFirstMessageId by remember { mutableStateOf<String?>(null) }
    var previousLastMessageId by remember { mutableStateOf<String?>(null) }
    var previousMessageCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(messages) {
        if (messages.isEmpty()) {
            previousFirstMessageId = null
            previousLastMessageId = null
            previousMessageCount = 0
            return@LaunchedEffect
        }
        val followTail = isAtBottom
        val firstId = messages.first().id
        val lastId = messages.last().id
        val isNewList = previousFirstMessageId != firstId
        val appended =
            !isNewList && previousLastMessageId != lastId && messages.size > previousMessageCount
        previousFirstMessageId = firstId
        previousLastMessageId = lastId
        previousMessageCount = messages.size
        when {
            isNewList -> listState.scrollToItem(messages.lastIndex)
            appended && followTail -> listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    val imeVisible = imeBottom > 0
    LaunchedEffect(imeVisible) {
        if (imeVisible && messages.isNotEmpty()) {
            val followTail = isAtBottom
            // One instant jump once the keyboard has settled, instead of competing with every
            // inset-animation frame.
            delay(250)
            if (followTail && messages.isNotEmpty()) {
                listState.scrollToItem(messages.lastIndex)
            }
        }
    }

    // The composer reserves 92dp for the floating dock. When the history drawer opens, the dock
    // slides down out of the way; leaving the composer in place exposed an empty strip on the
    // side without a drawer. The clearance animates with the same spec and duration as the dock's
    // exit so the two move as one piece, and it returns to 92dp when the drawer closes. While the
    // keyboard is open the dock is already hidden, so no clearance is needed either.
    val drawerOpen = drawerState.targetValue == DrawerValue.Open
    val dockClearance by animateDpAsState(
        targetValue = if (imeBottom > 0 || drawerOpen) 0.dp else 92.dp,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "ai_chat_input_dock_clearance"
    )

    // A right-swipe opens the drawer while the composer may still own the IME. Hide the keyboard
    // first, then clear focus so focus cannot re-open it. This runs for gestures, the hamburger
    // button and any programmatic drawerState.open().
    LaunchedEffect(drawerOpen) {
        if (drawerOpen) {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxHeight(),
                drawerContainerColor = DarkSurface,
                drawerContentColor = TextWhite
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(ElectricCyan.copy(alpha = 0.15f), CircleShape)
                                    .border(1.dp, ElectricCyan.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Forum,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.ai_chat_history_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite
                            )
                        }

                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.close() } },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("close_chat_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.ai_close_menu_content_desc),
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // "Create New Chat" Button
                    Button(
                        onClick = {
                            viewModel.createNewChatSession()
                            coroutineScope.launch { drawerState.close() }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("side_panel_new_chat_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnAccent
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ai_new_chat),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ai_previous_conversations),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = DarkBorder, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    // List of started chats
                    if (sessions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Chat,
                                    contentDescription = null,
                                    tint = TextMuted.copy(alpha = 0.5f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.ai_no_saved_chats),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    } else {
                        val dateFormat = remember(Locale.getDefault()) {
                            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                        }
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(sessions, key = { it.id }) { session ->
                                val isSelected = session.id == currentSession?.id
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isLoading) {
                                            viewModel.selectChatSession(session)
                                            coroutineScope.launch { drawerState.close() }
                                        }
                                        .testTag("chat_session_${session.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) DarkSurfaceVariant else DarkSurfaceVariant.copy(alpha = 0.4f)
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) ElectricCyan else DarkBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Chat,
                                            contentDescription = null,
                                            tint = if (isSelected) ElectricCyan else TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = session.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) TextWhite else TextWhite.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = dateFormat.format(Date(session.lastUpdatedAt)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }

                                        IconButton(
                                            onClick = { sessionPendingDeletion = session },
                                            enabled = !isLoading,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("delete_chat_${session.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = stringResource(R.string.ai_delete_chat_content_desc),
                                                tint = FireRed.copy(alpha = 0.8f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = DarkBorder, thickness = 1.dp)

                        // The build stamp sits at the foot of the history sidebar.
                        //
                        // It was inside the chat list, where it appeared wherever the athlete stopped
                        // scrolling: a stamp in the middle of a conversation, splitting the thread and
                        // re-rendering every time they scrolled past it. A build number is diagnostic
                        // information about the app, not part of the conversation, so it belongs with
                        // the other app level chrome here, and it stays put.
                        AppVersionFooter(
                            modifier = Modifier
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            compact = true
                        )
                    }

                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            // Top Bar with Hamburger ("3 line button"), Session Title, and "+ New Chat" button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(DarkSurface)
                    .border(1.dp, DarkBorder, RoundedCornerShape(0.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // "3 line button" (Hamburger menu)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(DarkSurfaceVariant, CircleShape)
                        .border(1.dp, DarkBorder, CircleShape)
                        .clickable { coroutineScope.launch { drawerState.open() } }
                        .testTag("chat_hamburger_menu_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = stringResource(R.string.ai_open_chat_menu_content_desc),
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Session Title - safely occupies remaining space without clipping buttons
                Text(
                    text = currentSession?.title ?: stringResource(R.string.ai_coach_session_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(12.dp))

                // "+ New Chat" Quick Button
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(DarkSurfaceVariant, CircleShape)
                        .border(1.dp, ElectricCyan.copy(alpha = 0.5f), CircleShape)
                        .clickable(enabled = !isLoading) { viewModel.createNewChatSession() }
                        .testTag("chat_header_new_chat_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.ai_new_chat),
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        aiDataAccessEnabled = aiDataAccessEnabled,
                        onApproveProposal = { viewModel.approveRoutineProposal(it) },
                        onRejectProposal = { viewModel.rejectRoutineProposal(it) },
                        onApproveNewRoutine = { viewModel.approveNewRoutineProposal(it) },
                        onRejectNewRoutine = { viewModel.rejectNewRoutineProposal(it) }
                    )
                }

                if (isLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = ElectricCyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.ai_analyzing_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }

                // No app version footer here.
                //
                // It used to be an item at the bottom of the chat, which put a build stamp in the
                // middle of a conversation: it appeared at whatever point the athlete stopped
                // scrolling, so it split the thread rather than marked its end, and it re-rendered as
                // they scrolled past. The version now lives in the history sidebar, where a build
                // stamp belongs, and every other page shows it at the end of its scroll.
            }

            // Input Bar
            Surface(
                color = DarkSurface,
                shadowElevation = 8.dp,
                // The floating dock is an overlay, not a Scaffold bottom bar, so the input must
                // reserve its own clearance. While the keyboard is open the dock is hidden and the
                // root's imePadding already lifts the input, so no extra gap is added. The same
                // applies while the drawer is open; dockClearance handles both cases in sync with
                // the dock animation.
                modifier = Modifier.padding(bottom = dockClearance)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = inputQuery,
                        onValueChange = { inputQuery = it },
                        placeholder = { Text(stringResource(R.string.ai_composer_placeholder), color = TextMuted) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input"),
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceVariant,
                            unfocusedContainerColor = DarkSurfaceVariant,
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        ),
                        singleLine = false,
                        minLines = 1,
                        maxLines = 5,
                        // Standard Android sentence capitalization: the keyboard starts a new
                        // sentence with an uppercase letter after . ! ? and on a new line, while
                        // the athlete can still type lowercase deliberately.
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (isLoading) {
                                viewModel.cancelChatRequest()
                            } else if (inputQuery.isNotBlank() && currentSession != null &&
                                viewModel.sendChatMessage(inputQuery)
                            ) {
                                inputQuery = ""
                            }
                        },
                        enabled = isLoading || inputQuery.isNotBlank(),
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .size(44.dp)
                            .background(
                                if (inputQuery.isBlank() && !isLoading) {
                                    ElectricCyan.copy(alpha = 0.35f)
                                } else {
                                    ElectricCyan
                                },
                                CircleShape
                            )
                            .testTag("ai_chat_send_button")
                    ) {
                        Icon(
                            imageVector = if (isLoading) Icons.Default.Close else Icons.Default.Send,
                            contentDescription = stringResource(if (isLoading) R.string.ai_cancel else R.string.ai_send_content_desc),
                            tint = OnAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    sessionPendingDeletion?.let { session ->
        DeleteChatSessionDialog(
            sessionTitle = session.title,
            onConfirm = {
                sessionPendingDeletion = null
                viewModel.deleteChatSession(session)
            },
            onDismiss = { sessionPendingDeletion = null }
        )
    }
}

/**
 * The in-chat approval card for a controlled routine modification.
 *
 * This is deliberately not a dialog: the proposal belongs to the conversation and remains visible
 * with its final approved, rejected, expired or blocked state.
 */
@Composable
private fun RoutineProposalContent(
    message: ChatMessage,
    accessEnabled: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val proposal = RoutineModificationProposal.fromJson(message.payloadJson)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = GoldenAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = stringResource(R.string.ai_modification_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextWhite
            )
        }
        if (message.text.isNotBlank()) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodySmall,
                color = TextWhite
            )
        }
        if (proposal == null) {
            Text(
                text = stringResource(R.string.ai_modification_unreadable),
                style = MaterialTheme.typography.bodySmall,
                color = FireRed
            )
            return@Column
        }
        Text(
            text = stringResource(R.string.ai_proposal_day, Weekday.name(proposal.weekday)) +
                if (proposal.dayTitle.isNotBlank()) {
                    stringResource(R.string.ai_proposal_day_title_suffix, proposal.dayTitle)
                } else "",
            style = MaterialTheme.typography.labelMedium,
            color = ElectricCyan
        )
        Text(
            text = stringResource(
                R.string.ai_proposal_remove_replace,
                proposal.removeExerciseName,
                proposal.replacementExerciseName
            ) + if (proposal.generatedExercise != null) {
                stringResource(R.string.ai_proposal_new_exercise_suffix)
            } else "",
            style = MaterialTheme.typography.bodySmall,
            color = TextWhite
        )
        if (proposal.reason.isNotBlank()) {
            Text(
                text = stringResource(R.string.ai_proposal_reason, proposal.reason),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        when (message.status) {
            ChatMessageStatus.PENDING -> {
                if (accessEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onApprove,
                            colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.testTag("approve_routine_proposal")
                        ) {
                            Text(stringResource(R.string.ai_grant_permission), color = OnAccent, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onReject,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.testTag("reject_routine_proposal")
                        ) {
                            Text(stringResource(R.string.ai_reject), color = TextMuted)
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.ai_modification_access_disabled),
                        style = MaterialTheme.typography.labelSmall,
                        color = FireRed
                    )
                }
            }
            ChatMessageStatus.APPROVED -> Text(
                stringResource(R.string.ai_modification_approved),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MintGreen
            )
            ChatMessageStatus.REJECTED -> Text(
                stringResource(R.string.ai_modification_rejected),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TextMuted
            )
            ChatMessageStatus.EXPIRED -> Text(
                stringResource(R.string.ai_modification_expired),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = FireRed
            )
            else -> Text(
                stringResource(R.string.ai_proposal_not_actionable),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

/**
 * The in-chat approval card for a complete new routine.
 *
 * Nothing is written until the save button is tapped. The full plan is shown first, including every
 * day and prescription, so the athlete can inspect it before it enters Saved Routines.
 */
@Composable
private fun NewRoutineProposalContent(
    message: ChatMessage,
    accessEnabled: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val proposal = NewRoutineProposal.fromJson(message.payloadJson)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = stringResource(R.string.ai_new_routine_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextWhite
            )
        }
        if (message.text.isNotBlank()) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodySmall,
                color = TextWhite
            )
        }
        if (proposal == null) {
            Text(
                text = stringResource(R.string.ai_new_routine_unreadable),
                style = MaterialTheme.typography.bodySmall,
                color = FireRed
            )
            return@Column
        }

        Text(
            text = proposal.routineName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = ElectricCyan
        )
        if (proposal.goal.isNotBlank()) {
            Text(
                text = stringResource(R.string.ai_routine_goal, proposal.goal),
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
        }
        if (proposal.summary.isNotBlank()) {
            Text(
                text = proposal.summary,
                style = MaterialTheme.typography.bodySmall,
                color = TextWhite
            )
        }
        Text(
            text = pluralStringResource(
                R.plurals.ai_routine_training_days,
                proposal.trainingDays,
                proposal.trainingDays
            ) + stringResource(R.string.ai_routine_exercise_count, proposal.exerciseCount),
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted
        )

        proposal.days.forEach { day ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = Weekday.name(day.weekday) +
                        if (day.focus.isNotBlank()) {
                            stringResource(R.string.ai_routine_day_focus_suffix, day.focus)
                        } else "",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan
                )
                day.exercises.forEach { exercise ->
                    Text(
                        text = stringResource(
                            R.string.ai_routine_exercise_row,
                            exercise.name,
                            exercise.prescription
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextWhite
                    )
                }
            }
        }

        when (message.status) {
            ChatMessageStatus.PENDING -> {
                if (accessEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onApprove,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintGreen,
                                contentColor = OnAccent
                            ),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.testTag("approve_new_routine")
                        ) {
                            Text(stringResource(R.string.ai_save_routine), color = OnAccent, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onReject,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.testTag("reject_new_routine")
                        ) {
                            Text(stringResource(R.string.ai_reject), color = TextMuted)
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.ai_new_routine_access_disabled),
                        style = MaterialTheme.typography.labelSmall,
                        color = FireRed
                    )
                }
            }
            ChatMessageStatus.APPROVED -> Text(
                stringResource(R.string.ai_new_routine_saved),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MintGreen
            )
            ChatMessageStatus.REJECTED -> Text(
                stringResource(R.string.ai_new_routine_rejected),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TextMuted
            )
            ChatMessageStatus.EXPIRED -> Text(
                stringResource(R.string.ai_new_routine_expired),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = FireRed
            )
            else -> Text(
                stringResource(R.string.ai_proposal_not_actionable),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

/**
 * One chat message.
 *
 * The text can be selected with a long press so a single line can be copied, and every answer
 * generated by the coach carries a clipboard button that copies the whole message at once.
 */
@Composable
fun ChatBubble(
    message: ChatMessage,
    aiDataAccessEnabled: Boolean = true,
    onApproveProposal: (ChatMessage) -> Unit = {},
    onRejectProposal: (ChatMessage) -> Unit = {},
    onApproveNewRoutine: (ChatMessage) -> Unit = {},
    onRejectNewRoutine: (ChatMessage) -> Unit = {}
) {
    val isUser = message.sender == ChatMessage.Sender.USER
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    var copiedJob by remember { mutableStateOf<Job?>(null) }

    fun copyWholeMessage() {
        clipboard.setText(AnnotatedString(message.text))
        copied = true
        copiedJob?.cancel()
        copiedJob = scope.launch {
            delay(COPIED_FEEDBACK_MS)
            copied = false
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        // The coach's badge hangs from the top of the message, level with its first line.
        //
        // It used to sit against the bottom edge, which put it beside the copy row instead of beside
        // the answer, so the eye met the icon after reading the message rather than before it. Sunk
        // to the bottom it also detached from short messages and floated clear of tall ones.
        verticalAlignment = Alignment.Top
    ) {
        // The coach's badge is a column of its own on the left of the bubble, not a row underneath
        // it. Underneath it read as part of the message: the bubble's tail pointed down at the icon
        // directly beneath it, so the icon looked like it belonged to the text above rather than
        // identifying who sent it. On the left, clear of the bubble, the tail points at the badge,
        // which is what a tail is for.
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .padding(top = 2.dp)
                    .background(ElectricCyan.copy(alpha = 0.15f), CircleShape)
                    .border(1.dp, ElectricCyan, CircleShape)
                    .testTag("coach_badge_${message.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = stringResource(R.string.ai_coach_badge_content_desc),
                    tint = ElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
            Card(
                modifier = Modifier.widthIn(max = 330.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isUser) ElectricCyan.copy(alpha = 0.2f) else DarkSurfaceVariant
                ),
                shape = RoundedCornerShape(
                    // The pointed corner is the one nearest the badge, so the tail aims at it. The
                    // badge hangs from the top of the message, so the tail now points up and to the
                    // left rather than down; the bottom stays flat because the copy row lives there.
                    topStart = if (isUser) 16.dp else 4.dp,
                    topEnd = 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = if (isUser) 4.dp else 16.dp
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isUser) ElectricCyan.copy(alpha = 0.6f) else DarkBorder
                )
            ) {
                // Long press anywhere inside a message selects the text under the finger
                SelectionContainer {
                    if (isUser) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextWhite,
                            modifier = Modifier.padding(12.dp)
                        )
                    } else if (message.kind == ChatMessageKind.ROUTINE_PROPOSAL) {
                        RoutineProposalContent(
                            message = message,
                            accessEnabled = aiDataAccessEnabled,
                            onApprove = { onApproveProposal(message) },
                            onReject = { onRejectProposal(message) }
                        )
                    } else if (message.kind == ChatMessageKind.NEW_ROUTINE_PROPOSAL) {
                        NewRoutineProposalContent(
                            message = message,
                            accessEnabled = aiDataAccessEnabled,
                            onApprove = { onApproveNewRoutine(message) },
                            onReject = { onRejectNewRoutine(message) }
                        )
                    } else {
                        MarkdownView(
                            markdown = message.text,
                            modifier = Modifier.padding(12.dp),
                            baseTextColor = TextWhite
                        )
                    }
                }

                // The copy action lives on its own line inside the card, at the very end.
                //
                // It used to be a separate chip under the bubble, where it read as a reply to the
                // message rather than part of it: the eye followed the bubble down and stopped at a
                // second, differently shaped panel, so even a one line answer ended up with two
                // visual footers. Inside the card it is simply the last row of the same panel.
                //
                // Icon only, with no "Copy" word: the action is universally understood, the label
                // forced the row wider than the narrowest message it sits under, and the outcome is
                // already carried by the tick that replaces the icon once it is tapped.
                if (!isUser &&
                    message.kind != ChatMessageKind.ROUTINE_PROPOSAL &&
                    message.kind != ChatMessageKind.NEW_ROUTINE_PROPOSAL &&
                    message.text.isNotBlank()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, bottom = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (copied) MintGreen.copy(alpha = 0.15f) else DarkBg
                                )
                                .border(
                                    1.dp,
                                    if (copied) MintGreen.copy(alpha = 0.5f) else DarkBorder,
                                    CircleShape
                                )
                                .clickable { copyWholeMessage() }
                                .testTag("copy_message_button_${message.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.ai_copy_message_content_desc),
                                tint = if (copied) MintGreen else TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** How long the "Copied" confirmation stays visible. */
private const val COPIED_FEEDBACK_MS = 1_600L

/**
 * A routine launch waiting behind the exit-quick-workout prompt, as data (29-008).
 * The old pending lambda could not be saved, so process death silently aborted the
 * launch; these variants round-trip through [pendingRoutineLaunchSaver] instead.
 */
private sealed interface PendingRoutineLaunch {
    data class StartById(val routineId: Long) : PendingRoutineLaunch
    data class StartSaved(val routine: SavedRoutine, val weekday: Int) : PendingRoutineLaunch
    data class StartExisting(val routine: SavedRoutine, val weekday: Int?) : PendingRoutineLaunch
    data object NavigateOnly : PendingRoutineLaunch
}

private val aiCoachSavedRoutineSaver = listSaver<SavedRoutine?, Any>(
    save = { routine ->
        if (routine == null) {
            emptyList()
        } else {
            listOf<Any>(
                routine.id, routine.name, routine.description, routine.daysPerWeek,
                routine.goal, routine.exercisesJson, routine.createdAt,
                routine.scheduleVersion, routine.modelVersion
            )
        }
    },
    restore = { saved ->
        if (saved.isEmpty()) {
            null
        } else {
            SavedRoutine(
                id = saved[0] as Long,
                name = saved[1] as String,
                description = saved[2] as String,
                daysPerWeek = saved[3] as Int,
                goal = saved[4] as String,
                exercisesJson = saved[5] as String,
                createdAt = saved[6] as Long,
                scheduleVersion = saved[7] as Int,
                modelVersion = saved[8] as Int
            )
        }
    }
 )

private val pendingRoutineLaunchSaver = listSaver<PendingRoutineLaunch?, Any>(
    save = { pending ->
        when (pending) {
            null -> emptyList()
            is PendingRoutineLaunch.StartById -> listOf<Any>("id", pending.routineId)
            is PendingRoutineLaunch.StartSaved -> listOf<Any>(
                "saved",
                pending.routine.id, pending.routine.name, pending.routine.description,
                pending.routine.daysPerWeek, pending.routine.goal, pending.routine.exercisesJson,
                pending.routine.createdAt, pending.routine.scheduleVersion, pending.routine.modelVersion,
                pending.weekday
            )
            is PendingRoutineLaunch.StartExisting -> listOf<Any>(
                "existing",
                pending.routine.id, pending.routine.name, pending.routine.description,
                pending.routine.daysPerWeek, pending.routine.goal, pending.routine.exercisesJson,
                pending.routine.createdAt, pending.routine.scheduleVersion, pending.routine.modelVersion,
                pending.weekday ?: -1
            )
            PendingRoutineLaunch.NavigateOnly -> listOf<Any>("nav")
        }
    },
    restore = { saved ->
        when (saved.firstOrNull()) {
            "id" -> PendingRoutineLaunch.StartById(saved[1] as Long)
            "saved" -> PendingRoutineLaunch.StartSaved(
                SavedRoutine(
                    id = saved[1] as Long,
                    name = saved[2] as String,
                    description = saved[3] as String,
                    daysPerWeek = saved[4] as Int,
                    goal = saved[5] as String,
                    exercisesJson = saved[6] as String,
                    createdAt = saved[7] as Long,
                    scheduleVersion = saved[8] as Int,
                    modelVersion = saved[9] as Int
                ),
                saved[10] as Int
            )
            "existing" -> PendingRoutineLaunch.StartExisting(
                SavedRoutine(
                    id = saved[1] as Long,
                    name = saved[2] as String,
                    description = saved[3] as String,
                    daysPerWeek = saved[4] as Int,
                    goal = saved[5] as String,
                    exercisesJson = saved[6] as String,
                    createdAt = saved[7] as Long,
                    scheduleVersion = saved[8] as Int,
                    modelVersion = saved[9] as Int
                ),
                (saved[10] as Int).takeIf { it >= 0 }
            )
            "nav" -> PendingRoutineLaunch.NavigateOnly
            else -> null
        }
    }
 )

@Composable
fun AiRoutineGeneratorView(
    viewModel: MainViewModel,
    onStartRoutine: () -> Unit,
    onNavigateToSavedRoutines: () -> Unit
) {
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val goal by viewModel.routineGoal.collectAsStateWithLifecycle()
    val days by viewModel.routineDaysPerWeek.collectAsStateWithLifecycle()
    val equipment by viewModel.routineEquipment.collectAsStateWithLifecycle()
    val generatedText by viewModel.generatedRoutine.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGeneratingRoutine.collectAsStateWithLifecycle()
    var showUnstructuredDialog by rememberSaveable { mutableStateOf(false) }
    var showPromptWorkoutRoutineDialog by rememberSaveable { mutableStateOf(false) }
    var generatedRoutineForDayPicker by rememberSaveable(stateSaver = aiCoachSavedRoutineSaver) { mutableStateOf<SavedRoutine?>(null) }
    val activeQuickWorkout by viewModel.activeSession.collectAsStateWithLifecycle()
    var showExitQuickWorkoutPrompt by rememberSaveable { mutableStateOf(false) }
    // 29-008: the pending launch is saveable data, so the prompt and its intent both
    // survive process death instead of the launch silently vanishing.
    var pendingRoutineLaunch by rememberSaveable(stateSaver = pendingRoutineLaunchSaver) {
        mutableStateOf<PendingRoutineLaunch?>(null)
    }
    var isSavingGeneratedRoutine by remember { mutableStateOf(false) }
    var generatedFeedbackRes by remember { mutableStateOf<Int?>(null) }

    fun executePendingRoutineLaunch(pending: PendingRoutineLaunch) {
        when (pending) {
            is PendingRoutineLaunch.StartById ->
                viewModel.startRoutineById(pending.routineId) { onStartRoutine() }
            is PendingRoutineLaunch.StartSaved -> {
                viewModel.saveRoutine(pending.routine)
                viewModel.startRoutineWorkout(pending.routine, targetWeekday = pending.weekday)
                onStartRoutine()
            }
            is PendingRoutineLaunch.StartExisting -> {
                viewModel.startRoutineWorkout(pending.routine, targetWeekday = pending.weekday)
                onStartRoutine()
            }
            PendingRoutineLaunch.NavigateOnly -> onStartRoutine()
        }
    }

    val safeStartRoutine: (PendingRoutineLaunch) -> Unit = { pending ->
        if (activeQuickWorkout != null) {
            pendingRoutineLaunch = pending
            showExitQuickWorkoutPrompt = true
        } else {
            executePendingRoutineLaunch(pending)
        }
    }

    // 29-006: the ViewModel holds stable keys; labels are resolved at render time so the
    // selection survives locale changes and fresh installs preselect the first chip.
    val goalOptions = listOf(
        "STRENGTH_POWER" to stringResource(R.string.ai_goal_strength_power),
        "HYPERTROPHY" to stringResource(R.string.ai_goal_hypertrophy),
        "CALISTHENICS" to stringResource(R.string.ai_goal_calisthenics),
        "FAT_LOSS" to stringResource(R.string.ai_goal_fat_loss)
    )

    val equipmentOptions = listOf(
        "PULLUP_DIPS_DUMBBELLS" to stringResource(R.string.ai_equipment_pullup_dips_dumbbells),
        "FULL_GYM" to stringResource(R.string.ai_equipment_full_gym),
        "BODYWEIGHT" to stringResource(R.string.ai_equipment_bodyweight),
        "RINGS_VEST" to stringResource(R.string.ai_equipment_rings_vest)
    )

    LaunchedEffect(goal, equipment) {
        if (goalOptions.none { it.first == goal }) {
            viewModel.routineGoal.value = goalOptions.first().first
        }
        if (equipmentOptions.none { it.first == equipment }) {
            viewModel.routineEquipment.value = equipmentOptions.first().first
        }
    }
    val goalLabel = goalOptions.firstOrNull { it.first == goal }?.second ?: goal

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = GoldenAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ai_routine_generator_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                viewModel.resetCustomRoutinePromptState()
                                showPromptWorkoutRoutineDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = OnAccent
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("prompt_workout_routine_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoFixHigh,
                                contentDescription = stringResource(R.string.ai_prompt_workout_content_desc),
                                tint = OnAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ai_prompt_routine),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Goal selector
                    Text(stringResource(R.string.ai_fitness_goal), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(goalOptions) { (goalKey, goalText) ->
                            FilterChip(
                                selected = goal == goalKey,
                                onClick = { viewModel.routineGoal.value = goalKey },
                                label = { Text(goalText, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = OnAccent,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextWhite
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // How many days of the week the generated routine trains on.
                    Text(stringResource(R.string.ai_training_days_per_week), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 4, 5, 6, 7).forEach { d ->
                            val selected = days == d
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    // A minimum, not a fixed height: at large font scales the
                                    // value and its unit must be able to grow instead of clipping.
                                    .heightIn(min = 54.dp)
                                    .selectable(
                                        selected = selected,
                                        onClick = { viewModel.routineDaysPerWeek.value = d },
                                        role = Role.RadioButton
                                    )
                                    .testTag("days_chip_$d"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ElectricCyan.copy(alpha = 0.18f) else DarkSurfaceVariant,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) ElectricCyan else DarkBorder
                                )
                            ) {
                                // Two centred lines rather than a padded chip label: "3 Days" in a
                                // single line was clipped by the FilterChip's internal start/end
                                // padding at the narrowest widths. The value and its unit now have
                                // the whole segment and never fight the chip content padding.
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$d",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        // The selected chip is a translucent accent surface, not a
                                        // solid one: OnAccent is black and disappears on it.
                                        color = if (selected) ElectricCyan else TextWhite,
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = stringResource(R.string.ai_days_unit),
                                        fontSize = 9.sp,
                                        color = if (selected) {
                                            ElectricCyan.copy(alpha = 0.82f)
                                        } else {
                                            TextMuted
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Equipment selector
                    Text(stringResource(R.string.ai_available_equipment), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(equipmentOptions) { (equipmentKey, equipmentText) ->
                            FilterChip(
                                selected = equipment == equipmentKey,
                                onClick = { viewModel.routineEquipment.value = equipmentKey },
                                label = { Text(equipmentText, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletPurple,
                                    selectedLabelColor = TextWhite,
                                    containerColor = DarkSurfaceVariant,
                                    labelColor = TextWhite
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            generatedFeedbackRes = null
                            viewModel.generateRoutineWithAI()
                        },
                        enabled = !isGenerating,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_routine_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = OnAccent,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.ai_formulating_program), color = OnAccent, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = OnAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.ai_generate_routine), color = OnAccent, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // The AI Parser belonged to a floating corner button that the navigation
                    // dock could cover. It now lives directly under the Generate button, in the
                    // same card, so it is reachable in both Liquid Glass and standard themes.
                    OutlinedButton(
                        onClick = {
                            viewModel.resetUnstructuredParseState()
                            showUnstructuredDialog = true
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unstructured_parser_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = stringResource(R.string.ai_parser),
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ai_parser),
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Generated Routine Output Card
        if (generatedText.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generated_routine_card"),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MintGreen)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.ai_generated_program_header),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MintGreen
                            )

                            val generatedRoutineName = stringResource(
                                R.string.ai_generated_name_template,
                                goal
                            )
                            val generatedRoutineDescription = stringResource(
                                R.string.ai_generated_description_template,
                                goal,
                                equipment
                            )
                            Button(
                                onClick = {
                                    val items = RoutineParser.parseExercises(generatedText, allExercises)
                                    if (items.isEmpty()) {
                                        generatedFeedbackRes = R.string.vm_parser_no_exercises
                                    } else if (!isSavingGeneratedRoutine) {
                                        isSavingGeneratedRoutine = true
                                        generatedFeedbackRes = null
                                        viewModel.createPlanFromItems(
                                            name = generatedRoutineName,
                                            description = generatedRoutineDescription,
                                            goal = goalLabel,
                                            items = items,
                                            onCreated = { created ->
                                                isSavingGeneratedRoutine = false
                                                generatedFeedbackRes =
                                                    if (created.routineIds.isEmpty()) {
                                                        R.string.vm_parser_no_exercises
                                                    } else {
                                                        R.string.ai_new_routine_saved
                                                    }
                                            }
                                        )
                                    }
                                },
                                enabled = !isSavingGeneratedRoutine,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintGreen,
                                    contentColor = OnAccent,
                                    disabledContainerColor = MintGreen.copy(alpha = 0.5f),
                                    disabledContentColor = OnAccent
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("save_routine_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = null,
                                    tint = OnAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.ai_save), color = OnAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // The generator answers with strict JSON that is parsed into the app's own
                        // routine format, so it is previewed with the structured day-by-day list
                        // instead of showing raw JSON to the user.
                        var isProgramExpanded by remember { mutableStateOf(true) }
                        val generatedDays = remember(generatedText, allExercises) {
                            RoutineParser.parseDays(generatedText, allExercises)
                        }
                        // The real day count comes from the parsed answer, not from the preset
                        val actualDayCount = generatedDays.size.coerceAtLeast(1)
                        val previewRoutineName = stringResource(
                            R.string.ai_preview_routine_name,
                            goal,
                            actualDayCount
                        )
                        val previewRoutine = remember(generatedText, actualDayCount, previewRoutineName) {
                            SavedRoutine(
                                name = previewRoutineName,
                                description = "",
                                daysPerWeek = actualDayCount,
                                goal = goal,
                                exercisesJson = generatedText
                            )
                        }
                        RoutineExerciseListDisplay(
                            routine = previewRoutine,
                            allExercises = allExercises,
                            isExpanded = isProgramExpanded,
                            onToggleExpand = { isProgramExpanded = !isProgramExpanded }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Start Workout
                        val sessionName = stringResource(R.string.ai_session_name_template, goalLabel)
                        val sessionDescription = stringResource(R.string.ai_program_protocol)
                        Button(
                            onClick = {
                                val items = RoutineParser.parseExercises(generatedText, allExercises)
                                if (items.isEmpty()) {
                                    generatedFeedbackRes = R.string.vm_parser_no_exercises
                                } else if (!isSavingGeneratedRoutine) {
                                    isSavingGeneratedRoutine = true
                                    generatedFeedbackRes = null
                                    viewModel.createPlanFromItems(
                                        name = sessionName,
                                        description = sessionDescription,
                                        goal = goalLabel,
                                        items = items,
                                        onCreated = { created ->
                                            isSavingGeneratedRoutine = false
                                            val firstId = created.routineIds.firstOrNull()
                                            if (firstId == null) {
                                                generatedFeedbackRes = R.string.vm_parser_no_exercises
                                            } else {
                                                safeStartRoutine(PendingRoutineLaunch.StartById(firstId))
                                            }
                                        }
                                    )
                                }
                            },
                            enabled = !isSavingGeneratedRoutine,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintGreen,
                                contentColor = OnAccent,
                                disabledContainerColor = MintGreen.copy(alpha = 0.5f),
                                disabledContentColor = OnAccent
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("start_generated_routine_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = OnAccent
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ai_start_workout), color = OnAccent, fontWeight = FontWeight.Bold)
                        }

                        generatedFeedbackRes?.let { res ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(res),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (res == R.string.ai_new_routine_saved) MintGreen else FireRed
                            )
                        }
                    }
                }
            }
        }
        }

        if (generatedRoutineForDayPicker != null) {
            val planDays = remember(generatedRoutineForDayPicker, allExercises) {
                RoutineParser.parseDays(generatedRoutineForDayPicker!!.exercisesJson, allExercises)
            }
            SelectRoutineDayDialog(
                routineName = generatedRoutineForDayPicker!!.name,
                days = planDays,
                onSelectDay = { day ->
                    val r = generatedRoutineForDayPicker!!
                    generatedRoutineForDayPicker = null
                    safeStartRoutine(PendingRoutineLaunch.StartSaved(r, day.weekday))
                },
                onDismiss = { generatedRoutineForDayPicker = null }
            )
        }

        // Prompt user if they attempt to launch a routine while a quick workout is active
        if (showExitQuickWorkoutPrompt) {
            ExitQuickWorkoutPromptDialog(
                onConfirm = {
                    showExitQuickWorkoutPrompt = false
                    viewModel.discardActiveSession()
                    pendingRoutineLaunch?.let { executePendingRoutineLaunch(it) }
                    pendingRoutineLaunch = null
                },
                onDismiss = {
                    showExitQuickWorkoutPrompt = false
                    pendingRoutineLaunch = null
                }
            )
        }

        if (showUnstructuredDialog) {
            UnstructuredWorkoutDialog(
                viewModel = viewModel,
                onDismiss = { showUnstructuredDialog = false },
                onNavigateToSavedRoutines = {
                    showUnstructuredDialog = false
                    onNavigateToSavedRoutines()
                },
                onStartWorkoutDirectly = {
                    showUnstructuredDialog = false
                    safeStartRoutine(PendingRoutineLaunch.NavigateOnly)
                }
            )
        }

        if (showPromptWorkoutRoutineDialog) {
            PromptWorkoutRoutineDialog(
                viewModel = viewModel,
                onDismiss = { showPromptWorkoutRoutineDialog = false },
                onNavigateToSavedRoutines = {
                    showPromptWorkoutRoutineDialog = false
                    onNavigateToSavedRoutines()
                },
                onStartWorkoutDirectly = {
                    showPromptWorkoutRoutineDialog = false
                    safeStartRoutine(PendingRoutineLaunch.NavigateOnly)
                }
            )
        }
    }
}

@Composable
fun SavedRoutinesView(
    viewModel: MainViewModel,
    onLaunchRoutine: (SavedRoutine) -> Unit
) {
    val routines by viewModel.savedRoutines.collectAsStateWithLifecycle()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    // The routine the athlete is following this week, so the card can say so.
    val activeRoutineId by viewModel.activeRoutineId.collectAsStateWithLifecycle()
    var showCreateRoutineDialog by remember { mutableStateOf(false) }
    var routineBeingEdited by remember { mutableStateOf<SavedRoutine?>(null) }
    // Retained while the creator fades out: onDismiss clears routineBeingEdited in the same
    // frame the overlay starts exiting, and AnimatedVisibility keeps composing it meanwhile.
    var lastRoutineBeingEdited by remember { mutableStateOf<SavedRoutine?>(null) }
    LaunchedEffect(showCreateRoutineDialog, routineBeingEdited) {
        if (showCreateRoutineDialog) lastRoutineBeingEdited = routineBeingEdited
    }
    var routinePendingDeletion by remember { mutableStateOf<SavedRoutine?>(null) }
    var routineForDayPicker by remember { mutableStateOf<SavedRoutine?>(null) }
    val activeQuickWorkout by viewModel.activeSession.collectAsStateWithLifecycle()
    var showExitQuickWorkoutPrompt by rememberSaveable { mutableStateOf(false) }
    var pendingRoutineLaunch by rememberSaveable(stateSaver = pendingRoutineLaunchSaver) {
        mutableStateOf<PendingRoutineLaunch?>(null)
    }
    // The starter routine browser, opened from the square button beside "Create New Routine".
    var showPredefinedRoutines by remember { mutableStateOf(false) }

    fun executePendingRoutineLaunch(pending: PendingRoutineLaunch) {
        when (pending) {
            is PendingRoutineLaunch.StartById ->
                viewModel.startRoutineById(pending.routineId) {
                    routines.firstOrNull { it.id == pending.routineId }?.let(onLaunchRoutine)
                }
            is PendingRoutineLaunch.StartSaved -> {
                viewModel.saveRoutine(pending.routine)
                viewModel.startRoutineWorkout(pending.routine, targetWeekday = pending.weekday)
                onLaunchRoutine(pending.routine)
            }
            is PendingRoutineLaunch.StartExisting -> {
                viewModel.startRoutineWorkout(pending.routine, targetWeekday = pending.weekday)
                onLaunchRoutine(pending.routine)
            }
            PendingRoutineLaunch.NavigateOnly -> Unit
        }
    }

    val safeStartRoutine: (PendingRoutineLaunch) -> Unit = { pending ->
        if (activeQuickWorkout != null) {
            pendingRoutineLaunch = pending
            showExitQuickWorkoutPrompt = true
        } else {
            executePendingRoutineLaunch(pending)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ai_saved_routines_count, routines.size),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Text(
                            text = stringResource(R.string.ai_saved_routines_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    // Top-right "+" button to create new routine
                    IconButton(
                        onClick = {
                            routineBeingEdited = null
                            showCreateRoutineDialog = true
                        },
                        modifier = Modifier
                            .background(DarkSurfaceVariant, CircleShape)
                            .border(1.dp, ElectricCyan.copy(alpha = 0.5f), CircleShape)
                            .size(38.dp)
                            .testTag("add_routine_header_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.ai_create_routine_content_desc),
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (routines.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.ai_no_saved_routines),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.ai_saved_routines_empty_help),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(routines, key = { it.id }) { routine ->
                    SavedRoutineCard(
                        routine = routine,
                        allExercises = allExercises,
                        onStartWorkout = {
                            val days = RoutineParser.parseDays(routine.exercisesJson, allExercises)
                            if (days.count { !it.isRestDay } > 1) {
                                routineForDayPicker = routine
                            } else {
                                safeStartRoutine(PendingRoutineLaunch.StartExisting(routine, null))
                            }
                        },
                        onDelete = { routinePendingDeletion = routine },
                        onDuplicate = { viewModel.duplicateRoutine(routine) },
                        onEdit = {
                            routineBeingEdited = routine
                            showCreateRoutineDialog = true
                        },
                        isScheduledWeek = activeRoutineId == routine.id,
                        onScheduleWeek = { viewModel.setActiveSchedule(routine.id) }
                    )
                }
            }

            // The two bottom actions: build one from scratch, or start from a template.
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            routineBeingEdited = null
                            showCreateRoutineDialog = true
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_new_routine_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ai_create_new_routine),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                    }

                    // Square button, styled like the one beside the Gemini monthly summary: the
                    // templates are a shortcut into the same thing the button on its left creates.
                    IconButton(
                        onClick = { showPredefinedRoutines = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkSurfaceVariant)
                            .border(
                                1.dp,
                                ElectricCyan.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .testTag("open_predefined_routines_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = stringResource(R.string.ai_browse_starter_routines_content_desc),
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Starter routine browser. Adopting one saves an ordinary routine the athlete then owns.
        if (showPredefinedRoutines) {
            PredefinedRoutinesSheet(
                allExercises = allExercises,
                onAdopt = { template ->
                    viewModel.adoptPredefinedRoutine(template)
                    showPredefinedRoutines = false
                },
                onDismiss = { showPredefinedRoutines = false }
            )
        }

        // Deleting a saved routine always asks for confirmation first (a mis-tap must not destroy it)
        routinePendingDeletion?.let { routine ->
            DeleteRoutineConfirmDialog(
                routine = routine,
                onConfirm = {
                    routinePendingDeletion = null
                    viewModel.deleteRoutine(routine)
                },
                onDismiss = { routinePendingDeletion = null }
            )
        }

        // Multi-day selector dialog
        if (routineForDayPicker != null) {
            val pickerDays = remember(routineForDayPicker, allExercises) {
                RoutineParser.parseDays(routineForDayPicker!!.exercisesJson, allExercises)
            }
            SelectRoutineDayDialog(
                routineName = routineForDayPicker!!.name,
                days = pickerDays,
                onSelectDay = { day ->
                    val r = routineForDayPicker!!
                    routineForDayPicker = null
                    safeStartRoutine(PendingRoutineLaunch.StartExisting(r, day.weekday))
                },
                onDismiss = { routineForDayPicker = null }
            )
        }

        // Prompt user if they attempt to launch a routine while a quick workout is active
        if (showExitQuickWorkoutPrompt) {
            ExitQuickWorkoutPromptDialog(
                onConfirm = {
                    showExitQuickWorkoutPrompt = false
                    viewModel.discardActiveSession()
                    pendingRoutineLaunch?.let { executePendingRoutineLaunch(it) }
                    pendingRoutineLaunch = null
                },
                onDismiss = {
                    showExitQuickWorkoutPrompt = false
                    pendingRoutineLaunch = null
                }
            )
        }

        // Create Routine Screen Overlay (also used to edit an existing routine). It fades and
        // settles in/out instead of snapping: the top-left X used to drop the athlete straight
        // back onto this page with no transition at all.
        AnimatedVisibility(
            visible = showCreateRoutineDialog,
            enter = fadeIn(tween(220)) +
                slideInVertically(
                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 12 }
                ),
            exit = fadeOut(tween(260)) +
                slideOutVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    targetOffsetY = { it / 12 }
                )
        ) {
            CreateRoutineScreen(
                viewModel = viewModel,
                editingRoutine = routineBeingEdited ?: lastRoutineBeingEdited,
                onDismiss = {
                    showCreateRoutineDialog = false
                    routineBeingEdited = null
                },
                onRoutineSaved = {
                    showCreateRoutineDialog = false
                    routineBeingEdited = null
                }
            )
        }
    }
}

/**
 * Confirmation dialog shown before a saved routine is deleted, so a mis-tap on the trash icon can
 * never destroy a program the user built or generated.
 */


@Composable
private fun SavedRoutineCard(
    routine: SavedRoutine,
    allExercises: List<Exercise>,
    onStartWorkout: () -> Unit,
    onDuplicate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isScheduledWeek: Boolean = false,
    onScheduleWeek: () -> Unit = {}
) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .testTag("saved_routine_card_${routine.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Text(
                        text = stringResource(R.string.ai_routine_days_per_week, routine.daysPerWeek, routine.goal),
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.ai_delete),
                        tint = FireRed.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (routine.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = parseInlineMarkdown(routine.description, TextMuted),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Formatted exercise list display with day chips and structured rows (replaces raw JSON)
            RoutineExerciseListDisplay(
                routine = routine,
                allExercises = allExercises,
                isExpanded = isExpanded,
                onToggleExpand = { isExpanded = !isExpanded }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Which routine the athlete is following this week.
            //
            // Only one routine can be the plan, and it is never picked for them: the Home screen
            // asks before it schedules anything, and this is where the answer is given.
            OutlinedButton(
                onClick = onScheduleWeek,
                enabled = !isScheduledWeek,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (isScheduledWeek) MintGreen else ElectricCyan
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isScheduledWeek) MintGreen else ElectricCyan
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_week_button_${routine.id}")
            ) {
                Icon(
                    imageVector = if (isScheduledWeek) Icons.Default.Check else Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = if (isScheduledWeek) MintGreen else ElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isScheduledWeek) {
                        stringResource(R.string.ai_scheduled_this_week)
                    } else {
                        stringResource(R.string.ai_schedule_this_week)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isScheduledWeek) MintGreen else ElectricCyan
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Start Workout + Copy + Edit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStartWorkout,
                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = OnAccent),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("start_routine_button_${routine.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = OnAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ai_start_workout),
                        color = OnAccent,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Duplicate this routine (exact copy)
                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier
                        .size(46.dp)
                        .background(MintGreen.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .border(1.dp, MintGreen.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .testTag("duplicate_routine_button_${routine.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.ai_duplicate_routine_content_desc),
                        tint = MintGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Edit this routine in the Create Routine screen
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(46.dp)
                        .background(ElectricCyan.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .testTag("edit_routine_button_${routine.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.ai_edit_routine_content_desc),
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
