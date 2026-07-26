package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.*

@Database(
    entities = [
        Customer::class,
        JobCard::class,
        Quote::class,
        Invoice::class,
        PaymentReceived::class,
        InventoryItem::class,
        UserEntity::class,
        UserProfileEntity::class,
        RoleEntity::class,
        PermissionEntity::class,
        RolePermissionEntity::class,
        UserRoleEntity::class,
        CompanyEntity::class,
        CompanyProfileEntity::class,
        CompanyBankAccountEntity::class,
        CompanyContactEntity::class,
        CompanyDocumentEntity::class,
        CustomerContactEntity::class,
        CustomerAddressEntity::class,
        JobCardItemEntity::class,
        JobCardPhotoEntity::class,
        JobCardSignatureEntity::class,
        StatementEntity::class,
        ReceiptEntity::class,
        PurchaseOrderEntity::class,
        PurchaseOrderItemEntity::class,
        CreditNoteEntity::class,
        CreditNoteItemEntity::class,
        InventoryCategoryEntity::class,
        StockTransactionEntity::class,
        AuditLogEntity::class,
        GpsHistoryEntity::class,
        NotificationEntity::class,
        TechnicianRouteEntity::class,
        DocumentSequenceEntity::class,
        AttachmentEntity::class,
        SyncQueueEntity::class,
        SyncMetadataEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "strativa_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
