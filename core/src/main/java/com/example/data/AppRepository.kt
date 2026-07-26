package com.example.data

import com.example.data.datasource.LocalDataSource
import com.example.data.datasource.LocalDataSourceImpl
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class AppRepository(private val localDataSource: LocalDataSource) {

    constructor(appDao: AppDao) : this(LocalDataSourceImpl(appDao)) {
        CoroutineScope(Dispatchers.IO).launch {
            DatabaseSeeder.seedInitialDataIfEmpty(appDao)
        }
    }

    // --- CUSTOMERS ---
    val allCustomers: Flow<List<Customer>> = localDataSource.getAllCustomers()
    suspend fun getCustomerById(id: Int): Customer? = localDataSource.getCustomerById(id)
    suspend fun insertCustomer(customer: Customer): Long = localDataSource.insertCustomer(customer)
    suspend fun updateCustomer(customer: Customer) = localDataSource.updateCustomer(customer)
    suspend fun deleteCustomer(customer: Customer) = localDataSource.deleteCustomer(customer)

    // --- JOB CARDS ---
    val allJobCards: Flow<List<JobCard>> = localDataSource.getAllJobCards()
    suspend fun getJobCardById(id: Int): JobCard? = localDataSource.getJobCardById(id)
    suspend fun insertJobCard(jobCard: JobCard): Long = localDataSource.insertJobCard(jobCard)
    suspend fun updateJobCard(jobCard: JobCard) = localDataSource.updateJobCard(jobCard)
    suspend fun deleteJobCard(jobCard: JobCard) = localDataSource.deleteJobCard(jobCard)

    // --- QUOTES ---
    val allQuotes: Flow<List<Quote>> = localDataSource.getAllQuotes()
    suspend fun getQuoteById(id: Int): Quote? = localDataSource.getQuoteById(id)
    suspend fun insertQuote(quote: Quote): Long = localDataSource.insertQuote(quote)
    suspend fun updateQuote(quote: Quote) = localDataSource.updateQuote(quote)
    suspend fun deleteQuote(quote: Quote) = localDataSource.deleteQuote(quote)

    // --- INVOICES ---
    val allInvoices: Flow<List<Invoice>> = localDataSource.getAllInvoices()
    suspend fun getInvoiceById(id: Int): Invoice? = localDataSource.getInvoiceById(id)
    suspend fun insertInvoice(invoice: Invoice): Long = localDataSource.insertInvoice(invoice)
    suspend fun updateInvoice(invoice: Invoice) = localDataSource.updateInvoice(invoice)
    suspend fun deleteInvoice(invoice: Invoice) = localDataSource.deleteInvoice(invoice)

    // --- PAYMENTS ---
    val allPayments: Flow<List<PaymentReceived>> = localDataSource.getAllPayments()
    suspend fun getPaymentById(id: Int): PaymentReceived? = localDataSource.getPaymentById(id)
    suspend fun insertPayment(payment: PaymentReceived): Long = localDataSource.insertPayment(payment)
    suspend fun updatePayment(payment: PaymentReceived) = localDataSource.updatePayment(payment)
    suspend fun deletePayment(payment: PaymentReceived) = localDataSource.deletePayment(payment)

    // --- INVENTORY ---
    val allInventoryItems: Flow<List<InventoryItem>> = localDataSource.getAllInventoryItems()
    suspend fun getInventoryItemById(id: Int): InventoryItem? = localDataSource.getInventoryItemById(id)
    suspend fun insertInventoryItem(item: InventoryItem): Long = localDataSource.insertInventoryItem(item)
    suspend fun updateInventoryItem(item: InventoryItem) = localDataSource.updateInventoryItem(item)
    suspend fun deleteInventoryItem(item: InventoryItem) = localDataSource.deleteInventoryItem(item)

    // --- USERS & PROFILES ---
    val allUsers: Flow<List<UserEntity>> = localDataSource.getAllUsers()
    suspend fun getUserById(id: String): UserEntity? = localDataSource.getUserById(id)
    suspend fun getUserByEmail(email: String): UserEntity? = localDataSource.getUserByEmail(email)
    suspend fun insertUser(user: UserEntity) = localDataSource.insertUser(user)
    suspend fun updateUser(user: UserEntity) = localDataSource.updateUser(user)

    fun getUserProfile(userId: String): Flow<UserProfileEntity?> = localDataSource.getUserProfile(userId)
    suspend fun getUserProfileSync(userId: String): UserProfileEntity? = localDataSource.getUserProfileSync(userId)
    suspend fun insertUserProfile(profile: UserProfileEntity) = localDataSource.insertUserProfile(profile)

    // --- ROLES & PERMISSIONS ---
    val allRoles: Flow<List<RoleEntity>> = localDataSource.getAllRoles()
    fun getUserPermissions(userId: String): Flow<List<String>> = localDataSource.getUserPermissions(userId)
    fun getUserRoleNames(userId: String): Flow<List<String>> = localDataSource.getUserRoleNames(userId)

    // --- COMPANY & BANKING ---
    val company: Flow<CompanyEntity?> = localDataSource.getCompanyFlow()
    val companyProfile: Flow<CompanyProfileEntity?> = localDataSource.getCompanyProfile()
    val bankAccounts: Flow<List<CompanyBankAccountEntity>> = localDataSource.getCompanyBankAccounts()

    suspend fun insertCompany(company: CompanyEntity) = localDataSource.insertCompany(company)
    suspend fun insertCompanyProfile(profile: CompanyProfileEntity) = localDataSource.insertCompanyProfile(profile)
    suspend fun insertCompanyBankAccount(bank: CompanyBankAccountEntity) = localDataSource.insertCompanyBankAccount(bank)

    // --- AUDIT LOGS & NOTIFICATIONS ---
    val auditLogs: Flow<List<AuditLogEntity>> = localDataSource.getAllAuditLogs()
    val notifications: Flow<List<NotificationEntity>> = localDataSource.getAllNotifications()

    suspend fun insertAuditLog(log: AuditLogEntity) = localDataSource.insertAuditLog(log)
    suspend fun insertNotification(notification: NotificationEntity) = localDataSource.insertNotification(notification)

    // --- STOCK TRANSACTIONS ---
    val stockTransactions: Flow<List<StockTransactionEntity>> = localDataSource.getAllStockTransactions()
    suspend fun insertStockTransaction(tx: StockTransactionEntity) = localDataSource.insertStockTransaction(tx)

    // --- PURCHASE ORDERS & CREDIT NOTES ---
    val purchaseOrders: Flow<List<PurchaseOrderEntity>> = localDataSource.getAllPurchaseOrders()
    val creditNotes: Flow<List<CreditNoteEntity>> = localDataSource.getAllCreditNotes()

    suspend fun insertPurchaseOrder(po: PurchaseOrderEntity) = localDataSource.insertPurchaseOrder(po)
    suspend fun insertCreditNote(cn: CreditNoteEntity) = localDataSource.insertCreditNote(cn)

    // --- GPS & ROUTES ---
    val gpsHistory: Flow<List<GpsHistoryEntity>> = localDataSource.getGpsHistory()
    val technicianRoutes: Flow<List<TechnicianRouteEntity>> = localDataSource.getTechnicianRoutes()

    suspend fun insertGpsHistory(gps: GpsHistoryEntity) = localDataSource.insertGpsHistory(gps)
    suspend fun insertTechnicianRoute(route: TechnicianRouteEntity) = localDataSource.insertTechnicianRoute(route)
}
