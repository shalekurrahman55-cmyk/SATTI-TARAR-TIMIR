package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.local.entity.*
import com.example.data.repository.BuildingRepository
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DhakaTime
import com.example.util.ExportHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Loading : AuthUiState
    data object NeedsFirstAdminSetup : AuthUiState
    data object Unauthenticated : AuthUiState
    data class Authenticated(val user: UserEntity) : AuthUiState
}

data class SmartAlert(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val detailBn: String,
    val detailEn: String,
    val isUrgent: Boolean
)

class BuildingViewModel(
    private val repo: BuildingRepository,
    private val prefs: SessionPreferences
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Loading)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    val language: StateFlow<AppLanguage> = prefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.BN)

    val darkMode: StateFlow<Boolean> = prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _selectedMonth = MutableStateFlow(DhakaTime.currentMonth())
    val selectedMonth: StateFlow<Int> = _selectedMonth.asStateFlow()

    private val _selectedYear = MutableStateFlow(DhakaTime.currentYear().coerceAtLeast(2026))
    val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>()
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    // Reactive Database Streams
    val settings = repo.settingsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuildingSettingsEntity())
    val users = repo.usersFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val floors = repo.floorsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val apartments = repo.apartmentsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val apartmentHistory = repo.apartmentHistoryFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val gasReadings = repo.gasReadingsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val descoReadings = repo.descoReadingsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val serviceCharges = repo.serviceChargesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val serviceChargePayments = repo.serviceChargePaymentsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val staff = repo.staffFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val salaryRecords = repo.salaryRecordsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val fuelPurchases = repo.fuelPurchasesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val fuelConsumptions = repo.fuelConsumptionFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val generatorMaintenance = repo.generatorMaintenanceFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lifts = repo.liftsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val liftServices = repo.liftServicesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactions = repo.transactionsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val openingBalances = repo.openingBalancesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val calendarEvents = repo.calendarEventsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notifications = repo.notificationsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val complaints = repo.complaintsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notices = repo.noticesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val auditLogs = repo.auditLogsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smartAlerts: StateFlow<List<SmartAlert>> = combine(
        fuelConsumptions,
        liftServices,
        serviceCharges,
        complaints,
        settings
    ) { fuels, liftsSvc, charges, compList, cfg ->
        val alerts = mutableListOf<SmartAlert>()
        val currentFuel = fuels.firstOrNull()?.closingBalance ?: 0.0
        if (fuels.isNotEmpty() && currentFuel <= cfg.lowFuelThresholdLiters) {
            alerts += SmartAlert(
                id = "low_fuel",
                titleBn = "জেনারেটর জ্বালানি কম",
                titleEn = "Low Generator Fuel",
                detailBn = "বর্তমান জ্বালানি ব্যালেন্স ${DhakaTime.toBanglaDigits(currentFuel.toString())} লিটার",
                detailEn = "Current fuel balance is $currentFuel L (threshold ${cfg.lowFuelThresholdLiters} L)",
                isUrgent = true
            )
        }
        val now = DhakaTime.nowMillis()
        val windowMs = cfg.liftReminderDaysBefore * 86_400_000L
        liftsSvc.forEach { svc ->
            if (svc.nextServiceDateMillis in 1..now) {
                alerts += SmartAlert(
                    id = "lift_overdue_${svc.id}",
                    titleBn = "লিফট সার্ভিসিং বাকি: ${svc.liftName}",
                    titleEn = "Overdue Lift Service: ${svc.liftName}",
                    detailBn = "নির্ধারিত তারিখ অতিক্রম করেছে (${DhakaTime.formatDate(svc.nextServiceDateMillis, AppLanguage.BN)})",
                    detailEn = "Due date passed (${DhakaTime.formatDate(svc.nextServiceDateMillis, AppLanguage.EN)})",
                    isUrgent = true
                )
            } else if (svc.nextServiceDateMillis in now..(now + windowMs)) {
                alerts += SmartAlert(
                    id = "lift_upcoming_${svc.id}",
                    titleBn = "আসন্ন লিফট সার্ভিসিং: ${svc.liftName}",
                    titleEn = "Upcoming Lift Service: ${svc.liftName}",
                    detailBn = "পরবর্তী তারিখ: ${DhakaTime.formatDate(svc.nextServiceDateMillis, AppLanguage.BN)}",
                    detailEn = "Next service date: ${DhakaTime.formatDate(svc.nextServiceDateMillis, AppLanguage.EN)}",
                    isUrgent = false
                )
            }
        }
        val pendingChargesCount = charges.count { it.paymentStatus != PaymentStatus.PAID }
        if (pendingChargesCount > 0) {
            alerts += SmartAlert(
                id = "pending_charges",
                titleBn = "বকেয়া সার্ভিস চার্জ",
                titleEn = "Pending Service Charges",
                detailBn = "${DhakaTime.toBanglaDigits(pendingChargesCount.toString())}টি ফ্ল্যাটের সার্ভিস চার্জ বাকি আছে",
                detailEn = "$pendingChargesCount apartment bills have unpaid/partial balances",
                isUrgent = false
            )
        }
        val pendingComplaints = compList.count { it.status != ComplaintStatus.RESOLVED }
        if (pendingComplaints > 0) {
            alerts += SmartAlert(
                id = "pending_complaints",
                titleBn = "অমীমাংসিত অভিযোগ",
                titleEn = "Pending Complaints",
                detailBn = "${DhakaTime.toBanglaDigits(pendingComplaints.toString())}টি রক্ষণাবেক্ষণ অভিযোগ অপেক্ষমাণ",
                detailEn = "$pendingComplaints maintenance requests awaiting resolution",
                isUrgent = false
            )
        }
        alerts
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repo.ensureDefaultSettings()
            val hasUsers = repo.hasAnyUsers()
            if (!hasUsers) {
                _authState.value = AuthUiState.NeedsFirstAdminSetup
            } else {
                val savedId = prefs.loggedInUserIdFlow.first()
                val user = savedId?.let { repo.getUserById(it) }
                _authState.value = if (user != null && user.isActive) {
                    AuthUiState.Authenticated(user)
                } else {
                    AuthUiState.Unauthenticated
                }
            }
        }
    }

    private fun currentUser(): UserEntity? = (authState.value as? AuthUiState.Authenticated)?.user

    private fun emitToast(msg: String) {
        viewModelScope.launch { _snackbar.emit(msg) }
    }

    fun setMonthYear(month: Int, year: Int) {
        _selectedMonth.value = month.coerceIn(1, 12)
        _selectedYear.value = year
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
            prefs.setLanguage(next)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    // Auth Actions
    fun registerFirstSuperAdmin(name: String, email: String, phone: String, password: String) {
        viewModelScope.launch {
            repo.registerFirstSuperAdmin(name, email, phone, password)
                .onSuccess { user ->
                    prefs.setLoggedInUserId(user.id)
                    _authState.value = AuthUiState.Authenticated(user)
                }
                .onFailure { emitToast(it.message ?: "Registration failed") }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            repo.login(email, password)
                .onSuccess { user ->
                    prefs.setLoggedInUserId(user.id)
                    _authState.value = AuthUiState.Authenticated(user)
                }
                .onFailure { emitToast(it.message ?: "Login failed") }
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.setLoggedInUserId(null)
            _authState.value = AuthUiState.Unauthenticated
        }
    }

    // User Management
    fun createUser(name: String, email: String, phone: String, password: String, role: UserRole, aptId: Long?) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.createUser(actor, name, email, phone, password, role, aptId)
                .onSuccess { emitToast(AppStrings.t("ব্যবহারকারী তৈরি হয়েছে", "User created", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun updateUser(target: UserEntity, role: UserRole, aptId: Long?, isActive: Boolean) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.updateUserStatusAndRole(actor, target, role, aptId, isActive)
                .onSuccess {
                    if (target.id == actor.id) {
                        repo.getUserById(actor.id)?.let { _authState.value = AuthUiState.Authenticated(it) }
                    }
                    emitToast(AppStrings.t("তথ্য আপডেট হয়েছে", "User updated", language.value))
                }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun resetPassword(target: UserEntity, newPass: String) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.resetUserPassword(actor, target, newPass)
                .onSuccess { emitToast(AppStrings.t("পাসওয়ার্ড পরিবর্তন হয়েছে", "Password updated", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    // Floors & Apartments
    fun addFloor(floorNumber: Int, floorName: String, notes: String) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.addFloor(actor, floorNumber, floorName, notes)
                .onSuccess { emitToast(AppStrings.t("নতুন ফ্লোর যুক্ত হয়েছে", "Floor added", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteFloor(floor: FloorEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteFloor(actor, floor)
                .onSuccess { emitToast(AppStrings.t("ফ্লোর মুছে ফেলা হয়েছে", "Floor deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun saveApartment(apartment: ApartmentEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.saveApartment(actor, apartment)
                .onSuccess { emitToast(AppStrings.t("ফ্ল্যাট তথ্য সংরক্ষিত হয়েছে", "Apartment saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteApartment(apartment: ApartmentEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteApartment(actor, apartment)
                .onSuccess { emitToast(AppStrings.t("ফ্ল্যাট মুছে ফেলা হয়েছে", "Apartment deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    // Gas & DESCO
    fun saveGasReading(
        apartment: ApartmentEntity,
        month: Int,
        year: Int,
        opening: Double,
        closing: Double,
        rate: Double,
        remarks: String,
        editId: Long = 0L
    ) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.saveGasReading(actor, apartment, month, year, opening, closing, rate, remarks, editId)
                .onSuccess { emitToast(AppStrings.t("গ্যাস রিডিং সংরক্ষিত হয়েছে", "Gas reading saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteGasReading(reading: GasReadingEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteGasReading(actor, reading)
                .onSuccess { emitToast(AppStrings.t("গ্যাস রিডিং মুছে ফেলা হয়েছে", "Gas reading deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun saveDescoReading(
        apartment: ApartmentEntity,
        month: Int,
        year: Int,
        opening: Double,
        closing: Double,
        bill: Double,
        status: PaymentStatus,
        remarks: String,
        editId: Long = 0L
    ) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.saveDescoReading(actor, apartment, month, year, opening, closing, bill, status, remarks, editId)
                .onSuccess { emitToast(AppStrings.t("ডেসকো রিডিং সংরক্ষিত হয়েছে", "DESCO reading saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteDescoReading(reading: DescoReadingEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteDescoReading(actor, reading)
                .onSuccess { emitToast(AppStrings.t("ডেসকো রিডিং মুছে ফেলা হয়েছে", "DESCO reading deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    // Service Charges
    fun createServiceCharge(
        apartment: ApartmentEntity,
        month: Int,
        year: Int,
        monthlyCharge: Double,
        additional: Double,
        discount: Double,
        remarks: String
    ) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.createServiceCharge(actor, apartment, month, year, monthlyCharge, additional, discount, remarks)
                .onSuccess { emitToast(AppStrings.t("সার্ভিস চার্জ তৈরি হয়েছে", "Service charge created", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun generateMonthlyServiceCharges(month: Int, year: Int, fallbackAmount: Double) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.generateMonthlyServiceChargesForAll(actor, apartments.value, month, year, fallbackAmount)
                .onSuccess { count ->
                    emitToast(AppStrings.t("${count}টি ফ্ল্যাটের বিল তৈরি হয়েছে", "Generated $count service charge bills", language.value))
                }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun recordServiceChargePayment(
        charge: ServiceChargeEntity,
        amount: Double,
        method: String,
        ref: String,
        remarks: String
    ) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.recordServiceChargePayment(actor, charge, amount, method, ref, remarks, true)
                .onSuccess { emitToast(AppStrings.t("পেমেন্ট গ্রহণ করা হয়েছে", "Payment recorded", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteServiceCharge(charge: ServiceChargeEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteServiceCharge(actor, charge)
                .onSuccess { emitToast(AppStrings.t("সার্ভিস চার্জ মুছে ফেলা হয়েছে", "Deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    // Staff & Salaries
    fun saveStaff(staffEntity: StaffEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.saveStaff(actor, staffEntity)
                .onSuccess { emitToast(AppStrings.t("কর্মচারীর তথ্য সংরক্ষিত", "Staff saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteStaff(staffEntity: StaffEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteStaff(actor, staffEntity)
                .onSuccess { emitToast(AppStrings.t("কর্মচারী মুছে ফেলা হয়েছে", "Staff deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun saveSalaryRecord(
        staffEntity: StaffEntity,
        month: Int,
        year: Int,
        basic: Double,
        bonus: Double,
        deduction: Double,
        paid: Double,
        method: String,
        remarks: String,
        editId: Long = 0L
    ) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.saveSalaryRecord(actor, staffEntity, month, year, basic, bonus, deduction, paid, method, remarks, true, editId)
                .onSuccess { emitToast(AppStrings.t("বেতন রেকর্ড সংরক্ষিত", "Salary saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteSalaryRecord(record: SalaryRecordEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteSalaryRecord(actor, record)
                .onSuccess { emitToast(AppStrings.t("বেতন রেকর্ড মুছে ফেলা হয়েছে", "Salary record deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    // Generator & Lifts
    fun addFuelPurchase(dateMillis: Long, fuelType: String, liters: Double, price: Double, supplier: String, invoice: String, notes: String) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.addFuelPurchase(actor, dateMillis, fuelType, liters, price, supplier, invoice, notes, true)
                .onSuccess { emitToast(AppStrings.t("জ্বালানি ক্রয় যুক্ত হয়েছে", "Fuel purchase recorded", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun addFuelConsumption(dateMillis: Long, opening: Double, added: Double, consumed: Double, hours: Double, correction: Boolean, notes: String) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.addFuelConsumption(actor, dateMillis, opening, added, consumed, hours, correction, notes)
                .onSuccess { emitToast(AppStrings.t("জ্বালানি ব্যবহার সংরক্ষিত", "Fuel usage saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun addGeneratorMaintenance(dateMillis: Long, type: String, provider: String, cost: Double, nextDateMillis: Long?, remarks: String) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.addGeneratorMaintenance(actor, dateMillis, type, provider, cost, nextDateMillis, remarks, true)
                .onSuccess { emitToast(AppStrings.t("জেনারেটর মেইনটেন্যান্স সংরক্ষিত", "Maintenance saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun saveLift(lift: LiftRecordEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.saveLift(actor, lift)
                .onSuccess { emitToast(AppStrings.t("লিফট তথ্য সংরক্ষিত", "Lift saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun addLiftService(service: LiftServiceEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.addLiftService(actor, service, true)
                .onSuccess { emitToast(AppStrings.t("লিফট সার্ভিসিং সংরক্ষিত", "Lift service saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    // Finance & Calendar
    fun saveTransaction(
        dateMillis: Long,
        type: TransactionType,
        category: String,
        description: String,
        amount: Double,
        method: String,
        attachmentUri: String,
        remarks: String
    ) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.saveTransaction(actor, dateMillis, type, category, description, amount, method, attachmentUri, remarks)
                .onSuccess { emitToast(AppStrings.t("লেনদেন সংরক্ষিত হয়েছে", "Transaction saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteTransaction(actor, tx)
                .onSuccess { emitToast(AppStrings.t("লেনদেন মুছে ফেলা হয়েছে", "Transaction deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun setOpeningBalance(month: Int, year: Int, amount: Double) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.setOpeningBalance(actor, month, year, amount)
                .onSuccess { emitToast(AppStrings.t("প্রারম্ভিক ব্যালেন্স সংরক্ষিত", "Opening balance saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun addCalendarEvent(title: String, desc: String, dateMillis: Long, type: CalendarEventType, reminder: Boolean) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.addCalendarEvent(actor, title, desc, dateMillis, type, reminder)
                .onSuccess { emitToast(AppStrings.t("ক্যালেন্ডার ইভেন্ট যুক্ত হয়েছে", "Calendar event added", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteCalendarEvent(event: CalendarEventEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteCalendarEvent(actor, event)
                .onSuccess { emitToast(AppStrings.t("ইভেন্ট মুছে ফেলা হয়েছে", "Event deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    // Notices, Complaints, Notifications, Settings & Backup
    fun publishNotice(title: String, content: String, priority: NoticePriority) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.publishNotice(actor, title, content, priority)
                .onSuccess { emitToast(AppStrings.t("নোটিশ প্রকাশিত হয়েছে", "Notice published", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun deleteNotice(notice: BuildingNoticeEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.deleteNotice(actor, notice)
                .onSuccess { emitToast(AppStrings.t("নোটিশ মুছে ফেলা হয়েছে", "Notice deleted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun submitComplaint(aptNumber: String, category: ComplaintCategory, description: String, imageUri: String) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.submitComplaint(actor, aptNumber, category, description, imageUri)
                .onSuccess { emitToast(AppStrings.t("অভিযোগ জমা হয়েছে", "Complaint submitted", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun updateComplaintStatus(complaint: ComplaintEntity, status: ComplaintStatus, response: String) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.updateComplaintStatus(actor, complaint, status, response)
                .onSuccess { emitToast(AppStrings.t("অভিযোগ আপডেট হয়েছে", "Complaint updated", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repo.markAllNotificationsRead() }
    }

    fun updateSettings(newSettings: BuildingSettingsEntity) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.updateSettings(actor, newSettings)
                .onSuccess { emitToast(AppStrings.t("সেটিংস সংরক্ষিত হয়েছে", "Settings saved", language.value)) }
                .onFailure { emitToast(it.message ?: "Error") }
        }
    }

    fun buildBackupJson(): String {
        return ExportHelper.buildBackupJson(
            settings = settings.value,
            floors = floors.value,
            apartments = apartments.value,
            gasReadings = gasReadings.value,
            descoReadings = descoReadings.value,
            serviceCharges = serviceCharges.value,
            staff = staff.value,
            salaryRecords = salaryRecords.value,
            fuelPurchases = fuelPurchases.value,
            fuelConsumptions = fuelConsumptions.value,
            generatorMaintenance = generatorMaintenance.value,
            lifts = lifts.value,
            liftServices = liftServices.value,
            transactions = transactions.value,
            openingBalances = openingBalances.value,
            calendarEvents = calendarEvents.value,
            notices = notices.value
        )
    }

    fun restoreFromBackupJson(json: String) {
        val actor = currentUser() ?: return
        viewModelScope.launch {
            repo.restoreFromBackupJson(actor, json)
                .onSuccess { msg -> emitToast(msg) }
                .onFailure { emitToast(it.message ?: "Restore failed") }
        }
    }

    class Factory(
        private val repo: BuildingRepository,
        private val prefs: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BuildingViewModel(repo, prefs) as T
        }
    }
}
