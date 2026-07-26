package com.example.data

import com.example.data.model.*
import kotlinx.coroutines.flow.firstOrNull
import java.util.UUID

object DatabaseSeeder {

    suspend fun seedInitialDataIfEmpty(appDao: AppDao) {
        // Seed Company
        val existingCompany = appDao.getCompanySync("DEFAULT_COMPANY")
        if (existingCompany == null) {
            val company = CompanyEntity(
                id = "DEFAULT_COMPANY",
                companyName = "Strativa Consulting (Pty) Ltd",
                tradingName = "Strativa Consulting",
                legalName = "Strativa Consulting Proprietary Limited",
                registrationNumber = "2018/392019/07",
                vatNumber = "4980291032",
                taxNumber = "9820192011",
                email = "accounts@strativa.co.za",
                phone = "+27 11 802 4500",
                mobile = "+27 82 555 0192",
                whatsapp = "+27 82 555 0192",
                website = "www.strativaconsulting.co.za",
                addressLine1 = "Building 4, Sandton Tech Park",
                addressLine2 = "128 Rivonia Road",
                suburb = "Sandton",
                city = "Johannesburg",
                province = "Gauteng",
                postalCode = "2196",
                country = "South Africa",
                currency = "ZAR",
                locale = "en-ZA",
                timezone = "Africa/Johannesburg"
            )
            appDao.insertCompany(company)

            val profile = CompanyProfileEntity(
                companyId = "DEFAULT_COMPANY",
                companyDescription = "Enterprise Field Service Management, Technical Operations & Billing",
                primaryContactName = "Kagiso Mokoena",
                primaryContactPhone = "+27 11 802 4500",
                primaryContactEmail = "k.mokoena@strativa.co.za",
                supportEmail = "support@strativa.co.za",
                defaultPaymentTerms = "30 Days Net",
                defaultTaxRate = 15.0
            )
            appDao.insertCompanyProfile(profile)

            val bank = CompanyBankAccountEntity(
                companyId = "DEFAULT_COMPANY",
                bankName = "First National Bank (FNB)",
                accountName = "Strativa Consulting (Pty) Ltd",
                accountNumber = "62810492019",
                branchName = "Corporate Sandton",
                branchCode = "250655",
                accountType = "Cheque Account",
                swiftCode = "FIRNZAJJ",
                isPrimary = true
            )
            appDao.insertCompanyBankAccount(bank)
        }

        // Seed Roles & Permissions
        val rolesList = appDao.getAllRoles().firstOrNull() ?: emptyList()
        if (rolesList.isEmpty()) {
            val adminRole = RoleEntity(id = "ROLE_ADMIN", name = "Administrator", description = "Full System Access")
            val managerRole = RoleEntity(id = "ROLE_MANAGER", name = "Manager", description = "Managerial & Operational Access")
            val techRole = RoleEntity(id = "ROLE_TECH", name = "Technician", description = "Field Operations & Job Cards")
            val officeRole = RoleEntity(id = "ROLE_OFFICE", name = "Office Staff", description = "Billing & Support Access")
            val readOnlyRole = RoleEntity(id = "ROLE_READONLY", name = "Read Only", description = "View-Only Access")

            appDao.insertRole(adminRole)
            appDao.insertRole(managerRole)
            appDao.insertRole(techRole)
            appDao.insertRole(officeRole)
            appDao.insertRole(readOnlyRole)

            val permissions = listOf(
                PermissionEntity(code = "DASHBOARD_VIEW", name = "View Dashboard", category = "DASHBOARD"),
                PermissionEntity(code = "USERS_VIEW", name = "View Users", category = "USERS"),
                PermissionEntity(code = "USERS_EDIT", name = "Edit Users", category = "USERS"),
                PermissionEntity(code = "CUSTOMERS_VIEW", name = "View Customers", category = "CUSTOMERS"),
                PermissionEntity(code = "CUSTOMERS_CREATE", name = "Create Customers", category = "CUSTOMERS"),
                PermissionEntity(code = "QUOTES_VIEW", name = "View Quotes", category = "QUOTES"),
                PermissionEntity(code = "QUOTES_CREATE", name = "Create Quotes", category = "QUOTES"),
                PermissionEntity(code = "JOBCARDS_VIEW", name = "View Job Cards", category = "JOBCARDS"),
                PermissionEntity(code = "JOBCARDS_CREATE", name = "Create Job Cards", category = "JOBCARDS"),
                PermissionEntity(code = "INVOICES_VIEW", name = "View Invoices", category = "INVOICES"),
                PermissionEntity(code = "INVOICES_CREATE", name = "Create Invoices", category = "INVOICES"),
                PermissionEntity(code = "PAYMENTS_VIEW", name = "View Payments", category = "PAYMENTS"),
                PermissionEntity(code = "INVENTORY_VIEW", name = "View Inventory", category = "INVENTORY"),
                PermissionEntity(code = "REPORTS_VIEW", name = "View Reports", category = "REPORTS"),
                PermissionEntity(code = "MAPS_VIEW", name = "View Maps & GPS", category = "MAPS"),
                PermissionEntity(code = "COMPANY_VIEW", name = "View Company Settings", category = "COMPANY"),
                PermissionEntity(code = "BANKING_VIEW", name = "View Banking Details", category = "COMPANY")
            )

            permissions.forEach { appDao.insertPermission(it) }

            permissions.forEach { p ->
                appDao.insertRolePermission(RolePermissionEntity(roleId = "ROLE_ADMIN", permissionCode = p.code))
            }
        }

        // Seed Users
        val usersList = appDao.getAllUsers().firstOrNull() ?: emptyList()
        if (usersList.isEmpty()) {
            val adminUser = UserEntity(
                id = "USER_ADMIN_01",
                email = "admin@strativa.co.za",
                passwordHash = "SHA256_HASH_PROTECTED",
                accountStatus = "ACTIVE"
            )
            appDao.insertUser(adminUser)

            val adminProfile = UserProfileEntity(
                userId = "USER_ADMIN_01",
                firstName = "Kagiso",
                lastName = "Mokoena",
                displayName = "Kagiso Mokoena",
                jobTitle = "Chief Operating Officer",
                employeeNumber = "EMP-001",
                department = "Executive Management",
                primaryPhone = "+27 11 802 4500",
                whatsappNumber = "+27 82 555 0192",
                email = "k.mokoena@strativa.co.za",
                city = "Johannesburg",
                province = "Gauteng"
            )
            appDao.insertUserProfile(adminProfile)
            appDao.insertUserRole(UserRoleEntity(userId = "USER_ADMIN_01", roleId = "ROLE_ADMIN"))

            val techUser = UserEntity(
                id = "USER_TECH_01",
                email = "sibusiso@strativa.co.za",
                passwordHash = "SHA256_HASH_PROTECTED",
                accountStatus = "ACTIVE"
            )
            appDao.insertUser(techUser)

            val techProfile = UserProfileEntity(
                userId = "USER_TECH_01",
                firstName = "Sibusiso",
                lastName = "Dlamini",
                displayName = "Sibusiso Dlamini",
                jobTitle = "Lead Field Specialist",
                employeeNumber = "EMP-004",
                department = "Field Engineering",
                primaryPhone = "+27 82 998 1234",
                whatsappNumber = "+27 82 998 1234",
                email = "sibusiso@strativa.co.za",
                city = "Midrand",
                province = "Gauteng"
            )
            appDao.insertUserProfile(techProfile)
            appDao.insertUserRole(UserRoleEntity(userId = "USER_TECH_01", roleId = "ROLE_TECH"))
        }

        // Seed Audit Logs & Notifications
        val notifications = appDao.getAllNotifications().firstOrNull() ?: emptyList()
        if (notifications.isEmpty()) {
            appDao.insertNotification(
                NotificationEntity(
                    userId = "USER_ADMIN_01",
                    type = "JOB_ASSIGNED",
                    title = "New Emergency Dispatch",
                    message = "Job Card JOB-1004 dispatched for Vodacom Midrand Data Centre.",
                    priority = "HIGH"
                )
            )
            appDao.insertNotification(
                NotificationEntity(
                    userId = "USER_ADMIN_01",
                    type = "PAYMENT_REMINDER",
                    title = "Payment Received",
                    message = "R 28,750.00 received from Sasol Secunda (INV-1002).",
                    priority = "NORMAL"
                )
            )
            appDao.insertAuditLog(
                AuditLogEntity(
                    userId = "USER_ADMIN_01",
                    userName = "Kagiso Mokoena",
                    action = "INITIALIZE_DATABASE",
                    entityType = "SYSTEM",
                    metadata = "Multi-tenant company database schema v4 initialized"
                )
            )
        }
    }
}
