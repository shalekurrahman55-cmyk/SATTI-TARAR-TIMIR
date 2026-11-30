package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FloorApartmentDao {
    @Query("SELECT * FROM floors ORDER BY floorNumber ASC")
    fun observeFloors(): Flow<List<FloorEntity>>

    @Query("SELECT * FROM floors WHERE floorNumber = :floorNumber LIMIT 1")
    suspend fun getFloorByNumber(floorNumber: Int): FloorEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFloor(floor: FloorEntity): Long

    @Query("DELETE FROM floors WHERE id = :id")
    suspend fun deleteFloorById(id: Long)

    @Query("SELECT * FROM apartments ORDER BY floorNumber ASC, apartmentNumber ASC")
    fun observeApartments(): Flow<List<ApartmentEntity>>

    @Query("SELECT * FROM apartments WHERE id = :id LIMIT 1")
    suspend fun getApartmentById(id: Long): ApartmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApartment(apartment: ApartmentEntity): Long

    @Update
    suspend fun updateApartment(apartment: ApartmentEntity)

    @Query("DELETE FROM apartments WHERE id = :id")
    suspend fun deleteApartmentById(id: Long)

    @Query("SELECT * FROM apartment_history WHERE apartmentId = :apartmentId ORDER BY createdAt DESC")
    fun observeApartmentHistory(apartmentId: Long): Flow<List<ApartmentHistoryEntity>>

    @Query("SELECT * FROM apartment_history ORDER BY createdAt DESC")
    fun observeAllApartmentHistory(): Flow<List<ApartmentHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: ApartmentHistoryEntity): Long
}

@Dao
interface UtilityDao {
    @Query("SELECT * FROM gas_readings ORDER BY year DESC, month DESC, floorNumber ASC, apartmentNumber ASC")
    fun observeGasReadings(): Flow<List<GasReadingEntity>>

    @Query("SELECT * FROM gas_readings WHERE apartmentId = :apartmentId AND month = :month AND year = :year LIMIT 1")
    suspend fun findGasReading(apartmentId: Long, month: Int, year: Int): GasReadingEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGasReading(reading: GasReadingEntity): Long

    @Update
    suspend fun updateGasReading(reading: GasReadingEntity)

    @Query("DELETE FROM gas_readings WHERE id = :id")
    suspend fun deleteGasReading(id: Long)

    @Query("SELECT * FROM desco_readings ORDER BY year DESC, month DESC, floorNumber ASC, apartmentNumber ASC")
    fun observeDescoReadings(): Flow<List<DescoReadingEntity>>

    @Query("SELECT * FROM desco_readings WHERE apartmentId = :apartmentId AND month = :month AND year = :year LIMIT 1")
    suspend fun findDescoReading(apartmentId: Long, month: Int, year: Int): DescoReadingEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDescoReading(reading: DescoReadingEntity): Long

    @Update
    suspend fun updateDescoReading(reading: DescoReadingEntity)

    @Query("DELETE FROM desco_readings WHERE id = :id")
    suspend fun deleteDescoReading(id: Long)
}

@Dao
interface ServiceChargeDao {
    @Query("SELECT * FROM service_charges ORDER BY year DESC, month DESC, floorNumber ASC, apartmentNumber ASC")
    fun observeServiceCharges(): Flow<List<ServiceChargeEntity>>

    @Query("SELECT * FROM service_charges WHERE apartmentId = :apartmentId AND month = :month AND year = :year LIMIT 1")
    suspend fun findServiceCharge(apartmentId: Long, month: Int, year: Int): ServiceChargeEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertServiceCharge(charge: ServiceChargeEntity): Long

    @Update
    suspend fun updateServiceCharge(charge: ServiceChargeEntity)

    @Query("DELETE FROM service_charges WHERE id = :id")
    suspend fun deleteServiceCharge(id: Long)

    @Query("SELECT * FROM service_charge_payments ORDER BY paymentDateMillis DESC, id DESC")
    fun observePayments(): Flow<List<ServiceChargePaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: ServiceChargePaymentEntity): Long
}

@Dao
interface StaffSalaryDao {
    @Query("SELECT * FROM staff ORDER BY isActive DESC, fullName ASC")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(staff: StaffEntity): Long

    @Update
    suspend fun updateStaff(staff: StaffEntity)

    @Query("DELETE FROM staff WHERE id = :id")
    suspend fun deleteStaff(id: Long)

    @Query("SELECT * FROM salary_records ORDER BY year DESC, month DESC, staffName ASC")
    fun observeSalaryRecords(): Flow<List<SalaryRecordEntity>>

    @Query("SELECT * FROM salary_records WHERE staffId = :staffId AND month = :month AND year = :year LIMIT 1")
    suspend fun findSalaryRecord(staffId: Long, month: Int, year: Int): SalaryRecordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSalaryRecord(record: SalaryRecordEntity): Long

    @Update
    suspend fun updateSalaryRecord(record: SalaryRecordEntity)

    @Query("DELETE FROM salary_records WHERE id = :id")
    suspend fun deleteSalaryRecord(id: Long)
}

@Dao
interface GeneratorLiftDao {
    @Query("SELECT * FROM fuel_purchases ORDER BY dateMillis DESC, id DESC")
    fun observeFuelPurchases(): Flow<List<FuelPurchaseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuelPurchase(purchase: FuelPurchaseEntity): Long

    @Query("DELETE FROM fuel_purchases WHERE id = :id")
    suspend fun deleteFuelPurchase(id: Long)

    @Query("SELECT * FROM fuel_consumption ORDER BY dateMillis DESC, id DESC")
    fun observeFuelConsumptions(): Flow<List<FuelConsumptionEntity>>

    @Query("SELECT * FROM fuel_consumption ORDER BY dateMillis DESC, id DESC LIMIT 1")
    suspend fun getLatestFuelConsumption(): FuelConsumptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuelConsumption(consumption: FuelConsumptionEntity): Long

    @Query("DELETE FROM fuel_consumption WHERE id = :id")
    suspend fun deleteFuelConsumption(id: Long)

    @Query("SELECT * FROM generator_maintenance ORDER BY maintenanceDateMillis DESC")
    fun observeGeneratorMaintenance(): Flow<List<GeneratorMaintenanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratorMaintenance(maintenance: GeneratorMaintenanceEntity): Long

    @Query("DELETE FROM generator_maintenance WHERE id = :id")
    suspend fun deleteGeneratorMaintenance(id: Long)

    @Query("SELECT * FROM lift_records ORDER BY liftName ASC")
    fun observeLifts(): Flow<List<LiftRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLift(lift: LiftRecordEntity): Long

    @Update
    suspend fun updateLift(lift: LiftRecordEntity)

    @Query("DELETE FROM lift_records WHERE id = :id")
    suspend fun deleteLift(id: Long)

    @Query("SELECT * FROM lift_services ORDER BY nextServiceDateMillis ASC")
    fun observeLiftServices(): Flow<List<LiftServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiftService(service: LiftServiceEntity): Long

    @Query("DELETE FROM lift_services WHERE id = :id")
    suspend fun deleteLiftService(id: Long)
}

@Dao
interface FinanceCalendarDao {
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE sourceRefKey = :refKey LIMIT 1")
    suspend fun findBySourceRef(refKey: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long)

    @Query("SELECT * FROM opening_balances ORDER BY year DESC, month DESC")
    fun observeOpeningBalances(): Flow<List<OpeningBalanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOpeningBalance(balance: OpeningBalanceEntity)

    @Query("SELECT * FROM calendar_events ORDER BY eventDateMillis ASC")
    fun observeCalendarEvents(): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendarEvent(event: CalendarEventEntity): Long

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteCalendarEvent(id: Long)
}

@Dao
interface CommunityAdminDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotification(id: Long)

    @Query("SELECT * FROM complaints ORDER BY submissionDateMillis DESC")
    fun observeComplaints(): Flow<List<ComplaintEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComplaint(complaint: ComplaintEntity): Long

    @Update
    suspend fun updateComplaint(complaint: ComplaintEntity)

    @Query("DELETE FROM complaints WHERE id = :id")
    suspend fun deleteComplaint(id: Long)

    @Query("SELECT * FROM building_notices ORDER BY publishedDateMillis DESC")
    fun observeNotices(): Flow<List<BuildingNoticeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotice(notice: BuildingNoticeEntity): Long

    @Query("DELETE FROM building_notices WHERE id = :id")
    suspend fun deleteNotice(id: Long)

    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    @Query("SELECT * FROM application_settings WHERE id = 1")
    fun observeSettings(): Flow<BuildingSettingsEntity?>

    @Query("SELECT * FROM application_settings WHERE id = 1")
    suspend fun getSettingsOnce(): BuildingSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: BuildingSettingsEntity)
}
