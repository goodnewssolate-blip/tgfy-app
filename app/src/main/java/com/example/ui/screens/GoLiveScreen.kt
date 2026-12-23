package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LiveChatMessage
import com.example.data.LiveRoom
import com.example.data.PassageCategory
import com.example.data.PostVisibility
import com.example.data.StartLiveInput
import com.example.data.UserProfile
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.JadeLight
import kotlinx.coroutines.flow.Flow
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoLiveScreen(
    myProfile: UserProfile,
    isAdmin: Boolean,
    isSaving: Boolean,
    observeLiveRoom: (String) -> Flow<LiveRoom?>,
    observeLiveMessages: (String) -> Flow<List<LiveChatMessage>>,
    onStartLive: (StartLiveInput, (String) -> Unit) -> Unit,
    onPushFrame: (String, String, Boolean) -> Unit,
    onUpdateControls: (String, Boolean?, String?) -> Unit,
    onEndLive: (String, () -> Unit) -> Unit,
    onSendLiveMessage: (String, String, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeRoomId by remember { mutableStateOf<String?>(null) }
    var showEndConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (activeRoomId != null) {
            showEndConfirm = true
        } else {
            onBack()
        }
    }

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PassageCategory.FAITH) }
    var pinnedVerse by remember { mutableStateOf("") }
    var visibility by remember(myProfile.accountPrivacy) {
        mutableStateOf(
            if (myProfile.isPrivateAccount()) PostVisibility.FRIENDS else PostVisibility.PUBLIC
        )
    }
    var externalStreamUrl by remember { mutableStateOf("") }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = result[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    val roomId = activeRoomId
    if (roomId == null) {
        // Pre-live Studio Setup
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = { Text("Go Live on TGFY") },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("golive_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (myProfile.suspended && !isAdmin) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Your account is currently suspended from starting live streams.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Camera & Mic Permissions", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (hasCameraPermission && hasAudioPermission) {
                                    "Camera and microphone are ready for live video."
                                } else {
                                    "Grant camera and microphone access to broadcast live video, or go live in audio & chat studio mode."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!hasCameraPermission || !hasAudioPermission) {
                                OutlinedButton(
                                    onClick = {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.CAMERA,
                                                Manifest.permission.RECORD_AUDIO
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Enable Camera & Mic")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(120) },
                        label = { Text("Live Stream Title") },
                        placeholder = { Text("Morning Focus, Habit Q&A, or Deep Work Session") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("golive_title_input")
                    )

                    OutlinedTextField(
                        value = pinnedVerse,
                        onValueChange = { pinnedVerse = it.take(500) },
                        label = { Text("Pinned Focus Note (Optional)") },
                        placeholder = { Text("Small daily habits compound into big results...") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Audience", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = visibility == PostVisibility.PUBLIC,
                            onClick = { visibility = PostVisibility.PUBLIC },
                            leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Public") }
                        )
                        FilterChip(
                            selected = visibility == PostVisibility.FRIENDS,
                            onClick = { visibility = PostVisibility.FRIENDS },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Friends Only") }
                        )
                    }

                    Text("Topic Category", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PassageCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.displayLabel) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = externalStreamUrl,
                        onValueChange = { externalStreamUrl = it.take(500) },
                        label = { Text("Optional External Live Link (YouTube/Stream)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            if (!hasCameraPermission) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.CAMERA,
                                        Manifest.permission.RECORD_AUDIO
                                    )
                                )
                            }
                            onStartLive(
                                StartLiveInput(
                                    title = title,
                                    category = category,
                                    pinnedVerse = pinnedVerse,
                                    visibility = visibility,
                                    externalStreamUrl = externalStreamUrl
                                )
                            ) { createdId ->
                                activeRoomId = createdId
                            }
                        },
                        enabled = title.isNotBlank() && !isSaving && !(myProfile.suspended && !isAdmin),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("start_live_broadcast_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Filled.RadioButtonChecked, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Start Live Broadcast")
                    }
                }
            }
        }
    } else {
        // Active Live Broadcast Stage
        val roomFlow = remember(roomId) { observeLiveRoom(roomId) }
        val messagesFlow = remember(roomId) { observeLiveMessages(roomId) }
        val liveRoom by roomFlow.collectAsStateWithLifecycle(initialValue = null)
        val liveMessages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        var useFrontCamera by remember { mutableStateOf(true) }
        var isMuted by remember { mutableStateOf(false) }
        var cameraError by remember { mutableStateOf<String?>(null) }
        var chatDraft by remember { mutableStateOf("") }

        // If Sovereign Admin forced the stream to end remotely, exit smoothly
        LaunchedEffect(liveRoom?.status) {
            if (liveRoom?.status == "ended") {
                activeRoomId = null
                onBack()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ForestGreenDark, Color.Black)))
        ) {
            if (hasCameraPermission && cameraError == null) {
                LiveCameraPreviewStage(
                    useFrontCamera = useFrontCamera,
                    onFrameCaptured = { dataUrl ->
                        onPushFrame(roomId, dataUrl, isMuted)
                    },
                    onCameraUnavailable = { errMsg ->
                        cameraError = errMsg
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VideocamOff,
                        contentDescription = null,
                        tint = JadeLight,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "Studio Live Broadcast Active",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = cameraError ?: "Camera permission disabled. Viewers can still join your live chat and pinned note.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Top Broadcast HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 42.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(color = CrimsonError, shape = RoundedCornerShape(50.dp)) {
                        Text(
                            text = "LIVE",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Surface(color = Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(50.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${liveRoom?.viewerCount ?: 0}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Filled.Favorite, contentDescription = null, tint = JadeLight, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${liveRoom?.reactionCount ?: 0}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Button(
                    onClick = { showEndConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("end_live_button")
                ) {
                    Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("End")
                }
            }

            // Bottom Controls & Live Chat
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)))
                    )
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (pinnedVerse.isNotBlank()) {
                    Surface(
                        color = EmeraldGreen.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = pinnedVerse,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(liveMessages.takeLast(30), key = { it.id }) { msg ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${msg.senderName}: ${msg.text}",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            isMuted = !isMuted
                            onUpdateControls(roomId, isMuted, null)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = if (isMuted) "Unmute mic" else "Mute mic",
                            tint = Color.White
                        )
                    }
                    if (hasCameraPermission && cameraError == null) {
                        IconButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cameraswitch,
                                contentDescription = "Switch camera",
                                tint = Color.White
                            )
                        }
                    }

                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it.take(300) },
                        placeholder = { Text("Say something to viewers…", color = Color.White.copy(alpha = 0.7f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = JadeLight,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = chatDraft.trim()
                            if (clean.isNotEmpty()) {
                                onSendLiveMessage(roomId, clean) { chatDraft = "" }
                            }
                        },
                        enabled = chatDraft.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(EmeraldGreen)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    }

    if (showEndConfirm && roomId != null) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            title = { Text("End Live Broadcast?") },
            text = { Text("Stop streaming now and close the live room for viewers?") },
            confirmButton = {
                Button(
                    onClick = {
                        showEndConfirm = false
                        onEndLive(roomId) {
                            activeRoomId = null
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text("End Broadcast")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) {
                    Text("Keep Streaming")
                }
            }
        )
    }
}

@Composable
private fun LiveCameraPreviewStage(
    useFrontCamera: Boolean,
    onFrameCaptured: (String) -> Unit,
    onCameraUnavailable: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(useFrontCamera) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val selector = if (useFrontCamera && cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        onCameraUnavailable("No device camera detected; broadcasting in Studio Audio/Chat mode.")
                        return@addListener
                    }

                    val preview = Preview.Builder().build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }

                    var lastFrameSentMs = 0L
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            val now = System.currentTimeMillis()
                            if (now - lastFrameSentMs >= 1500L) {
                                lastFrameSentMs = now
                                val rawBmp = imageProxy.toBitmap()
                                val rotation = imageProxy.imageInfo.rotationDegrees
                                val rotated = if (rotation != 0) {
                                    val m = Matrix().apply { postRotate(rotation.toFloat()) }
                                    Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true).also {
                                        if (it !== rawBmp) rawBmp.recycle()
                                    }
                                } else {
                                    rawBmp
                                }
                                val longest = max(rotated.width, rotated.height)
                                val scaled = if (longest > 420) {
                                    val ratio = 420f / longest.toFloat()
                                    Bitmap.createScaledBitmap(
                                        rotated,
                                        (rotated.width * ratio).roundToInt().coerceAtLeast(1),
                                        (rotated.height * ratio).roundToInt().coerceAtLeast(1),
                                        true
                                    ).also {
                                        if (it !== rotated) rotated.recycle()
                                    }
                                } else {
                                    rotated
                                }
                                val baos = ByteArrayOutputStream()
                                scaled.compress(Bitmap.CompressFormat.JPEG, 52, baos)
                                scaled.recycle()
                                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                                val dataUrl = "data:image/jpeg;base64,$encoded"
                                if (dataUrl.length <= 240_000) {
                                    mainExecutor.execute { onFrameCaptured(dataUrl) }
                                }
                            }
                        } catch (_: Exception) {
                        } finally {
                            imageProxy.close()
                        }
                    }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        analysis
                    )
                } catch (e: Exception) {
                    onCameraUnavailable(e.localizedMessage ?: "Camera unavailable on this device.")
                }
            },
            mainExecutor
        )
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
