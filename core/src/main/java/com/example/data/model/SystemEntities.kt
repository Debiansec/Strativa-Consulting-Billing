package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "SYSTEM",
    val userName: String = "System Admin",
    val companyId: String = "DEFAULT_COMPANY",
    val action: String, // LOGIN, LOGOUT, CREATE, UPDATE, DELETE, SECURITY_ALERT
    val entityType: String,
    val entityId: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val deviceId: String = "ANDROID_DEVICE",
    val ipAddress: String = "127.0.0.1",
    val metadata: String = ""
)

@Entity(tableName = "gps_history")
data class GpsHistoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val technicianId: String = "",
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float = 0f,
    val altitude: Double = 0.0,
    val speed: Float = 0f,
    val bearing: Float = 0f,
    val timestamp: Long = System.currentTimeMillis(),
    val jobCardId: Int? = null,
    val routeId: String? = null
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "SYSTEM",
    val type: String, // JOB_ASSIGNED, JOB_REMINDER, PAYMENT_REMINDER, INVOICE_OVERDUE, LOW_STOCK, GPS_ALERT, SYSTEM_ALERT, SECURITY_ALERT
    val title: String,
    val message: String,
    val relatedEntityId: String = "",
    val isRead: Boolean = false,
    val createdDate: Long = System.currentTimeMillis(),
    val priority: String = "NORMAL", // LOW, NORMAL, HIGH, URGENT
    val deliveryStatus: String = "DELIVERED"
)

@Entity(tableName = "technician_routes")
data class TechnicianRouteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val technicianId: String,
    val technicianName: String,
    val date: String,
    val startLocation: String = "Sandton HQ",
    val endLocation: String = "Midrand Site",
    val totalDistanceKm: Double = 0.0,
    val travelTimeMinutes: Int = 0,
    val status: String = "PLANNED", // PLANNED, IN_PROGRESS, COMPLETED
    val stopsCount: Int = 0
)

@Entity(tableName = "document_sequences")
data class DocumentSequenceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val documentType: String, // JOB, QT, INV, PO, CR, RECEIPT
    val prefix: String,
    val lastSequenceNumber: Int = 1000,
    val companyId: String = "DEFAULT_COMPANY"
)

@Entity(tableName = "attachments")
data class AttachmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val entityType: String, // USER, COMPANY, JOBCARD, QUOTE, INVOICE
    val entityId: String,
    val fileName: String,
    val localUri: String? = null,
    val remoteUrl: String? = null,
    val mimeType: String = "image/png",
    val fileSize: Long = 0L,
    val uploadStatus: String = "COMPLETED",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val entityType: String,
    val entityId: String,
    val action: String, // INSERT, UPDATE, DELETE
    val payloadJson: String = "",
    val attempts: Int = 0,
    val lastAttemptAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val processedAt: Long? = null,
    val status: String = "PENDING"
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val entityType: String,
    val lastSyncedAt: Long = System.currentTimeMillis(),
    val syncToken: String = "",
    val status: String = "IDLE"
)
