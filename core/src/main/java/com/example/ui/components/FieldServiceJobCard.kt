package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Customer
import com.example.data.model.JobCard
import com.example.core.util.CurrencyUtils
import com.example.ui.theme.*

@Composable
fun FieldServiceJobCard(
    jobCard: JobCard,
    customer: Customer? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isCompleted = jobCard.status == "Completed"
    val isInProgress = jobCard.status == "In Progress"
    val isPending = jobCard.status == "Pending" || jobCard.status == "Awaiting Approval"

    val badgeBgColor = when {
        isCompleted -> Color(0xFFE8F5E9)
        isInProgress -> Color(0xFFE3F2FD)
        isPending -> Color(0xFFFFF3E0)
        else -> Color(0xFFF5F5F5)
    }

    val badgeTextColor = when {
        isCompleted -> Color(0xFF2E7D32)
        isInProgress -> Color(0xFF005FB0)
        isPending -> Color(0xFFE65100)
        else -> Color(0xFF616161)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardBorder(StrativaBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FIELD SERVICE JOB",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StrativaGray,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = jobCard.jobNumber,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = StrativaBluePrimary
                    )
                }

                Surface(
                    color = badgeBgColor,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val statusIcon = when {
                            isCompleted -> Icons.Filled.CheckCircle
                            isInProgress -> Icons.Filled.PlayArrow
                            isPending -> Icons.Filled.HourglassEmpty
                            else -> Icons.Filled.Cancel
                        }
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = badgeTextColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = jobCard.status.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeTextColor,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            if (jobCard.isEmergency || jobCard.photoPaths.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (jobCard.isEmergency) {
                        Surface(
                            color = Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Emergency Urgent Action",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "URGENT EMERGENCY CALL-OUT",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFDC2626),
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                    if (jobCard.photoPaths.isNotEmpty()) {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = "Photos Attached",
                                    tint = StrativaBluePrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${jobCard.photoPaths.size} PHOTO(S) ATTACHED",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StrativaBluePrimary,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = StrativaBorder, thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val companyInitials = if (jobCard.customerName.length >= 2) {
                    jobCard.customerName.take(2).uppercase()
                } else if (jobCard.customerName.isNotEmpty()) {
                    jobCard.customerName.take(1).uppercase()
                } else {
                    "C"
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(StrativaBlueTertiary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = companyInitials,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF001D36)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CUSTOMER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StrativaGray,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = jobCard.customerName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    if (customer != null) {
                        if (customer.contactPerson.isNotEmpty()) {
                            Text(
                                text = "Contact: ${customer.contactPerson}",
                                fontSize = 12.sp,
                                color = StrativaGray
                            )
                        }
                        if (customer.phone.isNotEmpty() || customer.email.isNotEmpty()) {
                            val contactStr = listOfNotNull(
                                customer.phone.takeIf { it.isNotEmpty() },
                                customer.email.takeIf { it.isNotEmpty() }
                            ).joinToString(" | ")
                            Text(
                                text = contactStr,
                                fontSize = 11.sp,
                                color = StrativaGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (jobCard.calledOutBy.isNotEmpty()) {
                        Text(
                            text = "Reported by: ${jobCard.calledOutBy}",
                            fontSize = 12.sp,
                            color = StrativaGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val siteAddress = jobCard.callOutTo.ifEmpty {
                customer?.physicalAddress?.ifEmpty { "No site address provided" } ?: "No site address provided"
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = StrativaLightGray,
                border = CardBorder(StrativaBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "Site Location",
                            tint = StrativaBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SITE ADDRESS / WORK LOCATION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StrativaGray,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = siteAddress,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF0F172A),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (jobCard.descriptionOfWork.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "DESCRIPTION OF WORK",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StrativaGray,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = jobCard.descriptionOfWork,
                        fontSize = 12.sp,
                        color = Color(0xFF0F172A),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = StrativaBorder, thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = "Date Scheduled",
                            tint = StrativaGray,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = jobCard.date,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF0F172A)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = "Labor Hours Logged",
                            tint = StrativaGray,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${jobCard.labourHours} hrs",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF0F172A)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "TOTAL VALUE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StrativaGray,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = CurrencyUtils.formatZar(jobCard.grandTotal),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = StrativaBluePrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CardBorder(color: Color) = androidx.compose.foundation.BorderStroke(1.dp, color)
