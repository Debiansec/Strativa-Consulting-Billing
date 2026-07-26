package com.example.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Invoice
import com.example.data.model.JobCard
import com.example.ui.components.RoomOperationsSummaryCard

data class DashboardModuleItem(
    val route: String,
    val moduleNumber: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val category: String,
    val requiredPermission: String? = null,
    val accentColor: Color = Color(0xFF1E88E5)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnterpriseDashboardScreen(
    userPermissions: Set<String> = setOf("ALL"),
    onNavigateToModule: (String) -> Unit = {},
    activeJobsCount: Int = 14,
    revenueTotal: String = "R 142,850.00",
    pendingSyncCount: Int = 2,
    jobCards: List<JobCard> = emptyList(),
    invoices: List<Invoice> = emptyList(),
    onNavigateToJobCard: (Int) -> Unit = {},
    onNavigateToInvoice: (Int) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val categories = listOf("All", "Operations", "Billing", "Logistics", "Admin")

    // All 25 Core Platform Modules with Distinct Vibrant Accent Colors
    val allModules = remember {
        listOf(
            DashboardModuleItem("dashboard", 1, "Dashboard", "Command Center", Icons.Filled.Dashboard, "Operations", null, Color(0xFF1E88E5)),
            DashboardModuleItem("customers", 2, "Customers", "CRM & SLA Directory", Icons.Filled.People, "Operations", "CUSTOMERS_VIEW", Color(0xFF2E7D32)),
            DashboardModuleItem("companies", 3, "Companies", "Multi-Tenant Entities", Icons.Filled.Business, "Operations", "COMPANY_VIEW", Color(0xFF7B1FA2)),
            DashboardModuleItem("technicians", 4, "Technicians", "Field Roster & Crew", Icons.Filled.Engineering, "Operations", "USERS_VIEW", Color(0xFFE65100)),
            DashboardModuleItem("quotes", 5, "Quotes", "Costing & Estimates", Icons.Filled.RequestQuote, "Billing", "QUOTES_VIEW", Color(0xFF00838F)),
            DashboardModuleItem("job_cards", 6, "Job Cards", "Field Dispatches", Icons.Filled.Assignment, "Operations", "JOBCARDS_VIEW", Color(0xFFC62828)),
            DashboardModuleItem("invoices", 7, "Invoices", "SARS Tax Invoicing", Icons.Filled.Receipt, "Billing", "INVOICES_VIEW", Color(0xFF283593)),
            DashboardModuleItem("receipts", 8, "Receipts", "Proof of Payment", Icons.Filled.ReceiptLong, "Billing", "PAYMENTS_VIEW", Color(0xFFAD1457)),
            DashboardModuleItem("payments", 9, "Payments", "Settlements Received", Icons.Filled.Payments, "Billing", "PAYMENTS_VIEW", Color(0xFF1B5E20)),
            DashboardModuleItem("statements", 10, "Statements", "Customer Ledger", Icons.Filled.Description, "Billing", "INVOICES_VIEW", Color(0xFF00695C)),
            DashboardModuleItem("purchase_orders", 11, "Purchase Orders", "Supplier Management", Icons.Filled.ShoppingCart, "Logistics", "INVENTORY_VIEW", Color(0xFFD84315)),
            DashboardModuleItem("credit_notes", 12, "Credit Notes", "Billing Adjustments", Icons.Filled.MoneyOff, "Billing", "INVOICES_VIEW", Color(0xFF9E9D24)),
            DashboardModuleItem("inventory", 13, "Inventory", "Parts & Warehousing", Icons.Filled.Inventory2, "Logistics", "INVENTORY_VIEW", Color(0xFF4A148C)),
            DashboardModuleItem("stock_transactions", 14, "Stock Tx", "Movement Audit Trail", Icons.Filled.SyncAlt, "Logistics", "INVENTORY_VIEW", Color(0xFF006064)),
            DashboardModuleItem("maps", 15, "Maps Viewer", "GPS Telemetry Tracking", Icons.Filled.Map, "Logistics", "MAPS_VIEW", Color(0xFF0D47A1)),
            DashboardModuleItem("distance_billing", 16, "Distance Billing", "Auto Call-out Rates", Icons.Filled.Speed, "Logistics", "MAPS_VIEW", Color(0xFFBF360C)),
            DashboardModuleItem("technician_routes", 17, "Tech Routes", "Dispatch Optimisation", Icons.Filled.AltRoute, "Logistics", "MAPS_VIEW", Color(0xFF01579B)),
            DashboardModuleItem("reports", 18, "Reports", "Business Intelligence", Icons.Filled.Analytics, "Admin", "REPORTS_VIEW", Color(0xFF4E342E)),
            DashboardModuleItem("company_setup", 19, "Company Setup", "Corporate & Banking", Icons.Filled.Domain, "Admin", "COMPANY_VIEW", Color(0xFF33691E)),
            DashboardModuleItem("pdf_designer", 20, "PDF Designer", "Brand & Layout Studio", Icons.Filled.PictureAsPdf, "Admin", "COMPANY_VIEW", Color(0xFF880E4F)),
            DashboardModuleItem("notifications", 21, "Notifications", "Alert Center", Icons.Filled.Notifications, "Admin", null, Color(0xFFF57F17)),
            DashboardModuleItem("user_management", 22, "User & Roles", "RBAC Permissions", Icons.Filled.AdminPanelSettings, "Admin", "USERS_VIEW", Color(0xFF311B92)),
            DashboardModuleItem("audit_logs", 23, "Audit Logs", "Immutable Trail", Icons.Filled.History, "Admin", "REPORTS_VIEW", Color(0xFF263238)),
            DashboardModuleItem("cloud_sync", 24, "Cloud Sync", "Offline First Core", Icons.Filled.CloudSync, "Admin", null, Color(0xFF004D40)),
            DashboardModuleItem("settings", 25, "Settings", "System Configuration", Icons.Filled.Settings, "Admin", null, Color(0xFF37474F))
        )
    }

    // Permission filtering
    val permittedModules = remember(userPermissions, allModules) {
        if (userPermissions.contains("ALL")) {
            allModules
        } else {
            allModules.filter { item ->
                item.requiredPermission == null || userPermissions.contains(item.requiredPermission)
            }
        }
    }

    val filteredModules = remember(searchQuery, selectedCategory, permittedModules) {
        permittedModules.filter { module ->
            val matchesCategory = (selectedCategory == "All") || (module.category == selectedCategory)
            val matchesSearch = searchQuery.isBlank() ||
                    module.title.contains(searchQuery, ignoreCase = true) ||
                    module.subtitle.contains(searchQuery, ignoreCase = true) ||
                    module.moduleNumber.toString() == searchQuery
            matchesCategory && matchesSearch
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 155.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("enterprise_dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Modern Operations Hero Overview Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Strativa Enterprise",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    "25-Module Operations Suite",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                )
                            }

                            // Live Offline/Online Status Indicator Pill
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF2E7D32))
                                    )
                                    Text(
                                        "OFFLINE ACTIVE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B5E20)
                                    )
                                }
                            }
                        }

                        // Metric Stat Badges Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricBox(
                                title = "Active Jobs",
                                value = "$activeJobsCount",
                                icon = Icons.Filled.Engineering,
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                title = "Month Revenue",
                                value = revenueTotal,
                                icon = Icons.Filled.Payments,
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                title = "Pending Sync",
                                value = "$pendingSyncCount",
                                icon = Icons.Filled.Sync,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Room Database Summary Card Component
        item(span = { GridItemSpan(maxLineSpan) }) {
            RoomOperationsSummaryCard(
                jobCards = jobCards,
                invoices = invoices,
                onNavigateToJobCard = onNavigateToJobCard,
                onNavigateToInvoice = onNavigateToInvoice,
                onNavigateToAllJobs = { onNavigateToModule("job_cards") },
                onNavigateToAllInvoices = { onNavigateToModule("invoices") }
            )
        }

        // Search Bar & Dynamic Category Chips
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search 25 modules by name, number...", fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    singleLine = true
                )

                // Category Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val count = if (cat == "All") permittedModules.size else permittedModules.count { it.category == cat }
                        val isSelected = (cat == selectedCategory)

                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    "$cat ($count)",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        )
                    }
                }
            }
        }

        // Section Title
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Core Platform Modules (${filteredModules.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Role-Adapted Access",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        // Empty Search Results View
        if (filteredModules.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SearchOff,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        "No modules match your search query",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(
                        onClick = {
                            searchQuery = ""
                            selectedCategory = "All"
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset Filters")
                    }
                }
            }
        } else {
            // Responsive Animated Module Cards
            items(filteredModules, key = { it.route }) { module ->
                AnimatedModuleCard(
                    module = module,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateToModule(module.route) }
                )
            }
        }
    }
}

@Composable
private fun AnimatedModuleCard(
    module: DashboardModuleItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "card_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .testTag("dashboard_module_${module.route}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isPressed) 8.dp else 2.dp,
        border = BorderStroke(
            width = if (isPressed) 1.5.dp else 1.dp,
            color = if (isPressed) module.accentColor else module.accentColor.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vibrant Dual-Tone Icon Container
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = module.accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = module.icon,
                            contentDescription = module.title,
                            tint = module.accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Module Number Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = module.accentColor.copy(alpha = 0.1f)
                ) {
                    Text(
                        "#${module.moduleNumber}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = module.accentColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    module.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    module.subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


