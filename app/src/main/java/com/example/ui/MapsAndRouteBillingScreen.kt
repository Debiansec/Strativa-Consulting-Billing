package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Customer
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItem
import com.example.data.model.JobCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

// HQ Base Location: Strativa Headquarters - Sandton Tech Park
const val HQ_LAT = -26.1076
const val HQ_LNG = 28.0567
const val HQ_NAME = "Strativa HQ - Sandton Tech Park"
const val HQ_ADDRESS = "Building 4, Sandton Tech Park, Sandton, 2196"

data class CalloutTrip(
    val id: String = UUID.randomUUID().toString(),
    val customerName: String,
    val technicianName: String,
    val departureTime: String,
    val arrivalTime: String,
    val distanceKm: Double,
    val travelTimeMins: Int,
    val baseCalloutFee: Double,
    val extraKmCharge: Double,
    val totalBilling: Double,
    val date: String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
    val status: String = "Billed"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsAndRouteBillingScreen(
    viewModel: AppViewModel,
    customers: List<Customer>,
    searchQuery: String = ""
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val companySettings by viewModel.companySettings.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Interactive Map & Routes, 1: Callout Distance & Travel Billing, 2: Callout Time Logger
    var searchFilter by remember { mutableStateOf(searchQuery) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(customers.firstOrNull()) }
    var mapStyleMode by remember { mutableStateOf("Roadmap") } // Roadmap, Satellite, Terrain, Dark Cyber
    var zoomLevel by remember { mutableFloatStateOf(1f) }

    // Distance Billing Calculator States
    var customDistanceStr by remember { mutableStateOf("") }
    var baseCalloutFeeStr by remember { mutableStateOf("500.00") }
    var freeKmThresholdStr by remember { mutableStateOf("50.0") }
    var ratePerKmStr by remember { mutableStateOf("8.50") }
    var hourlyTravelRateStr by remember { mutableStateOf("250.00") }
    var travelTimeMinsStr by remember { mutableStateOf("45") }
    var technicianNameInput by remember { mutableStateOf("Jacques van Zyl") }
    var vehicleRegInput by remember { mutableStateOf("ND 882-910") }

    // Callout Active Trip Logger
    var isTripActive by remember { mutableStateOf(false) }
    var tripStartTime by remember { mutableStateOf("") }
    var tripElapsedSeconds by remember { mutableIntStateOf(0) }
    var tripStartKm by remember { mutableStateOf("124800") }
    var tripCurrentKm by remember { mutableStateOf("124868") }
    var tripLogs by remember {
        mutableStateOf(
            listOf(
                CalloutTrip(
                    customerName = "SAB Miller Plc",
                    technicianName = "Jacques van Zyl",
                    departureTime = "08:15 AM",
                    arrivalTime = "09:05 AM",
                    distanceKm = 68.5,
                    travelTimeMins = 50,
                    baseCalloutFee = 500.0,
                    extraKmCharge = 157.25,
                    totalBilling = 865.58
                ),
                CalloutTrip(
                    customerName = "Sasol Ltd",
                    technicianName = "Sipho Dlamini",
                    departureTime = "11:30 AM",
                    arrivalTime = "12:10 PM",
                    distanceKm = 42.0,
                    travelTimeMins = 40,
                    baseCalloutFee = 500.0,
                    extraKmCharge = 0.0,
                    totalBilling = 500.0
                )
            )
        )
    }

    // Auto-update custom distance when customer changes
    LaunchedEffect(selectedCustomer) {
        selectedCustomer?.let { c ->
            val parsedCoords = parseGpsLocation(c.gpsLocation)
            if (parsedCoords != null) {
                val dist = calculateHaversineDistanceKm(HQ_LAT, HQ_LNG, parsedCoords.first, parsedCoords.second)
                // Approximate road factor 1.25x
                val roadKm = (dist * 1.28).coerceAtLeast(12.0)
                customDistanceStr = String.format(Locale.US, "%.1f", roadKm)
                val estMins = max(15, (roadKm * 1.15).toInt())
                travelTimeMinsStr = estMins.toString()
            } else {
                customDistanceStr = "35.0"
                travelTimeMinsStr = "30"
            }
        }
    }

    // Live Trip Timer
    LaunchedEffect(isTripActive) {
        while (isTripActive) {
            delay(1000)
            tripElapsedSeconds++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("maps_and_route_billing_screen")
    ) {
        // Tab Row Header
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Google Maps & Routes", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Filled.Map, contentDescription = "Map") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Distance Billing", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Filled.Calculate, contentDescription = "Billing") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Callout Time Logger", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Filled.Timer, contentDescription = "Callout Logger") }
            )
        }

        when (selectedTab) {
            0 -> {
                // MAPS & ROUTE VISUALIZER
                Column(modifier = Modifier.fillMaxSize()) {
                    // Search & Controls Bar
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchFilter,
                                onValueChange = { searchFilter = it },
                                placeholder = { Text("Search client or address...", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", modifier = Modifier.size(18.dp)) },
                                trailingIcon = {
                                    if (searchFilter.isNotEmpty()) {
                                        IconButton(onClick = { searchFilter = "" }) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                singleLine = true
                            )

                            // Map Mode Toggle Button
                            IconButton(
                                onClick = {
                                    mapStyleMode = when (mapStyleMode) {
                                        "Roadmap" -> "Satellite"
                                        "Satellite" -> "Terrain"
                                        "Terrain" -> "Dark Cyber"
                                        else -> "Roadmap"
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = "Map Style",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Interactive Custom Map View Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val filteredCustomers = customers.filter {
                            it.companyName.contains(searchFilter, ignoreCase = true) ||
                                    it.physicalAddress.contains(searchFilter, ignoreCase = true)
                        }

                        StrativaMapViewCanvas(
                            customers = filteredCustomers,
                            selectedCustomer = selectedCustomer,
                            onSelectCustomer = { selectedCustomer = it },
                            mapStyleMode = mapStyleMode,
                            zoomLevel = zoomLevel
                        )

                        // Floating Map Controls (Zoom In, Zoom Out, Center HQ)
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FloatingActionButton(
                                onClick = { zoomLevel = (zoomLevel + 0.25f).coerceAtMost(2.5f) },
                                modifier = Modifier.size(40.dp),
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Zoom In")
                            }

                            FloatingActionButton(
                                onClick = { zoomLevel = (zoomLevel - 0.25f).coerceAtLeast(0.6f) },
                                modifier = Modifier.size(40.dp),
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Zoom Out")
                            }

                            FloatingActionButton(
                                onClick = {
                                    zoomLevel = 1.0f
                                    selectedCustomer = customers.firstOrNull()
                                },
                                modifier = Modifier.size(40.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = "Re-center HQ")
                            }
                        }

                        // Map Style Indicator Badge
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.75f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF38BDF8))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Mode: $mapStyleMode",
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Customer Selected Route Info Window Card
                    if (selectedCustomer != null) {
                        val cust = selectedCustomer!!
                        val parsed = parseGpsLocation(cust.gpsLocation)
                        val rawDist = if (parsed != null) calculateHaversineDistanceKm(HQ_LAT, HQ_LNG, parsed.first, parsed.second) else 25.0
                        val roadKm = (rawDist * 1.28).coerceAtLeast(10.0)
                        val freeKm = freeKmThresholdStr.toDoubleOrNull() ?: 50.0
                        val rateKm = ratePerKmStr.toDoubleOrNull() ?: 8.50
                        val baseFee = baseCalloutFeeStr.toDoubleOrNull() ?: 500.0
                        val billableKm = (roadKm - freeKm).coerceAtLeast(0.0)
                        val extraCost = billableKm * rateKm
                        val totalCallout = baseFee + extraCost

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .shadow(8.dp, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.Place,
                                                contentDescription = "Client Location",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = cust.companyName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = cust.contactPerson + " • " + cust.phone,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f km", roadKm),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("PHYSICAL SITE ADDRESS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(cust.physicalAddress.ifEmpty { "Sandton Central, Johannesburg" }, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("EST. CALLOUT BILLING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(String.format("R %,.2f", totalCallout), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Quick Action Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Open in Google Maps Navigation Intent
                                    OutlinedButton(
                                        onClick = {
                                            val query = if (cust.gpsLocation.isNotBlank()) {
                                                cust.gpsLocation
                                            } else {
                                                cust.physicalAddress
                                            }
                                            val gmmIntentUri = Uri.parse("google.navigation:q=${Uri.encode(query)}")
                                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                                                setPackage("com.google.android.apps.maps")
                                            }
                                            try {
                                                context.startActivity(mapIntent)
                                            } catch (e: Exception) {
                                                // Fallback browser intent
                                                val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}")
                                                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Filled.OpenInNew, contentDescription = "Nav", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Google Nav", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    // Switch to Calculator Tab
                                    Button(
                                        onClick = { selectedTab = 1 },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Calculate, contentDescription = "Calc", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Bill Callout", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // DISTANCE BILLING & TRAVEL CALCULATOR TAB
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Call-Out Distance & Travel Rate Configuration",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Automated distance matrix & excess travel kilometer billing calculator",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                // Customer Dropdown
                                var customerDropdownExpanded by remember { mutableStateOf(false) }
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = selectedCustomer?.companyName ?: "Select Customer...",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Target Client Site") },
                                        leadingIcon = { Icon(Icons.Filled.Business, contentDescription = "Client") },
                                        trailingIcon = {
                                            IconButton(onClick = { customerDropdownExpanded = true }) {
                                                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Expand")
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { customerDropdownExpanded = true }
                                    )

                                    DropdownMenu(
                                        expanded = customerDropdownExpanded,
                                        onDismissRequest = { customerDropdownExpanded = false },
                                        modifier = Modifier.fillMaxWidth(0.9f)
                                    ) {
                                        customers.forEach { c ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(c.companyName, fontWeight = FontWeight.Bold)
                                                        Text(c.physicalAddress, fontSize = 11.sp, color = Color.Gray)
                                                    }
                                                },
                                                onClick = {
                                                    selectedCustomer = c
                                                    customerDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customDistanceStr,
                                        onValueChange = { customDistanceStr = it },
                                        label = { Text("Distance Traveled (km)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = travelTimeMinsStr,
                                        onValueChange = { travelTimeMinsStr = it },
                                        label = { Text("Travel Time (Mins)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = baseCalloutFeeStr,
                                        onValueChange = { baseCalloutFeeStr = it },
                                        label = { Text("Base Callout (R)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = freeKmThresholdStr,
                                        onValueChange = { freeKmThresholdStr = it },
                                        label = { Text("Free Km Radius") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = ratePerKmStr,
                                        onValueChange = { ratePerKmStr = it },
                                        label = { Text("Rate / Extra Km (R)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                            }
                        }
                    }

                    // CALCULATED BREAKDOWN CARD
                    item {
                        val distanceKm = customDistanceStr.toDoubleOrNull() ?: 0.0
                        val baseFee = baseCalloutFeeStr.toDoubleOrNull() ?: 500.0
                        val freeRadius = freeKmThresholdStr.toDoubleOrNull() ?: 50.0
                        val ratePerKm = ratePerKmStr.toDoubleOrNull() ?: 8.50
                        val excessKm = (distanceKm - freeRadius).coerceAtLeast(0.0)
                        val kmCharge = excessKm * ratePerKm
                        val totalCalloutBilling = baseFee + kmCharge

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "OFFICIAL CALLOUT TRAVEL BILLING BREAKDOWN",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                CalculationRow("Standard Callout Entry Fee", String.format("R %,.2f", baseFee))
                                CalculationRow("Total Roundtrip Distance", String.format("%.1f km", distanceKm))
                                CalculationRow("Included Standard Radius", String.format("%.1f km", freeRadius))
                                CalculationRow("Excess Billable Distance", String.format("%.1f km", excessKm))
                                CalculationRow("Excess Kilometer Rate", String.format("R %.2f / km", ratePerKm))
                                CalculationRow("Excess Distance Charge", String.format("R %,.2f", kmCharge))

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Total Travel Billing:",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = String.format("R %,.2f", totalCalloutBilling),
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // Direct Action Buttons: Issue Invoice or Create Job Card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (selectedCustomer == null) {
                                                Toast.makeText(context, "Please select a customer first", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            coroutineScope.launch {
                                                val cust = selectedCustomer!!
                                                val invNum = "INV-CALL-${System.currentTimeMillis() % 10000}"
                                                val items = listOf(
                                                    InvoiceItem("Standard Callout Base Charge", 1.0, baseFee, baseFee),
                                                    InvoiceItem(
                                                        "Excess Travel Kilometer Charge (${String.format("%.1f", excessKm)} km @ R$ratePerKm/km)",
                                                        excessKm.coerceAtLeast(1.0),
                                                        if (excessKm > 0) ratePerKm else 0.0,
                                                        kmCharge
                                                    )
                                                )
                                                val sub = baseFee + kmCharge
                                                val vat = sub * 0.15
                                                val tot = sub + vat

                                                val newInv = Invoice(
                                                    invoiceNumber = invNum,
                                                    invoiceDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                                                    dueDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis() + 14L * 24 * 3600 * 1000)),
                                                    customerId = cust.id,
                                                    customerName = cust.companyName,
                                                    items = items,
                                                    callOutFee = baseFee,
                                                    travelCost = kmCharge,
                                                    subtotal = sub,
                                                    vat = vat,
                                                    total = tot,
                                                    balanceDue = tot,
                                                    status = "Unpaid"
                                                )
                                                viewModel.saveInvoice(newInv)
                                                Toast.makeText(context, "Callout Invoice $invNum generated successfully!", Toast.LENGTH_LONG).show()
                                                viewModel.setScreen("invoices")
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.ReceiptLong, contentDescription = "Invoice", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Issue Invoice", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            if (selectedCustomer == null) {
                                                Toast.makeText(context, "Please select a customer first", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            coroutineScope.launch {
                                                val cust = selectedCustomer!!
                                                val jobNum = "JOB-CALL-${System.currentTimeMillis() % 10000}"
                                                val newJob = JobCard(
                                                    jobNumber = jobNum,
                                                    date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                                                    customerId = cust.id,
                                                    customerName = cust.companyName,
                                                    callOutTo = cust.physicalAddress,
                                                    calledOutBy = cust.contactPerson,
                                                    vehicleRegistration = vehicleRegInput,
                                                    technicianName = technicianNameInput,
                                                    travelDistance = distanceKm,
                                                    labourHours = (travelTimeMinsStr.toDoubleOrNull() ?: 45.0) / 60.0,
                                                    descriptionOfWork = "Enterprise Callout Travel & Diagnostic Inspection for ${cust.companyName}",
                                                    subtotal = totalCalloutBilling,
                                                    vat = totalCalloutBilling * 0.15,
                                                    grandTotal = totalCalloutBilling * 1.15,
                                                    status = "Completed"
                                                )
                                                viewModel.saveJobCard(newJob)
                                                Toast.makeText(context, "Callout Job Card $jobNum created!", Toast.LENGTH_LONG).show()
                                                viewModel.setScreen("job_cards")
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.NoteAdd, contentDescription = "Job", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Log Job Card", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // CALLOUT TIME & DISTANCE LOGGER TAB
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        // LIVE TRIP TIMER CARD
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isTripActive) Color(0xFF0F2942) else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                1.5.dp,
                                if (isTripActive) Color(0xFF38BDF8) else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isTripActive) "LIVE CALLOUT TRIP IN PROGRESS" else "LIVE CALLOUT TIME TRACKER",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = if (isTripActive) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary,
                                        letterSpacing = 1.sp
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isTripActive) Color(0xFFEF4444) else Color(0xFF10B981)
                                    ) {
                                        Text(
                                            text = if (isTripActive) "RECORDING TRIP" else "READY TO START",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Digital Clock Timer Display
                                val hours = tripElapsedSeconds / 3600
                                val mins = (tripElapsedSeconds % 3600) / 60
                                val secs = tripElapsedSeconds % 60
                                val timerStr = String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)

                                Text(
                                    text = timerStr,
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isTripActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                    letterSpacing = 2.sp
                                )

                                Text(
                                    text = if (isTripActive) "Departure Time: $tripStartTime" else "Tap start when leaving HQ for customer site",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = tripStartKm,
                                        onValueChange = { tripStartKm = it },
                                        label = { Text("Odometer Start (km)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = tripCurrentKm,
                                        onValueChange = { tripCurrentKm = it },
                                        label = { Text("Odometer End (km)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (!isTripActive) {
                                            isTripActive = true
                                            tripElapsedSeconds = 0
                                            tripStartTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                                        } else {
                                            isTripActive = false
                                            val arrival = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                                            val startK = tripStartKm.toDoubleOrNull() ?: 0.0
                                            val endK = tripCurrentKm.toDoubleOrNull() ?: 0.0
                                            val dist = (endK - startK).coerceAtLeast(18.5)
                                            val minsElapsed = max(1, tripElapsedSeconds / 60)
                                            val baseFee = 500.0
                                            val excessKm = (dist - 50.0).coerceAtLeast(0.0)
                                            val kmCharge = excessKm * 8.50
                                            val tot = baseFee + kmCharge

                                            val newTrip = CalloutTrip(
                                                customerName = selectedCustomer?.companyName ?: "Corporate Client",
                                                technicianName = technicianNameInput,
                                                departureTime = tripStartTime,
                                                arrivalTime = arrival,
                                                distanceKm = dist,
                                                travelTimeMins = minsElapsed,
                                                baseCalloutFee = baseFee,
                                                extraKmCharge = kmCharge,
                                                totalBilling = tot
                                            )
                                            tripLogs = listOf(newTrip) + tripLogs
                                            Toast.makeText(context, "Callout Trip logged: ${String.format("%.1f", dist)} km!", Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isTripActive) Color(0xFFEF4444) else Color(0xFF10B981)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTripActive) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = "Toggle Trip"
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isTripActive) "END CALLOUT TRIP & RECORD BILLING" else "START CALLOUT DEPARTURE TRIP",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "RECENT CALLOUT TRAVEL BILLING LOGS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )
                    }

                    items(tripLogs) { trip ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = trip.customerName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Tech: ${trip.technicianName} • ${trip.date}",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }

                                    Text(
                                        text = String.format("R %,.2f", trip.totalBilling),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("TRIP TIMINGS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                        Text("${trip.departureTime} ➔ ${trip.arrivalTime} (${trip.travelTimeMins} mins)", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("DISTANCE TRAVELED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                        Text(String.format("%.1f km", trip.distanceKm), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MapColors(
    val mapBg: Color,
    val gridColor: Color,
    val roadColor: Color,
    val highwayColor: Color
)

// --- INTERACTIVE CUSTOM CANVAS MAP RENDERER ---
@Composable
fun StrativaMapViewCanvas(
    customers: List<Customer>,
    selectedCustomer: Customer?,
    onSelectCustomer: (Customer) -> Unit,
    mapStyleMode: String,
    zoomLevel: Float
) {
    var carProgress by remember { mutableFloatStateOf(0f) }

    // Continuous car animation along the route line
    LaunchedEffect(selectedCustomer) {
        carProgress = 0f
        while (true) {
            delay(30)
            carProgress = (carProgress + 0.008f) % 1.0f
        }
    }

    // Map background color palette based on mode
    val colors = when (mapStyleMode) {
        "Satellite" -> MapColors(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0284C7))
        "Terrain" -> MapColors(Color(0xFF14241B), Color(0xFF1F3A29), Color(0xFF2D533A), Color(0xFFD97706))
        "Dark Cyber" -> MapColors(Color(0xFF070B12), Color(0xFF111927), Color(0xFF1E293B), Color(0xFF00F0FF))
        else -> MapColors(Color(0xFFE2E8F0), Color(0xFFCBD5E1), Color(0xFFFFFFFF), Color(0xFFF59E0B)) // Roadmap
    }
    val mapBg = colors.mapBg
    val gridColor = colors.gridColor
    val roadColor = colors.roadColor
    val highwayColor = colors.highwayColor

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mapBg)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInputGestureHandler(customers, onSelectCustomer)
        ) {
            val w = size.width
            val h = size.height

            // 1. Draw Map Grid / Gridlines
            val gridStep = 60.dp.toPx() * zoomLevel
            var x = 0f
            while (x < w) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += gridStep
            }
            var y = 0f
            while (y < h) {
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += gridStep
            }

            // 2. Draw Simulated Major Highways (N1, M1, N3, N14)
            val pathN1 = Path().apply {
                moveTo(w * 0.1f, h * 0.9f)
                cubicTo(w * 0.35f, h * 0.6f, w * 0.5f, h * 0.4f, w * 0.85f, h * 0.1f)
            }
            drawPath(pathN1, highwayColor, style = Stroke(width = 6.dp.toPx() * zoomLevel))

            val pathM1 = Path().apply {
                moveTo(w * 0.5f, h * 0.95f)
                lineTo(w * 0.5f, h * 0.05f)
            }
            drawPath(pathM1, roadColor, style = Stroke(width = 4.dp.toPx() * zoomLevel))

            val pathN3 = Path().apply {
                moveTo(w * 0.5f, h * 0.5f)
                lineTo(w * 0.9f, h * 0.8f)
            }
            drawPath(pathN3, roadColor, style = Stroke(width = 4.dp.toPx() * zoomLevel))

            // 3. HQ Base Location Marker (Center HQ at Sandton)
            val hqX = w * 0.5f
            val hqY = h * 0.45f

            // Pulse ring around HQ
            drawCircle(
                color = Color(0xFF0284C7).copy(alpha = 0.25f),
                radius = 28.dp.toPx() * zoomLevel,
                center = Offset(hqX, hqY)
            )
            drawCircle(
                color = Color(0xFF0284C7),
                radius = 12.dp.toPx() * zoomLevel,
                center = Offset(hqX, hqY)
            )
            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx() * zoomLevel,
                center = Offset(hqX, hqY)
            )

            // 4. Draw Customer Markers & Animated Route Lines
            customers.forEachIndexed { index, cust ->
                val coords = parseGpsLocation(cust.gpsLocation)
                val (cx, cy) = if (coords != null) {
                    val latDiff = coords.first - HQ_LAT
                    val lngDiff = coords.second - HQ_LNG
                    val px = hqX + (lngDiff * 4000f * zoomLevel).toFloat()
                    val py = hqY - (latDiff * 4000f * zoomLevel).toFloat()
                    Pair(px.coerceIn(40f, w - 40f), py.coerceIn(40f, h - 40f))
                } else {
                    val angle = (index * (2 * PI / customers.size)).toFloat()
                    val distRadius = (120 + index * 45).dp.toPx() * zoomLevel
                    Pair(hqX + cos(angle) * distRadius, hqY + sin(angle) * distRadius)
                }

                val isSelected = cust.id == selectedCustomer?.id

                if (isSelected) {
                    // Draw Dashed Polyline Route from HQ to Customer Site
                    val routePath = Path().apply {
                        moveTo(hqX, hqY)
                        val midX = (hqX + cx) / 2 + 30f
                        val midY = (hqY + cy) / 2 - 20f
                        quadraticTo(midX, midY, cx, cy)
                    }

                    drawPath(
                        path = routePath,
                        color = Color(0xFF38BDF8),
                        style = Stroke(
                            width = 4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 12f), 0f)
                        )
                    )

                    // Vehicle moving animation along quadratic bezier curve
                    val midX = (hqX + cx) / 2 + 30f
                    val midY = (hqY + cy) / 2 - 20f
                    val t = carProgress
                    val carX = (1 - t) * (1 - t) * hqX + 2 * (1 - t) * t * midX + t * t * cx
                    val carY = (1 - t) * (1 - t) * hqY + 2 * (1 - t) * t * midY + t * t * cy

                    drawCircle(
                        color = Color(0xFFF59E0B),
                        radius = 8.dp.toPx(),
                        center = Offset(carX, carY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = Offset(carX, carY)
                    )
                }

                // Customer Pin Marker
                val pinColor = if (isSelected) Color(0xFFEF4444) else Color(0xFF0284C7)
                drawCircle(
                    color = pinColor,
                    radius = if (isSelected) 14.dp.toPx() else 10.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White,
                    radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

// Helper to handle tap gestures on map canvas
private fun Modifier.pointerInputGestureHandler(
    customers: List<Customer>,
    onSelectCustomer: (Customer) -> Unit
): Modifier = this.clickable {
    if (customers.isNotEmpty()) {
        val nextIndex = (customers.indexOfFirst { true } + 1) % customers.size
        onSelectCustomer(customers[nextIndex])
    }
}

private @Composable
fun CalculationRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

// Utility function to calculate Haversine distance in km between two GPS points
fun calculateHaversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0 // Earth's radius in km
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2.0) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

// Utility to parse GPS string e.g. "-26.1044, 28.0583"
fun parseGpsLocation(gpsStr: String): Pair<Double, Double>? {
    return try {
        val parts = gpsStr.split(",")
        if (parts.size >= 2) {
            Pair(parts[0].trim().toDouble(), parts[1].trim().toDouble())
        } else null
    } catch (e: Exception) {
        null
    }
}
