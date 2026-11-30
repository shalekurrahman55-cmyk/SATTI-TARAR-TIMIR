package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.entity.*
import com.example.util.DhakaTime
import com.example.util.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

class BuildingRepository(private val db: AppDatabase) {

    private val userDao = db.userDao()
    private val floorAptDao = db.floorApartmentDao()
    private val utilityDao = db.utilityDao()
    private val serviceChargeDao = db.serviceChargeDao()
    private val staffSalaryDao = db.staffSalaryDao()
    private val genLiftDao = db.generatorLiftDao()
    private val financeCalDao = db.financeCalendarDao()
    private val communityDao = db.communityAdminDao()

    // Reactive Streams
    val usersFlow: Flow<List<UserEntity>> = userDao.observeAllUsers()
    val floorsFlow: Flow<List<FloorEntity>> = floorAptDao.observeFloors()
    val apartmentsFlow: Flow<List<ApartmentEntity>> = floorAptDao.observeApartments()
    val apartmentHistoryFlow: Flow<List<ApartmentHistoryEntity>> = floorAptDao.observeAllApartmentHistory()
    val gasReadingsFlow: Flow<List<GasReadingEntity>> = utilityDao.observeGasReadings()
    val descoReadingsFlow: Flow<List<DescoReadingEntity>> = utilityDao.observeDescoReadings()
    val serviceChargesFlow: Flow<List<ServiceChargeEntity>> = serviceChargeDao.observeServiceCharges()
    val serviceChargePaymentsFlow: Flow<List<ServiceChargePaymentEntity>> = serviceChargeDao.observePayments()
    val staffFlow: Flow<List<StaffEntity>> = staffSalaryDao.observeStaff()
    val salaryRecordsFlow: Flow<List<SalaryRecordEntity>> = staffSalaryDao.observeSalaryRecords()
    val fuelPurchasesFlow: Flow<List<FuelPurchaseEntity>> = genLiftDao.observeFuelPurchases()
    val fuelConsumptionFlow: Flow<List<FuelConsumptionEntity>> = genLiftDao.observeFuelConsumptions()
    val generatorMaintenanceFlow: Flow<List<GeneratorMaintenanceEntity>> = genLiftDao.observeGeneratorMaintenance()
    val liftsFlow: Flow<List<LiftRecordEntity>> = genLiftDao.observeLifts()
    val liftServicesFlow: Flow<List<LiftServiceEntity>> = genLiftDao.observeLiftServices()
    val transactionsFlow: Flow<List<TransactionEntity>> = financeCalDao.observeTransactions()
    val openingBalancesFlow: Flow<List<OpeningBalanceEntity>> = financeCalDao.observeOpeningBalances()
    val calendarEventsFlow: Flow<List<CalendarEventEntity>> = financeCalDao.observeCalendarEvents()
    val notificationsFlow: Flow<List<NotificationEntity>> = communityDao.observeNotifications()
    val complaintsFlow: Flow<List<ComplaintEntity>> = communityDao.observeComplaints()
    val noticesFlow: Flow<List<BuildingNoticeEntity>> = communityDao.observeNotices()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = communityDao.observeAuditLogs()
    val settingsFlow: Flow<BuildingSettingsEntity> = communityDao.observeSettings().map { it ?: BuildingSettingsEntity() }

    suspend fun ensureDefaultSettings() {
        if (communityDao.getSettingsOnce() == null) {
            communityDao.upsertSettings(BuildingSettingsEntity())
        }
    }

    suspend fun hasAnyUsers(): Boolean = userDao.countUsers() > 0

    suspend fun getUserById(id: Long): UserEntity? = userDao.getById(id)

    suspend fun registerFirstSuperAdmin(
        fullName: String,
        email: String,
        phone: String,
        password: String
    ): Result<UserEntity> {
        return try {
            require(fullName.isNotBlank()) { "Name required" }
            require(email.isNotBlank()) { "Email required" }
            require(PasswordHasher.isStrongPassword(password)) {
                "Password must be at least 6 characters with letters and numbers"
            }
            if (userDao.countUsers() > 0) {
                return Result.failure(IllegalStateException("Super Admin already exists"))
            }
            val user = UserEntity(
                fullName = fullName.trim(),
                email = email.trim(),
                phone = phone.trim(),
                passwordHash = PasswordHasher.hashPassword(password),
                role = UserRole.SUPER_ADMIN,
                isActive = true
            )
            val newId = userDao.insert(user)
            val created = user.copy(id = newId)
            ensureDefaultSettings()
            logAudit(created, "REGISTER_ADMIN", "User", "Initial Super Admin created: ${created.email}")
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(email: String, password: String): Result<UserEntity> {
        return try {
            val user = userDao.getByEmail(email.trim())
                ?: return Result.failure(IllegalArgumentException("Account not found"))
            if (!user.isActive) {
                return Result.failure(IllegalStateException("Account is deactivated"))
            }
            if (!PasswordHasher.verifyPassword(password, user.passwordHash)) {
                return Result.failure(IllegalArgumentException("Invalid password"))
            }
            logAudit(user, "LOGIN", "Auth", "User signed in")
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createUser(
        actor: UserEntity,
        fullName: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole,
        linkedApartmentId: Long?
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageUsersAndSettings(actor.role)) { "Unauthorized" }
            require(fullName.isNotBlank() && email.isNotBlank()) { "Name and email required" }
            require(PasswordHasher.isStrongPassword(password)) {
                "Password must be >= 6 chars with letters & numbers"
            }
            if (userDao.getByEmail(email.trim()) != null) {
                return Result.failure(IllegalStateException("Email already registered"))
            }
            val newUser = UserEntity(
                fullName = fullName.trim(),
                email = email.trim(),
                phone = phone.trim(),
                passwordHash = PasswordHasher.hashPassword(password),
                role = role,
                linkedApartmentId = if (role == UserRole.RESIDENT) linkedApartmentId else null
            )
            userDao.insert(newUser)
            logAudit(actor, "CREATE_USER", "User", "Created ${role.name}: ${newUser.email}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserStatusAndRole(
        actor: UserEntity,
        target: UserEntity,
        newRole: UserRole,
        linkedApartmentId: Long?,
        isActive: Boolean
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageUsersAndSettings(actor.role)) { "Unauthorized" }
            if (target.id == actor.id && !isActive) {
                return Result.failure(IllegalStateException("Cannot deactivate current active admin"))
            }
            userDao.update(
                target.copy(
                    role = newRole,
                    linkedApartmentId = if (newRole == UserRole.RESIDENT) linkedApartmentId else null,
                    isActive = isActive
                )
            )
            logAudit(actor, "UPDATE_USER", "User", "Updated ${target.email} -> role=${newRole.name}, active=$isActive")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetUserPassword(actor: UserEntity, target: UserEntity, newPassword: String): Result<Unit> {
        return try {
            require(RolePermissions.canManageUsersAndSettings(actor.role) || actor.id == target.id) { "Unauthorized" }
            require(PasswordHasher.isStrongPassword(newPassword)) { "Password must be >= 6 chars with letters & numbers" }
            userDao.update(target.copy(passwordHash = PasswordHasher.hashPassword(newPassword)))
            logAudit(actor, "RESET_PASSWORD", "User", "Password updated for ${target.email}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Floors & Apartments
    suspend fun addFloor(actor: UserEntity, floorNumber: Int, floorName: String, notes: String): Result<Unit> {
        return try {
            require(RolePermissions.canManageFloorsAndApartments(actor.role)) { "Unauthorized" }
            if (floorAptDao.getFloorByNumber(floorNumber) != null) {
                return Result.failure(IllegalStateException("Floor $floorNumber already exists"))
            }
            floorAptDao.insertFloor(
                FloorEntity(
                    floorNumber = floorNumber,
                    floorName = floorName.ifBlank { "তলা $floorNumber / Floor $floorNumber" },
                    notes = notes.trim()
                )
            )
            logAudit(actor, "ADD_FLOOR", "Floor", "Added floor $floorNumber")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteFloor(actor: UserEntity, floor: FloorEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageFloorsAndApartments(actor.role)) { "Unauthorized" }
            floorAptDao.deleteFloorById(floor.id)
            logAudit(actor, "DELETE_FLOOR", "Floor", "Deleted floor ${floor.floorNumber}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveApartment(actor: UserEntity, apartment: ApartmentEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageFloorsAndApartments(actor.role)) { "Unauthorized" }
            require(apartment.apartmentNumber.isNotBlank()) { "Apartment number required" }
            // Ensure floor exists automatically if needed
            if (floorAptDao.getFloorByNumber(apartment.floorNumber) == null) {
                val floorId = floorAptDao.insertFloor(
                    FloorEntity(floorNumber = apartment.floorNumber, floorName = "Floor ${apartment.floorNumber}")
                )
                val updated = apartment.copy(floorId = floorId, updatedAt = DhakaTime.nowMillis())
                val id = floorAptDao.insertApartment(updated)
                recordHistoryIfTenantChanged(null, updated.copy(id = if (updated.id == 0L) id else updated.id))
            } else {
                val existing = if (apartment.id > 0L) floorAptDao.getApartmentById(apartment.id) else null
                val savedApt = apartment.copy(updatedAt = DhakaTime.nowMillis())
                val id = floorAptDao.insertApartment(savedApt)
                recordHistoryIfTenantChanged(existing, savedApt.copy(id = if (savedApt.id == 0L) id else savedApt.id))
            }
            logAudit(actor, if (apartment.id == 0L) "ADD_APARTMENT" else "EDIT_APARTMENT", "Apartment", "Apt ${apartment.apartmentNumber} (Floor ${apartment.floorNumber})")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun recordHistoryIfTenantChanged(old: ApartmentEntity?, new: ApartmentEntity) {
        val oldTenant = old?.tenantFullName?.trim().orEmpty()
        val newTenant = new.tenantFullName.trim()
        if (newTenant.isNotBlank() && (old == null || oldTenant != newTenant || old.moveOutDate != new.moveOutDate)) {
            floorAptDao.insertHistory(
                ApartmentHistoryEntity(
                    apartmentId = new.id,
                    apartmentNumber = new.apartmentNumber,
                    tenantName = newTenant,
                    phoneNumber = new.phoneNumber,
                    moveInDate = new.moveInDate,
                    moveOutDate = new.moveOutDate,
                    notes = new.notes
                )
            )
        }
    }

    suspend fun deleteApartment(actor: UserEntity, apartment: ApartmentEntity): Result<Unit> {
        return try {
            require(RolePermissions.canDeleteFinancialOrMasterRecords(actor.role) || RolePermissions.canManageFloorsAndApartments(actor.role)) { "Unauthorized" }
            floorAptDao.deleteApartmentById(apartment.id)
            logAudit(actor, "DELETE_APARTMENT", "Apartment", "Deleted Apt ${apartment.apartmentNumber}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Gas Readings (never overwrites previous months)
    suspend fun saveGasReading(
        actor: UserEntity,
        apartment: ApartmentEntity,
        month: Int,
        year: Int,
        opening: Double,
        closing: Double,
        ratePerUnit: Double,
        remarks: String,
        editId: Long = 0L
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageUtilities(actor.role)) { "Unauthorized" }
            require(closing >= opening) { "Closing reading must be >= opening reading" }
            val consumption = closing - opening
            val totalCost = consumption * ratePerUnit
            val existing = utilityDao.findGasReading(apartment.id, month, year)
            if (existing != null && existing.id != editId) {
                return Result.failure(IllegalStateException("Gas reading for ${apartment.apartmentNumber} ($month/$year) already exists. Edit existing record instead."))
            }
            val entity = GasReadingEntity(
                id = editId,
                floorNumber = apartment.floorNumber,
                apartmentId = apartment.id,
                apartmentNumber = apartment.apartmentNumber,
                gasMeterNumber = apartment.gasMeterNumber.ifBlank { "N/A" },
                month = month,
                year = year,
                openingReading = opening,
                closingReading = closing,
                consumption = consumption,
                ratePerUnit = ratePerUnit,
                totalCost = totalCost,
                updateDateMillis = DhakaTime.nowMillis(),
                updatedBy = actor.fullName,
                remarks = remarks.trim()
            )
            if (editId == 0L) utilityDao.insertGasReading(entity) else utilityDao.updateGasReading(entity)
            logAudit(actor, "SAVE_GAS", "GasReading", "Apt ${apartment.apartmentNumber} $month/$year: $consumption units")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteGasReading(actor: UserEntity, reading: GasReadingEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageUtilities(actor.role)) { "Unauthorized" }
            utilityDao.deleteGasReading(reading.id)
            logAudit(actor, "DELETE_GAS", "GasReading", "Deleted ${reading.apartmentNumber} ${reading.month}/${reading.year}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // DESCO Readings (separate from Gas)
    suspend fun saveDescoReading(
        actor: UserEntity,
        apartment: ApartmentEntity,
        month: Int,
        year: Int,
        opening: Double,
        closing: Double,
        bill: Double,
        status: PaymentStatus,
        remarks: String,
        editId: Long = 0L
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageUtilities(actor.role)) { "Unauthorized" }
            require(closing >= opening) { "Closing reading must be >= opening reading" }
            val consumption = closing - opening
            val existing = utilityDao.findDescoReading(apartment.id, month, year)
            if (existing != null && existing.id != editId) {
                return Result.failure(IllegalStateException("DESCO reading for ${apartment.apartmentNumber} ($month/$year) already exists"))
            }
            val entity = DescoReadingEntity(
                id = editId,
                floorNumber = apartment.floorNumber,
                apartmentId = apartment.id,
                apartmentNumber = apartment.apartmentNumber,
                descoMeterNumber = apartment.descoMeterNumber.ifBlank { "N/A" },
                month = month,
                year = year,
                openingReading = opening,
                closingReading = closing,
                consumption = consumption,
                electricityBill = bill,
                paymentStatus = status,
                remarks = remarks.trim(),
                updateDateMillis = DhakaTime.nowMillis(),
                updatedBy = actor.fullName
            )
            if (editId == 0L) utilityDao.insertDescoReading(entity) else utilityDao.updateDescoReading(entity)
            logAudit(actor, "SAVE_DESCO", "DescoReading", "Apt ${apartment.apartmentNumber} $month/$year: $consumption kWh, Bill ৳$bill")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDescoReading(actor: UserEntity, reading: DescoReadingEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageUtilities(actor.role)) { "Unauthorized" }
            utilityDao.deleteDescoReading(reading.id)
            logAudit(actor, "DELETE_DESCO", "DescoReading", "Deleted ${reading.apartmentNumber} ${reading.month}/${reading.year}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Service Charges (duplicate prevention + partial/full payment + auto income transaction)
    suspend fun createServiceCharge(
        actor: UserEntity,
        apartment: ApartmentEntity,
        month: Int,
        year: Int,
        monthlyCharge: Double,
        additionalCharges: Double,
        discount: Double,
        remarks: String
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageServiceCharges(actor.role)) { "Unauthorized" }
            if (serviceChargeDao.findServiceCharge(apartment.id, month, year) != null) {
                return Result.failure(IllegalStateException("Service charge already exists for ${apartment.apartmentNumber} ($month/$year)"))
            }
            val totalDue = (monthlyCharge + additionalCharges - discount).coerceAtLeast(0.0)
            val entity = ServiceChargeEntity(
                apartmentId = apartment.id,
                floorNumber = apartment.floorNumber,
                apartmentNumber = apartment.apartmentNumber,
                tenantName = apartment.tenantFullName.ifBlank { "Vacant / Owner" },
                month = month,
                year = year,
                monthlyCharge = monthlyCharge,
                additionalCharges = additionalCharges,
                discount = discount,
                totalDue = totalDue,
                amountPaid = 0.0,
                dueAmount = totalDue,
                paymentStatus = if (totalDue == 0.0) PaymentStatus.PAID else PaymentStatus.UNPAID,
                remarks = remarks.trim()
            )
            serviceChargeDao.insertServiceCharge(entity)
            logAudit(actor, "CREATE_SERVICE_CHARGE", "ServiceCharge", "Apt ${apartment.apartmentNumber} $month/$year: Total ৳$totalDue")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateMonthlyServiceChargesForAll(
        actor: UserEntity,
        apartments: List<ApartmentEntity>,
        month: Int,
        year: Int,
        fallbackAmount: Double
    ): Result<Int> {
        return try {
            require(RolePermissions.canManageServiceCharges(actor.role)) { "Unauthorized" }
            var createdCount = 0
            for (apt in apartments) {
                if (serviceChargeDao.findServiceCharge(apt.id, month, year) == null) {
                    val base = if (apt.defaultServiceCharge > 0.0) apt.defaultServiceCharge else fallbackAmount
                    if (base > 0.0) {
                        serviceChargeDao.insertServiceCharge(
                            ServiceChargeEntity(
                                apartmentId = apt.id,
                                floorNumber = apt.floorNumber,
                                apartmentNumber = apt.apartmentNumber,
                                tenantName = apt.tenantFullName.ifBlank { "Owner" },
                                month = month,
                                year = year,
                                monthlyCharge = base,
                                totalDue = base,
                                amountPaid = 0.0,
                                dueAmount = base,
                                paymentStatus = PaymentStatus.UNPAID
                            )
                        )
                        createdCount++
                    }
                }
            }
            logAudit(actor, "BULK_SERVICE_CHARGE", "ServiceCharge", "Generated $createdCount bills for $month/$year")
            Result.success(createdCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordServiceChargePayment(
        actor: UserEntity,
        charge: ServiceChargeEntity,
        payAmount: Double,
        method: String,
        ref: String,
        remarks: String,
        alsoRecordIncomeTx: Boolean = true
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageServiceCharges(actor.role)) { "Unauthorized" }
            require(payAmount > 0.0) { "Payment amount must be greater than zero" }
            val newPaid = (charge.amountPaid + payAmount).coerceAtMost(charge.totalDue)
            val newDue = (charge.totalDue - newPaid).coerceAtLeast(0.0)
            val newStatus = when {
                newDue <= 0.0 -> PaymentStatus.PAID
                newPaid > 0.0 -> PaymentStatus.PARTIAL
                else -> PaymentStatus.UNPAID
            }
            val now = DhakaTime.nowMillis()
            serviceChargeDao.updateServiceCharge(
                charge.copy(
                    amountPaid = newPaid,
                    dueAmount = newDue,
                    paymentDateMillis = now,
                    paymentMethod = method,
                    paymentStatus = newStatus,
                    transactionRef = ref.trim(),
                    remarks = remarks.ifBlank { charge.remarks }
                )
            )
            val paymentId = serviceChargeDao.insertPayment(
                ServiceChargePaymentEntity(
                    serviceChargeId = charge.id,
                    apartmentId = charge.apartmentId,
                    apartmentNumber = charge.apartmentNumber,
                    month = charge.month,
                    year = charge.year,
                    amount = payAmount,
                    paymentDateMillis = now,
                    paymentMethod = method,
                    transactionRef = ref.trim(),
                    receivedBy = actor.fullName,
                    remarks = remarks.trim()
                )
            )
            if (alsoRecordIncomeTx) {
                insertTransactionInternal(
                    actor = actor,
                    dateMillis = now,
                    month = charge.month,
                    year = charge.year,
                    type = TransactionType.INCOME,
                    category = "Monthly Service Charges",
                    description = "Service Charge - Apt ${charge.apartmentNumber} (${charge.month}/${charge.year})",
                    amount = payAmount,
                    paymentMethod = method,
                    remarks = ref.ifBlank { remarks },
                    sourceRefKey = "SC_PAY_$paymentId"
                )
            }
            logAudit(actor, "PAYMENT_SERVICE_CHARGE", "ServiceCharge", "Apt ${charge.apartmentNumber} paid ৳$payAmount")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteServiceCharge(actor: UserEntity, charge: ServiceChargeEntity): Result<Unit> {
        return try {
            require(RolePermissions.canDeleteFinancialOrMasterRecords(actor.role) || RolePermissions.canManageServiceCharges(actor.role)) { "Unauthorized" }
            serviceChargeDao.deleteServiceCharge(charge.id)
            logAudit(actor, "DELETE_SERVICE_CHARGE", "ServiceCharge", "Deleted ${charge.apartmentNumber} ${charge.month}/${charge.year}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Staff & Salaries (historical records untouched when future salary changes)
    suspend fun saveStaff(actor: UserEntity, staff: StaffEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageStaffSalaries(actor.role)) { "Unauthorized" }
            require(staff.fullName.isNotBlank()) { "Staff name required" }
            if (staff.id == 0L) staffSalaryDao.insertStaff(staff) else staffSalaryDao.updateStaff(staff)
            logAudit(actor, if (staff.id == 0L) "ADD_STAFF" else "EDIT_STAFF", "Staff", "${staff.fullName} (${staff.category.name})")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteStaff(actor: UserEntity, staff: StaffEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageStaffSalaries(actor.role)) { "Unauthorized" }
            staffSalaryDao.deleteStaff(staff.id)
            logAudit(actor, "DELETE_STAFF", "Staff", "Deleted ${staff.fullName}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveSalaryRecord(
        actor: UserEntity,
        staff: StaffEntity,
        month: Int,
        year: Int,
        basic: Double,
        bonus: Double,
        deduction: Double,
        amountPaid: Double,
        method: String,
        remarks: String,
        alsoRecordExpenseTx: Boolean = true,
        editId: Long = 0L
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageStaffSalaries(actor.role)) { "Unauthorized" }
            val existing = staffSalaryDao.findSalaryRecord(staff.id, month, year)
            if (existing != null && existing.id != editId) {
                return Result.failure(IllegalStateException("Salary record already exists for ${staff.fullName} ($month/$year)"))
            }
            val totalPayable = (basic + bonus - deduction).coerceAtLeast(0.0)
            val status = when {
                amountPaid >= totalPayable && totalPayable > 0 -> PaymentStatus.PAID
                amountPaid > 0.0 -> PaymentStatus.PARTIAL
                else -> PaymentStatus.UNPAID
            }
            val now = DhakaTime.nowMillis()
            val record = SalaryRecordEntity(
                id = editId,
                staffId = staff.id,
                staffName = staff.fullName,
                designation = staff.designation,
                category = staff.category,
                month = month,
                year = year,
                basicSalary = basic,
                bonus = bonus,
                deduction = deduction,
                totalPayable = totalPayable,
                amountPaid = amountPaid,
                paymentDateMillis = if (amountPaid > 0.0) now else null,
                paymentMethod = method,
                paymentStatus = status,
                remarks = remarks.trim()
            )
            val id = if (editId == 0L) staffSalaryDao.insertSalaryRecord(record) else {
                staffSalaryDao.updateSalaryRecord(record); editId
            }
            if (alsoRecordExpenseTx && amountPaid > 0.0) {
                val txCat = when (staff.category) {
                    StaffCategory.SECURITY_GUARD -> "Security Guard Salary"
                    StaffCategory.BUILDING_MANAGER -> "Manager Salary"
                    StaffCategory.CLEANER -> "Cleaner Salary"
                    else -> "Other Expenses"
                }
                insertTransactionInternal(
                    actor = actor,
                    dateMillis = now,
                    month = month,
                    year = year,
                    type = TransactionType.EXPENSE,
                    category = txCat,
                    description = "Salary - ${staff.fullName} (${staff.designation}) $month/$year",
                    amount = amountPaid,
                    paymentMethod = method,
                    remarks = remarks,
                    sourceRefKey = "SAL_${id}_$month-$year"
                )
            }
            logAudit(actor, "SAVE_SALARY", "Salary", "${staff.fullName} $month/$year: Payable ৳$totalPayable, Paid ৳$amountPaid")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSalaryRecord(actor: UserEntity, record: SalaryRecordEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageStaffSalaries(actor.role)) { "Unauthorized" }
            staffSalaryDao.deleteSalaryRecord(record.id)
            logAudit(actor, "DELETE_SALARY", "Salary", "Deleted ${record.staffName} ${record.month}/${record.year}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Generator Fuel & Maintenance
    suspend fun addFuelPurchase(
        actor: UserEntity,
        dateMillis: Long,
        fuelType: String,
        liters: Double,
        pricePerLiter: Double,
        supplier: String,
        invoice: String,
        notes: String,
        alsoRecordExpenseTx: Boolean = true
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageGeneratorAndLift(actor.role)) { "Unauthorized" }
            require(liters > 0 && pricePerLiter >= 0) { "Invalid quantity or price" }
            val month = DhakaTime.monthOf(dateMillis)
            val year = DhakaTime.yearOf(dateMillis)
            val totalCost = liters * pricePerLiter
            val purchaseId = genLiftDao.insertFuelPurchase(
                FuelPurchaseEntity(
                    dateMillis = dateMillis,
                    month = month,
                    year = year,
                    fuelType = fuelType.ifBlank { "Diesel" },
                    quantityLiters = liters,
                    pricePerLiter = pricePerLiter,
                    totalCost = totalCost,
                    supplierName = supplier.trim(),
                    invoiceNumber = invoice.trim(),
                    notes = notes.trim()
                )
            )
            // Also update fuel balance log automatically by adding a fuelAdded entry
            val latest = genLiftDao.getLatestFuelConsumption()
            val opening = latest?.closingBalance ?: 0.0
            genLiftDao.insertFuelConsumption(
                FuelConsumptionEntity(
                    dateMillis = dateMillis,
                    month = month,
                    year = year,
                    openingBalance = opening,
                    fuelAdded = liters,
                    fuelConsumed = 0.0,
                    closingBalance = opening + liters,
                    runningHours = 0.0,
                    notes = "Fuel purchase ($invoice)"
                )
            )
            if (alsoRecordExpenseTx && totalCost > 0.0) {
                insertTransactionInternal(
                    actor = actor,
                    dateMillis = dateMillis,
                    month = month,
                    year = year,
                    type = TransactionType.EXPENSE,
                    category = "Generator Fuel",
                    description = "Generator Fuel Purchase ($liters L @ ৳$pricePerLiter)",
                    amount = totalCost,
                    paymentMethod = "Cash",
                    remarks = supplier,
                    sourceRefKey = "FUEL_PUR_$purchaseId"
                )
            }
            logAudit(actor, "ADD_FUEL_PURCHASE", "Generator", "Purchased $liters L (৳$totalCost)")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addFuelConsumption(
        actor: UserEntity,
        dateMillis: Long,
        openingBalance: Double,
        fuelAdded: Double,
        fuelConsumed: Double,
        runningHours: Double,
        isAuthorizedCorrection: Boolean,
        notes: String
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageGeneratorAndLift(actor.role)) { "Unauthorized" }
            val closing = openingBalance + fuelAdded - fuelConsumed
            if (closing < 0.0 && !(isAuthorizedCorrection && RolePermissions.canAuthorizeFuelCorrection(actor.role))) {
                return Result.failure(IllegalStateException("Fuel balance cannot become negative without an authorized correction entry"))
            }
            val month = DhakaTime.monthOf(dateMillis)
            val year = DhakaTime.yearOf(dateMillis)
            genLiftDao.insertFuelConsumption(
                FuelConsumptionEntity(
                    dateMillis = dateMillis,
                    month = month,
                    year = year,
                    openingBalance = openingBalance,
                    fuelAdded = fuelAdded,
                    fuelConsumed = fuelConsumed,
                    closingBalance = closing,
                    runningHours = runningHours,
                    isAuthorizedCorrection = isAuthorizedCorrection,
                    notes = notes.trim()
                )
            )
            logAudit(actor, "ADD_FUEL_CONSUMPTION", "Generator", "Consumed $fuelConsumed L, Closing $closing L")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addGeneratorMaintenance(
        actor: UserEntity,
        dateMillis: Long,
        type: String,
        provider: String,
        cost: Double,
        nextDateMillis: Long?,
        remarks: String,
        alsoRecordExpenseTx: Boolean = true
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageGeneratorAndLift(actor.role)) { "Unauthorized" }
            val id = genLiftDao.insertGeneratorMaintenance(
                GeneratorMaintenanceEntity(
                    maintenanceDateMillis = dateMillis,
                    maintenanceType = type.trim(),
                    serviceProvider = provider.trim(),
                    totalCost = cost,
                    nextMaintenanceDateMillis = nextDateMillis,
                    remarks = remarks.trim()
                )
            )
            if (alsoRecordExpenseTx && cost > 0.0) {
                insertTransactionInternal(
                    actor = actor,
                    dateMillis = dateMillis,
                    month = DhakaTime.monthOf(dateMillis),
                    year = DhakaTime.yearOf(dateMillis),
                    type = TransactionType.EXPENSE,
                    category = "Generator Maintenance",
                    description = "Generator Maintenance: $type ($provider)",
                    amount = cost,
                    paymentMethod = "Cash",
                    remarks = remarks,
                    sourceRefKey = "GEN_MAINT_$id"
                )
            }
            logAudit(actor, "ADD_GEN_MAINT", "Generator", "$type - ৳$cost")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Lifts
    suspend fun saveLift(actor: UserEntity, lift: LiftRecordEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageGeneratorAndLift(actor.role)) { "Unauthorized" }
            require(lift.liftName.isNotBlank()) { "Lift name required" }
            if (lift.id == 0L) genLiftDao.insertLift(lift) else genLiftDao.updateLift(lift)
            logAudit(actor, "SAVE_LIFT", "Lift", lift.liftName)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addLiftService(
        actor: UserEntity,
        service: LiftServiceEntity,
        alsoRecordExpenseTx: Boolean = true
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageGeneratorAndLift(actor.role)) { "Unauthorized" }
            val id = genLiftDao.insertLiftService(service)
            if (alsoRecordExpenseTx && service.serviceCost > 0.0) {
                insertTransactionInternal(
                    actor = actor,
                    dateMillis = service.lastServiceDateMillis,
                    month = DhakaTime.monthOf(service.lastServiceDateMillis),
                    year = DhakaTime.yearOf(service.lastServiceDateMillis),
                    type = TransactionType.EXPENSE,
                    category = "Lift Servicing",
                    description = "${service.liftName} - ${service.serviceType}",
                    amount = service.serviceCost,
                    paymentMethod = "Cash",
                    remarks = service.partsReplaced,
                    sourceRefKey = "LIFT_SVC_$id"
                )
            }
            logAudit(actor, "ADD_LIFT_SERVICE", "Lift", "${service.liftName}: ${service.serviceType}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLiftService(actor: UserEntity, service: LiftServiceEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageGeneratorAndLift(actor.role)) { "Unauthorized" }
            genLiftDao.deleteLiftService(service.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Transactions & Opening Balance
    suspend fun saveTransaction(
        actor: UserEntity,
        dateMillis: Long,
        type: TransactionType,
        category: String,
        description: String,
        amount: Double,
        paymentMethod: String,
        attachmentUri: String,
        remarks: String
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageTransactions(actor.role)) { "Unauthorized" }
            require(amount > 0.0 && description.isNotBlank()) { "Amount and description required" }
            val month = DhakaTime.monthOf(dateMillis)
            val year = DhakaTime.yearOf(dateMillis)
            insertTransactionInternal(
                actor = actor,
                dateMillis = dateMillis,
                month = month,
                year = year,
                type = type,
                category = category,
                description = description.trim(),
                amount = amount,
                paymentMethod = paymentMethod,
                attachmentUri = attachmentUri,
                remarks = remarks.trim(),
                sourceRefKey = ""
            )
            logAudit(actor, "ADD_TRANSACTION", "Finance", "${type.name} ৳$amount ($category)")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun insertTransactionInternal(
        actor: UserEntity,
        dateMillis: Long,
        month: Int,
        year: Int,
        type: TransactionType,
        category: String,
        description: String,
        amount: Double,
        paymentMethod: String,
        attachmentUri: String = "",
        remarks: String = "",
        sourceRefKey: String = ""
    ) {
        if (sourceRefKey.isNotBlank() && financeCalDao.findBySourceRef(sourceRefKey) != null) {
            return // Prevent duplicate auto-generated transactions
        }
        val code = "TX-${year}${month.toString().padStart(2, '0')}-${UUID.randomUUID().toString().take(6).uppercase()}"
        financeCalDao.insertTransaction(
            TransactionEntity(
                transactionCode = code,
                dateMillis = dateMillis,
                month = month,
                year = year,
                type = type,
                category = category,
                description = description,
                amount = amount,
                paymentMethod = paymentMethod,
                attachmentUri = attachmentUri,
                enteredBy = actor.fullName,
                remarks = remarks,
                sourceRefKey = sourceRefKey
            )
        )
    }

    suspend fun deleteTransaction(actor: UserEntity, tx: TransactionEntity): Result<Unit> {
        return try {
            require(RolePermissions.canDeleteFinancialOrMasterRecords(actor.role) || RolePermissions.canManageTransactions(actor.role)) { "Unauthorized" }
            financeCalDao.deleteTransaction(tx.id)
            logAudit(actor, "DELETE_TRANSACTION", "Finance", "Deleted ${tx.transactionCode} (৳${tx.amount})")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setOpeningBalance(actor: UserEntity, month: Int, year: Int, amount: Double): Result<Unit> {
        return try {
            require(RolePermissions.canManageTransactions(actor.role)) { "Unauthorized" }
            val key = "$year-${month.toString().padStart(2, '0')}"
            financeCalDao.upsertOpeningBalance(
                OpeningBalanceEntity(
                    periodKey = key,
                    month = month,
                    year = year,
                    openingBalance = amount,
                    enteredBy = actor.fullName
                )
            )
            logAudit(actor, "SET_OPENING_BALANCE", "Finance", "$key -> ৳$amount")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Calendar Events
    suspend fun addCalendarEvent(
        actor: UserEntity,
        title: String,
        description: String,
        dateMillis: Long,
        type: CalendarEventType,
        reminderEnabled: Boolean
    ): Result<Unit> {
        return try {
            require(title.isNotBlank()) { "Event title required" }
            financeCalDao.insertCalendarEvent(
                CalendarEventEntity(
                    title = title.trim(),
                    description = description.trim(),
                    eventDateMillis = dateMillis,
                    month = DhakaTime.monthOf(dateMillis),
                    year = DhakaTime.yearOf(dateMillis),
                    eventType = type,
                    reminderEnabled = reminderEnabled,
                    createdBy = actor.fullName
                )
            )
            logAudit(actor, "ADD_CALENDAR_EVENT", "Calendar", title)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCalendarEvent(actor: UserEntity, event: CalendarEventEntity): Result<Unit> {
        return try {
            financeCalDao.deleteCalendarEvent(event.id)
            logAudit(actor, "DELETE_CALENDAR_EVENT", "Calendar", event.title)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Notices & Complaints & Notifications
    suspend fun publishNotice(actor: UserEntity, title: String, content: String, priority: NoticePriority): Result<Unit> {
        return try {
            require(RolePermissions.canPublishNotices(actor.role)) { "Unauthorized" }
            require(title.isNotBlank() && content.isNotBlank()) { "Title and content required" }
            communityDao.insertNotice(
                BuildingNoticeEntity(
                    title = title.trim(),
                    content = content.trim(),
                    priority = priority,
                    publishedBy = actor.fullName,
                    publishedDateMillis = DhakaTime.nowMillis()
                )
            )
            communityDao.insertNotification(
                NotificationEntity(
                    title = title.trim(),
                    message = content.trim(),
                    category = "Notice",
                    targetRole = "ALL"
                )
            )
            logAudit(actor, "PUBLISH_NOTICE", "Notice", title)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(actor: UserEntity, notice: BuildingNoticeEntity): Result<Unit> {
        return try {
            require(RolePermissions.canPublishNotices(actor.role)) { "Unauthorized" }
            communityDao.deleteNotice(notice.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitComplaint(
        actor: UserEntity,
        apartmentNumber: String,
        category: ComplaintCategory,
        description: String,
        imageUri: String
    ): Result<Unit> {
        return try {
            require(description.isNotBlank()) { "Complaint description required" }
            communityDao.insertComplaint(
                ComplaintEntity(
                    residentUserId = actor.id,
                    residentName = actor.fullName,
                    apartmentNumber = apartmentNumber.ifBlank { "General" },
                    category = category,
                    description = description.trim(),
                    imageUri = imageUri,
                    submissionDateMillis = DhakaTime.nowMillis()
                )
            )
            communityDao.insertNotification(
                NotificationEntity(
                    title = "New Complaint (${apartmentNumber.ifBlank { "General" }})",
                    message = description.take(120),
                    category = "Complaint",
                    targetRole = "BUILDING_MANAGER"
                )
            )
            logAudit(actor, "SUBMIT_COMPLAINT", "Complaint", "${category.name} - $apartmentNumber")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateComplaintStatus(
        actor: UserEntity,
        complaint: ComplaintEntity,
        status: ComplaintStatus,
        response: String
    ): Result<Unit> {
        return try {
            require(RolePermissions.canManageComplaints(actor.role)) { "Unauthorized" }
            communityDao.updateComplaint(
                complaint.copy(
                    status = status,
                    adminResponse = response.trim(),
                    updatedAt = DhakaTime.nowMillis()
                )
            )
            logAudit(actor, "UPDATE_COMPLAINT", "Complaint", "#${complaint.id} -> ${status.name}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(id: Long) = communityDao.markNotificationRead(id)
    suspend fun markAllNotificationsRead() = communityDao.markAllNotificationsRead()

    suspend fun updateSettings(actor: UserEntity, settings: BuildingSettingsEntity): Result<Unit> {
        return try {
            require(RolePermissions.canManageUsersAndSettings(actor.role)) { "Unauthorized" }
            communityDao.upsertSettings(settings.copy(id = 1))
            logAudit(actor, "UPDATE_SETTINGS", "Settings", "Updated building & notification settings")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackupJson(actor: UserEntity, jsonString: String): Result<String> {
        return try {
            require(RolePermissions.canManageUsersAndSettings(actor.role)) { "Unauthorized" }
            val root = JSONObject(jsonString)
            if (root.has("settings")) {
                val s = root.getJSONObject("settings")
                val cur = communityDao.getSettingsOnce() ?: BuildingSettingsEntity()
                communityDao.upsertSettings(
                    cur.copy(
                        buildingNameBn = s.optString("buildingNameBn", cur.buildingNameBn),
                        buildingNameEn = s.optString("buildingNameEn", cur.buildingNameEn),
                        address = s.optString("address", cur.address),
                        mapsUrl = s.optString("mapsUrl", cur.mapsUrl),
                        calendarStartYear = s.optInt("calendarStartYear", cur.calendarStartYear),
                        calendarEndYear = s.optInt("calendarEndYear", cur.calendarEndYear),
                        financialYearStartMonth = s.optInt("financialYearStartMonth", cur.financialYearStartMonth),
                        gasNotifyDay = s.optInt("gasNotifyDay", cur.gasNotifyDay),
                        descoNotifyDay = s.optInt("descoNotifyDay", cur.descoNotifyDay),
                        serviceChargeNotifyDay = s.optInt("serviceChargeNotifyDay", cur.serviceChargeNotifyDay),
                        salaryNotifyDay = s.optInt("salaryNotifyDay", cur.salaryNotifyDay),
                        lowFuelThresholdLiters = s.optDouble("lowFuelThresholdLiters", cur.lowFuelThresholdLiters),
                        liftReminderDaysBefore = s.optInt("liftReminderDaysBefore", cur.liftReminderDaysBefore)
                    )
                )
            }
            var count = 0
            root.optJSONArray("floors")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val num = o.getInt("floorNumber")
                    if (floorAptDao.getFloorByNumber(num) == null) {
                        floorAptDao.insertFloor(
                            FloorEntity(
                                floorNumber = num,
                                floorName = o.optString("floorName", "Floor $num"),
                                notes = o.optString("notes", "")
                            )
                        )
                        count++
                    }
                }
            }
            root.optJSONArray("apartments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val fNum = o.getInt("floorNumber")
                    val floor = floorAptDao.getFloorByNumber(fNum)
                    val fId = floor?.id ?: floorAptDao.insertFloor(FloorEntity(floorNumber = fNum, floorName = "Floor $fNum"))
                    floorAptDao.insertApartment(
                        ApartmentEntity(
                            floorId = fId,
                            floorNumber = fNum,
                            apartmentNumber = o.getString("apartmentNumber"),
                            sizeSqFt = o.optDouble("sizeSqFt", 0.0),
                            status = enumValues<ApartmentStatus>().firstOrNull { it.name == o.optString("status") } ?: ApartmentStatus.VACANT,
                            tenantFullName = o.optString("tenantFullName", ""),
                            phoneNumber = o.optString("phoneNumber", ""),
                            altPhoneNumber = o.optString("altPhoneNumber", ""),
                            familyMembersCount = o.optInt("familyMembersCount", 0),
                            moveInDate = o.optString("moveInDate", ""),
                            moveOutDate = o.optString("moveOutDate", ""),
                            gasMeterNumber = o.optString("gasMeterNumber", ""),
                            descoMeterNumber = o.optString("descoMeterNumber", ""),
                            defaultServiceCharge = o.optDouble("defaultServiceCharge", 0.0),
                            notes = o.optString("notes", "")
                        )
                    )
                    count++
                }
            }
            root.optJSONArray("notices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    communityDao.insertNotice(
                        BuildingNoticeEntity(
                            title = o.getString("title"),
                            content = o.getString("content"),
                            priority = enumValues<NoticePriority>().firstOrNull { it.name == o.optString("priority") } ?: NoticePriority.NORMAL,
                            publishedBy = o.optString("publishedBy", actor.fullName),
                            publishedDateMillis = o.optLong("publishedDateMillis", DhakaTime.nowMillis())
                        )
                    )
                    count++
                }
            }
            root.optJSONArray("transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    financeCalDao.insertTransaction(
                        TransactionEntity(
                            transactionCode = o.optString("transactionCode", "TX-RESTORED-$i"),
                            dateMillis = o.optLong("dateMillis", DhakaTime.nowMillis()),
                            month = o.optInt("month", DhakaTime.currentMonth()),
                            year = o.optInt("year", DhakaTime.currentYear()),
                            type = enumValues<TransactionType>().firstOrNull { it.name == o.optString("type") } ?: TransactionType.EXPENSE,
                            category = o.optString("category", "Other"),
                            description = o.optString("description", "Restored"),
                            amount = o.optDouble("amount", 0.0),
                            paymentMethod = o.optString("paymentMethod", "Cash"),
                            enteredBy = o.optString("enteredBy", actor.fullName),
                            remarks = o.optString("remarks", ""),
                            sourceRefKey = o.optString("sourceRefKey", "")
                        )
                    )
                    count++
                }
            }
            logAudit(actor, "RESTORE_BACKUP", "Settings", "Restored $count records from JSON backup")
            Result.success("Restored settings & $count records")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun logAudit(actor: UserEntity, action: String, entityType: String, details: String) {
        communityDao.insertAuditLog(
            AuditLogEntity(
                userId = actor.id,
                userName = actor.fullName,
                userRole = actor.role.name,
                action = action,
                entityType = entityType,
                details = details,
                timestampMillis = DhakaTime.nowMillis()
            )
        )
    }
}
