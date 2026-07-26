package com.example.data

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- CUSTOMERS ---
    @Query("SELECT * FROM customers ORDER BY companyName ASC")
    fun getAllCustomers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Int): Customer?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer): Long

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Delete
    suspend fun deleteCustomer(customer: Customer)

    // --- JOB CARDS ---
    @Query("SELECT * FROM job_cards ORDER BY timestamp DESC")
    fun getAllJobCards(): Flow<List<JobCard>>

    @Query("SELECT * FROM job_cards WHERE id = :id LIMIT 1")
    suspend fun getJobCardById(id: Int): JobCard?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJobCard(jobCard: JobCard): Long

    @Update
    suspend fun updateJobCard(jobCard: JobCard)

    @Delete
    suspend fun deleteJobCard(jobCard: JobCard)

    // --- QUOTES ---
    @Query("SELECT * FROM quotes ORDER BY quoteNumber DESC")
    fun getAllQuotes(): Flow<List<Quote>>

    @Query("SELECT * FROM quotes WHERE id = :id LIMIT 1")
    suspend fun getQuoteById(id: Int): Quote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuote(quote: Quote): Long

    @Update
    suspend fun updateQuote(quote: Quote)

    @Delete
    suspend fun deleteQuote(quote: Quote)

    // --- INVOICES ---
    @Query("SELECT * FROM invoices ORDER BY invoiceNumber DESC")
    fun getAllInvoices(): Flow<List<Invoice>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: Int): Invoice?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: Invoice): Long

    @Update
    suspend fun updateInvoice(invoice: Invoice)

    @Delete
    suspend fun deleteInvoice(invoice: Invoice)

    // --- PAYMENTS ---
    @Query("SELECT * FROM payments_received ORDER BY date DESC")
    fun getAllPayments(): Flow<List<PaymentReceived>>

    @Query("SELECT * FROM payments_received WHERE id = :id LIMIT 1")
    suspend fun getPaymentById(id: Int): PaymentReceived?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentReceived): Long

    @Update
    suspend fun updatePayment(payment: PaymentReceived)

    @Delete
    suspend fun deletePayment(payment: PaymentReceived)

    // --- INVENTORY ---
    @Query("SELECT * FROM inventory ORDER BY partName ASC")
    fun getAllInventoryItems(): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory WHERE id = :id LIMIT 1")
    suspend fun getInventoryItemById(id: Int): InventoryItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryItem(item: InventoryItem): Long

    @Update
    suspend fun updateInventoryItem(item: InventoryItem)

    @Delete
    suspend fun deleteInventoryItem(item: InventoryItem)

    // --- USERS & PROFILES ---
    @Query("SELECT * FROM users WHERE isDeleted = 0 ORDER BY email ASC")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun getUserProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getUserProfileSync(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfileEntity)

    // --- ROLES & PERMISSIONS ---
    @Query("SELECT * FROM roles ORDER BY name ASC")
    fun getAllRoles(): Flow<List<RoleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRole(role: RoleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermission(permission: PermissionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRolePermission(rp: RolePermissionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserRole(ur: UserRoleEntity)

    @Query("""
        SELECT p.code FROM permissions p
        INNER JOIN role_permissions rp ON p.code = rp.permissionCode
        INNER JOIN user_roles ur ON rp.roleId = ur.roleId
        WHERE ur.userId = :userId
    """)
    fun getUserPermissions(userId: String): Flow<List<String>>

    @Query("""
        SELECT r.name FROM roles r
        INNER JOIN user_roles ur ON r.id = ur.roleId
        WHERE ur.userId = :userId
    """)
    fun getUserRoleNames(userId: String): Flow<List<String>>

    // --- COMPANIES & BANKING ---
    @Query("SELECT * FROM companies WHERE id = :id LIMIT 1")
    fun getCompanyFlow(id: String = "DEFAULT_COMPANY"): Flow<CompanyEntity?>

    @Query("SELECT * FROM companies WHERE id = :id LIMIT 1")
    suspend fun getCompanySync(id: String = "DEFAULT_COMPANY"): CompanyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompany(company: CompanyEntity)

    @Query("SELECT * FROM company_profiles WHERE companyId = :companyId LIMIT 1")
    fun getCompanyProfile(companyId: String = "DEFAULT_COMPANY"): Flow<CompanyProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompanyProfile(profile: CompanyProfileEntity)

    @Query("SELECT * FROM company_bank_accounts WHERE companyId = :companyId ORDER BY isPrimary DESC")
    fun getCompanyBankAccounts(companyId: String = "DEFAULT_COMPANY"): Flow<List<CompanyBankAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompanyBankAccount(account: CompanyBankAccountEntity)

    // --- AUDIT LOGS & NOTIFICATIONS ---
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAllAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM notifications ORDER BY createdDate DESC")
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    // --- STOCK TRANSACTIONS ---
    @Query("SELECT * FROM stock_transactions ORDER BY timestamp DESC")
    fun getAllStockTransactions(): Flow<List<StockTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockTransaction(tx: StockTransactionEntity)

    // --- PURCHASE ORDERS & CREDIT NOTES ---
    @Query("SELECT * FROM purchase_orders ORDER BY date DESC")
    fun getAllPurchaseOrders(): Flow<List<PurchaseOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseOrder(po: PurchaseOrderEntity)

    @Query("SELECT * FROM credit_notes ORDER BY date DESC")
    fun getAllCreditNotes(): Flow<List<CreditNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditNote(cn: CreditNoteEntity)

    // --- GPS & ROUTES ---
    @Query("SELECT * FROM gps_history ORDER BY timestamp DESC")
    fun getGpsHistory(): Flow<List<GpsHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGpsHistory(gps: GpsHistoryEntity)

    @Query("SELECT * FROM technician_routes ORDER BY date DESC")
    fun getTechnicianRoutes(): Flow<List<TechnicianRouteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTechnicianRoute(route: TechnicianRouteEntity)

    // --- SYNC QUEUE & METADATA ---
    @Query("SELECT * FROM sync_queue WHERE status = 'PENDING' ORDER BY createdAt ASC")
    suspend fun getPendingSyncQueue(): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncQueueItem(item: SyncQueueEntity)

    @Query("SELECT * FROM sync_metadata WHERE entityType = :entityType LIMIT 1")
    suspend fun getSyncMetadataSync(entityType: String): SyncMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncMetadata(metadata: SyncMetadataEntity)
}
