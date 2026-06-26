package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ChessAnalysisHistory
import com.example.data.ChessBoardState
import com.example.data.ChessPiece
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChessApp(viewModel: ChessViewModel) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // Camera Uri creation state
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Launchers
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setImageUri(uri)
            viewModel.navigateTo(Screen.BoardSetup) // Go to setup to preview & trigger analysis
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            viewModel.setImageUri(tempCameraUri)
            viewModel.navigateTo(Screen.BoardSetup)
        }
    }

    // Permission Launcher
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = viewModel.createTempImageFile(context)
            if (uri != null) {
                tempCameraUri = uri
                cameraLauncher.launch(uri)
            }
        } else {
            Toast.makeText(context, "Camera permission required to capture photos.", Toast.LENGTH_SHORT).show()
        }
    }

    MyApplicationTheme(darkTheme = isDarkMode) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GridOn,
                                contentDescription = "Logo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "ChessMove AI",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    navigationIcon = {
                        if (currentScreen != Screen.Home) {
                            IconButton(onClick = { viewModel.navigateTo(Screen.Home) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Default.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.navigateTo(Screen.About) }) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "About App",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { viewModel.navigateTo(Screen.Settings) }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Background ambient cyber gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                                    Color(0xFF070B11)
                                )
                            )
                        )
                )

                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "ScreenTransition"
                ) { screen ->
                    when (screen) {
                        is Screen.Home -> HomeScreen(
                            viewModel = viewModel,
                            onUploadClick = { galleryLauncher.launch("image/*") },
                            onCaptureClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    requestPermissionLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    val uri = viewModel.createTempImageFile(context)
                                    if (uri != null) {
                                        tempCameraUri = uri
                                        cameraLauncher.launch(uri)
                                    }
                                }
                            }
                        )
                        is Screen.BoardSetup -> BoardSetupScreen(viewModel = viewModel)
                        is Screen.AnalysisResult -> AnalysisResultScreen(viewModel = viewModel)
                        is Screen.History -> HistoryScreen(viewModel = viewModel)
                        is Screen.Settings -> SettingsScreen(viewModel = viewModel)
                        is Screen.About -> AboutScreen(viewModel = viewModel)
                    }
                }

                // Loading overlay
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.7f))
                            .clickable(enabled = false) {},
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "AI Engine Analyzing...",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Calculating optimal moves & advantages",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                // Error toast notification banner
                errorMessage?.let { error ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Error",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = error,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1.0f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    viewModel: ChessViewModel,
    onUploadClick: () -> Unit,
    onCaptureClick: () -> Unit
) {
    val board by viewModel.boardState.collectAsState()
    val side by viewModel.sideToMove.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Telemetry system active status bar
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Pulsing tech active indicator
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF00FFBB), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "SYSTEM ONLINE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF00FFBB)
                        )
                    }
                    Text(
                        "CORE ENGINE: READY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            // Elegant Technical Hero Metrics Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "TACTICAL METRICS MODULE",
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            letterSpacing = 1.sp
                        )
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "VER 3.5-F",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Analyze board positions dynamically. Snap or upload chessboard images, perform manual setup, study forced mate lines, and calculate winning confidence parameters instantly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        item {
            // Chess Board Preview showing the active configuration
            Text(
                text = "Active Position Preview (${side} to Move)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            ChessBoardView(
                board = board,
                orientation = "white",
                onSquareClick = {}
            )
        }

        item {
            // Buttons list
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeMenuButton(
                        text = "Upload Photo",
                        icon = Icons.Default.PhotoLibrary,
                        testTag = "home_upload_button",
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onUploadClick
                    )
                    HomeMenuButton(
                        text = "Capture Photo",
                        icon = Icons.Default.CameraAlt,
                        testTag = "home_capture_button",
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onCaptureClick
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeMenuButton(
                        text = "Manual Setup",
                        icon = Icons.Default.Edit,
                        testTag = "home_manual_setup_button",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(Screen.BoardSetup) }
                    )
                    HomeMenuButton(
                        text = "Analyze Board",
                        icon = Icons.Default.QueryStats,
                        testTag = "home_analyze_button",
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.analyzeBestMove(viewModel.getApplication()) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeMenuButton(
                        text = "Move History",
                        icon = Icons.Default.History,
                        testTag = "home_history_button",
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(Screen.History) }
                    )
                    HomeMenuButton(
                        text = "Settings",
                        icon = Icons.Default.Settings,
                        testTag = "home_settings_button",
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(Screen.Settings) }
                    )
                }

                HomeMenuButton(
                    text = "About App",
                    icon = Icons.Default.Info,
                    testTag = "home_about_button",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.navigateTo(Screen.About) }
                )
            }
        }
    }
}

@Composable
fun HomeMenuButton(
    text: String,
    icon: ImageVector,
    testTag: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = color
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
        modifier = modifier
            .testTag(testTag)
            .height(84.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = text.uppercase(),
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BoardSetupScreen(viewModel: ChessViewModel) {
    val context = LocalContext.current
    val board by viewModel.boardState.collectAsState()
    val side by viewModel.sideToMove.collectAsState()
    val cwK by viewModel.castleWhiteKingside.collectAsState()
    val cwQ by viewModel.castleWhiteQueenside.collectAsState()
    val cbK by viewModel.castleBlackKingside.collectAsState()
    val cbQ by viewModel.castleBlackQueenside.collectAsState()
    val epSquare by viewModel.enPassant.collectAsState()
    val selectedPiece by viewModel.editorSelectedPiece.collectAsState()
    val imageUri by viewModel.capturedImageUri.collectAsState()
    val imageRotation by viewModel.imageRotation.collectAsState()
    val cropPercentage by viewModel.cropPercentage.collectAsState()
    val isRecognitionUncertain by viewModel.isRecognitionUncertain.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Uncertain detection notice
        if (isRecognitionUncertain) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f)),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uncertain_detection_warning")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PriorityHigh,
                            contentDescription = "Uncertain Vision Detection Warning",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "AI VISION SCAN UNCERTAIN",
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "The board scan results are uncertain. Please manually verify the position and correct any misplaced/missing pieces on the editor below before running Stockfish engine analysis.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // Image crop preview if camera/gallery is uploaded
        imageUri?.let { uri ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Uploaded Board Photo Preview",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            // Render image with local rotate & simulated crop
                            val padding = (cropPercentage * 100).dp
                            AsyncImage(
                                model = uri,
                                contentDescription = "Board Capture",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(padding)
                                    .rotate(imageRotation)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Button(
                                onClick = { viewModel.rotateImage() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.RotateRight, contentDescription = "Rotate")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rotate", fontSize = 12.sp)
                            }

                            Button(
                                onClick = { viewModel.analyzeBoardPhoto(context) {} },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "AI Vision Scan")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Detect Board", fontSize = 12.sp)
                            }

                            Button(
                                onClick = { viewModel.setImageUri(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove Photo")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Remove", fontSize = 12.sp)
                            }
                        }

                        // Crop zoom slider
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                        ) {
                            Text("Zoom / Crop Frame:", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = cropPercentage,
                                onValueChange = { viewModel.setCropPercentage(it) },
                                valueRange = 0f..0.4f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Chess Board Editor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // The actual Chess Board Clickable view
                    ChessBoardView(
                        board = board,
                        orientation = "white",
                        onSquareClick = { coord ->
                            viewModel.onSquareClickedInEditor(coord)
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Piece Selection Pallet",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    // Pieces Selector Row
                    PieceSelectorPallet(
                        selectedPiece = selectedPiece,
                        onPieceSelect = { viewModel.selectEditorPiece(it) }
                    )
                }
            }
        }

        // Side to move and castling setup
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Board Parameters Setup",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Side selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Side To Move:")
                        Button(
                            onClick = { viewModel.toggleSideToMove() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (side == "White") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Text(side)
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))

                    // Castling rights
                    Text("Castling Rights:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("White", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = cwK, onCheckedChange = { viewModel.setCastleWhiteKingside(it) })
                                Text("O-O", fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = cwQ, onCheckedChange = { viewModel.setCastleWhiteQueenside(it) })
                                Text("O-O-O", fontSize = 12.sp)
                            }
                        }

                        Column {
                            Text("Black", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = cbK, onCheckedChange = { viewModel.setCastleBlackKingside(it) })
                                Text("o-o", fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = cbQ, onCheckedChange = { viewModel.setCastleBlackQueenside(it) })
                                Text("o-o-o", fontSize = 12.sp)
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))

                    // En Passant
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("En Passant (e.g. e3, -):", fontSize = 13.sp)
                        OutlinedTextField(
                            value = epSquare,
                            onValueChange = { viewModel.setEnPassant(it) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            modifier = Modifier.width(80.dp),
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                        )
                    }
                }
            }
        }

        // Action Buttons Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.clearBoard() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("board_setup_clear_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Board")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear")
                }

                OutlinedButton(
                    onClick = { viewModel.resetBoard() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("board_setup_reset_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset Board")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }

                Button(
                    onClick = { viewModel.analyzeBestMove(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("board_setup_analyze_button")
                ) {
                    Icon(Icons.Default.QueryStats, contentDescription = "Analyze")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("AI Analyze")
                }
            }
        }
    }
}

@Composable
fun PieceSelectorPallet(
    selectedPiece: ChessPiece?,
    onPieceSelect: (ChessPiece?) -> Unit
) {
    val whitePieces = listOf('P', 'N', 'B', 'R', 'Q', 'K')
    val blackPieces = listOf('p', 'n', 'b', 'r', 'q', 'k')

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // White pieces selector row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            whitePieces.forEach { char ->
                val piece = ChessPiece(char, true)
                val isSelected = selectedPiece == piece
                PieceButton(piece, isSelected) { onPieceSelect(piece) }
            }
        }

        // Black pieces selector row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            blackPieces.forEach { char ->
                val piece = ChessPiece(char.uppercaseChar(), false)
                val isSelected = selectedPiece == piece
                PieceButton(piece, isSelected) { onPieceSelect(piece) }
            }
        }

        // Eraser button
        Button(
            onClick = { onPieceSelect(null) },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (selectedPiece == null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            Icon(Icons.Default.Clear, contentDescription = "Eraser")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Eraser / Empty Square", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PieceButton(
    piece: ChessPiece,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val pieceSymbol = when (piece.type) {
        'K' -> "♚"
        'Q' -> "♛"
        'R' -> "♜"
        'B' -> "♝"
        'N' -> "♞"
        'P' -> "♟"
        else -> ""
    }

    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .background(
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent,
                shape = CircleShape
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                shape = CircleShape
            )
    ) {
        Text(
            text = pieceSymbol,
            fontSize = 24.sp,
            color = if (piece.isWhite) ChessGold else Color(0xFF333333)
        )
    }
}

@Composable
fun ChessBoardView(
    board: Map<String, ChessPiece>,
    orientation: String = "white",
    arrowFromSquare: String = "",
    arrowToSquare: String = "",
    onSquareClick: (String) -> Unit
) {
    // 8x8 Grid
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            .background(MaterialTheme.colorScheme.background)
    ) {
        val boardWidth = maxWidth
        val cellSize = boardWidth / 8

        Column(modifier = Modifier.fillMaxSize()) {
            for (rankIndex in 0 until 8) {
                val rankNum = if (orientation == "white") 8 - rankIndex else rankIndex + 1
                Row(modifier = Modifier.weight(1f)) {
                    for (fileIndex in 0 until 8) {
                        val fileChar = if (orientation == "white") ('a' + fileIndex) else ('h' - fileIndex)
                        val coordinate = "$fileChar$rankNum"
                        val isLight = (rankIndex + fileIndex) % 2 == 0
                        val squareColor = if (isLight) ChessLightSquare else ChessDarkSquare

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(squareColor)
                                .clickable { onSquareClick(coordinate) },
                            contentAlignment = Alignment.Center
                        ) {
                            // Chess Piece
                            val piece = board[coordinate]
                            if (piece != null) {
                                val symbol = when (piece.type) {
                                    'K' -> "♚"
                                    'Q' -> "♛"
                                    'R' -> "♜"
                                    'B' -> "♝"
                                    'N' -> "♞"
                                    'P' -> "♟"
                                    else -> ""
                                }
                                val pieceColor = if (piece.isWhite) Color.White else Color(0xFF151515)
                                val shadowColor = if (piece.isWhite) Color.Black else Color.White
                                
                                Text(
                                    text = symbol,
                                    fontSize = 32.sp,
                                    color = pieceColor,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }

                            // Coordinate label on outer boundary squares (e.g. a1, h8)
                            if (fileIndex == 0) {
                                Text(
                                    text = rankNum.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLight) ChessDarkSquare else ChessLightSquare,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(2.dp)
                                )
                            }
                            if (rankIndex == 7) {
                                Text(
                                    text = fileChar.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLight) ChessDarkSquare else ChessLightSquare,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Suggested Best Move Arrow Custom Drawing
        if (arrowFromSquare.isNotEmpty() && arrowToSquare.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pxCellSize = size.width / 8f

                fun getSquareCenter(coord: String): Offset? {
                    if (coord.length < 2) return null
                    val file = coord[0]
                    val rank = coord[1].toString().toIntOrNull() ?: return null

                    val fileIdx = if (orientation == "white") file - 'a' else 'h' - file
                    val rankIdx = if (orientation == "white") 8 - rank else rank - 1

                    if (fileIdx !in 0..7 || rankIdx !in 0..7) return null

                    val x = fileIdx * pxCellSize + pxCellSize / 2f
                    val y = rankIdx * pxCellSize + pxCellSize / 2f
                    return Offset(x, y)
                }

                val start = getSquareCenter(arrowFromSquare)
                val end = getSquareCenter(arrowToSquare)

                if (start != null && end != null) {
                    val arrowColor = Color(0xFF00E5FF) // Electric blue neon pointer
                    val strokeW = 6.dp.toPx()

                    // Draw the line shaft
                    drawLine(
                        color = arrowColor.copy(alpha = 0.85f),
                        start = start,
                        end = end,
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )

                    // Draw the arrowhead
                    val angle = atan2(end.y - start.y, end.x - start.x)
                    val arrowHeadLength = 18.dp.toPx()
                    val arrowHeadAngle = 40.0 * Math.PI / 180.0

                    val x1 = end.x - arrowHeadLength * cos(angle - arrowHeadAngle).toFloat()
                    val y1 = end.y - arrowHeadLength * sin(angle - arrowHeadAngle).toFloat()
                    val x2 = end.x - arrowHeadLength * cos(angle + arrowHeadAngle).toFloat()
                    val y2 = end.y - arrowHeadLength * sin(angle + arrowHeadAngle).toFloat()

                    val arrowHeadPath = Path().apply {
                        moveTo(end.x, end.y)
                        lineTo(x1, y1)
                        lineTo(x2, y2)
                        close()
                    }

                    drawPath(
                        path = arrowHeadPath,
                        color = arrowColor
                    )
                }
            }
        }
    }
}

@Composable
fun AnalysisResultScreen(viewModel: ChessViewModel) {
    val board by viewModel.boardState.collectAsState()
    val result by viewModel.analysisResult.collectAsState()
    val showTop3 by viewModel.showTop3Moves.collectAsState()
    val userNotes by viewModel.userNotes.collectAsState()

    if (result == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No active analysis found. Go back and select Analyze Best Move.")
        }
        return
    }

    val res = result!!

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Title Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "ANALYSIS COMPLETE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            letterSpacing = 1.sp
                        )
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                res.gameStage,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Suggested optimal FEN sequence calculated by ChessMove engine.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // Active chess board displaying drawing arrow
        item {
            ChessBoardView(
                board = board,
                orientation = "white",
                arrowFromSquare = res.bestMoveFromSquare,
                arrowToSquare = res.bestMoveToSquare,
                onSquareClick = {}
            )
        }

        // Premium Move Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Best move header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Best Move Suggested", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                res.bestMove,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    res.moveType,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Confidence: ${res.confidence}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Advantage and evaluations
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Advantage Score", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                res.winningChance,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("Evaluation", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                res.evaluation,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Tactical Reason
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "AI Reasoning:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                res.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Blunder Warnings if applicable
        res.blunderWarning?.let { warning ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Warning",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Blunder Warning!",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                warning,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // Checkmate solver Finder panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.BrightnessAuto,
                            contentDescription = "Mate",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Forced Checkmate Finder",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (res.checkmateFinder.checkmateExists) {
                        Text(
                            "MATE IN ${res.checkmateFinder.mateIn ?: "X"}",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF00E5FF),
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Best line: ${res.checkmateFinder.bestForcingLine}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        Text(
                            "No forced checkmate found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // Top 3 Moves Panel
        if (showTop3 && res.top3Moves.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Candidate Moves (Top 3)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        res.top3Moves.forEachIndexed { idx, move ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        "${idx + 1}. ",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Column {
                                        Text(
                                            move.notation,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            move.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                                Text(
                                    move.evaluation,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                            if (idx < res.top3Moves.lastIndex) {
                                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            }
                        }
                    }
                }
            }
        }

        // User notes section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Session Notes",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Write personal annotations or notes for this chess position. This is saved to history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = userNotes,
                        onValueChange = { viewModel.setUserNotes(it) },
                        placeholder = { Text("Ex: Critical middle game blunder. Need to study this opening fork more.") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4,
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
                    )
                }
            }
        }

        // Back to home & disclaimer
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = { viewModel.navigateTo(Screen.Home) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("analysis_result_back_button")
                ) {
                    Text("Return to Home", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "Warning: No move is 100% guaranteed. This is AI/engine-based chess analysis. Winning advantage is estimated.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    }
}

@Composable
fun HistoryScreen(viewModel: ChessViewModel) {
    val histories by viewModel.historyList.collectAsState()
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Analysis History",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (histories.isNotEmpty()) {
                TextButton(
                    onClick = { viewModel.clearAllHistory() },
                    modifier = Modifier.testTag("history_clear_button")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = "Clear All")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (histories.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.HistoryToggleOff,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "No history records found.",
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Analyses you perform will appear here.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(histories, key = { it.id }) { history ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    sdf.format(Date(history.timestamp)),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )

                                IconButton(
                                    onClick = { viewModel.deleteHistoryItem(history.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Item",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "Best Move: ${history.bestMove}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        history.evaluation,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                    if (history.notes.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "Notes: ${history.notes}",
                                            fontSize = 11.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Button(
                                    onClick = { viewModel.restoreHistoryToActive(history) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    shape = RoundedCornerShape(4.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Load Board", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: ChessViewModel) {
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val explanationMode by viewModel.explanationMode.collectAsState()
    val engineStrength by viewModel.engineStrength.collectAsState()
    val showTop3 by viewModel.showTop3Moves.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "App Configuration",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Dark mode switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Theme Vibe", fontWeight = FontWeight.Bold)
                            Text("Switch between dark and light themes", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { viewModel.setDarkMode(it) }
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    // Explanation modes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Explanation Complexity", fontWeight = FontWeight.Bold)
                            Text("Simple Mode (beginners) vs Advanced (deep analysis)", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        }

                        Row {
                            Button(
                                onClick = { viewModel.setExplanationMode("Simple") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (explanationMode == "Simple") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (explanationMode == "Simple") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Simple", fontSize = 10.sp)
                            }
                            Button(
                                onClick = { viewModel.setExplanationMode("Advanced") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (explanationMode == "Advanced") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (explanationMode == "Advanced") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Advanced", fontSize = 10.sp)
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    // Engine strength modes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("AI Engine strength", fontWeight = FontWeight.Bold)
                            Text("Fast (speedy), Balanced (normal), or Deep (thorough calculation)", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        }

                        Row {
                            Button(
                                onClick = { viewModel.setEngineStrength("Fast") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (engineStrength == "Fast") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (engineStrength == "Fast") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Fast", fontSize = 10.sp)
                            }
                            Button(
                                onClick = { viewModel.setEngineStrength("Balanced") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (engineStrength == "Balanced") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (engineStrength == "Balanced") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(0.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Balanced", fontSize = 10.sp)
                            }
                            Button(
                                onClick = { viewModel.setEngineStrength("Deep") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (engineStrength == "Deep") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (engineStrength == "Deep") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Deep", fontSize = 10.sp)
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    // Top 3 moves switches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Top 3 Candidate Moves", fontWeight = FontWeight.Bold)
                            Text("Show top 3 options, or show only the single best move", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                        Switch(
                            checked = showTop3,
                            onCheckedChange = { viewModel.setShowTop3Moves(it) }
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.navigateTo(Screen.Home) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_back_button")
            ) {
                Text("Confirm & Close Settings", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CyberChessKnightLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(140.dp)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF131F32), Color(0xFF090D16))
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .border(
                border = BorderStroke(1.5.dp, Brush.verticalGradient(
                    colors = listOf(Color(0xFF00D2FF), Color(0xFF0066FF))
                )),
                shape = RoundedCornerShape(24.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(100.dp)) {
            val width = size.width
            val height = size.height

            // Knight piece path
            val knightPath = Path().apply {
                // Base
                moveTo(width * 0.2f, height * 0.9f)
                lineTo(width * 0.8f, height * 0.9f)
                lineTo(width * 0.75f, height * 0.8f)
                lineTo(width * 0.25f, height * 0.8f)
                close()

                // Bottom collar
                moveTo(width * 0.25f, height * 0.78f)
                lineTo(width * 0.75f, height * 0.78f)
                lineTo(width * 0.7f, height * 0.7f)
                lineTo(width * 0.3f, height * 0.7f)
                close()

                // Main body / head
                moveTo(width * 0.3f, height * 0.7f)
                // Back curve of the neck
                cubicTo(
                    width * 0.35f, height * 0.55f,
                    width * 0.45f, height * 0.45f,
                    width * 0.45f, height * 0.3f
                )
                // Mane spike details on the back
                lineTo(width * 0.52f, height * 0.22f)
                lineTo(width * 0.52f, height * 0.28f)
                lineTo(width * 0.6f, height * 0.15f) // Top of head
                
                // Ears
                lineTo(width * 0.62f, height * 0.22f)
                lineTo(width * 0.68f, height * 0.20f)
                lineTo(width * 0.66f, height * 0.28f)
                
                // Snout/nose
                cubicTo(
                    width * 0.75f, height * 0.32f,
                    width * 0.85f, height * 0.38f,
                    width * 0.85f, height * 0.44f
                )
                // Mouth/jaw
                lineTo(width * 0.74f, height * 0.48f)
                lineTo(width * 0.78f, height * 0.52f)
                lineTo(width * 0.68f, height * 0.55f)
                
                // Chest curve bulging out
                cubicTo(
                    width * 0.58f, height * 0.58f,
                    width * 0.45f, height * 0.62f,
                    width * 0.45f, height * 0.7f
                )
                close()
            }

            // Draw dark metallic knight background silhouette
            drawPath(
                path = knightPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF23354E), Color(0xFF101926))
                )
            )

            // Draw chess knight path border
            drawPath(
                path = knightPath,
                color = Color(0xFF00D2FF).copy(alpha = 0.5f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Draw neon blue glowing eye
            drawCircle(
                color = Color(0xFF00F0FF),
                radius = 4.dp.toPx(),
                center = Offset(width * 0.68f, height * 0.33f)
            )

            // Draw circuit lines / traces inside the knight body
            val circuitPath1 = Path().apply {
                moveTo(width * 0.45f, height * 0.65f)
                lineTo(width * 0.52f, height * 0.55f)
                lineTo(width * 0.52f, height * 0.45f)
                lineTo(width * 0.62f, height * 0.40f)
            }
            drawPath(
                path = circuitPath1,
                color = Color(0xFF00D2FF),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )

            val circuitPath2 = Path().apply {
                moveTo(width * 0.38f, height * 0.58f)
                lineTo(width * 0.45f, height * 0.50f)
                lineTo(width * 0.45f, height * 0.38f)
            }
            drawPath(
                path = circuitPath2,
                color = Color(0xFF00D2FF),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Circuit nodes (dots)
            drawCircle(
                color = Color(0xFF00F0FF),
                radius = 3.dp.toPx(),
                center = Offset(width * 0.45f, height * 0.65f)
            )
            drawCircle(
                color = Color(0xFF00F0FF),
                radius = 3.dp.toPx(),
                center = Offset(width * 0.62f, height * 0.40f)
            )
            drawCircle(
                color = Color(0xFF00F0FF),
                radius = 3.dp.toPx(),
                center = Offset(width * 0.38f, height * 0.58f)
            )
            drawCircle(
                color = Color(0xFF00F0FF),
                radius = 3.dp.toPx(),
                center = Offset(width * 0.45f, height * 0.38f)
            )
        }
    }
}

@Composable
fun AboutScreen(viewModel: ChessViewModel) {
    val context = LocalContext.current

    // Action Helpers
    val contactDeveloper = {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf("jadidmollikiub@gmail.com"))
                putExtra(Intent.EXTRA_SUBJECT, "ChessMove AI Analyzer Support")
            }
            context.startActivity(Intent.createChooser(intent, "Contact Developer"))
        } catch (e: Exception) {
            Toast.makeText(context, "No email app found", Toast.LENGTH_SHORT).show()
        }
    }

    val reportProblem = {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf("jadidmollikiub@gmail.com"))
                putExtra(Intent.EXTRA_SUBJECT, "ChessMove AI Analyzer Bug Report")
            }
            context.startActivity(Intent.createChooser(intent, "Report Problem"))
        } catch (e: Exception) {
            Toast.makeText(context, "No email app found", Toast.LENGTH_SHORT).show()
        }
    }

    val shareApp = {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "ChessMove AI Analyzer")
                putExtra(Intent.EXTRA_TEXT, "Analyze your chessboard photos and find the absolute best moves with ChessMove AI Analyzer! Download now to elevate your gameplay.")
            }
            context.startActivity(Intent.createChooser(intent, "Share ChessMove AI Analyzer"))
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot share app", Toast.LENGTH_SHORT).show()
        }
    }

    val rateApp = {
        Toast.makeText(context, "Thank you for your rating and feedback!", Toast.LENGTH_LONG).show()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("about_screen_container"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Logo & Header Stack
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                CyberChessKnightLogo()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "ChessMove AI Analyzer",
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "INTELLIGENT TACTICAL COMPANION",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFF00FFBB),
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "v3.5 • PREMIUM EDITION",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Card 1: App Description & Developer Message
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "APP OVERVIEW",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF00FFBB),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ChessMove AI Analyzer is an AI-powered chess assistant that helps users analyze chessboard photos, screenshots, or manually created board positions. The app detects the chess position, suggests the best possible move, shows top candidate moves, explains tactics, and helps users improve their chess decision-making.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        lineHeight = 20.sp
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "DEVELOPER MESSAGE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.tertiary,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    // Styled as a premium quote card block
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.05f),
                                shape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                            )
                            .border(
                                border = BorderStroke(
                                    width = 3.dp,
                                    color = MaterialTheme.colorScheme.tertiary
                                ),
                                shape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 0.dp, bottomEnd = 0.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "“ChessMove AI Analyzer was created to help chess players find better moves, understand tactics, avoid blunders, and improve their gameplay through AI-powered board analysis.”",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Card 2: Main Features
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "MAIN FEATURES",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF00FFBB),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val features = listOf(
                        "Upload chessboard photo",
                        "Capture chessboard using camera",
                        "Manual board setup",
                        "Best move analysis",
                        "Top 3 move suggestions",
                        "Checkmate finder",
                        "Blunder warning",
                        "Beginner and advanced explanation modes",
                        "Move history",
                        "Board arrow for suggested move"
                    )

                    features.forEach { feature ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color(0xFF00FFBB), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = feature,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // Card 3: Accuracy Note
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Accuracy Warning Icon",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ACCURACY NOTE",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This app uses AI and chess-engine-style analysis to suggest the strongest move in a position. However, no move is 100% guaranteed to win. Chess results depend on the full game, opponent response, and correct follow-up moves.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        lineHeight = 20.sp
                    )
                }
            }
        }

        // Card 4: Developer & Brand Information
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "DEVELOPER PROFILE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF00FFBB),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Developer Name
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Developer Name:",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Jadid Mollik",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Brand/Handle
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Brand / Handle:",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "@litepubghck",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Email Address
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Email Contact:",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "litepubghck@gmail.com",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Section 5: Interaction & Social Actions
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = contactDeveloper,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = "Contact Icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Contact",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = reportProblem,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Report,
                            contentDescription = "Report Bug Icon",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Report Bug",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = shareApp,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Icon",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Share App",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Button(
                        onClick = rateApp,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Star Rating Icon",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Rate App",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Back to Home Button
        item {
            Button(
                onClick = { viewModel.navigateTo(Screen.Home) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("about_back_button")
            ) {
                Text(
                    "Back to Home",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        // Footer Copyright Notice
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
            ) {
                Text(
                    text = "© 2026 Jadid Mollik. All rights reserved.",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
            }
        }
    }
}
