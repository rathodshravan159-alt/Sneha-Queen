package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeviceUnknown
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import android.content.Intent
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import com.example.data.database.AppDatabase
import com.example.data.database.LocationLog
import com.example.data.repository.LocationRepository
import com.example.ui.GPSState
import com.example.ui.LocationViewModel
import com.example.ui.LocationViewModelFactory
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.ScanStatus
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: LocationViewModel by viewModels {
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = LocationRepository(database.locationLogDao())
        LocationViewModelFactory(application, repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen(
                    viewModel = viewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: LocationViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gpsState by viewModel.gpsState.collectAsState()
    val scanStatus by viewModel.scanStatus.collectAsState()
    val logs by viewModel.historicalLogs.collectAsState()

    var inputPhoneNumber by remember { mutableStateOf("") }

    // Live Location Callback Setup
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { loc ->
                    viewModel.updateGPSLocation(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        alt = loc.altitude,
                        spd = loc.speed,
                        acc = loc.accuracy
                    )
                }
            }
        }
    }

    // Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        val anyGranted = fineGranted || coarseGranted
        viewModel.setPermissionStatus(anyGranted)
        if (anyGranted) {
            Toast.makeText(context, "Location permission granted!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Location permission denied. Running in Offline/Simulated mode.", Toast.LENGTH_LONG).show()
        }
    }

    // Check permission on Start
    LaunchedEffect(Unit) {
        val fineCheck = ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseCheck = ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        viewModel.setPermissionStatus(fineCheck || coarseCheck)
    }

    // Start/Stop actual location updates depending on ViewModel tracking state
    DisposableEffect(gpsState.isTracking, gpsState.isGranted) {
        if (gpsState.isTracking && gpsState.isGranted) {
            try {
                val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
                    .setMinUpdateIntervalMillis(2000L)
                    .build()
                fusedLocationClient.requestLocationUpdates(
                    req,
                    locationCallback,
                    android.os.Looper.getMainLooper()
                )
            } catch (e: SecurityException) {
                viewModel.setGPSError(e.message ?: "Security Exception")
            }
        } else {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    // Compose custom list of radar display points (relative positions between -0.8 and 0.8)
    val radarPoints = remember(logs, scanStatus) {
        val points = mutableListOf<Offset>()
        // Add coordinates from current active trace if available
        if (scanStatus is ScanStatus.Success) {
            val res = (scanStatus as ScanStatus.Success).result
            if (res.isValid) {
                // Generate relative offsets based on latitude/longitude hash to place them stable
                val x = ((res.latitude * 100) % 1.2).toFloat() - 0.6f
                val y = ((res.longitude * 100) % 1.2).toFloat() - 0.6f
                points.add(Offset(x, y))
            }
        }
        // Add up to 3 points from history logs
        logs.take(3).forEach { log ->
            val x = ((log.latitude * 1000) % 1.4).toFloat() - 0.7f
            val y = ((log.longitude * 1000) % 1.4).toFloat() - 0.7f
            points.add(Offset(x, y))
        }
        points
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(Color(0xFFF4DDDB))
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live Map Tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(1) // Scroll to Radar/Map container
                            }
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF8DCD1))
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = "Live Map",
                            tint = Color(0xFFBA1A1A),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "LIVE MAP",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFBA1A1A)
                    )
                }

                // Logs Tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(4) // Scroll to Logs Header
                            }
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Logs",
                        tint = Color(0xFF6E5D52),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "LOGS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6E5D52)
                    )
                }

                // Alerts Tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clickable {
                            Toast.makeText(context, "Telemetry Alerts system active", Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Alerts",
                        tint = Color(0xFF6E5D52),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ALERTS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6E5D52)
                    )
                }

                // Trace Tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(2) // Scroll to Trace Console
                            }
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CellTower,
                        contentDescription = "Trace",
                        tint = Color(0xFF6E5D52),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "TRACE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6E5D52)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // App Header (Material 3 High Density style)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Profile/Icon Avatar in soft Lavender `#E8DEF8`
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8DEF8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "App Logo",
                            tint = Color(0xFFBA1A1A),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        val activeTarget = when (val status = scanStatus) {
                            is ScanStatus.Success -> "Track: ${status.result.phoneNumber}"
                            is ScanStatus.Scanning -> "Scanning sector..."
                            else -> "Track: Live Map Grid"
                        }
                        Text(
                            text = activeTarget,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF201A18),
                            letterSpacing = (-0.5).sp
                        )
                        
                        val statusText = when (scanStatus) {
                            is ScanStatus.Scanning -> "Status: Live • Active Scan"
                            is ScanStatus.Success -> "Status: Active Now"
                            is ScanStatus.Error -> "Status: Disconnected"
                            else -> "Status: Live • Standby"
                        }
                        Text(
                            text = statusText.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6E5D52),
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                // Info Button in blush `#F4DDDB`
                IconButton(
                    onClick = {
                        Toast.makeText(context, "High Density Trace telemetry active", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF4DDDB))
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "App Info",
                        tint = Color(0xFFBA1A1A),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Radar Visual Scan Window
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE7E0D8)),
                border = BorderStroke(2.dp, Color(0xFFF4DDDB)),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = "Radar Symbol",
                                tint = Color(0xFFBA1A1A),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "TRACING SYSTEM ACTIVE",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF201A18),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFF4DDDB))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "BAND: S-GRID 26",
                                fontSize = 9.sp,
                                color = Color(0xFFBA1A1A),
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Rotating Radar Canvas
                    RadarSweepCanvas(
                        modifier = Modifier
                            .size(200.dp)
                            .testTag("radar_canvas"),
                        detectedPoints = radarPoints
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Location/Region Title Label centered
                    val locationLabel = when (val status = scanStatus) {
                        is ScanStatus.Success -> status.result.region
                        else -> {
                            if (gpsState.latitude != null) "Local GPS Tracker"
                            else "Hauz Khas, New Delhi"
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.9f))
                            .border(1.dp, Color(0xFFF4DDDB), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = locationLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFBA1A1A)
                        )
                    }

                    // Floating Coordinate Overlay matching mockup
                    val (coordsText, accuracyText) = when (val status = scanStatus) {
                        is ScanStatus.Success -> {
                            val res = status.result
                            Pair(String.format("%.4f° N, %.4f° E", res.latitude, res.longitude), "±4m")
                        }
                        else -> {
                            if (gpsState.latitude != null && gpsState.longitude != null) {
                                Pair(String.format("%.4f° N, %.4f° E", gpsState.latitude, gpsState.longitude), String.format("±%.1fm", gpsState.accuracy ?: 4f))
                            } else {
                                Pair("28.5494° N, 77.2044° E", "±4m")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.85f))
                            .border(1.dp, Color(0xFFF4DDDB), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "COORDINATES",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6E5D52)
                                )
                                Text(
                                    text = coordsText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF201A18)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "ACCURACY",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6E5D52)
                                )
                                Text(
                                    text = accuracyText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 1: Phone Trace Console
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFFF4DDDB)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "PHONE METADATA TRACER",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Identify regional origin, timezone, network provider, and map coordinates from country prefix.",
                        fontSize = 11.sp,
                        color = Color(0xFF6E5D52),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = inputPhoneNumber,
                        onValueChange = { inputPhoneNumber = it },
                        placeholder = { Text("e.g. +91 9876543210 or +1 206 555 0199", color = Color.Gray) },
                        label = { Text("Enter Target Number", color = Color(0xFFBA1A1A)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF201A18),
                            unfocusedTextColor = Color(0xFF201A18),
                            focusedBorderColor = Color(0xFFBA1A1A),
                            unfocusedBorderColor = Color(0xFFF4DDDB),
                            focusedContainerColor = Color(0xFFFDF8F6),
                            unfocusedContainerColor = Color(0xFFFDF8F6)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phone_input"),
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = "Phone icon", tint = Color(0xFFBA1A1A))
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.tracePhoneNumber(inputPhoneNumber)
                            },
                            enabled = scanStatus !is ScanStatus.Scanning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFBA1A1A),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("execute_trace_button")
                        ) {
                            Text(
                                text = "EXECUTE TRACE",
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }

                        if (scanStatus !is ScanStatus.Idle) {
                            IconButton(
                                onClick = {
                                    viewModel.resetTrace()
                                    inputPhoneNumber = ""
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(Color(0xFFF4DDDB), RoundedCornerShape(12.dp))
                                    .testTag("reset_trace_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset Trace",
                                    tint = Color(0xFFBA1A1A)
                                )
                            }
                        }
                    }

                    // Scan Status Output
                    AnimatedVisibility(visible = scanStatus !is ScanStatus.Idle) {
                        Column(modifier = Modifier.padding(top = 16.dp)) {
                            Divider(color = Color(0xFFF4DDDB), modifier = Modifier.padding(bottom = 12.dp))

                            when (val status = scanStatus) {
                                is ScanStatus.Scanning -> {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = status.stage,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color(0xFFE65100),
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = status.progress,
                                            color = Color(0xFFBA1A1A),
                                            trackColor = Color(0xFFF4DDDB),
                                            modifier = Modifier.fillMaxWidth().height(4.dp)
                                        )
                                    }
                                }
                                is ScanStatus.Success -> {
                                    val result = status.result
                                    if (result.isValid) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFFFDF8F6))
                                                    .border(1.dp, Color(0xFFF4DDDB), RoundedCornerShape(8.dp))
                                                    .padding(8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("TARGET:", fontSize = 11.sp, color = Color(0xFF6E5D52), fontFamily = FontFamily.Monospace)
                                                Text(result.phoneNumber, fontSize = 11.sp, color = Color(0xFF201A18), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                TraceResultItem(
                                                    icon = Icons.Default.Public,
                                                    label = "Country",
                                                    value = "${result.flag} ${result.country}",
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TraceResultItem(
                                                    icon = Icons.Default.NetworkCheck,
                                                    label = "Operator",
                                                    value = result.carrier,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                TraceResultItem(
                                                    icon = Icons.Default.LocationOn,
                                                    label = "Region",
                                                    value = result.region,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TraceResultItem(
                                                    icon = Icons.Default.Schedule,
                                                    label = "Time Zone",
                                                    value = result.timeZone,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                TraceResultItem(
                                                    icon = Icons.Default.CompassCalibration,
                                                    label = "Coordinates",
                                                    value = String.format("%.4f, %.4f", result.latitude, result.longitude),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TraceResultItem(
                                                    icon = Icons.Default.CellTower,
                                                    label = "Signal Status",
                                                    value = result.activeStatus,
                                                    modifier = Modifier.weight(1f),
                                                    valueColor = Color(0xFF2E7D32)
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Trace verification timed out. Standard lookup failed.",
                                            color = Color(0xFFBA1A1A),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                                is ScanStatus.Error -> {
                                    Text(
                                        text = status.message,
                                        color = Color(0xFFBA1A1A),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                else -> {}
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Real-time GPS coordinates
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFFF4DDDB)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "REAL-TIME GPS TELEMETRY",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Extract exact satellite coordinates from device sensors.",
                                fontSize = 11.sp,
                                color = Color(0xFF6E5D52)
                            )
                        }
                        Switch(
                            checked = gpsState.isTracking,
                            onCheckedChange = { active ->
                                if (active && !gpsState.isGranted) {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                } else {
                                    viewModel.setGPSTracking(active)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFFBA1A1A),
                                checkedTrackColor = Color(0xFFF4DDDB),
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color(0xFFFDF8F6)
                            ),
                            modifier = Modifier.testTag("gps_tracking_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!gpsState.isGranted) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFDF8F6))
                                .border(1.dp, Color(0xFFF4DDDB), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "SENSOR ACCESS REQUESTED",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFBA1A1A),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "To feed coordinates into the live tracking logs, please authorize location permissions.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF6E5D52),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFBA1A1A),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("GRANT PERMISSION", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CoordinateValueBox(
                                    label = "LATITUDE",
                                    value = gpsState.latitude?.let { String.format("%.6f", it) } ?: "37.7749 (Demo)",
                                    modifier = Modifier.weight(1f)
                                )
                                CoordinateValueBox(
                                    label = "LONGITUDE",
                                    value = gpsState.longitude?.let { String.format("%.6f", it) } ?: "-122.4194 (Demo)",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CoordinateValueBox(
                                    label = "ALTITUDE",
                                    value = gpsState.altitude?.let { String.format("%.1f m", it) } ?: "14.2 m",
                                    modifier = Modifier.weight(1f)
                                )
                                CoordinateValueBox(
                                    label = "ACCURACY",
                                    value = gpsState.accuracy?.let { String.format("%.1f m", it) } ?: "3.4 m",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (gpsState.error != null) {
                                Text(
                                    text = "Sensor Error: ${gpsState.error}",
                                    color = Color(0xFFBA1A1A),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = {
                                    viewModel.pinCurrentLocation()
                                    Toast.makeText(context, "Location log captured in Room database!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF4DDDB),
                                    contentColor = Color(0xFFBA1A1A)
                                ),
                                border = BorderStroke(1.dp, Color(0xFFBA1A1A)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("pin_location_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PinDrop,
                                    contentDescription = "Drop Pin",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "PIN / LOG CURRENT SPOT",
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Historical logs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "History Logs Icon",
                        tint = Color(0xFFBA1A1A),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "MOVEMENT LOGS & TRACE HISTORY",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF201A18),
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }

                if (logs.isNotEmpty()) {
                    Text(
                        text = "CLEAR ALL",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFBA1A1A),
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clickable {
                                viewModel.clearAllLogs()
                                Toast.makeText(context, "History logs purged.", Toast.LENGTH_SHORT).show()
                            }
                            .padding(4.dp)
                            .testTag("clear_logs_button")
                    )
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFFFDF8F6))
                        .border(1.dp, Color(0xFFF4DDDB), RoundedCornerShape(24.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.DeviceUnknown,
                            contentDescription = "No records",
                            tint = Color(0xFF6E5D52),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "NO LOGS REGISTERED YET",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFBA1A1A),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Submit phone lookups or trigger GPS pins to record telemetry logs locally.",
                            fontSize = 10.sp,
                            color = Color(0xFF6E5D52),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(logs, key = { it.id }) { log ->
                HistoryLogCard(
                    log = log,
                    onDelete = {
                        viewModel.deleteLog(log.id)
                    }
                )
            }
        }

        // Section 4: Quick Action - Export Trace Report (CSV)
        item {
            Button(
                onClick = {
                    exportLogsToCSV(context, logs)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFBA1A1A),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .height(52.dp)
                    .testTag("export_csv_button")
            ) {
                Text(
                    text = "EXPORT TRACE REPORT (CSV)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
            }
        }

        // Safe spacing for bottom navigation gesture pill
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
}

fun exportLogsToCSV(context: android.content.Context, logs: List<com.example.data.database.LocationLog>) {
    if (logs.isEmpty()) {
        android.widget.Toast.makeText(context, "No logs available to export.", android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    val csvHeader = "ID,Timestamp,Type,Target,Latitude,Longitude,Address,ExtraInfo\n"
    val csvBody = logs.joinToString("\n") { log ->
        "${log.id},${log.timestamp},${log.type},\"${log.target}\",${log.latitude},${log.longitude},\"${log.address}\",\"${log.extraInfo}\""
    }
    val csvData = csvHeader + csvBody
    try {
        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(android.content.Intent.EXTRA_SUBJECT, "TraceLocator Report")
            putExtra(android.content.Intent.EXTRA_TEXT, csvData)
        }
        val shareIntent = android.content.Intent.createChooser(sendIntent, "Export Trace Report")
        context.startActivity(shareIntent)
    } catch (e: Exception) {
        android.widget.Toast.makeText(context, "Export failed: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun TraceResultItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color(0xFF201A18)
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFDF8F6))
            .border(1.dp, Color(0xFFF4DDDB), RoundedCornerShape(8.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFFBA1A1A),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = label.uppercase(),
                fontSize = 8.sp,
                color = Color(0xFF6E5D52),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                fontSize = 10.sp,
                color = valueColor,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun CoordinateValueBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFDF8F6))
            .border(1.dp, Color(0xFFF4DDDB), RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            color = Color(0xFFBA1A1A),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            fontSize = 13.sp,
            color = Color(0xFF201A18),
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
fun HistoryLogCard(
    log: LocationLog,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    val dateString = remember(log.timestamp) { formatter.format(Date(log.timestamp)) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color(0xFFF4DDDB)),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_log_card_${log.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Type Icon indicator in soft crimson blush background
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF4DDDB)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (log.type == "GPS") Icons.Default.GpsFixed else Icons.Default.Phone,
                    contentDescription = null,
                    tint = Color(0xFFBA1A1A),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (log.type == "GPS") "GPS LOG: ${log.target}" else "PHONE TRACE: ${log.target}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF201A18)
                    )
                    Text(
                        text = dateString,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF6E5D52)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${log.latitude}, ${log.longitude}",
                    fontSize = 11.sp,
                    color = Color(0xFFBA1A1A),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Sector: ${log.address}",
                    fontSize = 10.sp,
                    color = Color(0xFF201A18),
                    modifier = Modifier.padding(top = 1.dp)
                )

                Text(
                    text = log.extraInfo,
                    fontSize = 9.sp,
                    color = Color(0xFF6E5D52),
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp).testTag("delete_log_button_${log.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete log",
                    tint = Color(0xFFBA1A1A),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// BorderStroke utility helper
@Composable
fun BorderStroke(width: androidx.compose.ui.unit.Dp, color: Color) = remember(width, color) {
    androidx.compose.foundation.BorderStroke(width, color)
}

@Composable
fun RadarSweepCanvas(
    modifier: Modifier = Modifier,
    detectedPoints: List<Offset> = emptyList()
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    Canvas(modifier = modifier) {
        val center = size.center
        val radius = size.minDimension / 2f

        // Draw background concentric circles (Grid rings in warm High Density colors)
        drawCircle(
            color = Color(0xFF6E5D52).copy(alpha = 0.25f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF6E5D52).copy(alpha = 0.18f),
            radius = radius * 0.66f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF6E5D52).copy(alpha = 0.1f),
            radius = radius * 0.33f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        // Draw crosshair lines (horizontal and vertical)
        drawLine(
            color = Color(0xFF6E5D52).copy(alpha = 0.15f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color(0xFF6E5D52).copy(alpha = 0.15f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx()
        )

        // Draw the rotating sweep radius vector in Crimson
        val angleRad = Math.toRadians(angle.toDouble())
        val endX = center.x + radius * Math.cos(angleRad).toFloat()
        val endY = center.y + radius * Math.sin(angleRad).toFloat()

        drawLine(
            color = Color(0xFFBA1A1A),
            start = center,
            end = Offset(endX, endY),
            strokeWidth = 1.5.dp.toPx()
        )

        // Draw trailing sweep glow arc
        drawArc(
            color = Color(0xFFBA1A1A).copy(alpha = 0.12f),
            startAngle = angle - 45f,
            sweepAngle = 45f,
            useCenter = true,
            size = size
        )

        // Draw glowing center ping in Crimson
        drawCircle(
            color = Color(0xFFBA1A1A),
            radius = 3.5.dp.toPx(),
            center = center
        )

        // Plot detected target coordinates as crimson pings
        detectedPoints.forEach { pointOffset ->
            val actualOffset = Offset(
                center.x + (pointOffset.x * radius),
                center.y + (pointOffset.y * radius)
            )
            // Pulse effect: use absolute angle sweep approximation
            val alphaPulse = (1f - (Math.abs(angle - Math.toDegrees(Math.atan2(pointOffset.y.toDouble(), pointOffset.x.toDouble()))) % 360) / 360f).toFloat().coerceIn(0.1f, 1.0f)

            drawCircle(
                color = Color(0xFFBA1A1A).copy(alpha = alphaPulse),
                radius = 5.dp.toPx(),
                center = actualOffset
            )
            drawCircle(
                color = Color(0xFFBA1A1A).copy(alpha = alphaPulse * 0.4f),
                radius = 10.dp.toPx(),
                center = actualOffset,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}
