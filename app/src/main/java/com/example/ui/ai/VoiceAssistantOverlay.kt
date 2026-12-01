package com.example.ui.ai

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.i18n.LocalAppStrings
import kotlin.math.sin

/**
 * Interactive Voice Overlay with explicit microphone permission gating and mandatory
 * editable transcript review before sending any voice query.
 */
@Composable
fun VoiceAssistantOverlay(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val omniState by viewModel.omniVoiceState.collectAsStateWithLifecycle()
    if (omniState.activeRecipe == null && !omniState.isGeneralMode) return

    val isListening by viewModel.voiceAssistantManager.isListening.collectAsStateWithLifecycle()
    val isTranscribing by viewModel.voiceAssistantManager.isTranscribing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceAssistantManager.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceAssistantManager.partialTranscript.collectAsStateWithLifecycle()
    val audioLevel by viewModel.voiceAssistantManager.audioLevel.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceAssistantManager.voiceError.collectAsStateWithLifecycle()
    val pendingTranscript by viewModel.pendingVoiceTranscript.collectAsStateWithLifecycle()

    var showPermissionMessage by remember { mutableStateOf(false) }
    var textFallbackInput by remember { mutableStateOf("") }

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
        val bestMatch = matches?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        if (bestMatch.isNotBlank()) {
            viewModel.onSystemVoiceTranscriptReceived(bestMatch)
        } else if (result.resultCode != android.app.Activity.RESULT_CANCELED) {
            viewModel.onSystemVoiceCaptureFailed()
        }
    }

    val triggerVoiceCapture: () -> Unit = {
        viewModel.startOmniVoiceListening(
            activityContext = context,
            onLaunchSystemRecognizer = { intent ->
                try {
                    systemSpeechLauncher.launch(intent)
                    true
                } catch (_: android.content.ActivityNotFoundException) {
                    false
                } catch (_: Exception) {
                    false
                }
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        showPermissionMessage = !granted
        if (granted) {
            triggerVoiceCapture()
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(omniState.messages.size) {
        if (omniState.messages.isNotEmpty()) {
            listState.animateScrollToItem(omniState.messages.size - 1)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopOmniVoiceListening()
            viewModel.stopOmniVoiceSpeaking()
        }
    }

    Dialog(
        onDismissRequest = {
            viewModel.discardPendingVoiceTranscript()
            viewModel.closeOmniVoice()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val targetMaxHeight = (maxHeight * 0.92f).coerceIn(360.dp, 680.dp)

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = targetMaxHeight)
                    .testTag("omni_voice_overlay")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = strings.omniVoiceTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                viewModel.discardPendingVoiceTranscript()
                                viewModel.closeOmniVoice()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("btn_close_omni_voice")
                        ) {
                            Icon(imageVector = Icons.Filled.Close, contentDescription = strings.close)
                        }
                    }

                    HorizontalDivider()

                    // Voice Hub
                    OmniVoiceWaveformHub(
                        isListening = isListening,
                        isTranscribing = isTranscribing,
                        isSpeaking = isSpeaking,
                        isThinking = omniState.isThinking,
                        audioLevel = audioLevel,
                        partialTranscript = partialTranscript,
                        onMicClick = {
                            if (isListening) {
                                viewModel.stopOmniVoiceListening()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    showPermissionMessage = false
                                    triggerVoiceCapture()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        onStopSpeaking = { viewModel.stopOmniVoiceSpeaking() },
                        onReplayLast = {
                            omniState.lastSpokenResponse?.let { viewModel.speakOmniVoiceText(it) }
                        },
                        hasSpokenReply = !omniState.lastSpokenResponse.isNullOrBlank()
                    )

                    // Mandatory Transcript Review & Confirmation Card before sending voice input
                    if (pendingTranscript != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_voice_transcript_review")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.reviewTranscriptTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                OutlinedTextField(
                                    value = pendingTranscript.orEmpty(),
                                    onValueChange = { viewModel.updatePendingVoiceTranscript(it) },
                                    singleLine = false,
                                    maxLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_voice_transcript_edit")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { viewModel.discardPendingVoiceTranscript() },
                                        modifier = Modifier.testTag("btn_discard_voice_transcript")
                                    ) {
                                        Text(strings.discardBtn)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        enabled = !pendingTranscript.isNullOrBlank() && !omniState.isThinking,
                                        onClick = { viewModel.confirmAndSendPendingVoiceTranscript(autoSpeak = true) },
                                        modifier = Modifier.testTag("btn_confirm_send_voice_transcript")
                                    ) {
                                        Text(strings.confirmAndSendBtn, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    if (showPermissionMessage) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.omniVoicePermissionRationale,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    if (!voiceError.isNullOrBlank() || !omniState.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = omniState.errorMessage ?: voiceError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    // Conversation History
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 100.dp, max = 240.dp)
                            .testTag("omni_voice_message_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(omniState.messages, key = { it.id }) { msg ->
                            val isUser = msg.isFromUser
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 14.dp,
                                        topEnd = 14.dp,
                                        bottomStart = if (isUser) 14.dp else 4.dp,
                                        bottomEnd = if (isUser) 4.dp else 14.dp
                                    ),
                                    color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth(0.90f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!isUser) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { viewModel.speakOmniVoiceText(msg.text) }
                                                    .padding(vertical = 2.dp, horizontal = 4.dp)
                                                    .testTag("btn_replay_chef_voice")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = strings.omniVoiceReplayAudio,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = strings.omniVoiceReplayAudio,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Prompts
                    val quickPrompts = if (omniState.isGeneralMode) {
                        listOf(
                            strings.promptQuickDinner,
                            strings.promptPaneerSub,
                            strings.promptJainTips
                        )
                    } else {
                        listOf(
                            strings.omniVoiceQuickSub,
                            strings.omniVoiceQuickAyurveda,
                            strings.omniVoiceQuickStepTip
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(quickPrompts) { idx, qp ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.sendOmniVoiceRecipeQuery(qp, autoSpeak = true) },
                                label = { Text(qp, fontSize = 11.sp, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("chip_omni_voice_prompt_$idx")
                            )
                        }
                    }

                    // Companion Text Input Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = textFallbackInput,
                            onValueChange = { textFallbackInput = it },
                            placeholder = {
                                Text(
                                    text = strings.omniVoiceInputPlaceholder,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_omni_voice_text")
                        )
                        val canSendFromBar = (textFallbackInput.isNotBlank() || !pendingTranscript.isNullOrBlank()) && !omniState.isThinking
                        IconButton(
                            onClick = {
                                if (textFallbackInput.isNotBlank()) {
                                    viewModel.sendOmniVoiceRecipeQuery(textFallbackInput, autoSpeak = true)
                                    textFallbackInput = ""
                                } else if (!pendingTranscript.isNullOrBlank()) {
                                    viewModel.confirmAndSendPendingVoiceTranscript(autoSpeak = true)
                                }
                            },
                            enabled = canSendFromBar,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSendFromBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .testTag("btn_send_omni_voice_text")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = strings.sendBtn,
                                tint = if (canSendFromBar) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OmniVoiceWaveformHub(
    isListening: Boolean,
    isTranscribing: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    audioLevel: Float,
    partialTranscript: String,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onReplayLast: () -> Unit,
    hasSpokenReply: Boolean
) {
    val strings = LocalAppStrings.current
    val isHindi = strings.language == com.example.ui.i18n.AppLanguage.HINDI
    val transcribingLabel = if (isHindi) "आपकी आवाज़ समझी जा रही है..." else "Interpreting your voice..."
    val infiniteTransition = rememberInfiniteTransition(label = "omni_voice_pulse")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val micScale = if (isListening) {
        1f + (audioLevel * 0.14f) + (0.04f * sin(pulsePhase))
    } else {
        1f
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .scale(micScale)
                    .clip(CircleShape)
                    .background(if (isListening) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary)
                    .clickable(enabled = !isTranscribing && !isThinking) { onMicClick() }
                    .testTag("btn_omni_voice_mic"),
                contentAlignment = Alignment.Center
            ) {
                if (isThinking || isTranscribing) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isListening) strings.omniVoiceStopListening else strings.omniVoiceTapToSpeak,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(20.dp)
                ) {
                    for (i in 0 until 7) {
                        val activeFactor = when {
                            isListening -> {
                                val wave = ((sin(pulsePhase + i * 0.8f) + 1f) / 2f)
                                (0.25f + (audioLevel * 0.55f) + (wave * 0.35f)).coerceIn(0.2f, 1f)
                            }
                            isSpeaking -> {
                                val wave = ((sin(pulsePhase * 1.4f + i * 0.9f) + 1f) / 2f)
                                (0.25f + wave * 0.75f).coerceIn(0.2f, 1f)
                            }
                            isThinking || isTranscribing -> {
                                val wave = ((sin(pulsePhase + i * 0.6f) + 1f) / 2f)
                                (0.2f + wave * 0.4f).coerceIn(0.2f, 0.6f)
                            }
                            else -> 0.25f
                        }
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height((18.dp * activeFactor).coerceAtLeast(5.dp))
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        isListening -> Color(0xFFD32F2F)
                                        isSpeaking -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    }
                                )
                        )
                    }
                }

                Text(
                    text = when {
                        isTranscribing -> transcribingLabel
                        isListening && partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                        isListening -> strings.omniVoiceListening
                        isThinking -> strings.chefThinking
                        isSpeaking -> strings.omniVoiceSpeaking
                        else -> strings.omniVoiceTapToSpeak
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isListening || isSpeaking || isTranscribing) FontWeight.Bold else FontWeight.Medium,
                    fontStyle = if (isListening && partialTranscript.isNotBlank()) FontStyle.Italic else FontStyle.Normal,
                    color = if (isListening) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSpeaking) {
                OutlinedButton(
                    onClick = onStopSpeaking,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_omni_voice_stop_audio")
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = strings.omniVoiceStopSpeaking, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.omniVoiceStopSpeaking, fontSize = 11.sp)
                }
            } else if (hasSpokenReply && !isListening && !isTranscribing && !isThinking) {
                OutlinedButton(
                    onClick = onReplayLast,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_omni_voice_replay_last")
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = strings.omniVoiceReplayAudio, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.omniVoiceReplayAudio, fontSize = 11.sp)
                }
            }
        }
    }
}
