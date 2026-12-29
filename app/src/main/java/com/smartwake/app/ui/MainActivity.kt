package com.smartwake.app.ui

import android.Manifest
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.smartwake.app.data.PlaceResult
import com.smartwake.app.data.TravelMode
import com.smartwake.app.data.TripPlan
import com.smartwake.app.ui.theme.AmberAccent
import com.smartwake.app.ui.theme.SkyAccent
import com.smartwake.app.ui.theme.SlateBg
import com.smartwake.app.ui.theme.SlateCard
import com.smartwake.app.ui.theme.SlateCardBorder
import com.smartwake.app.ui.theme.SmartWakeTheme
import com.smartwake.app.ui.theme.TealAccent
import com.smartwake.app.ui.theme.TealBright
import com.smartwake.app.ui.theme.TextPrimary
import com.smartwake.app.ui.theme.TextSecondary
import com.smartwake.app.widget.SmartClockWidgetProvider
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartWakeTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SmartWakeScreen(viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmartWakeScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val trip by viewModel.trip.collectAsState()
    val isLoadingEta by viewModel.isLoadingEta.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val apiKey by viewModel.mapsApiKey.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showDestinationSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Tick every second so the live clock & countdown preview match the home screen widget
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatus()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val ok = granted[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            viewModel.refreshTravelTime(useGps = true)
        } else {
            Toast.makeText(context, "يرجى السماح بصلاحية الموقع لحساب وقت الطريق", Toast.LENGTH_SHORT).show()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* optional */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun requestGpsRefresh() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.refreshTravelTime(useGps = true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    fun pinWidgetToHomeScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, SmartClockWidgetProvider::class.java)
            if (manager.isRequestPinAppWidgetSupported) {
                val successCallback = PendingIntent.getBroadcast(
                    context,
                    0,
                    Intent(context, SmartClockWidgetProvider::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                manager.requestPinAppWidget(provider, null, successCallback)
                return
            }
        }
        Toast.makeText(
            context,
            "اضغط مطولاً على الشاشة الرئيسية ← الويدجتس ← صحّيني صح",
            Toast.LENGTH_LONG
        ).show()
    }

    Scaffold(
        containerColor = SlateBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBg),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0x2614B8A6)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = TealBright, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("صحّيني صح", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("منبّه ذكي مربوط بالخرائط", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "إعدادات الخرائط", tint = TextSecondary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live Widget Preview Card
            LiveWidgetPreview(
                trip = trip,
                nowMillis = nowMillis,
                isLoading = isLoadingEta,
                onToggleCountdownMode = { viewModel.toggleCountdownMode() },
                onRefresh = { requestGpsRefresh() }
            )

            // Pin Widget CTA Button
            OutlinedButton(
                onClick = { pinWidgetToHomeScreen() },
                border = BorderStroke(1.dp, Color(0x5514B8A6)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, tint = TealBright, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("إضافة ويدجت الساعة للشاشة الرئيسية", color = TealBright, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }

            // 2. Wake-up -> Leave -> Arrive Timeline Card
            TimelineCard(trip = trip, nowMillis = nowMillis)

            // 3. Route & Destination Card
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SlateCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("المشوار والخرائط", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)

                    // Origin row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1A2540))
                            .clickable { requestGpsRefresh() }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("من", color = TextSecondary, fontSize = 11.sp)
                            Text(trip.originName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        Text("تحديث GPS", color = SkyAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // Destination row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1A2540))
                            .clickable { showDestinationSheet = true }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = TealBright, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("رايح فين؟", color = TextSecondary, fontSize = 11.sp)
                            Text(trip.destinationName, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(trip.destinationSubtitle, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = TealBright)
                    }

                    // Travel Mode Chips
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TravelMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                TravelMode.DRIVE -> Icons.Rounded.DirectionsCar
                                TravelMode.TRANSIT -> Icons.Rounded.DirectionsTransit
                                TravelMode.WALK -> Icons.Rounded.DirectionsWalk
                            }
                            FilterChip(
                                selected = trip.travelMode == mode,
                                onClick = { viewModel.updateTravelMode(mode) },
                                label = { Text(mode.labelAr, fontSize = 12.sp) },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0x3314B8A6),
                                    selectedLabelColor = TealBright,
                                    selectedLeadingIconColor = TealBright
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المصدر: ${trip.etaSource} • ${String.format(Locale.US, "%.1f", trip.distanceKm)} كم",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        if (trip.trafficDelayMinutes > 0) {
                            Text(
                                text = "+${trip.trafficDelayMinutes} د زحمة",
                                color = AmberAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 4. Arrival Time & Prep Buffer Card
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SlateCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("معاد الوصول ووقت التجهيز", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> viewModel.updateTargetTime(h, m) },
                                    trip.targetHour,
                                    trip.targetMinute,
                                    false
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x2638BDF8)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(trip.formattedTargetTime(), color = SkyAccent, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Quick Arrival Presets
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            9 to "9:00 ص",
                            12 to "12:00 م",
                            15 to "3:00 م",
                            18 to "6:00 م",
                            21 to "9:00 م"
                        ).forEach { (hour, label) ->
                            FilterChip(
                                selected = trip.targetHour == hour && trip.targetMinute == 0,
                                onClick = { viewModel.updateTargetTime(hour, 0) },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }

                    HorizontalDivider(color = SlateCardBorder)

                    // Prep Time Slider
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("وقت التجهيز قبل النزول", color = TextPrimary, fontSize = 13.sp)
                            Text("${trip.prepMinutes} دقيقة", color = TealBright, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = trip.prepMinutes.toFloat(),
                            onValueChange = { viewModel.updatePrepMinutes(it.toInt()) },
                            valueRange = 5f..90f,
                            steps = 16,
                            colors = SliderDefaults.colors(thumbColor = TealBright, activeTrackColor = TealAccent)
                        )
                    }

                    // Buffer Time Slider
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("هامش أمان للزحمة أو الركنة", color = TextPrimary, fontSize = 13.sp)
                            Text("${trip.bufferMinutes} دقيقة", color = AmberAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = trip.bufferMinutes.toFloat(),
                            onValueChange = { viewModel.updateBufferMinutes(it.toInt()) },
                            valueRange = 0f..30f,
                            steps = 5,
                            colors = SliderDefaults.colors(thumbColor = AmberAccent, activeTrackColor = AmberAccent)
                        )
                    }
                }
            }

            // 5. Smart Alarm Controls Card
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SlateCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تفعيل المنبّه الذكي", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "هيصحّيك الساعة ${trip.formattedWakeTime()} عشان توصل في معادك",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = trip.alarmEnabled,
                            onCheckedChange = { viewModel.toggleAlarm(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF042F2E), checkedTrackColor = TealBright)
                        )
                    }

                    HorizontalDivider(color = SlateCardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تعديل تلقائي لو الطريق اتزحم", color = TextPrimary, fontSize = 14.sp)
                            Text("يراجع الخرائط كل 15 دقيقة ويحدّث المنبّه والويدجت", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = trip.autoAdjustAlarm,
                            onCheckedChange = { viewModel.toggleAutoAdjust(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF042F2E), checkedTrackColor = SkyAccent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showDestinationSheet) {
        DestinationPickerSheet(
            searchResults = searchResults,
            isSearching = isSearching,
            onSearch = { viewModel.searchPlaces(it) },
            onSelect = {
                viewModel.selectDestination(it)
                showDestinationSheet = false
            },
            onDismiss = { showDestinationSheet = false }
        )
    }

    if (showSettingsDialog) {
        ApiKeySettingsDialog(
            currentKey = apiKey,
            onSave = {
                viewModel.saveMapsApiKey(it)
                showSettingsDialog = false
            },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun LiveWidgetPreview(
    trip: TripPlan,
    nowMillis: Long,
    isLoading: Boolean,
    onToggleCountdownMode: () -> Unit,
    onRefresh: () -> Unit
) {
    val countdownTarget = trip.activeCountdownTargetMillis(nowMillis)
    val remainingMs = (countdownTarget - nowMillis).coerceAtLeast(0L)
    val h = (remainingMs / 3_600_000L)
    val m = (remainingMs % 3_600_000L) / 60_000L
    val s = (remainingMs % 60_000L) / 1000L
    val formattedCountdown = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)

    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0x4494A3B8)),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF17263C)))
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = TripPlan.formatArabicTime(nowMillis),
                        color = TextPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (trip.alarmEnabled) Color(0x2614B8A6) else Color(0x26475569))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (trip.alarmEnabled) "المنبّه مفعّل" else "متوقف",
                                color = if (trip.alarmEnabled) TealBright else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x26334155))
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = TealBright, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = "تحديث", tint = TextPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Live countdown row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleCountdownMode() }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(trip.formattedCountdownLabel(nowMillis), color = TextSecondary, fontSize = 12.sp)
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = formattedCountdown,
                            color = SkyAccent,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x33334155))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("هتصحى", color = TextSecondary, fontSize = 10.sp)
                            Text(trip.formattedWakeTime(), color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${trip.destinationName} • تتحرك ${trip.formattedLeaveTime()}",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x26FBBF24))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${trip.travelMinutes} د طريق",
                            color = AmberAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineCard(trip: TripPlan, nowMillis: Long) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, SlateCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TimelineStep("تصحى", trip.formattedWakeTime(), "تجهيز ${trip.prepMinutes} د", TealBright)
            TimelineStep("تتحرّك", trip.formattedLeaveTime(), "طريق ${trip.travelMinutes + trip.bufferMinutes} د", AmberAccent)
            TimelineStep(
                "توصل",
                trip.formattedTargetTime(),
                TripPlan.formatDurationRemaining(trip.nextTargetEpochMillis(nowMillis) - nowMillis),
                SkyAccent
            )
        }
    }
}

@Composable
private fun TimelineStep(label: String, time: String, sub: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(time, color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = TextSecondary, fontSize = 10.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DestinationPickerSheet(
    searchResults: List<PlaceResult>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onSelect: (PlaceResult) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SlateCard) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("اختر وجهتك", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onSearch(it)
                },
                placeholder = { Text("ابحث عن منطقة أو مكان (مثلاً: مدينة نصر)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            searchResults.forEach { place ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(place) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = TealBright, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(place.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(place.subtitle, color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ApiKeySettingsDialog(
    currentKey: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var key by remember { mutableStateOf(currentKey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateCard,
        title = { Text("مفتاح خرائط جوجل (اختياري)", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "التطبيق شغال افتراضياً بخرائط OpenStreetMap المجانية. لو حابب بيانات الزحمة الحية الدقيقة من Google Routes API، حط مفتاح API هنا:",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("Google Maps API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(key) }) {
                Text("حفظ", color = TealBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}
