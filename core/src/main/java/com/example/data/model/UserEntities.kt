package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val serverId: String? = null,
    val email: String,
    val passwordHash: String = "",
    val authenticationProvider: String = "LOCAL", // LOCAL, FIREBASE, OAUTH
    val externalAuthId: String? = null,
    val accountStatus: String = "ACTIVE", // ACTIVE, SUSPENDED, PENDING
    val isActive: Boolean = true,
    val emailVerified: Boolean = true,
    val companyId: String = "DEFAULT_COMPANY",
    val lastLoginAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val isDeleted: Boolean = false,
    val syncStatus: String = "SYNCED",
    val isBiometricEnrolled: Boolean = false,
    val biometricFingerprintName: String? = null,
    val biometricHardwareKeyId: String? = null,
    val biometricEnrolledAt: Long? = null,
    val biometricSecurityLevel: String? = "STRONG_BIOMETRIC"
)

@Entity(
    tableName = "user_profiles",
    indices = [Index(value = ["userId"], unique = true)]
)
data class UserProfileEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val firstName: String = "",
    val middleName: String = "",
    val lastName: String = "",
    val displayName: String = "",
    val preferredName: String = "",
    val profilePhotoUri: String? = null,
    val profilePhotoUrl: String? = null,
    val primaryPhone: String = "+27 11 000 0000",
    val secondaryPhone: String = "",
    val whatsappNumber: String = "+27 82 000 0000",
    val email: String = "",
    val jobTitle: String = "Field Engineer",
    val employeeNumber: String = "EMP-001",
    val department: String = "Field Operations",
    val addressLine1: String = "",
    val addressLine2: String = "",
    val city: String = "Johannesburg",
    val province: String = "Gauteng",
    val postalCode: String = "2000",
    val country: String = "South Africa",
    val emergencyContactName: String = "",
    val emergencyContactNumber: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "roles",
    indices = [Index(value = ["name"], unique = true)]
)
data class RoleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String, // Administrator, Manager, Technician, Office Staff, Read Only
    val description: String = "",
    val isSystemRole: Boolean = true,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "permissions",
    indices = [Index(value = ["code"], unique = true)]
)
data class PermissionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val code: String, // e.g. DASHBOARD_VIEW, INVOICES_CREATE
    val name: String,
    val description: String = "",
    val category: String = "GENERAL",
    val isSystemPermission: Boolean = true
)

@Entity(
    tableName = "role_permissions",
    indices = [Index(value = ["roleId", "permissionCode"], unique = true)]
)
data class RolePermissionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val roleId: String,
    val permissionCode: String
)

@Entity(
    tableName = "user_roles",
    indices = [Index(value = ["userId", "roleId"], unique = true)]
)
data class UserRoleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val roleId: String
)
