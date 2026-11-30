package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.local.dao.*
import com.example.data.local.entity.*

class BuildingTypeConverters {
    @TypeConverter fun fromUserRole(v: UserRole): String = v.name
    @TypeConverter fun toUserRole(v: String): UserRole =
        enumValues<UserRole>().firstOrNull { it.name == v } ?: UserRole.RESIDENT

    @TypeConverter fun fromApartmentStatus(v: ApartmentStatus): String = v.name
    @TypeConverter fun toApartmentStatus(v: String): ApartmentStatus =
        enumValues<ApartmentStatus>().firstOrNull { it.name == v } ?: ApartmentStatus.VACANT

    @TypeConverter fun fromPaymentStatus(v: PaymentStatus): String = v.name
    @TypeConverter fun toPaymentStatus(v: String): PaymentStatus =
        enumValues<PaymentStatus>().firstOrNull { it.name == v } ?: PaymentStatus.UNPAID

    @TypeConverter fun fromStaffCategory(v: StaffCategory): String = v.name
    @TypeConverter fun toStaffCategory(v: String): StaffCategory =
        enumValues<StaffCategory>().firstOrNull { it.name == v } ?: StaffCategory.OTHER

    @TypeConverter fun fromTransactionType(v: TransactionType): String = v.name
    @TypeConverter fun toTransactionType(v: String): TransactionType =
        enumValues<TransactionType>().firstOrNull { it.name == v } ?: TransactionType.EXPENSE

    @TypeConverter fun fromComplaintCategory(v: ComplaintCategory): String = v.name
    @TypeConverter fun toComplaintCategory(v: String): ComplaintCategory =
        enumValues<ComplaintCategory>().firstOrNull { it.name == v } ?: ComplaintCategory.MAINTENANCE

    @TypeConverter fun fromComplaintStatus(v: ComplaintStatus): String = v.name
    @TypeConverter fun toComplaintStatus(v: String): ComplaintStatus =
        enumValues<ComplaintStatus>().firstOrNull { it.name == v } ?: ComplaintStatus.PENDING

    @TypeConverter fun fromNoticePriority(v: NoticePriority): String = v.name
    @TypeConverter fun toNoticePriority(v: String): NoticePriority =
        enumValues<NoticePriority>().firstOrNull { it.name == v } ?: NoticePriority.NORMAL

    @TypeConverter fun fromCalendarEventType(v: CalendarEventType): String = v.name
    @TypeConverter fun toCalendarEventType(v: String): CalendarEventType =
        enumValues<CalendarEventType>().firstOrNull { it.name == v } ?: CalendarEventType.GENERAL
}

@Database(
    entities = [
        UserEntity::class,
        FloorEntity::class,
        ApartmentEntity::class,
        ApartmentHistoryEntity::class,
        GasReadingEntity::class,
        DescoReadingEntity::class,
        ServiceChargeEntity::class,
        ServiceChargePaymentEntity::class,
        StaffEntity::class,
        SalaryRecordEntity::class,
        FuelPurchaseEntity::class,
        FuelConsumptionEntity::class,
        GeneratorMaintenanceEntity::class,
        LiftRecordEntity::class,
        LiftServiceEntity::class,
        TransactionEntity::class,
        OpeningBalanceEntity::class,
        CalendarEventEntity::class,
        NotificationEntity::class,
        ComplaintEntity::class,
        BuildingNoticeEntity::class,
        AuditLogEntity::class,
        BuildingSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(BuildingTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun floorApartmentDao(): FloorApartmentDao
    abstract fun utilityDao(): UtilityDao
    abstract fun serviceChargeDao(): ServiceChargeDao
    abstract fun staffSalaryDao(): StaffSalaryDao
    abstract fun generatorLiftDao(): GeneratorLiftDao
    abstract fun financeCalendarDao(): FinanceCalendarDao
    abstract fun communityAdminDao(): CommunityAdminDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "satti_tarar_timir.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
