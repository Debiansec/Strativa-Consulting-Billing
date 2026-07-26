package com.example.data.datasource

import com.example.data.AppDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

interface LocalDataSource {
    fun getAllCustomers(): Flow<List<Customer>>
    suspend fun getCustomerById(id: Int): Customer?
    suspend fun insertCustomer(customer: Customer): Long
    suspend fun updateCustomer(customer: Customer)
    suspend fun deleteCustomer(customer: Customer)

    fun getAllJobCards(): Flow<List<JobCard>>
    suspend fun getJobCardById(id: Int): JobCard?
    suspend fun insertJobCard(jobCard: JobCard): Long
    suspend fun updateJobCard(jobCard: JobCard)
    suspend fun deleteJobCard(jobCard: JobCard)

    fun getAllQuotes(): Flow<List<Quote>>
    suspend fun getQuoteById(id: Int): Quote?
    suspend fun insertQuote(quote: Quote): Long
    suspend fun updateQuote(quote: Quote)
    suspend fun deleteQuote(quote: Quote)

    fun getAllInvoices(): Flow<List<Invoice>>
    suspend fun getInvoiceById(id: Int): Invoice?
    suspend fun insertInvoice(invoice: Invoice): Long
    suspend fun updateInvoice(invoice: Invoice)
    suspend fun deleteInvoice(invoice: Invoice)

    fun getAllPayments(): Flow<List<PaymentReceived>>
    suspend fun getPaymentById(id: Int): PaymentReceived?
    suspend fun insertPayment(payment: PaymentReceived): Long
    suspend fun updatePayment(payment: PaymentReceived)
    suspend fun deletePayment(payment: PaymentReceived)

    fun getAllInventoryItems(): Flow<List<InventoryItem>>
    suspend fun getInventoryItemById(id: Int): InventoryItem?
    suspend fun insertInventoryItem(item: InventoryItem): Long
    suspend fun updateInventoryItem(item: InventoryItem)
    suspend fun deleteInventoryItem(item: InventoryItem)

    fun getAllUsers(): Flow<List<UserEntity>>
    suspend fun getUserById(id: String): UserEntity?
    suspend fun getUserByEmail(email: String): UserEntity?
    suspend fun insertUser(user: UserEntity)
    suspend fun updateUser(user: UserEntity)

    fun getUserProfile(userId: String): Flow<UserProfileEntity?>
    suspend fun getUserProfileSync(userId: String): UserProfileEntity?
    suspend fun insertUserProfile(profile: UserProfileEntity)

    fun getAllRoles(): Flow<List<RoleEntity>>
    fun getUserPermissions(userId: String): Flow<List<String>>
    fun getUserRoleNames(userId: String): Flow<List<String>>

    fun getCompanyFlow(id: String = "DEFAULT_COMPANY"): Flow<CompanyEntity?>
    suspend fun getCompanySync(id: String = "DEFAULT_COMPANY"): CompanyEntity?
    fun getCompanyProfile(companyId: String = "DEFAULT_COMPANY"): Flow<CompanyProfileEntity?>
    fun getCompanyBankAccounts(companyId: String = "DEFAULT_COMPANY"): Flow<List<CompanyBankAccountEntity>>

    suspend fun insertCompany(company: CompanyEntity)
    suspend fun insertCompanyProfile(profile: CompanyProfileEntity)
    suspend fun insertCompanyBankAccount(account: CompanyBankAccountEntity)

    fun getAllAuditLogs(): Flow<List<AuditLogEntity>>
    fun getAllNotifications(): Flow<List<NotificationEntity>>
    suspend fun insertAuditLog(log: AuditLogEntity)
    suspend fun insertNotification(notification: NotificationEntity)

    fun getAllStockTransactions(): Flow<List<StockTransactionEntity>>
    suspend fun insertStockTransaction(tx: StockTransactionEntity)

    fun getAllPurchaseOrders(): Flow<List<PurchaseOrderEntity>>
    fun getAllCreditNotes(): Flow<List<CreditNoteEntity>>
    suspend fun insertPurchaseOrder(po: PurchaseOrderEntity)
    suspend fun insertCreditNote(cn: CreditNoteEntity)

    fun getGpsHistory(): Flow<List<GpsHistoryEntity>>
    fun getTechnicianRoutes(): Flow<List<TechnicianRouteEntity>>
    suspend fun insertGpsHistory(gps: GpsHistoryEntity)
    suspend fun insertTechnicianRoute(route: TechnicianRouteEntity)
}

class LocalDataSourceImpl(private val appDao: AppDao) : LocalDataSource {
    override fun getAllCustomers(): Flow<List<Customer>> = appDao.getAllCustomers()
    override suspend fun getCustomerById(id: Int): Customer? = appDao.getCustomerById(id)
    override suspend fun insertCustomer(customer: Customer): Long = appDao.insertCustomer(customer)
    override suspend fun updateCustomer(customer: Customer) = appDao.updateCustomer(customer)
    override suspend fun deleteCustomer(customer: Customer) = appDao.deleteCustomer(customer)

    override fun getAllJobCards(): Flow<List<JobCard>> = appDao.getAllJobCards()
    override suspend fun getJobCardById(id: Int): JobCard? = appDao.getJobCardById(id)
    override suspend fun insertJobCard(jobCard: JobCard): Long = appDao.insertJobCard(jobCard)
    override suspend fun updateJobCard(jobCard: JobCard) = appDao.updateJobCard(jobCard)
    override suspend fun deleteJobCard(jobCard: JobCard) = appDao.deleteJobCard(jobCard)

    override fun getAllQuotes(): Flow<List<Quote>> = appDao.getAllQuotes()
    override suspend fun getQuoteById(id: Int): Quote? = appDao.getQuoteById(id)
    override suspend fun insertQuote(quote: Quote): Long = appDao.insertQuote(quote)
    override suspend fun updateQuote(quote: Quote) = appDao.updateQuote(quote)
    override suspend fun deleteQuote(quote: Quote) = appDao.deleteQuote(quote)

    override fun getAllInvoices(): Flow<List<Invoice>> = appDao.getAllInvoices()
    override suspend fun getInvoiceById(id: Int): Invoice? = appDao.getInvoiceById(id)
    override suspend fun insertInvoice(invoice: Invoice): Long = appDao.insertInvoice(invoice)
    override suspend fun updateInvoice(invoice: Invoice) = appDao.updateInvoice(invoice)
    override suspend fun deleteInvoice(invoice: Invoice) = appDao.deleteInvoice(invoice)

    override fun getAllPayments(): Flow<List<PaymentReceived>> = appDao.getAllPayments()
    override suspend fun getPaymentById(id: Int): PaymentReceived? = appDao.getPaymentById(id)
    override suspend fun insertPayment(payment: PaymentReceived): Long = appDao.insertPayment(payment)
    override suspend fun updatePayment(payment: PaymentReceived) = appDao.updatePayment(payment)
    override suspend fun deletePayment(payment: PaymentReceived) = appDao.deletePayment(payment)

    override fun getAllInventoryItems(): Flow<List<InventoryItem>> = appDao.getAllInventoryItems()
    override suspend fun getInventoryItemById(id: Int): InventoryItem? = appDao.getInventoryItemById(id)
    override suspend fun insertInventoryItem(item: InventoryItem): Long = appDao.insertInventoryItem(item)
    override suspend fun updateInventoryItem(item: InventoryItem) = appDao.updateInventoryItem(item)
    override suspend fun deleteInventoryItem(item: InventoryItem) = appDao.deleteInventoryItem(item)

    override fun getAllUsers(): Flow<List<UserEntity>> = appDao.getAllUsers()
    override suspend fun getUserById(id: String): UserEntity? = appDao.getUserById(id)
    override suspend fun getUserByEmail(email: String): UserEntity? = appDao.getUserByEmail(email)
    override suspend fun insertUser(user: UserEntity) = appDao.insertUser(user)
    override suspend fun updateUser(user: UserEntity) = appDao.updateUser(user)

    override fun getUserProfile(userId: String): Flow<UserProfileEntity?> = appDao.getUserProfile(userId)
    override suspend fun getUserProfileSync(userId: String): UserProfileEntity? = appDao.getUserProfileSync(userId)
    override suspend fun insertUserProfile(profile: UserProfileEntity) = appDao.insertUserProfile(profile)

    override fun getAllRoles(): Flow<List<RoleEntity>> = appDao.getAllRoles()
    override fun getUserPermissions(userId: String): Flow<List<String>> = appDao.getUserPermissions(userId)
    override fun getUserRoleNames(userId: String): Flow<List<String>> = appDao.getUserRoleNames(userId)

    override fun getCompanyFlow(id: String): Flow<CompanyEntity?> = appDao.getCompanyFlow(id)
    override suspend fun getCompanySync(id: String): CompanyEntity? = appDao.getCompanySync(id)
    override fun getCompanyProfile(companyId: String): Flow<CompanyProfileEntity?> = appDao.getCompanyProfile(companyId)
    override fun getCompanyBankAccounts(companyId: String): Flow<List<CompanyBankAccountEntity>> = appDao.getCompanyBankAccounts(companyId)

    override suspend fun insertCompany(company: CompanyEntity) = appDao.insertCompany(company)
    override suspend fun insertCompanyProfile(profile: CompanyProfileEntity) = appDao.insertCompanyProfile(profile)
    override suspend fun insertCompanyBankAccount(account: CompanyBankAccountEntity) = appDao.insertCompanyBankAccount(account)

    override fun getAllAuditLogs(): Flow<List<AuditLogEntity>> = appDao.getAllAuditLogs()
    override fun getAllNotifications(): Flow<List<NotificationEntity>> = appDao.getAllNotifications()
    override suspend fun insertAuditLog(log: AuditLogEntity) = appDao.insertAuditLog(log)
    override suspend fun insertNotification(notification: NotificationEntity) = appDao.insertNotification(notification)

    override fun getAllStockTransactions(): Flow<List<StockTransactionEntity>> = appDao.getAllStockTransactions()
    override suspend fun insertStockTransaction(tx: StockTransactionEntity) = appDao.insertStockTransaction(tx)

    override fun getAllPurchaseOrders(): Flow<List<PurchaseOrderEntity>> = appDao.getAllPurchaseOrders()
    override fun getAllCreditNotes(): Flow<List<CreditNoteEntity>> = appDao.getAllCreditNotes()
    override suspend fun insertPurchaseOrder(po: PurchaseOrderEntity) = appDao.insertPurchaseOrder(po)
    override suspend fun insertCreditNote(cn: CreditNoteEntity) = appDao.insertCreditNote(cn)

    override fun getGpsHistory(): Flow<List<GpsHistoryEntity>> = appDao.getGpsHistory()
    override fun getTechnicianRoutes(): Flow<List<TechnicianRouteEntity>> = appDao.getTechnicianRoutes()
    override suspend fun insertGpsHistory(gps: GpsHistoryEntity) = appDao.insertGpsHistory(gps)
    override suspend fun insertTechnicianRoute(route: TechnicianRouteEntity) = appDao.insertTechnicianRoute(route)
}
