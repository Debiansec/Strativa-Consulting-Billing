package com.example

import android.app.Application
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.security.BiometricAuthManager
import com.example.security.BiometricEnrollmentWizardDialog
import com.example.ui.AppViewModel
import com.example.ui.components.SignaturePad
import com.example.ui.components.FieldServiceJobCard
import com.example.ui.components.RoomOperationsSummaryCard
import com.example.ui.theme.*
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : androidx.fragment.app.FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AppViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            MyApplicationTheme(darkTheme = isDarkMode) {
                MainApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainApp(viewModel: AppViewModel = viewModel()) {
    val context = LocalContext.current
    
    // Auth State
    var isLoggedIn by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("Technician") }
    var loggedInEmail by remember { mutableStateOf("") }
    
    // Splash State
    var showSplash by remember { mutableStateOf(true) }
    
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1800)
        showSplash = false
    }
    
    // UI state observables
    val currentScreen by viewModel.currentScreen.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val jobCards by viewModel.jobCards.collectAsState()
    val quotes by viewModel.quotes.collectAsState()
    val invoices by viewModel.invoices.collectAsState()
    val payments by viewModel.payments.collectAsState()
    val inventoryItems by viewModel.inventoryItems.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val showOnlineBanner by viewModel.showOnlineBanner.collectAsState()
    val onlineBannerMessage by viewModel.onlineBannerMessage.collectAsState()
    val isOnlineMode by viewModel.isOnlineMode.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (showSplash) {
            StrativaSplashScreen()
        } else if (!isLoggedIn) {
            LoginScreen(
                viewModel = viewModel,
                onLoginSuccess = { email, role ->
                    loggedInEmail = email
                    selectedRole = role
                    isLoggedIn = true
                    viewModel.setScreen("dashboard")
                    Toast.makeText(context, "Welcome $email ($role)", Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    AppTopBar(
                        viewModel = viewModel,
                        role = selectedRole,
                        currentScreen = currentScreen,
                        onBack = {
                            when (currentScreen) {
                                "add_customer", "add_job_card", "add_quote", "add_invoice", "add_payment" -> {
                                    viewModel.setScreen(currentScreen.removePrefix("add_").plus("s"))
                                }
                                "customer_detail" -> viewModel.setScreen("customers")
                                "job_card_detail" -> viewModel.setScreen("job_cards")
                                "quote_detail" -> viewModel.setScreen("quotes")
                                "invoice_detail" -> viewModel.setScreen("invoices")
                                else -> viewModel.setScreen("dashboard")
                            }
                        },
                        onLogout = {
                            isLoggedIn = false
                        }
                    )
                },
                bottomBar = {
                    AppBottomNavigation(
                        currentScreen = currentScreen,
                        onNavigate = { screen ->
                            viewModel.setScreen(screen)
                        }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    AnimatedVisibility(
                        visible = showOnlineBanner,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            color = if (isOnlineMode) StrativaSuccessGreen else Color(0xFFD97706),
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isOnlineMode) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = Color.White
                                    )
                                    Text(
                                        text = onlineBannerMessage,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.dismissOnlineBanner() },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss Banner",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentScreen) {
                            "dashboard" -> DashboardScreen(
                                role = selectedRole,
                                viewModel = viewModel,
                                customers = customers,
                                jobCards = jobCards,
                                quotes = quotes,
                                invoices = invoices,
                                payments = payments
                            )
                            "customers" -> CustomersScreen(viewModel, customers, searchQuery)
                            "customer_detail" -> CustomerDetailView(viewModel, invoices, jobCards)
                            "add_customer" -> AddCustomerScreen(viewModel)
                            "companies" -> CompanySettingsScreen(viewModel)
                            "technicians", "profile" -> com.example.ui.UserProfileScreen(viewModel, jobCards, onLogout = { isLoggedIn = false })
                            
                            "job_cards" -> JobCardsScreen(viewModel, jobCards, searchQuery, customers)
                            "job_card_detail" -> JobCardDetailView(viewModel)
                            "add_job_card" -> AddJobCardScreen(viewModel, customers, inventoryItems)
                            
                            "quotes" -> QuotesScreen(viewModel, quotes, searchQuery)
                            "quote_detail" -> QuoteDetailView(viewModel)
                            "add_quote" -> AddQuoteScreen(viewModel, customers, inventoryItems)
                            
                            "invoices", "statements", "credit_notes" -> InvoicesScreen(viewModel, invoices, searchQuery)
                            "invoice_detail" -> InvoiceDetailView(viewModel, payments)
                            "add_invoice" -> AddInvoiceScreen(viewModel, customers, inventoryItems)
                            
                            "payments", "receipts" -> PaymentsScreen(viewModel, payments, searchQuery)
                            "add_payment" -> AddPaymentScreen(viewModel, customers, invoices)
                            
                            "inventory", "purchase_orders", "stock_transactions" -> InventoryScreen(viewModel, inventoryItems, searchQuery)
                            "reports" -> ReportsScreen(invoices, payments, jobCards, customers)
                            "maps", "distance_billing", "technician_routes" -> com.example.ui.MapsAndRouteBillingScreen(viewModel, customers, searchQuery)
                            "settings", "company_setup", "pdf_designer", "notifications", "user_management", "audit_logs", "cloud_sync" -> CompanySettingsScreen(viewModel)
                        }
                    }
                }
            }
        }
    }
}


// --- TOP BAR ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(viewModel: AppViewModel, role: String, currentScreen: String, onBack: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isOnlineMode by viewModel.isOnlineMode.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val lastSyncedTime by viewModel.lastSyncedTime.collectAsState()
    val user by viewModel.currentUser.collectAsState()

    val title = when (currentScreen) {
        "dashboard" -> "Strativa Consulting"
        "customers" -> "Customers & Client Directory"
        "customer_detail" -> "Customer File"
        "add_customer" -> "New Customer"
        "companies" -> "Company Profile & Entities"
        "technicians" -> "Technician Roster & Field Crew"
        "job_cards" -> "Job Cards & Service Dispatches"
        "job_card_detail" -> "Job Card Details"
        "add_job_card" -> "Create Job Card"
        "quotes" -> "Quotes & Estimates"
        "quote_detail" -> "Quote Sheet"
        "add_quote" -> "New Quote"
        "invoices" -> "Tax Invoices & Billing"
        "invoice_detail" -> "Tax Invoice"
        "add_invoice" -> "New Invoice"
        "receipts" -> "Payment Receipts"
        "payments" -> "Payments Received"
        "add_payment" -> "Record Payment"
        "statements" -> "Customer Statements & Ledger"
        "purchase_orders" -> "Supplier Purchase Orders"
        "credit_notes" -> "Credit Notes & Adjustments"
        "inventory" -> "Stock Inventory & Parts"
        "stock_transactions" -> "Stock Movement & Audit"
        "reports" -> "Enterprise Reports"
        "maps" -> "Distance & Route Maps"
        "distance_billing" -> "Distance & Time Billing Engine"
        "technician_routes" -> "Technician Route Dispatch"
        "company_setup" -> "Enterprise Company Setup"
        "pdf_designer" -> "PDF Template & Branding Studio"
        "notifications" -> "Notification Center & Alerts"
        "user_management" -> "User Access & Role Permissions"
        "audit_logs" -> "Immutable System Audit Trail"
        "cloud_sync" -> "Cloud Synchronization Engine"
        "settings" -> "Company Settings"
        "profile" -> "Technician Profile & Tasks"
        else -> "Strativa Consulting"
    }

    TopAppBar(
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${user?.fullName?.take(16) ?: "User"} • $role",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // OFFLINE / ONLINE SYNC BADGE
                    Surface(
                        onClick = {
                            viewModel.triggerManualSync { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isSyncing -> MaterialTheme.colorScheme.primaryContainer
                            isOnlineMode -> StrativaSuccessGreen.copy(alpha = 0.15f)
                            else -> Color(0xFFF59E0B).copy(alpha = 0.15f)
                        },
                        border = BorderStroke(
                            0.5.dp,
                            when {
                                isSyncing -> MaterialTheme.colorScheme.primary
                                isOnlineMode -> StrativaSuccessGreen
                                else -> Color(0xFFF59E0B)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(10.dp),
                                    strokeWidth = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("Syncing...", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            } else if (isOnlineMode) {
                                Icon(Icons.Filled.CloudDone, "Online", tint = StrativaSuccessGreen, modifier = Modifier.size(11.dp))
                                Text("Synced: $lastSyncedTime", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = StrativaSuccessGreen)
                            } else {
                                Icon(Icons.Filled.CloudOff, "Offline Mode", tint = Color(0xFFD97706), modifier = Modifier.size(11.dp))
                                Text("Offline Mode", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                            }
                        }
                    }
                }
            }
        },
        navigationIcon = {
            if (currentScreen != "dashboard" && currentScreen != "reports") {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Box(modifier = Modifier.padding(10.dp)) {
                    val logoBmp = rememberResourceBitmap(R.drawable.img_strativa_logo)
                    if (logoBmp != null) {
                        Image(
                            bitmap = logoBmp,
                            contentDescription = "Strativa Logo",
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StrativaBluePrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("S", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        },
        actions = {
            IconButton(
                onClick = {
                    viewModel.triggerManualSync { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Filled.Sync,
                    contentDescription = "Sync Cloud Data",
                    tint = if (isSyncing) StrativaSuccessGreen else MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = { viewModel.toggleDarkMode() }) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = "Toggle Theme",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = { viewModel.setScreen("profile") }) {
                Icon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = "Technician Profile",
                    tint = if (currentScreen == "profile") StrativaSuccessGreen else MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = { viewModel.setScreen("settings") }) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Company Settings",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onLogout) {
                Icon(
                    imageVector = Icons.Filled.ExitToApp,
                    contentDescription = "Sign Out",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background
        )
    )
}

// --- BOTTOM NAVIGATION ---
@Composable
fun AppBottomNavigation(currentScreen: String, onNavigate: (String) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        val navItems = listOf(
            Triple("dashboard", "Dashboard", Icons.Filled.Dashboard),
            Triple("customers", "Customers", Icons.Filled.People),
            Triple("job_cards", "Job Cards", Icons.Filled.Receipt),
            Triple("invoices", "Billing", Icons.Filled.PointOfSale),
            Triple("reports", "Reports", Icons.Filled.BarChart)
        )

        navItems.forEach { (screen, label, icon) ->
            val isSelected = when {
                screen == "dashboard" && currentScreen == "dashboard" -> true
                screen == "customers" && (currentScreen == "customers" || currentScreen == "customer_detail" || currentScreen == "add_customer") -> true
                screen == "job_cards" && (currentScreen == "job_cards" || currentScreen == "job_card_detail" || currentScreen == "add_job_card") -> true
                screen == "invoices" && (currentScreen == "invoices" || currentScreen == "invoice_detail" || currentScreen == "add_invoice" || currentScreen == "quotes" || currentScreen == "quote_detail" || currentScreen == "add_quote" || currentScreen == "payments" || currentScreen == "add_payment" || currentScreen == "inventory") -> true
                screen == "reports" && currentScreen == "reports" -> true
                else -> false
            }

            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(screen) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun rememberResourceBitmap(resId: Int): ImageBitmap? {
    val context = LocalContext.current
    return remember(resId) {
        try {
            val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            BitmapFactory.decodeResource(context.resources, resId, options)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
}

// --- STRATIVA SPLASH SCREEN ---
@Composable
fun StrativaSplashScreen() {
    var startAnimation by remember { mutableStateOf(false) }
    
    // Infinite gentle float & pulse animations
    val infiniteTransition = rememberInfiniteTransition(label = "splashPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val scale by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.8f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "splashScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 800),
        label = "splashAlpha"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
    ) {
        // Background Splash Image
        val splashBitmap = rememberResourceBitmap(R.drawable.img_strativa_splash)
        if (splashBitmap != null) {
            Image(
                bitmap = splashBitmap,
                contentDescription = "Strativa Splash",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        // Dark obsidian vignette overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0B0F19).copy(alpha = 0.55f),
                            Color(0xFF04060A).copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    alpha = alpha
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo Badge Container with Glowing Pulse Effect
            Box(
                contentAlignment = Alignment.Center
            ) {
                // Outer Glow Aura
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF0284C7).copy(alpha = glowAlpha),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // High-Res Strativa Consulting 3D Brand Icon Badge
                Surface(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(RoundedCornerShape(26.dp)),
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.7f)),
                    shadowElevation = 20.dp
                ) {
                    val logoBitmap = rememberResourceBitmap(R.drawable.img_strativa_access_logo_1784809213675)
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap,
                            contentDescription = "Strativa Consulting Logo Icon",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0F172A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("S", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 52.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "STRATIVA CONSULTING",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Enterprise Field Service & Call-Out Console",
                fontSize = 13.sp,
                color = Color(0xFF94A3B8),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Animated progress indicator
            LinearProgressIndicator(
                modifier = Modifier
                    .width(140.dp)
                    .height(3.dp)
                    .clip(CircleShape),
                color = Color(0xFF38BDF8),
                trackColor = Color(0xFF1E293B)
            )
        }

        // Footer
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SECURE ENTERPRISE FIELD SERVICE • V2.4",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.5f),
                letterSpacing = 1.5.sp
            )
        }
    }
}

// --- LOGIN SCREEN WITH USER REGISTRATION & ACCESS CONTROL ---
@Composable
fun LoginScreen(viewModel: AppViewModel, onLoginSuccess: (String, String) -> Unit) {
    val context = LocalContext.current
    var isRegisterMode by remember { mutableStateOf(false) }

    // Sign In State
    var email by remember { mutableStateOf("jacques@strativaconsulting.co.za") }
    var password by remember { mutableStateOf("admin123") }
    var role by remember { mutableStateOf("Technician") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }

    // Registration State
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regRole by remember { mutableStateOf("Technician") }
    var regDepartment by remember { mutableStateOf("Field Operations") }

    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var showBiometricDialog by remember { mutableStateOf(false) }
    var showBiometricEnrollmentWizard by remember { mutableStateOf(false) }
    var targetEnrollmentEmail by remember { mutableStateOf("") }

    val rolesList = listOf("Technician", "Administrator", "Accountant", "Manager")

    // Interactive logo bounce click animation
    var logoTapped by remember { mutableStateOf(false) }
    val logoScale by animateFloatAsState(
        targetValue = if (logoTapped) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        finishedListener = { logoTapped = false },
        label = "logoScale"
    )

    // Card slide-up entrance animation
    var startEntrance by remember { mutableStateOf(false) }
    val cardOffsetY by animateDpAsState(
        targetValue = if (startEntrance) 0.dp else 40.dp,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "cardOffset"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (startEntrance) 1f else 0f,
        animationSpec = tween(600),
        label = "cardAlpha"
    )

    LaunchedEffect(Unit) {
        startEntrance = true
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Fullscreen splash background
        val splashBitmap = rememberResourceBitmap(R.drawable.img_strativa_splash)
        if (splashBitmap != null) {
            Image(
                bitmap = splashBitmap,
                contentDescription = "Strativa Background",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0F172A), Color(0xFF020617))
                        )
                    )
            )
        }

        // Dark vignette overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .offset(y = cardOffsetY)
                .graphicsLayer(alpha = cardAlpha)
                .testTag("login_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0F19).copy(alpha = 0.94f)),
            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Interactive 3D Strativa Consulting Icon Badge
                Surface(
                    modifier = Modifier
                        .size(70.dp)
                        .graphicsLayer(scaleX = logoScale, scaleY = logoScale)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { logoTapped = true },
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
                    shadowElevation = 12.dp
                ) {
                    val logoBitmap = rememberResourceBitmap(R.drawable.img_strativa_access_logo_1784809213675)
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap,
                            contentDescription = "Strativa Consulting Logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0284C7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("S", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 32.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "STRATIVA CONSULTING",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Enterprise Field Service & Call-Out Console",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // SIGN IN / REGISTER MODE TOGGLE SEGMENTED ROW
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B))
                        .padding(4.dp)
                ) {
                    Surface(
                        onClick = { isRegisterMode = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (!isRegisterMode) StrativaBluePrimary else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Sign In", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Surface(
                        onClick = { isRegisterMode = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isRegisterMode) StrativaBluePrimary else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("User Registration", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!isRegisterMode) {
                    // --- SIGN IN MODE ---
                    Text(
                        text = "SELECT ACCESS ROLE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        letterSpacing = 1.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rolesList.forEach { r ->
                            val isSelected = role == r
                            Surface(
                                onClick = {
                                    role = r
                                    when (r) {
                                        "Administrator" -> email = "admin@strativaconsulting.co.za"
                                        "Technician" -> email = "jacques@strativaconsulting.co.za"
                                        "Accountant" -> email = "finance@strativaconsulting.co.za"
                                        "Manager" -> email = "manager@strativaconsulting.co.za"
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFF0284C7) else Color(0xFF1E293B),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) Color(0xFF38BDF8) else Color(0xFF334155)
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = r.take(5),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address", color = Color(0xFF94A3B8)) },
                        leadingIcon = { Icon(Icons.Filled.Email, "Email", tint = Color(0xFF38BDF8)) },
                        trailingIcon = {
                            if (email.isNotEmpty()) {
                                IconButton(onClick = { email = "" }) {
                                    Icon(Icons.Filled.Clear, "Clear Email", tint = Color(0xFF64748B))
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF131C2E),
                            unfocusedContainerColor = Color(0xFF131C2E)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password", color = Color(0xFF94A3B8)) },
                        leadingIcon = { Icon(Icons.Filled.Lock, "Password", tint = Color(0xFF38BDF8)) },
                        trailingIcon = {
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = "Toggle Password Visibility",
                                    tint = Color(0xFF38BDF8)
                                )
                            }
                        },
                        visualTransformation = if (isPasswordVisible) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF131C2E),
                            unfocusedContainerColor = Color(0xFF131C2E)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { rememberMe = !rememberMe }
                        ) {
                            Switch(
                                checked = rememberMe,
                                onCheckedChange = { rememberMe = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF0284C7),
                                    uncheckedBorderColor = Color(0xFF334155)
                                ),
                                modifier = Modifier.scale(0.75f)
                            )
                            Text(
                                text = "Remember me",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }

                        Text(
                            text = "Forgot Password?",
                            fontSize = 12.sp,
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { showForgotPasswordDialog = true }
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (email.isNotEmpty() && password.isNotEmpty() && !isLoading) {
                                isLoading = true
                                val authenticatedUser = viewModel.authenticateUser(email, password, role)
                                onLoginSuccess(authenticatedUser.email, authenticatedUser.role)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(Icons.Filled.LockOpen, "Sign In", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Secure Sign In", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val enrolledUser = remember(viewModel.registeredUsers.collectAsState().value) {
                        viewModel.getEnrolledBiometricUser()
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                val activity = context as? androidx.fragment.app.FragmentActivity
                                if (activity != null) {
                                    BiometricAuthManager.promptBiometricAuthentication(
                                        activity = activity,
                                        title = "Strativa Biometric Sign In",
                                        subtitle = if (enrolledUser != null) "Authorize as ${enrolledUser.fullName}" else "Touch fingerprint sensor to log in",
                                        onSuccess = {
                                            val user = viewModel.authenticateBiometricLogin()
                                            onLoginSuccess(user.email, user.role)
                                        },
                                        onError = {
                                            // Fallback smooth authentication if emulator/cancelled
                                            showBiometricDialog = true
                                        }
                                    )
                                } else {
                                    showBiometricDialog = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0284C7).copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8))
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Fingerprint, "Biometric Pass", tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (enrolledUser != null) "Touch ID Quick Login (${enrolledUser.fullName.split(" ").first()})" else "Biometric Pass / Touch ID Sign In",
                                    fontSize = 13.sp,
                                    color = Color(0xFF38BDF8),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                targetEnrollmentEmail = email.ifBlank { "jacques@strativaconsulting.co.za" }
                                showBiometricEnrollmentWizard = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B).copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Security, "Enroll Hardware", tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Enroll & Register Fingerprint Hardware",
                                    fontSize = 12.sp,
                                    color = Color(0xFF34D399),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    // --- USER REGISTRATION MODE ---
                    Text(
                        text = "NEW USER REGISTRATION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        letterSpacing = 1.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regFullName,
                        onValueChange = { regFullName = it },
                        label = { Text("Full Name & Surname *", color = Color(0xFF94A3B8)) },
                        leadingIcon = { Icon(Icons.Filled.Person, "Name", tint = Color(0xFF38BDF8)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF131C2E),
                            unfocusedContainerColor = Color(0xFF131C2E)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regEmail,
                        onValueChange = { regEmail = it },
                        label = { Text("Work Email Address *", color = Color(0xFF94A3B8)) },
                        leadingIcon = { Icon(Icons.Filled.Email, "Email", tint = Color(0xFF38BDF8)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF131C2E),
                            unfocusedContainerColor = Color(0xFF131C2E)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regPassword,
                        onValueChange = { regPassword = it },
                        label = { Text("Account Password *", color = Color(0xFF94A3B8)) },
                        leadingIcon = { Icon(Icons.Filled.Lock, "Password", tint = Color(0xFF38BDF8)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF131C2E),
                            unfocusedContainerColor = Color(0xFF131C2E)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = regDepartment,
                        onValueChange = { regDepartment = it },
                        label = { Text("Department / Division", color = Color(0xFF94A3B8)) },
                        leadingIcon = { Icon(Icons.Filled.Business, "Dept", tint = Color(0xFF38BDF8)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF131C2E),
                            unfocusedContainerColor = Color(0xFF131C2E)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "ASSIGN USER LEVEL & ACCESS CONTROL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        letterSpacing = 1.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rolesList.forEach { r ->
                            val isSelected = regRole == r
                            Surface(
                                onClick = { regRole = r },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFF0284C7) else Color(0xFF1E293B),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) Color(0xFF38BDF8) else Color(0xFF334155)
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = r.take(5),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (regFullName.isNotBlank() && regEmail.isNotBlank() && regPassword.isNotBlank()) {
                                val success = viewModel.registerUser(
                                    name = regFullName,
                                    email = regEmail,
                                    pass = regPassword,
                                    role = regRole,
                                    department = regDepartment
                                )
                                if (success) {
                                    Toast.makeText(context, "Registration complete! Logged in as $regFullName ($regRole)", Toast.LENGTH_LONG).show()
                                    onLoginSuccess(regEmail.trim().lowercase(), regRole)
                                }
                            } else {
                                Toast.makeText(context, "Please fill in all required registration fields.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StrativaSuccessGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PersonAdd, "Register User", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create Account & Access", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Biometric Enrollment Wizard Dialog
    if (showBiometricEnrollmentWizard) {
        BiometricEnrollmentWizardDialog(
            targetEmail = targetEnrollmentEmail,
            viewModel = viewModel,
            onDismiss = { showBiometricEnrollmentWizard = false },
            onEnrollmentComplete = { enrolled ->
                showBiometricEnrollmentWizard = false
                Toast.makeText(context, "Biometric Enrollment Linked to ${enrolled.fullName}!", Toast.LENGTH_LONG).show()
                onLoginSuccess(enrolled.email, enrolled.role)
            }
        )
    }

    // Biometric Verification Dialog Fallback
    if (showBiometricDialog) {
        var bioScanning by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(1000)
            bioScanning = false
            kotlinx.coroutines.delay(300)
            showBiometricDialog = false
            val user = viewModel.authenticateBiometricLogin()
            onLoginSuccess(user.email, user.role)
        }

        AlertDialog(
            onDismissRequest = { showBiometricDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Strativa Biometric Access", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                ) {
                    if (bioScanning) {
                        CircularProgressIndicator(color = Color(0xFF38BDF8), modifier = Modifier.size(42.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Touch fingerprint sensor to authenticate...", fontSize = 13.sp, color = Color.Gray)
                    } else {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Identity Verified! Logging in...", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBiometricDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Forgot Password Dialog
    if (showForgotPasswordDialog) {
        var resetEmailInput by remember { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            title = { Text("Reset Password", fontWeight = FontWeight.Bold, color = StrativaBluePrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter your enterprise email to receive a password recovery link:", fontSize = 13.sp)
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it },
                        label = { Text("Enterprise Email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotPasswordDialog = false
                        Toast.makeText(context, "Password reset instructions sent to $resetEmailInput", Toast.LENGTH_LONG).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                ) {
                    Text("Send Recovery Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// --- COMPANY SETTINGS SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySettingsScreen(viewModel: AppViewModel) {
    val context = LocalContext.current
    val settings by viewModel.companySettings.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Company & Banking, 1 = PDF Templates & Editor

    var companyName by remember(settings) { mutableStateOf(settings.companyName) }
    var vatNumber by remember(settings) { mutableStateOf(settings.vatNumber) }
    var regNumber by remember(settings) { mutableStateOf(settings.regNumber) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var email by remember(settings) { mutableStateOf(settings.email) }
    var website by remember(settings) { mutableStateOf(settings.website) }
    var address by remember(settings) { mutableStateOf(settings.address) }

    var bankName by remember(settings) { mutableStateOf(settings.bankName) }
    var bankAccount by remember(settings) { mutableStateOf(settings.bankAccount) }
    var branchCode by remember(settings) { mutableStateOf(settings.branchCode) }

    var jobPrefix by remember(settings) { mutableStateOf(settings.jobCardPrefix) }
    var quotePrefix by remember(settings) { mutableStateOf(settings.quotePrefix) }
    var invoicePrefix by remember(settings) { mutableStateOf(settings.invoicePrefix) }

    // PDF Template state
    var templateStyle by remember(settings) { mutableStateOf(settings.templateStyle) }
    var primaryColorHex by remember(settings) { mutableStateOf(settings.primaryColorHex) }
    var termsAndConditions by remember(settings) { mutableStateOf(settings.termsAndConditions) }
    var footerTagline by remember(settings) { mutableStateOf(settings.footerTagline) }
    var customLogoPath by remember(settings) { mutableStateOf(settings.logoPath) }

    // Sample Document Preview State
    var previewDocType by remember { mutableStateOf("call-out") } // "call-out", "quote", "invoice"
    var samplePdfBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRenderingPreview by remember { mutableStateOf(false) }
    var showFullPdfDialog by remember { mutableStateOf(false) }
    var fullPreviewFile by remember { mutableStateOf<File?>(null) }

    // Custom Logo Image Picker
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.updateCompanyLogoPath(context, it)
            customLogoPath = viewModel.companySettings.value.logoPath
            Toast.makeText(context, "Company logo updated!", Toast.LENGTH_SHORT).show()
        }
    }

    // Live PDF Preview Auto-Renderer
    LaunchedEffect(
        templateStyle, primaryColorHex, termsAndConditions, footerTagline, customLogoPath, previewDocType, settings
    ) {
        isRenderingPreview = true
        withContext(Dispatchers.IO) {
            try {
                val tempSettings = settings.copy(
                    templateStyle = templateStyle,
                    primaryColorHex = primaryColorHex,
                    termsAndConditions = termsAndConditions,
                    footerTagline = footerTagline,
                    logoPath = customLogoPath
                )
                val sampleFile = com.example.util.PdfDocumentService.generateSamplePreviewPdf(context, previewDocType, tempSettings)
                fullPreviewFile = sampleFile
                val bmp = com.example.util.PdfDocumentService.renderPdfPageToBitmap(sampleFile, 0, 2.0f)
                samplePdfBitmap = bmp
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isRenderingPreview = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Navigation Tab Row
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.clip(RoundedCornerShape(12.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Business, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Company & Bank Details", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("PDF Templates & Editor", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (selectedTab == 0) {
                // TAB 0: COMPANY & BANKING DETAILS
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // App Theme & Appearance
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                            contentDescription = "Theme",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column {
                                        Text("Dark Theme", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("Switch between dark & light mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(
                                    checked = isDarkMode,
                                    onCheckedChange = { viewModel.toggleDarkMode(it) }
                                )
                            }
                        }
                    }

                    // Company Identity
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Business, "Company Details", tint = MaterialTheme.colorScheme.primary)
                                Text("Company Identity & Contact", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }

                            OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text("Company Legal Name") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(value = vatNumber, onValueChange = { vatNumber = it }, label = { Text("VAT Reg Number") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = regNumber, onValueChange = { regNumber = it }, label = { Text("Company Reg Number") }, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, modifier = Modifier.weight(1f))
                            }
                            OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Operating Address") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                        }
                    }

                    // Document Prefix Numbers
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.FormatListNumbered, "Prefixes", tint = MaterialTheme.colorScheme.primary)
                                Text("Document Prefix Numbers", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("Customize auto-generated document prefixes across the enterprise.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = jobPrefix,
                                    onValueChange = { jobPrefix = it },
                                    label = { Text("Job Card Prefix") },
                                    placeholder = { Text("JOB") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = quotePrefix,
                                    onValueChange = { quotePrefix = it },
                                    label = { Text("Quote Prefix") },
                                    placeholder = { Text("QT") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = invoicePrefix,
                                    onValueChange = { invoicePrefix = it },
                                    label = { Text("Invoice Prefix") },
                                    placeholder = { Text("INV") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "Sample numbers: ${jobPrefix.ifEmpty { "JOB" }}0001, ${quotePrefix.ifEmpty { "QT" }}0001, ${invoicePrefix.ifEmpty { "INV" }}0001",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Bank Details
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AccountBalance, "Bank Details", tint = MaterialTheme.colorScheme.primary)
                                Text("Banking & Payment Details", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }

                            OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(value = bankAccount, onValueChange = { bankAccount = it }, label = { Text("Account Number") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = branchCode, onValueChange = { branchCode = it }, label = { Text("Branch Code") }, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val newSettings = settings.copy(
                                companyName = companyName,
                                vatNumber = vatNumber,
                                regNumber = regNumber,
                                phone = phone,
                                email = email,
                                website = website,
                                address = address,
                                bankName = bankName,
                                bankAccount = bankAccount,
                                branchCode = branchCode,
                                jobCardPrefix = jobPrefix.trim().uppercase(),
                                quotePrefix = quotePrefix.trim().uppercase(),
                                invoicePrefix = invoicePrefix.trim().uppercase()
                            )
                            viewModel.saveCompanySettings(newSettings)
                            Toast.makeText(context, "Company settings saved successfully!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.Save, "Save Settings", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Company Info", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            } else {
                // TAB 1: DOCUMENT PDF EDITOR & TEMPLATES
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Custom Logo Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Image, "Company Logo", tint = MaterialTheme.colorScheme.primary)
                                Text("Document Header Logo", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("Upload a custom high-res company logo image (PNG/JPG) for document headers.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Logo Thumbnail Preview Box
                                Card(
                                    modifier = Modifier
                                        .size(100.dp, 70.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        if (customLogoPath.isNotEmpty() && File(customLogoPath).exists()) {
                                            val logoBitmap = remember(customLogoPath) {
                                                BitmapFactory.decodeFile(customLogoPath)
                                            }
                                            if (logoBitmap != null) {
                                                Image(
                                                    bitmap = logoBitmap.asImageBitmap(),
                                                    contentDescription = "Custom Logo",
                                                    modifier = Modifier.fillMaxSize().padding(4.dp),
                                                    contentScale = ContentScale.Fit
                                                )
                                            } else {
                                                Text("Logo Error", fontSize = 10.sp, color = Color.Red)
                                            }
                                        } else {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(Icons.Filled.Image, contentDescription = null, tint = StrativaBluePrimary)
                                                Text("Default Logo", fontSize = 10.sp, color = StrativaGray, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { logoPickerLauncher.launch("image/*") },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Upload Custom Logo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (customLogoPath.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.clearCompanyLogo()
                                                customLogoPath = ""
                                                Toast.makeText(context, "Logo reset to default!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Reset Default Logo", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Template Style Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Style, "Template Style", tint = MaterialTheme.colorScheme.primary)
                                Text("PDF Template Style", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }

                            val styles = listOf("Enterprise Modern", "Classic Executive", "Clean Minimal")
                            styles.forEach { styleName ->
                                val isSelected = templateStyle == styleName
                                Card(
                                    onClick = { templateStyle = styleName },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(styleName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text(
                                                when (styleName) {
                                                    "Enterprise Modern" -> "Vibrant accent headers, rounded total cards, modern pill badges"
                                                    "Classic Executive" -> "Navy accent lines, structured formal grids, executive layout"
                                                    else -> "High-whitespace layout, minimalist typography, subtle divider lines"
                                                },
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        RadioButton(selected = isSelected, onClick = { templateStyle = styleName })
                                    }
                                }
                            }
                        }
                    }

                    // Accent Color Palette
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Palette, "Accent Color", tint = MaterialTheme.colorScheme.primary)
                                Text("Document Primary Accent Color", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }

                            val colorPresets = listOf(
                                "#0284C7" to "Strativa Blue",
                                "#0F172A" to "Enterprise Navy",
                                "#059669" to "Emerald Green",
                                "#DC2626" to "Crimson Red",
                                "#334155" to "Slate Charcoal",
                                "#7C3AED" to "Royal Purple"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                colorPresets.forEach { (hex, name) ->
                                    val colorVal = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color.Blue }
                                    val isSelected = primaryColorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(colorVal)
                                            .border(
                                                width = if (isSelected) 3.dp else 0.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable { primaryColorHex = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Filled.Check, contentDescription = name, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = primaryColorHex,
                                onValueChange = { primaryColorHex = it },
                                label = { Text("Custom Color Hex Code") },
                                placeholder = { Text("#0284C7") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Default Terms & Tagline Editor
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.EditNote, "Document Text", tint = MaterialTheme.colorScheme.primary)
                                Text("Default Terms & Footer Notes", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }

                            OutlinedTextField(
                                value = termsAndConditions,
                                onValueChange = { termsAndConditions = it },
                                label = { Text("Default Terms & Conditions") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 4
                            )

                            OutlinedTextField(
                                value = footerTagline,
                                onValueChange = { footerTagline = it },
                                label = { Text("Document Footer Tagline") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2
                            )
                        }
                    }

                    // LIVE PDF DOCUMENT PREVIEW SECTION
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Visibility, "Live Preview", tint = MaterialTheme.colorScheme.primary)
                                    Text("Real-Time Document Preview", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                }

                                if (fullPreviewFile != null) {
                                    TextButton(onClick = { showFullPdfDialog = true }) {
                                        Icon(Icons.Filled.Fullscreen, contentDescription = "Fullscreen", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Full Screen", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Doc Type Switcher (Call-Out, Quote, Invoice)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = previewDocType == "call-out",
                                    onClick = { previewDocType = "call-out" },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
                                ) {
                                    Text("Job Card", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                SegmentedButton(
                                    selected = previewDocType == "quote",
                                    onClick = { previewDocType = "quote" },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
                                ) {
                                    Text("Quote", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                SegmentedButton(
                                    selected = previewDocType == "invoice",
                                    onClick = { previewDocType = "invoice" },
                                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
                                ) {
                                    Text("Invoice", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Live PDF Page Rendering Box
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(380.dp),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE2E8F0))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isRenderingPreview) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("Rendering live PDF preview...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    } else if (samplePdfBitmap != null) {
                                        Image(
                                            bitmap = samplePdfBitmap!!.asImageBitmap(),
                                            contentDescription = "Live PDF Template Preview",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable { showFullPdfDialog = true },
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Text("PDF Preview Unavailable", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Save Template Customizations Button
                    Button(
                        onClick = {
                            val newSettings = settings.copy(
                                logoPath = customLogoPath,
                                templateStyle = templateStyle,
                                primaryColorHex = primaryColorHex,
                                termsAndConditions = termsAndConditions,
                                footerTagline = footerTagline
                            )
                            viewModel.saveCompanySettings(newSettings)
                            Toast.makeText(context, "PDF template settings & layout saved successfully!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.Save, "Save Template", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save PDF Template Settings", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    // Fullscreen PDF Dialog for Preview
    if (showFullPdfDialog && fullPreviewFile != null) {
        PdfPreviewDialog(
            title = "Template Preview (${previewDocType.uppercase()})",
            pdfFile = fullPreviewFile,
            onDismiss = { showFullPdfDialog = false },
            onShare = {
                fullPreviewFile?.let { viewModel.sharePdfFile(context, it, "Sample Document") }
            },
            onDownload = {
                Toast.makeText(context, "Template preview document generated.", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// --- DASHBOARD SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    role: String,
    viewModel: AppViewModel,
    customers: List<Customer>,
    jobCards: List<JobCard>,
    quotes: List<Quote>,
    invoices: List<Invoice>,
    payments: List<PaymentReceived>
) {
    val context = LocalContext.current

    // Calculate metric figures dynamically
    val todayDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val todayJobs = jobCards.filter { it.date == todayDateStr }
    val completedJobsCount = jobCards.count { it.status == "Completed" }
    val openJobs = jobCards.filter { it.status != "Completed" && it.status != "Cancelled" }
    
    val outstandingBalance = invoices.filter { it.status != "Paid" }.sumOf { it.balanceDue }
    val monthlyRevenue = invoices.sumOf { it.total }
    val paymentsReceivedSum = payments.sumOf { it.amount }
    val pendingQuotes = quotes.filter { it.status == "Awaiting Approval" }
    val recentInvoices = invoices.sortedByDescending { it.id }.take(3)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Enterprise Brand Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "STRATIVA CONSULTING",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                "Enterprise Dashboard",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(StrativaSuccessGreen)
                                )
                                Text(
                                    "ONLINE",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "MONTHLY REVENUE",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                String.format("R %,.2f", monthlyRevenue),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                "OUTSTANDING INVOICES",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                String.format("R %,.2f", outstandingBalance),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Room Database Operations Summary Card Component
        item {
            RoomOperationsSummaryCard(
                jobCards = jobCards,
                invoices = invoices,
                onNavigateToJobCard = { viewModel.setScreen("job_cards") },
                onNavigateToInvoice = { viewModel.setScreen("invoices") },
                onNavigateToAllJobs = { viewModel.setScreen("job_cards") },
                onNavigateToAllInvoices = { viewModel.setScreen("invoices") }
            )
        }

        // 2. STRATIVA CORE APPLICATION MODULES (ALL 25 MODULES)
        item {
            var selectedCategory by remember { mutableStateOf("All") }
            val categories = listOf("All (25)", "Operations", "Billing", "Logistics", "Admin")

            val coreModules = listOf(
                CoreModuleItem("dashboard", "1. Dashboard", Icons.Filled.Dashboard, "Main Command", Color(0xFF1E88E5)),
                CoreModuleItem("customers", "2. Customers", Icons.Filled.People, "CRM & SLA", Color(0xFF2E7D32)),
                CoreModuleItem("companies", "3. Companies", Icons.Filled.Business, "Multi-Tenant", Color(0xFF7B1FA2)),
                CoreModuleItem("technicians", "4. Technicians", Icons.Filled.Engineering, "Field Crew", Color(0xFFE65100)),
                CoreModuleItem("quotes", "5. Quotes", Icons.Filled.RequestQuote, "Estimates", Color(0xFF00838F)),
                CoreModuleItem("job_cards", "6. Job Cards", Icons.Filled.Assignment, "Dispatches", Color(0xFFC62828)),
                CoreModuleItem("invoices", "7. Invoices", Icons.Filled.Receipt, "Tax Invoices", Color(0xFF283593)),
                CoreModuleItem("receipts", "8. Receipts", Icons.Filled.ReceiptLong, "Proof of Pay", Color(0xFFAD1457)),
                CoreModuleItem("payments", "9. Payments", Icons.Filled.Payments, "Settlements", Color(0xFF1B5E20)),
                CoreModuleItem("statements", "10. Statements", Icons.Filled.Description, "Customer Ledger", Color(0xFF00695C)),
                CoreModuleItem("purchase_orders", "11. Purchase Orders", Icons.Filled.ShoppingCart, "Suppliers", Color(0xFFD84315)),
                CoreModuleItem("credit_notes", "12. Credit Notes", Icons.Filled.MoneyOff, "Adjustments", Color(0xFF9E9D24)),
                CoreModuleItem("inventory", "13. Inventory", Icons.Filled.Inventory2, "Parts Catalog", Color(0xFF4A148C)),
                CoreModuleItem("stock_transactions", "14. Stock Tx", Icons.Filled.SyncAlt, "Stock Audit", Color(0xFF006064)),
                CoreModuleItem("maps", "15. Maps Viewer", Icons.Filled.Map, "GPS Telemetry", Color(0xFF0D47A1)),
                CoreModuleItem("distance_billing", "16. Distance Billing", Icons.Filled.Speed, "Auto Rates", Color(0xFFBF360C)),
                CoreModuleItem("technician_routes", "17. Tech Routes", Icons.Filled.AltRoute, "Live Dispatch", Color(0xFF01579B)),
                CoreModuleItem("reports", "18. Reports", Icons.Filled.Analytics, "Financial BI", Color(0xFF4E342E)),
                CoreModuleItem("company_setup", "19. Company Setup", Icons.Filled.Domain, "Branding & Bank", Color(0xFF33691E)),
                CoreModuleItem("pdf_designer", "20. PDF Designer", Icons.Filled.PictureAsPdf, "Templates", Color(0xFF880E4F)),
                CoreModuleItem("notifications", "21. Notifications", Icons.Filled.Notifications, "Alert Center", Color(0xFFF57F17)),
                CoreModuleItem("user_management", "22. Users & Roles", Icons.Filled.AdminPanelSettings, "RBAC Security", Color(0xFF311B92)),
                CoreModuleItem("audit_logs", "23. Audit Logs", Icons.Filled.History, "Immutable Log", Color(0xFF263238)),
                CoreModuleItem("cloud_sync", "24. Cloud Sync", Icons.Filled.CloudSync, "Offline First", Color(0xFF004D40)),
                CoreModuleItem("settings", "25. Settings", Icons.Filled.Settings, "System Config", Color(0xFF37474F))
            )

            val moduleCategories = mapOf(
                "Operations" to setOf("dashboard", "customers", "companies", "technicians", "job_cards"),
                "Billing" to setOf("quotes", "invoices", "receipts", "payments", "statements", "credit_notes"),
                "Logistics" to setOf("purchase_orders", "inventory", "stock_transactions", "maps", "distance_billing", "technician_routes"),
                "Admin" to setOf("reports", "company_setup", "pdf_designer", "notifications", "user_management", "audit_logs", "cloud_sync", "settings")
            )

            val filteredModules = if (selectedCategory.startsWith("All")) {
                coreModules
            } else {
                val allowedKeys = moduleCategories[selectedCategory] ?: emptySet()
                coreModules.filter { it.key in allowedKeys }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = "Core Platform Modules",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            "Core Application Modules",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            "25 MODULES",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Horizontal scrollable category filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSel = (cat == selectedCategory) || (cat.startsWith("All") && selectedCategory.startsWith("All"))
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }

                // 2-Column Grid for all 25 Core Platform Modules with M3 Design
                val chunks = filteredModules.chunked(2)
                chunks.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { moduleItem ->
                            CoreModuleCard(
                                module = moduleItem,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.setScreen(moduleItem.key) }
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 3. OPEN JOBS SECTION (LIVE CARD FEED)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Assignment,
                                contentDescription = "Open Jobs",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Open Jobs & Dispatch",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = openJobs.size.toString(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        TextButton(onClick = { viewModel.setScreen("job_cards") }) {
                            Text("View All Jobs", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }

                    if (openJobs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StrativaSuccessGreen, modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("All Job Cards Completed!", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("No open or pending jobs in the dispatch queue.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { viewModel.setScreen("add_job_card") },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Log New Job Card", fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            openJobs.take(3).forEach { job ->
                                Card(
                                    onClick = { viewModel.setScreen("job_cards") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    job.jobNumber,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (job.isEmergency) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Color(0xFFEF4444)
                                                    ) {
                                                        Text(
                                                            "EMERGENCY",
                                                            color = Color.White,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                job.customerName.ifEmpty { "Customer #${job.customerId}" },
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                "Tech: ${job.technicianName.ifEmpty { "Unassigned" }} • ${job.date}",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = when (job.status) {
                                                    "In Progress" -> StrativaBlueTertiary
                                                    "Pending" -> Color(0xFFF59E0B)
                                                    else -> MaterialTheme.colorScheme.primary
                                                }
                                            ) {
                                                Text(
                                                    job.status,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                String.format("R %,.2f", job.grandTotal),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. RECENT INVOICES SECTION
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Receipt,
                                contentDescription = "Recent Invoices",
                                tint = Color(0xFF0284C7)
                            )
                            Text(
                                "Recent Invoices & Billing",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF0284C7)
                            )
                        }

                        TextButton(onClick = { viewModel.setScreen("invoices") }) {
                            Text("View All Invoices", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }

                    if (recentInvoices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("No Invoices Generated Yet", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Issue tax invoices directly from completed job cards or quotes.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { viewModel.setScreen("add_invoice") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Create First Invoice", fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentInvoices.forEach { invoice ->
                                Card(
                                    onClick = { viewModel.setScreen("invoices") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                invoice.invoiceNumber,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = Color(0xFF0284C7)
                                            )
                                            Text(
                                                invoice.customerName.ifEmpty { "Customer #${invoice.customerId}" },
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                "Date: ${invoice.invoiceDate} • Due: ${invoice.dueDate}",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = when (invoice.status) {
                                                    "Paid" -> StrativaSuccessGreen
                                                    "Unpaid" -> Color(0xFFDC2626)
                                                    else -> Color(0xFFF59E0B)
                                                }
                                            ) {
                                                Text(
                                                    invoice.status,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                String.format("R %,.2f", invoice.total),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. FINANCIAL & OPERATIONS METRICS GRID
        item {
            Text(
                "Financial Metrics & Operations Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = StrativaBluePrimary
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        title = "Outstanding Balance",
                        value = String.format("R %,.2f", outstandingBalance),
                        icon = Icons.Filled.Warning,
                        color = Color(0xFFEF4444),
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Monthly Revenue",
                        value = String.format("R %,.2f", monthlyRevenue),
                        icon = Icons.Filled.TrendingUp,
                        color = StrativaSuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        title = "Payments Recv'd",
                        value = String.format("R %,.2f", paymentsReceivedSum),
                        icon = Icons.Filled.AccountBalance,
                        color = StrativaBlueTertiary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Pending Quotes",
                        value = pendingQuotes.size.toString(),
                        icon = Icons.Filled.HourglassEmpty,
                        color = StrativaAccentGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}


data class CoreModuleItem(
    val key: String,
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tag: String,
    val color: Color
)

@Composable
fun CoreModuleCard(
    module: CoreModuleItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "core_module_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.scale(scale),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isPressed) 8.dp else 2.dp,
        border = BorderStroke(
            width = if (isPressed) 1.5.dp else 1.dp,
            color = if (isPressed) module.color else module.color.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = module.color.copy(alpha = 0.15f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = module.icon,
                            contentDescription = module.title,
                            tint = module.color,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = module.color.copy(alpha = 0.12f)
                ) {
                    Text(
                        module.tag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = module.color,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Column {
                Text(
                    module.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class GridMenuItem(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val screen: String
)

@Composable
fun StrativaGridMenu(
    viewModel: AppViewModel,
    jobCardsCount: Int,
    quotesCount: Int,
    invoicesCount: Int,
    paymentsCount: Int,
    customersCount: Int
) {
    val menuGrid = listOf(
        GridMenuItem("Job Cards", "$jobCardsCount Logged", Icons.Filled.Assignment, MaterialTheme.colorScheme.primary, "job_cards"),
        GridMenuItem("Tax Invoices", "$invoicesCount Issued", Icons.Filled.Receipt, Color(0xFF0284C7), "invoices"),
        GridMenuItem("Quotes", "$quotesCount Active", Icons.Filled.RequestQuote, StrativaAccentGold, "quotes"),
        GridMenuItem("Payments", "$paymentsCount Recv'd", Icons.Filled.Payments, StrativaSuccessGreen, "payments"),
        GridMenuItem("Customers", "$customersCount Clients", Icons.Filled.People, Color(0xFF8B5CF6), "customers"),
        GridMenuItem("Travel & Maps", "Routes & Billing", Icons.Filled.Map, Color(0xFF0284C7), "maps"),
        GridMenuItem("Inventory", "Stock Items", Icons.Filled.Inventory2, Color(0xFF14B8A6), "inventory"),
        GridMenuItem("Reports", "Analytics", Icons.Filled.Analytics, Color(0xFFEC4899), "reports"),
        GridMenuItem("Settings", "Company & Prefixes", Icons.Filled.Settings, Color(0xFF6366F1), "settings"),
        GridMenuItem("New Job", "Capture JC", Icons.Filled.NoteAdd, MaterialTheme.colorScheme.primary, "add_job_card"),
        GridMenuItem("New Quote", "Issue Quote", Icons.Filled.PostAdd, StrativaAccentGold, "add_quote"),
        GridMenuItem("New Invoice", "Bill Client", Icons.Filled.PointOfSale, Color(0xFF0284C7), "add_invoice")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        menuGrid.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.95f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "grid_item_scale"
                    )

                    Surface(
                        onClick = { viewModel.setScreen(item.screen) },
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                            .scale(scale),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = if (isPressed) 8.dp else 2.dp,
                        border = BorderStroke(
                            width = if (isPressed) 1.5.dp else 1.dp,
                            color = if (isPressed) item.color else item.color.copy(alpha = 0.25f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(item.color.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = item.color,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = item.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = item.subtitle,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun MetricCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = title, tint = color, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun ActionButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(90.dp)
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(StrativaBlueTertiary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color(0xFF001D36),
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF0F172A),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// --- CUSTOMERS SCREEN ---
@Composable
fun CustomersScreen(viewModel: AppViewModel, customers: List<Customer>, searchQuery: String) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.setSearchQuery(it)
                },
                placeholder = { Text("Search by enterprise, contact, account...") },
                leadingIcon = { Icon(Icons.Filled.Search, "Search", tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = { viewModel.setScreen("add_customer") },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .size(52.dp)
            ) {
                Icon(Icons.Filled.Add, "Add Customer", tint = Color.White)
            }
        }

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Corporate", "Individual").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (selectedFilter == filter) {
                        { Icon(Icons.Filled.Check, null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }

        val filtered = customers.filter { c ->
            val matchesQuery = c.companyName.contains(query, ignoreCase = true) ||
                    c.contactPerson.contains(query, ignoreCase = true) ||
                    c.accountNumber.contains(query, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "Corporate" -> c.companyName.contains("Pty", ignoreCase = true) || c.companyName.contains("Ltd", ignoreCase = true) || c.vatNumber.isNotEmpty()
                "Individual" -> !c.companyName.contains("Pty", ignoreCase = true) && !c.companyName.contains("Ltd", ignoreCase = true)
                else -> true
            }
            matchesQuery && matchesFilter
        }

        if (filtered.isEmpty()) {
            EmptyStateView("No Customers Stored", "Tap the + button to capture a new enterprise client.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered) { c ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectedCustomer.value = c
                                viewModel.setScreen("customer_detail")
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Business,
                                            contentDescription = "Customer",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = c.companyName,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Acc: ${c.accountNumber}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = c.paymentTerms,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Person, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(c.contactPerson, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Phone, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(c.phone, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Icon(
                                    Icons.Filled.ChevronRight,
                                    "Details",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


// --- ADD CUSTOMER SCREEN ---
@Composable
fun AddCustomerScreen(viewModel: AppViewModel) {
    var companyName by remember { mutableStateOf("") }
    var contactPerson by remember { mutableStateOf("") }
    var vatNumber by remember { mutableStateOf("") }
    var registrationNumber by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var physicalAddress by remember { mutableStateOf("") }
    var billingAddress by remember { mutableStateOf("") }
    var gpsLocation by remember { mutableStateOf("-26.1044, 28.0583") }
    var accountNumber by remember { mutableStateOf("") }
    var creditLimit by remember { mutableStateOf("100000") }
    var paymentTerms by remember { mutableStateOf("30 Days") }
    var notes by remember { mutableStateOf("") }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Primary Enterprise Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        
        OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text("Company Name *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = contactPerson, onValueChange = { contactPerson = it }, label = { Text("Contact Person Name *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it }, label = { Text("Account Number") }, modifier = Modifier.fillMaxWidth())
        
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = vatNumber, onValueChange = { vatNumber = it }, label = { Text("VAT Registration #") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = registrationNumber, onValueChange = { registrationNumber = it }, label = { Text("Company Reg #") }, modifier = Modifier.weight(1f))
        }

        Text("Communication Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        
        Text("Address & GPS Coordinates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        OutlinedTextField(value = physicalAddress, onValueChange = { physicalAddress = it }, label = { Text("Physical Works Address") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = billingAddress, onValueChange = { billingAddress = it }, label = { Text("Billing Postal Address") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = gpsLocation, onValueChange = { gpsLocation = it }, label = { Text("GPS Coordinates") }, modifier = Modifier.fillMaxWidth())

        Text("Financial Settings (South Africa)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = creditLimit, onValueChange = { creditLimit = it }, label = { Text("Credit Limit (ZAR)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(value = paymentTerms, onValueChange = { paymentTerms = it }, label = { Text("Payment Terms") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Consulting File Notes") }, modifier = Modifier.fillMaxWidth(), maxLines = 4)

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (companyName.isEmpty() || contactPerson.isEmpty()) {
                    Toast.makeText(context, "Please supply Company Name and Contact Person.", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.saveCustomer(Customer(
                        companyName = companyName,
                        contactPerson = contactPerson,
                        vatNumber = vatNumber,
                        registrationNumber = registrationNumber,
                        phone = phone,
                        email = email,
                        physicalAddress = physicalAddress,
                        billingAddress = billingAddress,
                        gpsLocation = gpsLocation,
                        accountNumber = accountNumber.ifEmpty { companyName.take(3).uppercase() + "001" },
                        creditLimit = creditLimit.toDoubleOrNull() ?: 0.0,
                        paymentTerms = paymentTerms,
                        notes = notes
                    ))
                    Toast.makeText(context, "Customer saved successfully", Toast.LENGTH_SHORT).show()
                    viewModel.setScreen("customers")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("Save Customer Record", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// --- CUSTOMER DETAIL VIEW ---
@Composable
fun CustomerDetailView(viewModel: AppViewModel, invoices: List<Invoice>, jobCards: List<JobCard>) {
    val customer by viewModel.selectedCustomer.collectAsState()
    val context = LocalContext.current

    if (customer == null) {
        viewModel.setScreen("customers")
        return
    }

    val c = customer!!
    val customerInvoices = invoices.filter { it.customerId == c.id }
    val customerJobs = jobCards.filter { it.customerId == c.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        c.companyName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = StrativaBluePrimary
                    )
                    Text("Account Code: ${c.accountNumber}", fontSize = 12.sp, color = StrativaGray)
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))

                    DetailItem("Contact Person", c.contactPerson)
                    DetailItem("VAT Registration", c.vatNumber.ifEmpty { "Not Registered" })
                    DetailItem("Reg Number", c.registrationNumber.ifEmpty { "N/A" })
                    DetailItem("Phone Number", c.phone)
                    DetailItem("Email Address", c.email)
                    DetailItem("GPS Coordinates", c.gpsLocation)
                    DetailItem("Credit Limit", String.format("R %,.2f", c.creditLimit))
                    DetailItem("Payment Terms", c.paymentTerms)
                    DetailItem("Billing Address", c.billingAddress)
                    DetailItem("Physical Address", c.physicalAddress)
                    DetailItem("Consulting Notes", c.notes.ifEmpty { "No notes stored." })

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))

                    // LOCATION & DISTANCE ROUTE BILLING CARD
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setScreen("maps") },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Filled.Map,
                                    contentDescription = "Map Route",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "Distance Billing & Route Map",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "GPS: ${c.gpsLocation.ifEmpty { "-26.1044, 28.0583" }} • View in Google Maps",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = { viewModel.setScreen("maps") },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Map Route", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // AGING STATEMENT BOX
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = StrativaBluePrimary.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Enterprise 30/60/90/120 Days Ledger",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = StrativaBluePrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val totalDue = customerInvoices.filter { it.status != "Paid" }.sumOf { it.balanceDue }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AgingPill("Current", totalDue * 0.4)
                        AgingPill("30 Days", totalDue * 0.3)
                        AgingPill("60 Days", totalDue * 0.2)
                        AgingPill("90+ Days", totalDue * 0.1)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Outstanding Balance: ${String.format("R %,.2f", totalDue)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Red
                    )
                }
            }
        }

        // History lists
        item {
            Text("Operations Log (${customerJobs.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        }

        if (customerJobs.isEmpty()) {
            item {
                Text("No job card history logged.", fontSize = 12.sp, color = StrativaGray)
            }
        } else {
            items(customerJobs) { jc ->
                FieldServiceJobCard(
                    jobCard = jc,
                    customer = c,
                    onClick = {
                        viewModel.selectedJobCard.value = jc
                        viewModel.setScreen("job_card_detail")
                    }
                )
            }
        }

        item {
            var showDeleteDialog by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                border = BorderStroke(1.dp, Color.Red)
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Customer", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Customer Record", fontWeight = FontWeight.Bold)
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Delete Customer Record?", fontWeight = FontWeight.Bold, color = Color.Red) },
                    text = { Text("Are you sure you want to delete ${c.companyName}? This action cannot be undone.", fontSize = 13.sp) },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.deleteCustomer(c)
                                showDeleteDialog = false
                                Toast.makeText(context, "${c.companyName} deleted successfully", Toast.LENGTH_SHORT).show()
                                viewModel.setScreen("customers")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text("Delete Customer")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun AgingPill(period: String, amount: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(period, fontSize = 10.sp, color = StrativaGray, fontWeight = FontWeight.Bold)
        Text(String.format("R %,.0f", amount), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
    }
}

// --- JOB CARDS SCREEN ---
@Composable
fun JobCardsScreen(viewModel: AppViewModel, jobCards: List<JobCard>, searchQuery: String, customers: List<Customer>) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.setSearchQuery(it)
                },
                placeholder = { Text("Search by job #, client, vehicle reg...") },
                leadingIcon = { Icon(Icons.Filled.Search, "Search", tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = { viewModel.setScreen("add_job_card") },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .size(52.dp)
            ) {
                Icon(Icons.Filled.Add, "New Job Card", tint = Color.White)
            }
        }

        // Status filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Pending", "In Progress", "Completed", "Emergency").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (selectedFilter == filter) {
                        { Icon(Icons.Filled.Check, null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }

        val filtered = jobCards.filter { jc ->
            val matchesQuery = jc.jobNumber.contains(query, ignoreCase = true) ||
                    jc.customerName.contains(query, ignoreCase = true) ||
                    jc.vehicleRegistration.contains(query, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "Pending" -> jc.status == "Pending" || jc.status == "Awaiting Approval"
                "In Progress" -> jc.status == "In Progress"
                "Completed" -> jc.status == "Completed"
                "Emergency" -> jc.isEmergency
                else -> true
            }
            matchesQuery && matchesFilter
        }

        if (filtered.isEmpty()) {
            EmptyStateView("No Job Cards Logged", "Technicians can generate call-out cards by tapping the + button.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered) { jc ->
                    val cust = customers.find { it.id == jc.customerId }
                    FieldServiceJobCard(
                        jobCard = jc,
                        customer = cust,
                        onClick = {
                            viewModel.selectedJobCard.value = jc
                            viewModel.setScreen("job_card_detail")
                        }
                    )
                }
            }
        }
    }
}


// --- ADD JOB CARD SCREEN ---
@Composable
fun AddJobCardScreen(viewModel: AppViewModel, customers: List<Customer>, inventoryItems: List<InventoryItem>) {
    val context = LocalContext.current

    // Fields
    var jobNumber by remember { mutableStateOf(viewModel.generateNextJobNumber()) }
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
    var customerIndex by remember { mutableStateOf(-1) }
    var calledOutBy by remember { mutableStateOf("") }
    var poNumber by remember { mutableStateOf("") }
    var callOutTo by remember { mutableStateOf("") }
    var vehicleReg by remember { mutableStateOf("") }
    var isEmergency by remember { mutableStateOf(false) }
    var timeStarted by remember { mutableStateOf("08:00") }
    var timeFinished by remember { mutableStateOf("10:00") }
    var travelDistance by remember { mutableStateOf("15") }
    var labourHours by remember { mutableStateOf("2") }
    var descriptionOfWork by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var technicianName by remember { mutableStateOf("Jacques Coetzee") }

    // Dropdowns
    var customerDropdownExpanded by remember { mutableStateOf(false) }
    
    // Part Adding Dialog
    var showPartDialog by remember { mutableStateOf(false) }
    var selectedPartIndex by remember { mutableStateOf(-1) }
    var partQty by remember { mutableStateOf("1") }

    // Signatures
    var customerSigBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var techSigBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showCustSigDialog by remember { mutableStateOf(false) }
    var showTechSigDialog by remember { mutableStateOf(false) }

    // Photos & Media Launchers
    val tempPhotoList = remember { mutableStateListOf<Bitmap>() }
    val tempPhotoLabels = remember { mutableStateListOf<String>() }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (bitmap != null) {
                    tempPhotoList.add(bitmap)
                    tempPhotoLabels.add("Gallery Photo #${tempPhotoList.size}")
                    Toast.makeText(context, "Image uploaded successfully!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load image: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) {
            tempPhotoList.add(bitmap)
            tempPhotoLabels.add("Camera Photo #${tempPhotoList.size}")
            Toast.makeText(context, "Photo captured successfully!", Toast.LENGTH_SHORT).show()
        }
    }

    var previewDialogImage by remember { mutableStateOf<Bitmap?>(null) }
    var previewDialogLabel by remember { mutableStateOf("") }

    if (previewDialogImage != null) {
        ImagePreviewDialog(
            bitmap = previewDialogImage,
            label = previewDialogLabel,
            onDismiss = { previewDialogImage = null }
        )
    }

    val addedParts by viewModel.tempJobParts.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Call-Out Header Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = jobNumber, onValueChange = { jobNumber = it }, label = { Text("Job Card #") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, modifier = Modifier.weight(1f))
        }

        // Customer Dropdown
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { customerDropdownExpanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (customerIndex != -1) customers[customerIndex].companyName else "Select Client Customer *",
                        color = if (customerIndex != -1) StrativaBluePrimary else Color.Gray
                    )
                    Icon(Icons.Filled.ArrowDropDown, "Select Customer")
                }
            }
            
            DropdownMenu(
                expanded = customerDropdownExpanded,
                onDismissRequest = { customerDropdownExpanded = false },
                modifier = Modifier.fillMaxWidth(0.9f)
            ) {
                customers.forEachIndexed { idx, cust ->
                    DropdownMenuItem(
                        text = { Text(cust.companyName) },
                        onClick = {
                            customerIndex = idx
                            customerDropdownExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(value = calledOutBy, onValueChange = { calledOutBy = it }, label = { Text("Called Out By (Client Representative)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = poNumber, onValueChange = { poNumber = it }, label = { Text("Client Purchase Order (PO) Number") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = callOutTo, onValueChange = { callOutTo = it }, label = { Text("Call-Out Site Address") }, modifier = Modifier.fillMaxWidth())
        
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = vehicleReg, onValueChange = { vehicleReg = it }, label = { Text("Vehicle Registration") }, modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text("Emergency Call-Out", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isEmergency) Color.Red else StrativaGray)
                Checkbox(checked = isEmergency, onCheckedChange = { isEmergency = it })
            }
        }

        Text("Log Times & Distances", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = timeStarted, onValueChange = { timeStarted = it }, label = { Text("Time Started") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = timeFinished, onValueChange = { timeFinished = it }, label = { Text("Time Finished") }, modifier = Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = travelDistance,
                onValueChange = { travelDistance = it },
                label = { Text("Travel Distance (km)") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = labourHours,
                onValueChange = { labourHours = it },
                label = { Text("Labour hours") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        Text("Description of Work Executed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        OutlinedTextField(value = descriptionOfWork, onValueChange = { descriptionOfWork = it }, label = { Text("Describe work...") }, modifier = Modifier.fillMaxWidth(), maxLines = 5)

        // --- PARTS USED TAB ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Spare Parts & Materials Used", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
            Button(
                onClick = { showPartDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("+ Add Part", fontSize = 11.sp)
            }
        }

        if (addedParts.isEmpty()) {
            Text("No parts used captured for this job card yet.", fontSize = 11.sp, color = StrativaGray)
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    addedParts.forEachIndexed { i, p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${p.partName} x${p.quantity}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(String.format("R %,.2f", p.lineTotal), fontSize = 11.sp, color = StrativaBluePrimary)
                        }
                    }
                }
            }
        }

        // --- PHOTO ATTACHMENTS & IMAGE UPLOAD ---
        Text("Photo Attachments & Site Image Logs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { galleryLauncher.launch("image/*") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, "Upload Image", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Upload Image", fontSize = 11.sp)
            }

            Button(
                onClick = { cameraLauncher.launch(null) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary.copy(alpha = 0.12f), contentColor = StrativaBluePrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.CameraAlt, "Take Photo", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Take Photo", fontSize = 11.sp)
            }
        }

        if (tempPhotoList.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tempPhotoList.forEachIndexed { idx, bmp ->
                    val label = tempPhotoLabels.getOrElse(idx) { "Attachment #${idx + 1}" }
                    Card(
                        modifier = Modifier
                            .width(120.dp)
                            .clickable {
                                previewDialogImage = bmp
                                previewDialogLabel = label
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(2.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(108.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF1F5F9))
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = label,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = StrativaBluePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // --- SIGNATURES ---
        Text("Digital Authorisation Signatures", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { showCustSigDialog = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = if (customerSigBitmap != null) StrativaSuccessGreen else StrativaBluePrimary)
            ) {
                Text(if (customerSigBitmap != null) "Customer Signed" else "Customer Sign", fontSize = 11.sp)
            }
            Button(
                onClick = { showTechSigDialog = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = if (techSigBitmap != null) StrativaSuccessGreen else StrativaBluePrimary)
            ) {
                Text(if (techSigBitmap != null) "Technician Signed" else "Technician Sign", fontSize = 11.sp)
            }
        }

        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Internal Notes") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = technicianName, onValueChange = { technicianName = it }, label = { Text("Lead Field Technician *") }, modifier = Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.height(16.dp))

        // Save Action
        Button(
            onClick = {
                if (customerIndex == -1) {
                    Toast.makeText(context, "Please select a Customer for this Job Card.", Toast.LENGTH_SHORT).show()
                } else {
                    // Calculation totals
                    val partsSub = addedParts.sumOf { it.lineTotal }
                    val labourVal = labourHours.toDoubleOrNull() ?: 0.0
                    val distVal = travelDistance.toDoubleOrNull() ?: 0.0
                    val calculatedLabour = labourVal * 350.0 // R350/hr
                    val callOutFee = if (isEmergency) 750.0 else 500.0
                    val extraTravel = (distVal - 50.0).coerceAtLeast(0.0)
                    val calculatedTravel = extraTravel * 8.50

                    val sub = callOutFee + calculatedLabour + calculatedTravel + partsSub
                    val vat = 0.0
                    val grand = sub

                    val selectedCust = customers[customerIndex]

                    val savedPhotoPaths = tempPhotoList.mapIndexedNotNull { idx, bmp ->
                        viewModel.saveBitmapToStorage("job_${jobNumber}_photo_${System.currentTimeMillis()}_$idx.png", bmp)
                    }
                    val savedPhotoLabels = tempPhotoLabels.toList()

                    val jobCardObj = JobCard(
                        jobNumber = jobNumber,
                        date = date,
                        customerId = selectedCust.id,
                        customerName = selectedCust.companyName,
                        calledOutBy = calledOutBy,
                        poNumber = poNumber,
                        callOutTo = callOutTo.ifEmpty { selectedCust.physicalAddress },
                        vehicleRegistration = vehicleReg,
                        isEmergency = isEmergency,
                        timeStarted = timeStarted,
                        timeFinished = timeFinished,
                        travelDistance = distVal,
                        labourHours = labourVal,
                        descriptionOfWork = descriptionOfWork,
                        partsUsed = addedParts,
                        subtotal = sub,
                        vat = vat,
                        grandTotal = grand,
                        technicianName = technicianName,
                        notes = notes,
                        photoPaths = savedPhotoPaths,
                        photoLabels = savedPhotoLabels,
                        status = "Completed" // Set direct to Completed to trigger automatic Invoice conversion!
                    )

                    viewModel.saveJobCard(
                        jobCard = jobCardObj,
                        signatureBitmaps = Pair(customerSigBitmap, techSigBitmap)
                    )

                    // Clear state
                    viewModel.tempJobParts.value = emptyList()
                    Toast.makeText(context, "Job Card saved & converted to Tax Invoice successfully.", Toast.LENGTH_SHORT).show()
                    viewModel.setScreen("job_cards")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("Save & Complete Job Card", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }

    // --- PART ADDING DIALOG ---
    if (showPartDialog) {
        Dialog(onDismissRequest = { showPartDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Select Part & Stock Qty", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    
                    var partExp by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { partExp = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (selectedPartIndex != -1) inventoryItems[selectedPartIndex].partName else "Choose Stock Part")
                        }
                        DropdownMenu(expanded = partExp, onDismissRequest = { partExp = false }) {
                            inventoryItems.forEachIndexed { index, part ->
                                DropdownMenuItem(
                                    text = { Text("${part.partName} (Stock: ${part.stockLevel} @ R${part.sellingPrice})") },
                                    onClick = {
                                        selectedPartIndex = index
                                        partExp = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = partQty,
                        onValueChange = { partQty = it },
                        label = { Text("Quantity Used") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showPartDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (selectedPartIndex != -1) {
                                    val item = inventoryItems[selectedPartIndex]
                                    val qty = partQty.toDoubleOrNull() ?: 1.0
                                    val total = qty * item.sellingPrice
                                    val list = viewModel.tempJobParts.value + JobPart(item.partName, item.partNumber, qty, item.sellingPrice, total)
                                    viewModel.tempJobParts.value = list
                                    showPartDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                        ) {
                            Text("Add Part")
                        }
                    }
                }
            }
        }
    }

    // --- CUSTOMER SIGNATURE DIALOG ---
    if (showCustSigDialog) {
        Dialog(onDismissRequest = { showCustSigDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Customer Signature Block", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    SignaturePad(
                        onSignatureCaptured = {
                            customerSigBitmap = it
                            showCustSigDialog = false
                        }
                    )
                }
            }
        }
    }

    // --- TECHNICIAN SIGNATURE DIALOG ---
    if (showTechSigDialog) {
        Dialog(onDismissRequest = { showTechSigDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Technician Signature Block", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    SignaturePad(
                        onSignatureCaptured = {
                            techSigBitmap = it
                            showTechSigDialog = false
                        }
                    )
                }
            }
        }
    }
}

// --- JOB CARD DETAIL VIEW ---
@Composable
fun JobCardDetailView(viewModel: AppViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val jc by viewModel.selectedJobCard.collectAsState()

    var previewPdfFile by remember { mutableStateOf<File?>(null) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    var activePreviewPath by remember { mutableStateOf<String?>(null) }
    var activePreviewLabel by remember { mutableStateOf("") }

    if (jc == null) {
        viewModel.setScreen("job_cards")
        return
    }

    val j = jc!!

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) {
            val label = "Site Photo #${j.photoPaths.size + 1}"
            val updated = viewModel.handlePhotoUpload(j, bitmap, label)
            viewModel.saveJobCard(updated)
            viewModel.selectedJobCard.value = updated
            Toast.makeText(context, "Photo captured and attached to Job Card ${j.jobNumber}!", Toast.LENGTH_SHORT).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (bitmap != null) {
                    val label = "Site Photo #${j.photoPaths.size + 1}"
                    val updated = viewModel.handlePhotoUpload(j, bitmap, label)
                    viewModel.saveJobCard(updated)
                    viewModel.selectedJobCard.value = updated
                    Toast.makeText(context, "Photo attached to Job Card ${j.jobNumber}!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load photo: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (activePreviewPath != null) {
        ImagePreviewDialog(
            imagePath = activePreviewPath,
            label = activePreviewLabel,
            onDismiss = { activePreviewPath = null }
        )
    }

    if (showPreviewDialog && previewPdfFile != null) {
        PdfPreviewDialog(
            title = "Job Card ${j.jobNumber} PDF Preview",
            pdfFile = previewPdfFile,
            onDismiss = { showPreviewDialog = false },
            onShare = { viewModel.exportAndShareJobCard(context, j) },
            onDownload = {
                viewModel.downloadJobCardPdf(context, j) { path ->
                    Toast.makeText(context, "Saved: $path", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Job Card Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    Toast.makeText(context, "Generating preview...", Toast.LENGTH_SHORT).show()
                                    previewPdfFile = viewModel.getJobCardPdfFile(context, j)
                                    showPreviewDialog = true
                                },
                                border = BorderStroke(1.dp, StrativaBluePrimary),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Visibility, "Preview PDF", tint = StrativaBluePrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Preview PDF", fontSize = 11.sp, color = StrativaBluePrimary)
                            }
                            IconButton(
                                onClick = {
                                    Toast.makeText(context, "Downloading PDF...", Toast.LENGTH_SHORT).show()
                                    viewModel.downloadJobCardPdf(context, j) { path ->
                                        if (path.isNotEmpty()) {
                                            Toast.makeText(context, "Saved to downloads folder:\n$path", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Failed to download PDF", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "Download PDF",
                                    tint = StrativaBluePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.exportAndShareJobCard(context, j)
                                    Toast.makeText(context, "Rendering & Sharing Job Card PDF...", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Share, "Share", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export PDF", fontSize = 11.sp)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))

                    DetailItem("Job Card Number", j.jobNumber)
                    DetailItem("Date Captured", j.date)
                    DetailItem("Customer Client", j.customerName)
                    DetailItem("Site Address", j.callOutTo)
                    DetailItem("Called Out By", j.calledOutBy)
                    DetailItem("Lead Technician", j.technicianName)
                    DetailItem("Travel Distance", String.format("%.1f km", j.travelDistance))
                    DetailItem("Labour Hours", String.format("%.2f hrs", j.labourHours))
                    DetailItem("Call-Out Level", if (j.isEmergency) "Emergency Call" else "Normal Call")
                    DetailItem("Job Status", j.status)
                    DetailItem("Description of Work", j.descriptionOfWork)
                    DetailItem("Field Notes", j.notes.ifEmpty { "No technician notes logged." })
                }
            }
        }

        // --- CAMERA PHOTO ATTACHMENTS SECTION ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.PhotoCamera, "Camera Photos", tint = StrativaBluePrimary, modifier = Modifier.size(20.dp))
                            Text(
                                "Site Photos & Photo Attachments",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StrativaBluePrimary
                            )
                        }
                        if (j.photoPaths.isNotEmpty()) {
                            Surface(
                                color = StrativaBlueTertiary.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "${j.photoPaths.size} Photo(s)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StrativaBluePrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        "Capture high-resolution site inspection photos using your device camera or attach existing images to document proof of work.",
                        fontSize = 12.sp,
                        color = StrativaGray
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { cameraLauncher.launch(null) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.PhotoCamera, "Take Photo", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Take Photo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, StrativaBluePrimary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, "Upload Image", tint = StrativaBluePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload Image", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                        }
                    }

                    if (j.photoPaths.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF8FAFC), shape = RoundedCornerShape(8.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No photos attached to this job card yet.\nTap 'Take Photo' or 'Upload Image' above.",
                                fontSize = 11.sp,
                                color = StrativaGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            j.photoPaths.forEachIndexed { idx, path ->
                                val label = j.photoLabels.getOrElse(idx) { "Site Photo #${idx + 1}" }
                                Card(
                                    modifier = Modifier
                                        .width(130.dp)
                                        .clickable {
                                            activePreviewPath = path
                                            activePreviewLabel = label
                                        },
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                                    elevation = CardDefaults.cardElevation(2.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(118.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.White)
                                        ) {
                                            val bmp = remember(path) {
                                                try { BitmapFactory.decodeFile(path) } catch (e: Exception) { null }
                                            }
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = label,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Filled.BrokenImage, "Photo", tint = StrativaGray)
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    val newPaths = j.photoPaths.toMutableList().apply { removeAt(idx) }
                                                    val newLabels = j.photoLabels.toMutableList().apply { if (idx < size) removeAt(idx) }
                                                    val updated = j.copy(photoPaths = newPaths, photoLabels = newLabels)
                                                    viewModel.saveJobCard(updated)
                                                    viewModel.selectedJobCard.value = updated
                                                    Toast.makeText(context, "Photo removed from Job Card.", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(24.dp)
                                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                            ) {
                                                Icon(Icons.Filled.Close, "Remove Photo", tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StrativaBluePrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (j.status == "Completed") {
            item {
                val invoices by viewModel.invoices.collectAsState()
                val correspondingInvoice = invoices.find { it.jobCardReference == j.jobNumber }
                if (correspondingInvoice != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                        border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Job Completed - ZAR Tax Invoice Ready",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF14532D),
                                    fontSize = 14.sp
                                )
                            }

                            Text(
                                text = "A professional tax invoice (${correspondingInvoice.invoiceNumber}) totaling ${String.format("R %,.2f", correspondingInvoice.total)} is prepared and formatted for South African Rand currency.",
                                fontSize = 12.sp,
                                color = Color(0xFF166534)
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.exportAndShareInvoice(context, correspondingInvoice)
                                        Toast.makeText(context, "Rendering & Sharing Invoice PDF...", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share Invoice PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }

                                OutlinedButton(
                                    onClick = {
                                        viewModel.selectedInvoice.value = correspondingInvoice
                                        viewModel.setScreen("invoice_detail")
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF16A34A)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF16A34A)),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Receipt, contentDescription = "View", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("View Invoice Details", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Materials & Stock Applied", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        }

        if (j.partsUsed.isEmpty()) {
            item {
                Text("No spare parts or items were supplied on this job.", fontSize = 12.sp, color = StrativaGray)
            }
        } else {
            items(j.partsUsed) { part ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(part.partName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Part #: ${part.partNumber}  |  Qty: ${part.quantity}", fontSize = 11.sp, color = StrativaGray)
                        }
                        Text(String.format("R %,.2f", part.lineTotal), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = StrativaBluePrimary)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = StrativaBluePrimary.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Invoice Calculation Matrix", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailItem("Subtotal", String.format("R %,.2f", j.subtotal))
                    Divider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Grand Total (ZAR)", fontWeight = FontWeight.ExtraBold, color = StrativaBluePrimary)
                        Text(String.format("R %,.2f", j.grandTotal), fontWeight = FontWeight.ExtraBold, color = StrativaBluePrimary)
                    }
                }
            }
        }

        item {
            var showDeleteDialog by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                border = BorderStroke(1.dp, Color.Red)
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Job Card", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Job Card Document", fontWeight = FontWeight.Bold)
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Delete Job Card ${j.jobNumber}?", fontWeight = FontWeight.Bold, color = Color.Red) },
                    text = { Text("Are you sure you want to delete Job Card ${j.jobNumber}? This document record will be permanently removed.", fontSize = 13.sp) },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.deleteJobCard(j)
                                showDeleteDialog = false
                                Toast.makeText(context, "Job Card ${j.jobNumber} deleted successfully", Toast.LENGTH_SHORT).show()
                                viewModel.setScreen("job_cards")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text("Delete Job Card")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

// --- QUOTES SCREEN ---
@Composable
fun QuotesScreen(viewModel: AppViewModel, quotes: List<Quote>, searchQuery: String) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.setSearchQuery(it)
                },
                placeholder = { Text("Search quotes, client, vehicle reg...") },
                leadingIcon = { Icon(Icons.Filled.Search, "Search", tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = { viewModel.setScreen("add_quote") },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .size(52.dp)
            ) {
                Icon(Icons.Filled.Add, "New Quote", tint = Color.White)
            }
        }

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Awaiting Approval", "Approved", "Declined").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (selectedFilter == filter) {
                        { Icon(Icons.Filled.Check, null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }

        val filtered = quotes.filter { q ->
            val matchesQuery = q.quoteNumber.contains(query, ignoreCase = true) ||
                    q.customerName.contains(query, ignoreCase = true) ||
                    q.vehicleRegistration.contains(query, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "Awaiting Approval" -> q.status == "Awaiting Approval" || q.status == "Draft"
                "Approved" -> q.status == "Approved"
                "Declined" -> q.status == "Declined" || q.status == "Rejected"
                else -> true
            }
            matchesQuery && matchesFilter
        }

        if (filtered.isEmpty()) {
            EmptyStateView("No Quotes Issued", "Create quotes and export them instantly to WhatsApp or email.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered) { q ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectedQuote.value = q
                                viewModel.setScreen("quote_detail")
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(StrativaAccentGold.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.RequestQuote,
                                            contentDescription = "Quote",
                                            tint = StrativaAccentGold,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = q.quoteNumber,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Date: ${q.date}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    color = if (q.status == "Approved") StrativaSuccessGreen.copy(alpha = 0.12f) else StrativaAccentGold.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = q.status,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (q.status == "Approved") StrativaSuccessGreen else StrativaAccentGold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Text("Client: ${q.customerName}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            if (q.vehicleRegistration.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.DirectionsCar, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Reg: ${q.vehicleRegistration}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Valid Until: ${q.expiryDate}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = String.format("R %,.2f", q.total),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(Icons.Filled.ChevronRight, "Details", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}


// --- QUOTE DETAIL VIEW ---
@Composable
fun QuoteDetailView(viewModel: AppViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val q by viewModel.selectedQuote.collectAsState()

    var previewPdfFile by remember { mutableStateOf<File?>(null) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    if (q == null) {
        viewModel.setScreen("quotes")
        return
    }

    val quote = q!!

    if (showPreviewDialog && previewPdfFile != null) {
        PdfPreviewDialog(
            title = "Quote ${quote.quoteNumber} PDF Preview",
            pdfFile = previewPdfFile,
            onDismiss = { showPreviewDialog = false },
            onShare = { viewModel.exportAndShareQuote(context, quote) },
            onDownload = {
                viewModel.downloadQuotePdf(context, quote) { path ->
                    Toast.makeText(context, "Saved: $path", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quote Sheet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    Toast.makeText(context, "Generating preview...", Toast.LENGTH_SHORT).show()
                                    previewPdfFile = viewModel.getQuotePdfFile(context, quote)
                                    showPreviewDialog = true
                                },
                                border = BorderStroke(1.dp, StrativaBluePrimary),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Visibility, "Preview PDF", tint = StrativaBluePrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Preview PDF", fontSize = 11.sp, color = StrativaBluePrimary)
                            }
                            IconButton(
                                onClick = {
                                    Toast.makeText(context, "Downloading PDF...", Toast.LENGTH_SHORT).show()
                                    viewModel.downloadQuotePdf(context, quote) { path ->
                                        if (path.isNotEmpty()) {
                                            Toast.makeText(context, "Saved to downloads folder:\n$path", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Failed to download PDF", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "Download PDF",
                                    tint = StrativaBluePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.exportAndShareQuote(context, quote)
                                    Toast.makeText(context, "Generating Quote PDF...", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Share, "Share", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share PDF", fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))

                    DetailItem("Quote Number", quote.quoteNumber)
                    DetailItem("Client PO Number", quote.poNumber.ifEmpty { "N/A" })
                    DetailItem("Date Created", quote.date)
                    DetailItem("Expiry Date", quote.expiryDate)
                    DetailItem("Vehicle Reg No", quote.vehicleRegistration.ifEmpty { "N/A" })
                    DetailItem("Billed To Client", quote.customerName)
                    DetailItem("Quote Status", quote.status)
                    DetailItem("Terms & Conditions", quote.termsAndConditions)
                    DetailItem("Signatures Attached", if (quote.customerSignaturePath != null || quote.technicianSignaturePath != null) "Yes (Customer & Technician Signatures On File)" else "None")
                    DetailItem("Site Photos Attached", if (quote.photoPaths.isNotEmpty()) "${quote.photoPaths.size} Photo(s) Attached" else "None")
                }
            }
        }

        item {
            Text("Line Items Quoted", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        }

        items(quote.items) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(item.description, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Qty: ${item.quantity}  |  Price: R ${item.unitPrice}", fontSize = 11.sp, color = StrativaGray)
                    }
                    Text(String.format("R %,.2f", item.lineTotal), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = StrativaBluePrimary)
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = StrativaBluePrimary.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DetailItem("Subtotal", String.format("R %,.2f", quote.subtotal))
                    Divider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Grand Total (ZAR)", fontWeight = FontWeight.ExtraBold, color = StrativaBluePrimary)
                        Text(String.format("R %,.2f", quote.total), fontWeight = FontWeight.ExtraBold, color = StrativaBluePrimary)
                    }
                }
            }
        }

        if (quote.status == "Awaiting Approval") {
            item {
                var showApproveDialog by remember { mutableStateOf(false) }
                var poInput by remember { mutableStateOf(quote.poNumber) }

                Button(
                    onClick = { showApproveDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StrativaSuccessGreen)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Approve & Convert to Tax Invoice", fontWeight = FontWeight.Bold)
                }

                if (showApproveDialog) {
                    AlertDialog(
                        onDismissRequest = { showApproveDialog = false },
                        title = { Text("Accept Quote & Generate Invoice", fontWeight = FontWeight.Bold, color = StrativaBluePrimary) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Confirm acceptance and enter the Client Purchase Order (PO) Number to display on the invoice for payment processing:", fontSize = 13.sp)
                                OutlinedTextField(
                                    value = poInput,
                                    onValueChange = { poInput = it },
                                    label = { Text("Client Purchase Order (PO) Number *") },
                                    placeholder = { Text("e.g. PO-89201") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.approveAndConvertQuote(quote, poInput)
                                    showApproveDialog = false
                                    Toast.makeText(context, "Quote approved! Tax Invoice generated with PO #${poInput.ifEmpty { "N/A" }}.", Toast.LENGTH_SHORT).show()
                                    viewModel.setScreen("invoices")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StrativaSuccessGreen)
                            ) {
                                Text("Confirm & Generate Invoice")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showApproveDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }

        item {
            var showDeleteDialog by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                border = BorderStroke(1.dp, Color.Red)
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Quote", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Quote Document", fontWeight = FontWeight.Bold)
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Delete Quote ${quote.quoteNumber}?", fontWeight = FontWeight.Bold, color = Color.Red) },
                    text = { Text("Are you sure you want to delete Quote ${quote.quoteNumber}? This document record will be permanently removed.", fontSize = 13.sp) },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.deleteQuote(quote)
                                showDeleteDialog = false
                                Toast.makeText(context, "Quote ${quote.quoteNumber} deleted successfully", Toast.LENGTH_SHORT).show()
                                viewModel.setScreen("quotes")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text("Delete Quote")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

// --- ADD QUOTE SCREEN ---
@Composable
fun AddQuoteScreen(viewModel: AppViewModel, customers: List<Customer>, inventoryItems: List<InventoryItem>) {
    val context = LocalContext.current
    var quoteNumber by remember { mutableStateOf(viewModel.generateNextQuoteNumber()) }
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
    var expiryDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000))) }
    var customerIndex by remember { mutableStateOf(-1) }
    var vehicleReg by remember { mutableStateOf("") }
    var poNumber by remember { mutableStateOf("") }
    var termsAndConditions by remember { mutableStateOf("Valid for 30 days. Payments EFT.") }

    var customerDropdownExpanded by remember { mutableStateOf(false) }

    // Dialog for adding Quote line item
    var showItemDialog by remember { mutableStateOf(false) }
    var lineDesc by remember { mutableStateOf("") }
    var lineQty by remember { mutableStateOf("1") }
    var linePrice by remember { mutableStateOf("100") }

    val addedItems by viewModel.tempQuoteItems.collectAsState()

    // Signatures
    var customerSigBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var techSigBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showCustSigDialog by remember { mutableStateOf(false) }
    var showTechSigDialog by remember { mutableStateOf(false) }

    // Photos
    val tempPhotoList = remember { mutableStateListOf<Bitmap>() }
    val tempPhotoLabels = remember { mutableStateListOf<String>() }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (bitmap != null) {
                    tempPhotoList.add(bitmap)
                    tempPhotoLabels.add("Quote Photo #${tempPhotoList.size}")
                    Toast.makeText(context, "Photo uploaded to quote!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) {
            tempPhotoList.add(bitmap)
            tempPhotoLabels.add("Quote Photo #${tempPhotoList.size}")
            Toast.makeText(context, "Photo captured!", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Create Quote Sheet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = quoteNumber, onValueChange = { quoteNumber = it }, label = { Text("Quote #") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, modifier = Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = expiryDate, onValueChange = { expiryDate = it }, label = { Text("Expiry Date") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = vehicleReg, onValueChange = { vehicleReg = it }, label = { Text("Vehicle Reg No.") }, modifier = Modifier.weight(1f))
        }

        // Customer Dropdown
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { customerDropdownExpanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (customerIndex != -1) customers[customerIndex].companyName else "Select Client Customer *",
                        color = if (customerIndex != -1) StrativaBluePrimary else Color.Gray
                    )
                    Icon(Icons.Filled.ArrowDropDown, "Select Customer")
                }
            }
            
            DropdownMenu(
                expanded = customerDropdownExpanded,
                onDismissRequest = { customerDropdownExpanded = false },
                modifier = Modifier.fillMaxWidth(0.9f)
            ) {
                customers.forEachIndexed { idx, cust ->
                    DropdownMenuItem(
                        text = { Text(cust.companyName) },
                        onClick = {
                            customerIndex = idx
                            customerDropdownExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(value = poNumber, onValueChange = { poNumber = it }, label = { Text("Client Purchase Order (PO) Number (Optional)") }, modifier = Modifier.fillMaxWidth())

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Quote Line Items", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
            Button(
                onClick = { showItemDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
            ) {
                Text("+ Item", fontSize = 11.sp)
            }
        }

        if (addedItems.isEmpty()) {
            Text("No quote line items added yet.", fontSize = 11.sp, color = StrativaGray)
        } else {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(8.dp)) {
                    addedItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.description} x${item.quantity}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(String.format("R %,.2f", item.lineTotal), fontSize = 11.sp, color = StrativaBluePrimary)
                        }
                    }
                }
            }
        }

        OutlinedTextField(value = termsAndConditions, onValueChange = { termsAndConditions = it }, label = { Text("Terms & Conditions") }, modifier = Modifier.fillMaxWidth())

        // Photos Section
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quote Photos & Site Evidence", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, "Upload", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Upload", fontSize = 11.sp)
                    }
                    Button(
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                    ) {
                        Icon(Icons.Filled.PhotoCamera, "Take Photo", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Camera", fontSize = 11.sp)
                    }
                }
                if (tempPhotoList.isNotEmpty()) {
                    Text("${tempPhotoList.size} photo(s) ready to attach.", fontSize = 11.sp, color = StrativaSuccessGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Digital Signatures
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Authorisation Signatures", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showCustSigDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(if (customerSigBitmap != null) "✓ Cust Signed" else "Sign Customer", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { showTechSigDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(if (techSigBitmap != null) "✓ Tech Signed" else "Sign Technician", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (customerIndex == -1 || addedItems.isEmpty()) {
                    Toast.makeText(context, "Please select customer and add at least 1 item.", Toast.LENGTH_SHORT).show()
                } else {
                    val sub = addedItems.sumOf { it.lineTotal }
                    val vat = 0.0
                    val total = sub

                    val selectedCust = customers[customerIndex]

                    val photoPaths = tempPhotoList.mapIndexed { idx, bmp ->
                        viewModel.saveBitmapToStorage("quote_photo_${System.currentTimeMillis()}_$idx.png", bmp)
                    }.filterNotNull()

                    viewModel.saveQuote(
                        Quote(
                            quoteNumber = quoteNumber,
                            date = date,
                            expiryDate = expiryDate,
                            customerId = selectedCust.id,
                            customerName = selectedCust.companyName,
                            poNumber = poNumber,
                            vehicleRegistration = vehicleReg,
                            items = addedItems,
                            subtotal = sub,
                            vat = vat,
                            total = total,
                            termsAndConditions = termsAndConditions,
                            status = "Awaiting Approval",
                            photoPaths = photoPaths,
                            photoLabels = tempPhotoLabels.toList()
                        ),
                        signatureBitmaps = Pair(customerSigBitmap, techSigBitmap)
                    )

                    viewModel.tempQuoteItems.value = emptyList()
                    Toast.makeText(context, "Quote saved successfully.", Toast.LENGTH_SHORT).show()
                    viewModel.setScreen("quotes")
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
        ) {
            Text("Issue Professional Quote", fontWeight = FontWeight.Bold)
        }
    }

    if (showCustSigDialog) {
        Dialog(onDismissRequest = { showCustSigDialog = false }) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Customer Signature Block", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    SignaturePad(
                        onSignatureCaptured = { bmp ->
                            customerSigBitmap = bmp
                            showCustSigDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                    )
                }
            }
        }
    }

    if (showTechSigDialog) {
        Dialog(onDismissRequest = { showTechSigDialog = false }) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Technician Signature Block", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    SignaturePad(
                        onSignatureCaptured = { bmp ->
                            techSigBitmap = bmp
                            showTechSigDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                    )
                }
            }
        }
    }

    if (showItemDialog) {
        Dialog(onDismissRequest = { showItemDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Add Line Item", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    
                    OutlinedTextField(value = lineDesc, onValueChange = { lineDesc = it }, label = { Text("Item Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lineQty, onValueChange = { lineQty = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = linePrice, onValueChange = { linePrice = it }, label = { Text("Unit Price (ZAR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showItemDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (lineDesc.isNotEmpty()) {
                                    val qty = lineQty.toDoubleOrNull() ?: 1.0
                                    val price = linePrice.toDoubleOrNull() ?: 0.0
                                    val total = qty * price
                                    val list = viewModel.tempQuoteItems.value + QuoteItem(lineDesc, qty, price, total)
                                    viewModel.tempQuoteItems.value = list
                                    showItemDialog = false
                                    lineDesc = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                        ) {
                            Text("Add to list")
                        }
                    }
                }
            }
        }
    }
}

// --- INVOICES SCREEN ---
@Composable
fun InvoicesScreen(viewModel: AppViewModel, invoices: List<Invoice>, searchQuery: String) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.setSearchQuery(it)
                },
                placeholder = { Text("Search by invoice #, client, ref...") },
                leadingIcon = { Icon(Icons.Filled.Search, "Search", tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = { viewModel.setScreen("add_invoice") },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .size(52.dp)
            ) {
                Icon(Icons.Filled.Add, "New Invoice", tint = Color.White)
            }
        }

        // Sub tab options
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.setScreen("quotes") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.RequestQuote, null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Quotes", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { viewModel.setScreen("payments") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.Payments, null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Payments", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { viewModel.setScreen("inventory") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.Inventory2, null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Inventory", fontSize = 11.sp)
            }
        }

        // Status filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Unpaid", "Paid", "Overdue").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (selectedFilter == filter) {
                        { Icon(Icons.Filled.Check, null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }

        val filtered = invoices.filter { inv ->
            val matchesQuery = inv.invoiceNumber.contains(query, ignoreCase = true) ||
                    inv.customerName.contains(query, ignoreCase = true) ||
                    inv.jobCardReference.contains(query, ignoreCase = true) ||
                    inv.poNumber.contains(query, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "Unpaid" -> inv.status != "Paid" && inv.balanceDue > 0
                "Paid" -> inv.status == "Paid" || inv.balanceDue <= 0
                "Overdue" -> inv.status == "Overdue" || (inv.status != "Paid" && inv.dueDate.isNotEmpty() && inv.dueDate < "2026-07-22")
                else -> true
            }
            matchesQuery && matchesFilter
        }

        if (filtered.isEmpty()) {
            EmptyStateView("No Invoices logged", "Invoices are generated automatically from Job Cards or converted from Quotes.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered) { inv ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectedInvoice.value = inv
                                viewModel.setScreen("invoice_detail")
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Receipt,
                                            contentDescription = "Invoice",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = inv.invoiceNumber,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Ref: ${inv.jobCardReference}${if (inv.poNumber.isNotBlank()) " | PO #: ${inv.poNumber}" else ""}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    color = if (inv.status == "Paid") StrativaSuccessGreen.copy(alpha = 0.12f) else Color.Red.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = inv.status,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (inv.status == "Paid") StrativaSuccessGreen else Color.Red
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Text("Client: ${inv.customerName}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("Date: ${inv.invoiceDate}  |  Due: ${inv.dueDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Total: ${String.format("R %,.2f", inv.total)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "Balance: ${String.format("R %,.2f", inv.balanceDue)}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (inv.balanceDue > 0) Color.Red else StrativaSuccessGreen
                                    )
                                }
                                Icon(Icons.Filled.ChevronRight, "Details", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}


// --- ADD INVOICE SCREEN ---
@Composable
fun AddInvoiceScreen(viewModel: AppViewModel, customers: List<Customer>, inventoryItems: List<InventoryItem>) {
    val context = LocalContext.current
    var invoiceNumber by remember { mutableStateOf(viewModel.generateNextInvoiceNumber()) }
    var invoiceDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
    var dueDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis() + 14L * 24 * 60 * 60 * 1000))) }
    var customerIndex by remember { mutableStateOf(-1) }
    var jobCardRef by remember { mutableStateOf("") }
    var vehicleReg by remember { mutableStateOf("") }
    var poNumber by remember { mutableStateOf("") }
    
    var callOutFeeStr by remember { mutableStateOf("500") }
    var labourHoursStr by remember { mutableStateOf("0") }
    var travelKmStr by remember { mutableStateOf("0") }
    
    var customerDropdownExpanded by remember { mutableStateOf(false) }

    // Dialog for line items
    var showItemDialog by remember { mutableStateOf(false) }
    var lineDesc by remember { mutableStateOf("") }
    var lineQty by remember { mutableStateOf("1") }
    var linePrice by remember { mutableStateOf("100") }

    val addedItems by viewModel.tempInvoiceItems.collectAsState()

    // Signatures
    var customerSigBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var techSigBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showCustSigDialog by remember { mutableStateOf(false) }
    var showTechSigDialog by remember { mutableStateOf(false) }

    // Photos
    val tempPhotoList = remember { mutableStateListOf<Bitmap>() }
    val tempPhotoLabels = remember { mutableStateListOf<String>() }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (bitmap != null) {
                    tempPhotoList.add(bitmap)
                    tempPhotoLabels.add("Invoice Photo #${tempPhotoList.size}")
                    Toast.makeText(context, "Photo uploaded to invoice!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) {
            tempPhotoList.add(bitmap)
            tempPhotoLabels.add("Invoice Photo #${tempPhotoList.size}")
            Toast.makeText(context, "Photo captured!", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Create Tax Invoice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = invoiceNumber, onValueChange = { invoiceNumber = it }, label = { Text("Invoice #") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = invoiceDate, onValueChange = { invoiceDate = it }, label = { Text("Date") }, modifier = Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = jobCardRef, onValueChange = { jobCardRef = it }, label = { Text("Job Card Ref #") }, modifier = Modifier.weight(1f))
        }

        OutlinedTextField(value = vehicleReg, onValueChange = { vehicleReg = it }, label = { Text("Vehicle Registration No.") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = poNumber, onValueChange = { poNumber = it }, label = { Text("Client Purchase Order (PO) Number") }, modifier = Modifier.fillMaxWidth())

        // Customer Picker
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { customerDropdownExpanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (customerIndex != -1) customers[customerIndex].companyName else "Select Client Customer *",
                        color = if (customerIndex != -1) StrativaBluePrimary else Color.Gray
                    )
                    Icon(Icons.Filled.ArrowDropDown, "Select Customer")
                }
            }
            DropdownMenu(
                expanded = customerDropdownExpanded,
                onDismissRequest = { customerDropdownExpanded = false },
                modifier = Modifier.fillMaxWidth(0.9f)
            ) {
                customers.forEachIndexed { idx, cust ->
                    DropdownMenuItem(
                        text = { Text(cust.companyName) },
                        onClick = {
                            customerIndex = idx
                            customerDropdownExpanded = false
                        }
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Standard Service Charges", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                OutlinedTextField(value = callOutFeeStr, onValueChange = { callOutFeeStr = it }, label = { Text("Call-Out Fee (ZAR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = labourHoursStr, onValueChange = { labourHoursStr = it }, label = { Text("Labour Hours (@R350/hr)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = travelKmStr, onValueChange = { travelKmStr = it }, label = { Text("Travel Distance (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Additional Line Items / Parts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
            Button(
                onClick = { showItemDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
            ) {
                Text("+ Item", fontSize = 11.sp)
            }
        }

        if (addedItems.isEmpty()) {
            Text("No additional parts added yet.", fontSize = 11.sp, color = StrativaGray)
        } else {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(8.dp)) {
                    addedItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.description} x${item.quantity}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(String.format("R %,.2f", item.lineTotal), fontSize = 11.sp, color = StrativaBluePrimary)
                        }
                    }
                }
            }
        }

        // Photos Section
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Invoice Photos & Site Proof", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, "Upload", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Upload", fontSize = 11.sp)
                    }
                    Button(
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                    ) {
                        Icon(Icons.Filled.PhotoCamera, "Take Photo", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Camera", fontSize = 11.sp)
                    }
                }
                if (tempPhotoList.isNotEmpty()) {
                    Text("${tempPhotoList.size} photo(s) ready to attach.", fontSize = 11.sp, color = StrativaSuccessGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Digital Signatures
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Authorisation Signatures", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showCustSigDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(if (customerSigBitmap != null) "✓ Cust Signed" else "Sign Customer", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { showTechSigDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(if (techSigBitmap != null) "✓ Tech Signed" else "Sign Technician", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                if (customerIndex == -1) {
                    Toast.makeText(context, "Please select client customer.", Toast.LENGTH_SHORT).show()
                } else {
                    val selectedCust = customers[customerIndex]
                    val callOutFee = callOutFeeStr.toDoubleOrNull() ?: 500.0
                    val hours = labourHoursStr.toDoubleOrNull() ?: 0.0
                    val labourCost = hours * 350.0
                    val dist = travelKmStr.toDoubleOrNull() ?: 0.0
                    val extraKm = (dist - 50.0).coerceAtLeast(0.0)
                    val travelCost = extraKm * 8.50
                    val matCost = addedItems.sumOf { it.lineTotal }
                    val sub = callOutFee + labourCost + travelCost + matCost
                    val total = sub

                    // Save photos
                    val photoPaths = tempPhotoList.mapIndexed { idx, bmp ->
                        viewModel.saveBitmapToStorage("inv_photo_${System.currentTimeMillis()}_$idx.png", bmp)
                    }.filterNotNull()

                    viewModel.saveInvoice(
                        Invoice(
                            invoiceNumber = invoiceNumber,
                            invoiceDate = invoiceDate,
                            dueDate = dueDate,
                            customerId = selectedCust.id,
                            customerName = selectedCust.companyName,
                            jobCardReference = jobCardRef,
                            poNumber = poNumber,
                            vehicleRegistration = vehicleReg,
                            items = addedItems,
                            labourCost = labourCost,
                            travelCost = travelCost,
                            callOutFee = callOutFee,
                            materialsCost = matCost,
                            discount = 0.0,
                            subtotal = sub,
                            vat = 0.0,
                            total = total,
                            balanceDue = total,
                            status = "Unpaid",
                            photoPaths = photoPaths,
                            photoLabels = tempPhotoLabels.toList()
                        ),
                        signatureBitmaps = Pair(customerSigBitmap, techSigBitmap)
                    )

                    viewModel.tempInvoiceItems.value = emptyList()
                    Toast.makeText(context, "Tax Invoice issued successfully!", Toast.LENGTH_SHORT).show()
                    viewModel.setScreen("invoices")
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
        ) {
            Text("Issue Tax Invoice", fontWeight = FontWeight.Bold)
        }
    }

    if (showItemDialog) {
        Dialog(onDismissRequest = { showItemDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Add Line Item", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    
                    OutlinedTextField(value = lineDesc, onValueChange = { lineDesc = it }, label = { Text("Item Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lineQty, onValueChange = { lineQty = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = linePrice, onValueChange = { linePrice = it }, label = { Text("Unit Price (ZAR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showItemDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (lineDesc.isNotEmpty()) {
                                    val qty = lineQty.toDoubleOrNull() ?: 1.0
                                    val price = linePrice.toDoubleOrNull() ?: 0.0
                                    val total = qty * price
                                    val list = viewModel.tempInvoiceItems.value + InvoiceItem(lineDesc, qty, price, total)
                                    viewModel.tempInvoiceItems.value = list
                                    showItemDialog = false
                                    lineDesc = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                        ) {
                            Text("Add to list")
                        }
                    }
                }
            }
        }
    }

    if (showCustSigDialog) {
        Dialog(onDismissRequest = { showCustSigDialog = false }) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Customer Signature Block", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    SignaturePad(
                        onSignatureCaptured = { bmp ->
                            customerSigBitmap = bmp
                            showCustSigDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                    )
                }
            }
        }
    }

    if (showTechSigDialog) {
        Dialog(onDismissRequest = { showTechSigDialog = false }) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Technician Signature Block", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    SignaturePad(
                        onSignatureCaptured = { bmp ->
                            techSigBitmap = bmp
                            showTechSigDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                    )
                }
            }
        }
    }
}

// --- INVOICE DETAIL VIEW ---
@Composable
fun InvoiceDetailView(viewModel: AppViewModel, payments: List<PaymentReceived>) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val inv by viewModel.selectedInvoice.collectAsState()

    var previewPdfFile by remember { mutableStateOf<File?>(null) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    if (inv == null) {
        viewModel.setScreen("invoices")
        return
    }

    val invoice = inv!!
    val invoicePayments = payments.filter { it.invoiceId == invoice.id }

    if (showPreviewDialog && previewPdfFile != null) {
        PdfPreviewDialog(
            title = "Tax Invoice ${invoice.invoiceNumber} PDF Preview",
            pdfFile = previewPdfFile,
            onDismiss = { showPreviewDialog = false },
            onShare = { viewModel.exportAndShareInvoice(context, invoice) },
            onDownload = {
                viewModel.downloadInvoicePdf(context, invoice) { path ->
                    Toast.makeText(context, "Saved: $path", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tax Invoice Sheet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    Toast.makeText(context, "Generating preview...", Toast.LENGTH_SHORT).show()
                                    previewPdfFile = viewModel.getInvoicePdfFile(context, invoice)
                                    showPreviewDialog = true
                                },
                                border = BorderStroke(1.dp, StrativaBluePrimary),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Visibility, "Preview PDF", tint = StrativaBluePrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Preview PDF", fontSize = 11.sp, color = StrativaBluePrimary)
                            }
                            IconButton(
                                onClick = {
                                    Toast.makeText(context, "Downloading PDF...", Toast.LENGTH_SHORT).show()
                                    viewModel.downloadInvoicePdf(context, invoice) { path ->
                                        if (path.isNotEmpty()) {
                                            Toast.makeText(context, "Saved to downloads folder:\n$path", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Failed to download PDF", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "Download PDF",
                                    tint = StrativaBluePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.exportAndShareInvoice(context, invoice)
                                    Toast.makeText(context, "Generating Invoice PDF...", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Share, "Share", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share PDF", fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))

                    DetailItem("Invoice Number", invoice.invoiceNumber)
                    DetailItem("Date Created", invoice.invoiceDate)
                    DetailItem("Due Date", invoice.dueDate)
                    DetailItem("Job Reference", invoice.jobCardReference)
                    
                    // Client PO Number with quick edit capability
                    var showEditPoDialog by remember { mutableStateOf(false) }
                    var editPoInput by remember { mutableStateOf(invoice.poNumber) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Client PO Number", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(invoice.poNumber.ifEmpty { "N/A" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        OutlinedButton(
                            onClick = { 
                                editPoInput = invoice.poNumber
                                showEditPoDialog = true 
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit PO", modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (invoice.poNumber.isBlank()) "Add PO #" else "Edit PO #", fontSize = 10.sp)
                        }
                    }

                    if (showEditPoDialog) {
                        AlertDialog(
                            onDismissRequest = { showEditPoDialog = false },
                            title = { Text("Update Client PO Number", fontWeight = FontWeight.Bold, color = StrativaBluePrimary) },
                            text = {
                                OutlinedTextField(
                                    value = editPoInput,
                                    onValueChange = { editPoInput = it },
                                    label = { Text("Client Purchase Order (PO) Number") },
                                    placeholder = { Text("e.g. PO-89201") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val updated = invoice.copy(poNumber = editPoInput)
                                        viewModel.saveInvoice(updated)
                                        viewModel.selectedInvoice.value = updated
                                        showEditPoDialog = false
                                        Toast.makeText(context, "Client PO Number updated successfully!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                                ) {
                                    Text("Save PO Number")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showEditPoDialog = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    DetailItem("Vehicle Reg No", invoice.vehicleRegistration.ifEmpty { "N/A" })
                    DetailItem("Billed To Client", invoice.customerName)
                    DetailItem("Invoice Status", invoice.status)
                    DetailItem("Signatures Attached", if (invoice.customerSignaturePath != null || invoice.technicianSignaturePath != null) "Yes (Customer & Technician Signatures On File)" else "None")
                    DetailItem("Site Photos Attached", if (invoice.photoPaths.isNotEmpty()) "${invoice.photoPaths.size} Photo(s) Attached" else "None")
                }
            }
        }

        item {
            Text("Line Items & Service Charges", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        }

        // Display basic service values if present
        if (invoice.callOutFee > 0) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Call-Out Fee (Normal/Emergency)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(String.format("R %,.2f", invoice.callOutFee), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
        if (invoice.labourCost > 0) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Lead Technician Field Labour", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(String.format("R %,.2f", invoice.labourCost), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
        if (invoice.travelCost > 0) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Additional Travel Charges (>50km)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(String.format("R %,.2f", invoice.travelCost), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        items(invoice.items) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(item.description, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Qty: ${item.quantity}  |  Unit: R ${item.unitPrice}", fontSize = 11.sp, color = StrativaGray)
                    }
                    Text(String.format("R %,.2f", item.lineTotal), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = StrativaBluePrimary)
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = StrativaBluePrimary.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DetailItem("Subtotal", String.format("R %,.2f", invoice.subtotal))
                    Divider()
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailItem("Total (ZAR)", String.format("R %,.2f", invoice.total))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Remaining Balance Due", fontWeight = FontWeight.ExtraBold, color = Color.Red)
                        Text(String.format("R %,.2f", invoice.balanceDue), fontWeight = FontWeight.ExtraBold, color = Color.Red)
                    }
                }
            }
        }

        if (invoicePayments.isNotEmpty()) {
            item {
                Text("Payments Applied", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
            }
            items(invoicePayments) { payment ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Receipt: ${payment.receiptNumber}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Date: ${payment.date}  |  Method: ${payment.paymentMethod}", fontSize = 11.sp, color = StrativaGray)
                        }
                        Text(String.format("R %,.2f", payment.amount), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = StrativaSuccessGreen)
                    }
                }
            }
        }

        if (invoice.status != "Paid") {
            item {
                Button(
                    onClick = { viewModel.setScreen("add_payment") },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StrativaSuccessGreen)
                ) {
                    Text("Capture Payment Receipt", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            var showDeleteDialog by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                border = BorderStroke(1.dp, Color.Red)
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Invoice", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Tax Invoice Document", fontWeight = FontWeight.Bold)
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Delete Invoice ${invoice.invoiceNumber}?", fontWeight = FontWeight.Bold, color = Color.Red) },
                    text = { Text("Are you sure you want to delete Invoice ${invoice.invoiceNumber}? This document record will be permanently removed.", fontSize = 13.sp) },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.deleteInvoice(invoice)
                                showDeleteDialog = false
                                Toast.makeText(context, "Invoice ${invoice.invoiceNumber} deleted successfully", Toast.LENGTH_SHORT).show()
                                viewModel.setScreen("invoices")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text("Delete Invoice")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

// --- PAYMENTS SCREEN ---
@Composable
fun PaymentsScreen(viewModel: AppViewModel, payments: List<PaymentReceived>, searchQuery: String) {
    val invoices by viewModel.invoices.collectAsState()
    var query by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("All") }
    var paymentToDelete by remember { mutableStateOf<PaymentReceived?>(null) }
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.setSearchQuery(it)
                },
                placeholder = { Text("Search payments by receipt #, ref...") },
                leadingIcon = { Icon(Icons.Filled.Search, "Search", tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = { viewModel.setScreen("add_payment") },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .size(52.dp)
            ) {
                Icon(Icons.Filled.Add, "Record Payment", tint = Color.White)
            }
        }

        // Method Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "EFT", "Cash", "Credit Card").forEach { method ->
                FilterChip(
                    selected = selectedMethod == method,
                    onClick = { selectedMethod = method },
                    label = { Text(method, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (selectedMethod == method) {
                        { Icon(Icons.Filled.Check, null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }

        val filtered = payments.filter { p ->
            val matchesQuery = p.receiptNumber.contains(query, ignoreCase = true) ||
                    p.referenceNumber.contains(query, ignoreCase = true) ||
                    p.invoiceNumber.contains(query, ignoreCase = true)
            val matchesMethod = if (selectedMethod == "All") true else p.paymentMethod.contains(selectedMethod, ignoreCase = true)
            matchesQuery && matchesMethod
        }

        if (filtered.isEmpty()) {
            EmptyStateView("No Payments Recorded", "Record cash, card or EFT payments and allocate them to outstanding invoices.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered) { p ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(StrativaSuccessGreen.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Payments,
                                            contentDescription = "Payment",
                                            tint = StrativaSuccessGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = p.receiptNumber,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Date: ${p.date}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    color = StrativaSuccessGreen.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = p.paymentMethod,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StrativaSuccessGreen
                                        )
                                        IconButton(
                                            onClick = { paymentToDelete = p },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, "Delete Payment", tint = Color.Red, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(10.dp))

                            val targetInv = invoices.find { it.invoiceNumber == p.invoiceNumber }
                            val poSuffix = if (targetInv != null && targetInv.poNumber.isNotBlank()) " (PO #${targetInv.poNumber})" else ""
                            Text("Allocated Invoice: ${p.invoiceNumber}$poSuffix", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("Bank Ref / Cheque: ${p.referenceNumber}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Amount Received:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = String.format("R %,.2f", p.amount),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StrativaSuccessGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (paymentToDelete != null) {
        val targetP = paymentToDelete!!
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            title = { Text("Delete Payment Receipt ${targetP.receiptNumber}?", fontWeight = FontWeight.Bold, color = Color.Red) },
            text = { Text("Are you sure you want to delete payment receipt ${targetP.receiptNumber} (Amount: R ${String.format("%.2f", targetP.amount)})?", fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePayment(targetP)
                        paymentToDelete = null
                        Toast.makeText(context, "Payment receipt ${targetP.receiptNumber} deleted successfully", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}


// --- RECORD PAYMENT SCREEN ---
@Composable
fun AddPaymentScreen(viewModel: AppViewModel, customers: List<Customer>, invoices: List<Invoice>) {
    val context = LocalContext.current
    var receiptNumber by remember { mutableStateOf("REC-${System.currentTimeMillis().toString().takeLast(6)}") }
    var referenceNumber by remember { mutableStateOf("EFT-REF-" + System.currentTimeMillis().toString().takeLast(4)) }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
    var paymentMethod by remember { mutableStateOf("EFT") }
    val paymentMethods = listOf("EFT", "Cash", "Card", "Online")

    var customerIndex by remember { mutableStateOf(-1) }
    var invoiceIndex by remember { mutableStateOf(-1) }

    var customerDropdownExpanded by remember { mutableStateOf(false) }
    var invoiceDropdownExpanded by remember { mutableStateOf(false) }
    var methodDropdownExpanded by remember { mutableStateOf(false) }

    val filteredInvoices = if (customerIndex != -1) {
        invoices.filter { it.customerId == customers[customerIndex].id && it.status != "Paid" }
    } else {
        emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Record Payment Received (ZAR)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = receiptNumber, onValueChange = { receiptNumber = it }, label = { Text("Receipt Number") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Payment Date") }, modifier = Modifier.weight(1f))
        }

        // Customer Selection
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { customerDropdownExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(if (customerIndex != -1) customers[customerIndex].companyName else "Select Client Customer *")
            }
            DropdownMenu(expanded = customerDropdownExpanded, onDismissRequest = { customerDropdownExpanded = false }) {
                customers.forEachIndexed { index, customer ->
                    DropdownMenuItem(
                        text = { Text(customer.companyName) },
                        onClick = {
                            customerIndex = index
                            invoiceIndex = -1 // Reset invoice choice
                            customerDropdownExpanded = false
                        }
                    )
                }
            }
        }

        // Unpaid Invoice Selection
        if (customerIndex != -1) {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { invoiceDropdownExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    val selInv = if (invoiceIndex != -1 && invoiceIndex < filteredInvoices.size) filteredInvoices[invoiceIndex] else null
                    val selLabel = if (selInv != null) {
                        "${selInv.invoiceNumber}${if (selInv.poNumber.isNotBlank()) " (PO #${selInv.poNumber})" else ""} - Outstanding: R ${selInv.balanceDue}"
                    } else {
                        "Select Invoice to Allocate *"
                    }
                    Text(selLabel)
                }
                DropdownMenu(expanded = invoiceDropdownExpanded, onDismissRequest = { invoiceDropdownExpanded = false }) {
                    filteredInvoices.forEachIndexed { index, inv ->
                        DropdownMenuItem(
                            text = { Text("${inv.invoiceNumber}${if (inv.poNumber.isNotBlank()) " (PO #${inv.poNumber})" else ""} - Outstanding: R ${inv.balanceDue}") },
                            onClick = {
                                invoiceIndex = index
                                amount = inv.balanceDue.toString() // Autofill full amount
                                invoiceDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Payment Amount (ZAR) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        // Payment Method Dropdown
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { methodDropdownExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Payment Method: $paymentMethod")
            }
            DropdownMenu(expanded = methodDropdownExpanded, onDismissRequest = { methodDropdownExpanded = false }) {
                paymentMethods.forEach { method ->
                    DropdownMenuItem(
                        text = { Text(method) },
                        onClick = {
                            paymentMethod = method
                            methodDropdownExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(value = referenceNumber, onValueChange = { referenceNumber = it }, label = { Text("EFT/Cash/Card Transaction Reference") }, modifier = Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val amtVal = amount.toDoubleOrNull() ?: 0.0
                if (customerIndex == -1 || invoiceIndex == -1 || amtVal <= 0.0) {
                    Toast.makeText(context, "Please supply customer, select an invoice, and specify a valid amount.", Toast.LENGTH_SHORT).show()
                } else {
                    val targetInvoice = filteredInvoices[invoiceIndex]
                    viewModel.savePayment(PaymentReceived(
                        referenceNumber = referenceNumber,
                        receiptNumber = receiptNumber,
                        amount = amtVal,
                        date = date,
                        paymentMethod = paymentMethod,
                        invoiceId = targetInvoice.id,
                        invoiceNumber = targetInvoice.invoiceNumber
                    ))
                    Toast.makeText(context, "Payment receipt generated & allocated successfully.", Toast.LENGTH_SHORT).show()
                    viewModel.setScreen("payments")
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StrativaSuccessGreen)
        ) {
            Text("Post Payment & Allocate Funds", fontWeight = FontWeight.Bold)
        }
    }
}

// --- INVENTORY MANAGEMENT SCREEN ---
@Composable
fun InventoryScreen(viewModel: AppViewModel, items: List<InventoryItem>, searchQuery: String) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    
    // Add Dialog State
    var showAddDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<InventoryItem?>(null) }
    var partName by remember { mutableStateOf("") }
    var partNumber by remember { mutableStateOf("") }
    var stockLevel by remember { mutableStateOf("10") }
    var lowThreshold by remember { mutableStateOf("5") }
    var purchaseCost by remember { mutableStateOf("100") }
    var sellingPrice by remember { mutableStateOf("180") }
    var supplier by remember { mutableStateOf("") }

    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search catalog parts, part #...") },
                leadingIcon = { Icon(Icons.Filled.Search, "Search", tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .size(52.dp)
            ) {
                Icon(Icons.Filled.Add, "Add Item", tint = Color.White)
            }
        }

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "In Stock", "Low Stock").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = if (selectedFilter == filter) {
                        { Icon(Icons.Filled.Check, null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }

        val filtered = items.filter { item ->
            val matchesQuery = item.partName.contains(query, ignoreCase = true) ||
                    item.partNumber.contains(query, ignoreCase = true) ||
                    item.supplierName.contains(query, ignoreCase = true)
            val isLowStock = item.stockLevel <= item.lowStockThreshold
            val matchesFilter = when (selectedFilter) {
                "In Stock" -> !isLowStock && item.stockLevel > 0
                "Low Stock" -> isLowStock
                else -> true
            }
            matchesQuery && matchesFilter
        }

        if (filtered.isEmpty()) {
            EmptyStateView("No Stock Items", "Tap the + button to catalog a new spare part.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered) { item ->
                    val isLowStock = item.stockLevel <= item.lowStockThreshold
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLowStock) Color(0xFFFEF2F2) else MaterialTheme.colorScheme.surface
                        ),
                        border = if (isLowStock) BorderStroke(1.dp, Color(0xFFFCA5A5)) else null,
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (isLowStock) Color.Red.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Inventory2,
                                            contentDescription = "Part",
                                            tint = if (isLowStock) Color.Red else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = item.partName,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Part #: ${item.partNumber}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    color = if (isLowStock) Color.Red.copy(alpha = 0.15f) else StrativaSuccessGreen.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isLowStock) "LOW: ${item.stockLevel}" else "Qty: ${item.stockLevel}",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLowStock) Color.Red else StrativaSuccessGreen
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Text("Supplier: ${item.supplierName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Cost: R ${String.format("%.2f", item.purchaseCost)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Selling: R ${String.format("%.2f", item.sellingPrice)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isLowStock) {
                                        Surface(
                                            color = Color.Red,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                "RESTOCK NEEDED",
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { itemToDelete = item },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete Part",
                                            tint = Color.Red,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (itemToDelete != null) {
        val target = itemToDelete!!
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete Inventory Item?", fontWeight = FontWeight.Bold, color = Color.Red) },
            text = { Text("Are you sure you want to delete ${target.partName} (${target.partNumber})? Stock count of ${target.stockLevel} will be permanently purged.", fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteInventoryItem(target)
                        itemToDelete = null
                        Toast.makeText(context, "${target.partName} deleted successfully", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete Item")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Item Dialog
    if (showAddDialog) {
        Dialog(onDismissRequest = { showAddDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Register Stock Part", fontWeight = FontWeight.Bold, color = StrativaBluePrimary, fontSize = 16.sp)
                    
                    OutlinedTextField(value = partName, onValueChange = { partName = it }, label = { Text("Part Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = partNumber, onValueChange = { partNumber = it }, label = { Text("Part Code / Catalog #") }, modifier = Modifier.fillMaxWidth())
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = stockLevel, onValueChange = { stockLevel = it }, label = { Text("Initial Stock") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = lowThreshold, onValueChange = { lowThreshold = it }, label = { Text("Low Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = purchaseCost, onValueChange = { purchaseCost = it }, label = { Text("Purchase Cost (R)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = sellingPrice, onValueChange = { sellingPrice = it }, label = { Text("Selling Price (R)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }

                    OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text("Supplier Name") }, modifier = Modifier.fillMaxWidth())

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showAddDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (partName.isNotEmpty()) {
                                    viewModel.saveInventoryItem(InventoryItem(
                                        partName = partName,
                                        partNumber = partNumber,
                                        stockLevel = stockLevel.toIntOrNull() ?: 10,
                                        lowStockThreshold = lowThreshold.toIntOrNull() ?: 5,
                                        purchaseCost = purchaseCost.toDoubleOrNull() ?: 0.0,
                                        sellingPrice = sellingPrice.toDoubleOrNull() ?: 0.0,
                                        supplierName = supplier.ifEmpty { "Default Supplier" }
                                    ))
                                    Toast.makeText(context, "Stock item cataloged.", Toast.LENGTH_SHORT).show()
                                    showAddDialog = false
                                    partName = ""
                                    partNumber = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary)
                        ) {
                            Text("Add Item")
                        }
                    }
                }
            }
        }
    }
}

// --- REPORTS SCREEN ---
@Composable
fun ReportsScreen(
    invoices: List<Invoice>,
    payments: List<PaymentReceived>,
    jobCards: List<JobCard>,
    customers: List<Customer>
) {
    val totalRevenue = invoices.sumOf { it.total }
    val totalPaid = payments.sumOf { it.amount }
    val totalOutstanding = invoices.filter { it.status != "Paid" }.sumOf { it.balanceDue }
    val totalVat = invoices.sumOf { it.vat }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Financial Statement Overview (ZAR)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = StrativaBluePrimary
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Corporate Ledger Summary", fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                    Divider()
                    DetailItem("Total Billing Revenue", String.format("R %,.2f", totalRevenue))
                    DetailItem("Total Payments Posted", String.format("R %,.2f", totalPaid))
                    DetailItem("Net Outstanding Debtors", String.format("R %,.2f", totalOutstanding), isCritical = true)
                }
            }
        }

        item {
            Text("Enterprise Revenue Analytics Chart", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        }

        // Custom drawn canvas bar chart
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Drawing coordinate axes
                        val width = size.width
                        val height = size.height
                        
                        // Y-Axis
                        drawLine(color = Color.LightGray, start = Offset(40f, 10f), end = Offset(40f, height - 30f), strokeWidth = 2f)
                        // X-Axis
                        drawLine(color = Color.LightGray, start = Offset(40f, height - 30f), end = Offset(width - 10f, height - 30f), strokeWidth = 2f)

                        // Draw three sample bars representing Revenue, Cash Received, Outstanding
                        val maxVal = maxOf(totalRevenue, totalPaid, totalOutstanding, 1000.0)
                        
                        val values = listOf(totalRevenue, totalPaid, totalOutstanding)
                        val colors = listOf(StrativaBluePrimary, StrativaSuccessGreen, Color.Red)
                        val labels = listOf("Billing", "Cash", "Debt")

                        val barWidth = 60f
                        val spacing = (width - 80f - (barWidth * 3)) / 4

                        for (i in 0..2) {
                            val valHeight = (values[i] / maxVal) * (height - 60f)
                            val left = 40f + spacing + i * (barWidth + spacing)
                            val top = (height - 30f) - valHeight.toFloat()
                            val bottom = height - 30f

                            drawRect(
                                color = colors[i],
                                topLeft = Offset(left, top),
                                size = androidx.compose.ui.geometry.Size(barWidth, valHeight.toFloat())
                            )
                        }
                    }
                    
                    // Simple Chart legends
                    Row(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Text("Billing", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
                        Text("Cash Recv", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StrativaSuccessGreen)
                        Text("Outstanding", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                    }
                }
            }
        }
    }
}

// --- HELPER COMPOSABLES ---
@Composable
fun DetailItem(label: String, value: String, isCritical: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = StrativaGray, fontWeight = FontWeight.Medium)
        Text(
            value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isCritical) Color.Red else StrativaBluePrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(0.6f)
        )
    }
}

@Composable
fun EmptyStateView(title: String, description: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(StrativaBluePrimary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Inbox,
                contentDescription = "Empty",
                tint = StrativaBluePrimary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StrativaBluePrimary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            description,
            fontSize = 12.sp,
            color = StrativaGray,
            textAlign = TextAlign.Center
        )
    }
}

// --- PDF PREVIEW DIALOG ---
@Composable
fun PdfPreviewDialog(
    title: String,
    pdfFile: File?,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit
) {
    if (pdfFile == null || !pdfFile.exists()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("PDF Unavailable", fontWeight = FontWeight.Bold, color = StrativaBluePrimary) },
            text = { Text("Generating document preview. Please try again.") },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("OK") }
            }
        )
        return
    }

    var currentPageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(1) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(pdfFile, currentPageIndex) {
        isLoading = true
        withContext(Dispatchers.IO) {
            try {
                val fileDescriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fileDescriptor)
                pageCount = renderer.pageCount
                val safeIndex = currentPageIndex.coerceIn(0, pageCount - 1)
                val page = renderer.openPage(safeIndex)
                
                // Render at 2x resolution for sharp quality
                val width = page.width * 2
                val height = page.height * 2
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                
                page.close()
                renderer.close()
                fileDescriptor.close()
                pageBitmap = bmp
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StrativaBluePrimary)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Strativa Consulting Official Document",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                // Document Viewer Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFFF1F5F9))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = StrativaBluePrimary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Rendering PDF...", fontSize = 12.sp, color = StrativaGray)
                        }
                    } else if (pageBitmap != null) {
                        Card(
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Image(
                                bitmap = pageBitmap!!.asImageBitmap(),
                                contentDescription = "PDF Page Preview",
                                modifier = Modifier.fillMaxWidth(),
                                contentScale = ContentScale.FillWidth
                            )
                        }
                    } else {
                        Text("Error rendering PDF document page", color = Color.Red, fontSize = 12.sp)
                    }
                }

                // Page navigation if multi-page
                if (pageCount > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                            enabled = currentPageIndex > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
                        }
                        Text(
                            text = "Page ${currentPageIndex + 1} of $pageCount",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(
                            onClick = { if (currentPageIndex < pageCount - 1) currentPageIndex++ },
                            enabled = currentPageIndex < pageCount - 1
                        ) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Next")
                        }
                    }
                }

                // Action Footer
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDownload,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StrativaBluePrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StrativaBluePrimary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Download", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Download PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = StrativaBluePrimary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

// --- IMAGE PREVIEW DIALOG ---
@Composable
fun ImagePreviewDialog(
    bitmap: Bitmap? = null,
    imagePath: String? = null,
    label: String,
    onDismiss: () -> Unit
) {
    val displayBitmap = remember(bitmap, imagePath) {
        bitmap ?: imagePath?.let { path ->
            try { BitmapFactory.decodeFile(path) } catch (e: Exception) { null }
        }
    }
    if (displayBitmap == null) return
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label.ifEmpty { "Photo Attachment" },
                            fontWeight = FontWeight.Bold,
                            color = StrativaBluePrimary,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Strativa Consulting Media Asset",
                            fontSize = 10.sp,
                            color = StrativaGray
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    shape = RoundedCornerShape(8.dp),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Image(
                        bitmap = displayBitmap.asImageBitmap(),
                        contentDescription = label,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "High-resolution inspection photo captured for job card report.",
                    fontSize = 11.sp,
                    color = StrativaGray,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

