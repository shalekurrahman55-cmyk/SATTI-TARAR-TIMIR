package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.util.AppLanguage
import com.example.util.AppStrings

enum class UserRole(val labelBn: String, val labelEn: String) {
    SUPER_ADMIN("সুপার অ্যাডমিন / মালিক", "Super Admin / Owner"),
    BUILDING_MANAGER("বিল্ডিং ম্যানেজার", "Building Manager"),
    ACCOUNTANT("হিসাবরক্ষক", "Accountant"),
    SECURITY_GUARD("নিরাপত্তা প্রহরী", "Security Guard"),
    RESIDENT("বাসিন্দা / ভাড়াটিয়া", "Resident / Tenant");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

object RolePermissions {
    fun canViewFinances(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER || role == UserRole.ACCOUNTANT

    fun canManageFloorsAndApartments(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER

    fun canViewResidentsDirectory(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER || role == UserRole.ACCOUNTANT

    fun canManageUtilities(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER

    fun canManageServiceCharges(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER || role == UserRole.ACCOUNTANT

    fun canManageStaffSalaries(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER || role == UserRole.ACCOUNTANT

    fun canManageGeneratorAndLift(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER

    fun canManageTransactions(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER || role == UserRole.ACCOUNTANT

    fun canDeleteFinancialOrMasterRecords(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN

    fun canPublishNotices(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER

    fun canManageComplaints(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER

    fun canManageUsersAndSettings(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN

    fun canAuthorizeFuelCorrection(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN || role == UserRole.BUILDING_MANAGER
}

enum class ApartmentStatus(val labelBn: String, val labelEn: String) {
    OCCUPIED("ভাড়া / বসবাসরত", "Occupied"),
    VACANT("খালি", "Vacant");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

enum class PaymentStatus(val labelBn: String, val labelEn: String) {
    PAID("পরিশোধিত", "Paid"),
    PARTIAL("আংশিক পরিশোধ", "Partial"),
    UNPAID("বকেয়া", "Unpaid");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

enum class StaffCategory(val labelBn: String, val labelEn: String) {
    SECURITY_GUARD("নিরাপত্তা প্রহরী", "Security Guard"),
    BUILDING_MANAGER("বিল্ডিং ম্যানেজার", "Building Manager"),
    CLEANER("পরিচ্ছন্নতাকর্মী", "Cleaner"),
    MAINTENANCE("রক্ষণাবেক্ষণ কর্মী", "Maintenance Worker"),
    OTHER("অন্যান্য কর্মচারী", "Other Staff");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

enum class TransactionType(val labelBn: String, val labelEn: String) {
    INCOME("আয়", "Income"),
    EXPENSE("ব্যয়", "Expense");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

enum class ComplaintCategory(val labelBn: String, val labelEn: String) {
    PLUMBING("প্লাম্বিং / পানির লাইন", "Plumbing"),
    ELECTRICAL("বৈদ্যুতিক সমস্যা", "Electrical"),
    LIFT("লিফট সমস্যা", "Lift Issue"),
    MAINTENANCE("সাধারণ রক্ষণাবেক্ষণ", "General Maintenance"),
    SUGGESTION("পরামর্শ / প্রস্তাবনা", "Suggestion");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

enum class ComplaintStatus(val labelBn: String, val labelEn: String) {
    PENDING("অপেক্ষমাণ", "Pending"),
    IN_PROGRESS("চলমান", "In Progress"),
    RESOLVED("সমাধান হয়েছে", "Resolved");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

enum class NoticePriority(val labelBn: String, val labelEn: String) {
    NORMAL("সাধারণ", "Normal"),
    IMPORTANT("গুরুত্বপূর্ণ", "Important"),
    URGENT("জরুরি", "Urgent");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

enum class CalendarEventType(val labelBn: String, val labelEn: String) {
    SALARY("বেতন পরিশোধ", "Salary Payment"),
    GAS("গ্যাস রিডিং", "Gas Reading"),
    DESCO("ডেসকো রিডিং", "DESCO Reading"),
    GENERATOR("জেনারেটর মেইনটেন্যান্স", "Generator Maintenance"),
    LIFT("লিফট সার্ভিসিং", "Lift Servicing"),
    SERVICE_CHARGE("সার্ভিস চার্জ", "Service Charge"),
    MEETING("সভা / মিটিং", "Meeting"),
    GENERAL("অন্যান্য ইভেন্ট", "General Event");

    fun label(lang: AppLanguage): String = AppStrings.t(labelBn, labelEn, lang)
}

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val phone: String = "",
    val passwordHash: String,
    val role: UserRole,
    val linkedApartmentId: Long? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "floors", indices = [Index(value = ["floorNumber"], unique = true)])
data class FloorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val floorNumber: Int,
    val floorName: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "apartments")
data class ApartmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val floorId: Long,
    val floorNumber: Int,
    val apartmentNumber: String,
    val sizeSqFt: Double = 0.0,
    val status: ApartmentStatus = ApartmentStatus.VACANT,
    val tenantFullName: String = "",
    val phoneNumber: String = "",
    val altPhoneNumber: String = "",
    val familyMembersCount: Int = 0,
    val moveInDate: String = "",
    val moveOutDate: String = "",
    val gasMeterNumber: String = "",
    val descoMeterNumber: String = "",
    val defaultServiceCharge: Double = 0.0,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "apartment_history")
data class ApartmentHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val apartmentId: Long,
    val apartmentNumber: String,
    val tenantName: String,
    val phoneNumber: String = "",
    val moveInDate: String = "",
    val moveOutDate: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "gas_readings",
    indices = [Index(value = ["apartmentId", "month", "year"], unique = true)]
)
data class GasReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val floorNumber: Int,
    val apartmentId: Long,
    val apartmentNumber: String,
    val gasMeterNumber: String,
    val month: Int,
    val year: Int,
    val openingReading: Double,
    val closingReading: Double,
    val consumption: Double,
    val ratePerUnit: Double = 0.0,
    val totalCost: Double = 0.0,
    val updateDateMillis: Long = System.currentTimeMillis(),
    val updatedBy: String = "",
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "desco_readings",
    indices = [Index(value = ["apartmentId", "month", "year"], unique = true)]
)
data class DescoReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val floorNumber: Int,
    val apartmentId: Long,
    val apartmentNumber: String,
    val descoMeterNumber: String,
    val month: Int,
    val year: Int,
    val openingReading: Double,
    val closingReading: Double,
    val consumption: Double,
    val electricityBill: Double = 0.0,
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val remarks: String = "",
    val updateDateMillis: Long = System.currentTimeMillis(),
    val updatedBy: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "service_charges",
    indices = [Index(value = ["apartmentId", "month", "year"], unique = true)]
)
data class ServiceChargeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val apartmentId: Long,
    val floorNumber: Int,
    val apartmentNumber: String,
    val tenantName: String,
    val month: Int,
    val year: Int,
    val monthlyCharge: Double,
    val additionalCharges: Double = 0.0,
    val discount: Double = 0.0,
    val totalDue: Double,
    val amountPaid: Double = 0.0,
    val dueAmount: Double,
    val paymentDateMillis: Long? = null,
    val paymentMethod: String = "",
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val transactionRef: String = "",
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "service_charge_payments")
data class ServiceChargePaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceChargeId: Long,
    val apartmentId: Long,
    val apartmentNumber: String,
    val month: Int,
    val year: Int,
    val amount: Double,
    val paymentDateMillis: Long,
    val paymentMethod: String,
    val transactionRef: String = "",
    val receivedBy: String = "",
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phoneNumber: String,
    val designation: String,
    val category: StaffCategory,
    val joiningDate: String = "",
    val monthlySalary: Double,
    val isActive: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "salary_records")
data class SalaryRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val staffId: Long,
    val staffName: String,
    val designation: String,
    val category: StaffCategory,
    val month: Int,
    val year: Int,
    val basicSalary: Double,
    val bonus: Double = 0.0,
    val deduction: Double = 0.0,
    val totalPayable: Double,
    val amountPaid: Double = 0.0,
    val paymentDateMillis: Long? = null,
    val paymentMethod: String = "",
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "fuel_purchases")
data class FuelPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateMillis: Long,
    val month: Int,
    val year: Int,
    val fuelType: String = "ডিজেল / Diesel",
    val quantityLiters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val supplierName: String = "",
    val invoiceNumber: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "fuel_consumption")
data class FuelConsumptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateMillis: Long,
    val month: Int,
    val year: Int,
    val openingBalance: Double,
    val fuelAdded: Double,
    val fuelConsumed: Double,
    val closingBalance: Double,
    val runningHours: Double = 0.0,
    val isAuthorizedCorrection: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "generator_maintenance")
data class GeneratorMaintenanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val maintenanceDateMillis: Long,
    val maintenanceType: String,
    val serviceProvider: String,
    val totalCost: Double,
    val nextMaintenanceDateMillis: Long? = null,
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lift_records")
data class LiftRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val liftName: String,
    val serviceCompany: String,
    val technicianName: String = "",
    val contactNumber: String = "",
    val warrantyDetails: String = "",
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lift_services")
data class LiftServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val liftId: Long,
    val liftName: String,
    val serviceCompany: String,
    val technicianName: String = "",
    val contactNumber: String = "",
    val lastServiceDateMillis: Long,
    val nextServiceDateMillis: Long,
    val serviceType: String,
    val serviceCost: Double = 0.0,
    val partsReplaced: String = "",
    val maintenanceDetails: String = "",
    val warrantyDetails: String = "",
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionCode: String,
    val dateMillis: Long,
    val month: Int,
    val year: Int,
    val type: TransactionType,
    val category: String,
    val description: String,
    val amount: Double,
    val paymentMethod: String = "Cash",
    val attachmentUri: String = "",
    val enteredBy: String = "",
    val remarks: String = "",
    val sourceRefKey: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "opening_balances")
data class OpeningBalanceEntity(
    @PrimaryKey val periodKey: String, // "YYYY-MM"
    val month: Int,
    val year: Int,
    val openingBalance: Double,
    val enteredBy: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val eventDateMillis: Long,
    val month: Int,
    val year: Int,
    val eventType: CalendarEventType = CalendarEventType.GENERAL,
    val reminderEnabled: Boolean = true,
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val category: String,
    val targetRole: String = "ALL",
    val triggerDateMillis: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "complaints")
data class ComplaintEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val residentUserId: Long,
    val residentName: String,
    val apartmentNumber: String,
    val category: ComplaintCategory,
    val description: String,
    val imageUri: String = "",
    val submissionDateMillis: Long = System.currentTimeMillis(),
    val status: ComplaintStatus = ComplaintStatus.PENDING,
    val adminResponse: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "building_notices")
data class BuildingNoticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val priority: NoticePriority = NoticePriority.NORMAL,
    val publishedBy: String = "",
    val publishedDateMillis: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val userName: String,
    val userRole: String,
    val action: String,
    val entityType: String,
    val details: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "application_settings")
data class BuildingSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val buildingNameBn: String = "সাতটি তারার তিমির",
    val buildingNameEn: String = "Satti Tarar Timir",
    val address: String = "বাসা: ০৯, রোড: ১০৩, সেক্টর: ০১,\nইউনাইটেড সিটি, মাদানি এভিনিউ,\nভাটারা, ঢাকা, বাংলাদেশ।",
    val mapsUrl: String = "https://maps.app.goo.gl/DCQjBzRzDUjcsQeA7?g_st=aw",
    val customQrImageUri: String = "",
    val customLogoUri: String = "",
    val calendarStartYear: Int = 2026,
    val calendarEndYear: Int = 2030,
    val financialYearStartMonth: Int = 1,
    val gasNotifyDay: Int = 28,
    val descoNotifyDay: Int = 28,
    val serviceChargeNotifyDay: Int = 5,
    val salaryNotifyDay: Int = 1,
    val lowFuelThresholdLiters: Double = 20.0,
    val liftReminderDaysBefore: Int = 7
)
