package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ApartmentEntity
import com.example.data.local.entity.ApartmentStatus
import com.example.data.local.entity.BuildingSettingsEntity
import com.example.data.local.entity.PaymentStatus
import com.example.data.local.entity.UserRole
import com.example.data.repository.BuildingRepository
import com.example.util.PasswordHasher
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: BuildingRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = BuildingRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches satti tarar timir`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("সাতটি তারার তিমির", appName)
    }

    @Test
    fun `password hasher verifies pbkdf2 hashes properly`() {
        assertFalse(PasswordHasher.isStrongPassword("12345"))
        assertFalse(PasswordHasher.isStrongPassword("abcdef"))
        assertTrue(PasswordHasher.isStrongPassword("Pass123"))

        val hash = PasswordHasher.hashPassword("Pass123")
        assertTrue(PasswordHasher.verifyPassword("Pass123", hash))
        assertFalse(PasswordHasher.verifyPassword("Wrong123", hash))
    }

    @Test
    fun `qr code generator renders valid bitmap for maps url`() {
        val defaultSettings = BuildingSettingsEntity()
        val bitmap = QrCodeGenerator.generateQrBitmap(defaultSettings.mapsUrl, 256)
        assertNotNull(bitmap)
        assertEquals(256, bitmap?.width)
        assertEquals(256, bitmap?.height)
    }

    @Test
    fun `repository enforces first admin creation, duplicate guards, payment math, and fuel balance protection`() = runBlocking {
        // 1. Register first Super Admin
        val adminResult = repo.registerFirstSuperAdmin(
            fullName = "Owner",
            email = "owner@sattitarartimir.local",
            phone = "01700000000",
            password = "Admin123"
        )
        assertTrue(adminResult.isSuccess)
        val admin = adminResult.getOrThrow()

        // Second Super Admin bootstrap registration must fail
        val secondAdmin = repo.registerFirstSuperAdmin("Other", "other@test.com", "", "Admin123")
        assertTrue(secondAdmin.isFailure)

        // 2. Save Apartment & check initial empty state didn't invent records
        assertTrue(repo.apartmentsFlow.first().isEmpty())
        val saveApt = repo.saveApartment(
            admin,
            ApartmentEntity(
                floorId = 0,
                floorNumber = 1,
                apartmentNumber = "1A",
                sizeSqFt = 1450.0,
                status = ApartmentStatus.OCCUPIED,
                tenantFullName = "Resident A",
                gasMeterNumber = "GM-101",
                descoMeterNumber = "DM-101",
                defaultServiceCharge = 3500.0
            )
        )
        assertTrue(saveApt.isSuccess)
        val apt = repo.apartmentsFlow.first().first()

        // 3. Create Resident user & verify Resident cannot create service charges or gas readings
        repo.createUser(admin, "Resident A", "res@test.com", "", "Pass123", UserRole.RESIDENT, apt.id)
        val resident = repo.usersFlow.first().first { it.role == UserRole.RESIDENT }
        assertTrue(repo.createServiceCharge(resident, apt, 3, 2026, 3500.0, 0.0, 0.0, "").isFailure)
        assertTrue(repo.saveGasReading(resident, apt, 3, 2026, 100.0, 120.0, 18.0, "").isFailure)

        // 4. Service Charge creation + duplicate prevention + partial/full payments + income ledger
        assertTrue(repo.createServiceCharge(admin, apt, 3, 2026, 3500.0, 500.0, 200.0, "March").isSuccess)
        assertTrue(repo.createServiceCharge(admin, apt, 3, 2026, 3500.0, 0.0, 0.0, "Dup").isFailure)

        val charge = repo.serviceChargesFlow.first().first()
        assertEquals(3800.0, charge.totalDue, 0.01)

        // Partial payment
        assertTrue(repo.recordServiceChargePayment(admin, charge, 2000.0, "Cash", "R-1", "Partial").isSuccess)
        val afterPartial = repo.serviceChargesFlow.first().first()
        assertEquals(PaymentStatus.PARTIAL, afterPartial.paymentStatus)
        assertEquals(1800.0, afterPartial.dueAmount, 0.01)

        // Complete payment
        assertTrue(repo.recordServiceChargePayment(admin, afterPartial, 1800.0, "bKash", "R-2", "Final").isSuccess)
        val afterPaid = repo.serviceChargesFlow.first().first()
        assertEquals(PaymentStatus.PAID, afterPaid.paymentStatus)
        assertEquals(0.0, afterPaid.dueAmount, 0.01)

        // Verify two income transactions recorded automatically
        val txs = repo.transactionsFlow.first()
        assertEquals(2, txs.size)
        assertEquals(3800.0, txs.sumOf { it.amount }, 0.01)

        // 5. Gas Reading duplicate prevention
        assertTrue(repo.saveGasReading(admin, apt, 3, 2026, 100.0, 150.0, 18.0, "").isSuccess)
        assertTrue(repo.saveGasReading(admin, apt, 3, 2026, 150.0, 180.0, 18.0, "").isFailure)
        val gas = repo.gasReadingsFlow.first().first()
        assertEquals(50.0, gas.consumption, 0.01)
        assertEquals(900.0, gas.totalCost, 0.01)

        // 6. Generator Fuel Negative Balance Guard
        assertTrue(repo.addFuelConsumption(admin, System.currentTimeMillis(), 10.0, 0.0, 25.0, 3.0, false, "Should fail").isFailure)
        assertTrue(repo.addFuelConsumption(admin, System.currentTimeMillis(), 10.0, 20.0, 15.0, 2.5, false, "Valid").isSuccess)
        assertEquals(15.0, repo.fuelConsumptionFlow.first().first().closingBalance, 0.01)
    }
}
