package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DhakaTime
import com.example.util.ExportHelper

enum class ReportType(val bn: String, val en: String) {
    MONTHLY_INCOME("১. মাসিক আয় বিবরণী", "1. Monthly Income Statement"),
    MONTHLY_EXPENSE("২. মাসিক ব্যয় বিবরণী", "2. Monthly Expense Statement"),
    SERVICE_CHARGE_COLLECTION("৩. সার্ভিস চার্জ আদায়", "3. Service Charge Collection"),
    OUTSTANDING_SERVICE_CHARGE("৪. বকেয়া সার্ভিস চার্জ তালিকা", "4. Outstanding Service Charges"),
    STAFF_SALARY("৫. কর্মচারী বেতন বিবরণী", "5. Staff Salary Statement"),
    GAS_CONSUMPTION("৬. গ্যাস ব্যবহার রিপোর্ট", "6. Gas Consumption Report"),
    DESCO_ELECTRICITY("৭. ডেসকো বিদ্যুৎ রিপোর্ট", "7. DESCO Electricity Report"),
    GENERATOR_FUEL("৮. জেনারেটর জ্বালানি রিপোর্ট", "8. Generator Fuel Report"),
    GENERATOR_EXPENSE("৯. জেনারেটর ব্যয় রিপোর্ট", "9. Generator Expense Report"),
    LIFT_SERVICING("১০. লিফট সার্ভিসিং ইতিহাস", "10. Lift Servicing History"),
    ANNUAL_FINANCIAL("১১. বার্ষিক আর্থিক রিপোর্ট", "11. Annual Building Financial Report"),
    FIVE_YEAR_COMPARISON("১২. পাঁচ বছরের আর্থিক তুলনা", "12. Five-Year Financial Comparison");

    fun label(lang: AppLanguage): String = AppStrings.t(bn, en, lang)
}

enum class PeriodFilter(val bn: String, val en: String) {
    MONTHLY("মাসিক", "Monthly"),
    QUARTERLY("ত্রৈমাসিক", "Quarterly"),
    YEARLY("বার্ষিক", "Yearly");

    fun label(lang: AppLanguage): String = AppStrings.t(bn, en, lang)
}

@Composable
fun ReportsScreen(
    settings: BuildingSettingsEntity,
    apartments: List<ApartmentEntity>,
    transactions: List<TransactionEntity>,
    serviceCharges: List<ServiceChargeEntity>,
    salaryRecords: List<SalaryRecordEntity>,
    gasReadings: List<GasReadingEntity>,
    descoReadings: List<DescoReadingEntity>,
    fuelPurchases: List<FuelPurchaseEntity>,
    fuelConsumptions: List<FuelConsumptionEntity>,
    generatorMaintenance: List<GeneratorMaintenanceEntity>,
    liftServices: List<LiftServiceEntity>,
    selectedMonth: Int,
    selectedYear: Int,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var reportType by remember { mutableStateOf(ReportType.MONTHLY_INCOME) }
    var periodFilter by remember { mutableStateOf(PeriodFilter.MONTHLY) }
    var floorFilter by remember { mutableStateOf<Int?>(null) }

    val availableFloors = remember(apartments) { apartments.map { it.floorNumber }.distinct().sorted() }

    fun matchesPeriod(m: Int, y: Int): Boolean = when (periodFilter) {
        PeriodFilter.MONTHLY -> m == selectedMonth && y == selectedYear
        PeriodFilter.QUARTERLY -> {
            val q = (selectedMonth - 1) / 3
            val mq = (m - 1) / 3
            y == selectedYear && q == mq
        }
        PeriodFilter.YEARLY -> y == selectedYear
    }

    data class ReportOutput(
        val headers: List<String>,
        val rows: List<List<String>>,
        val summary: String
    )

    val output = remember(
        reportType, periodFilter, floorFilter, selectedMonth, selectedYear,
        transactions, serviceCharges, salaryRecords, gasReadings, descoReadings,
        fuelPurchases, fuelConsumptions, generatorMaintenance, liftServices, settings
    ) {
        when (reportType) {
            ReportType.MONTHLY_INCOME -> {
                val list = transactions.filter { it.type == TransactionType.INCOME && matchesPeriod(it.month, it.year) }
                ReportOutput(
                    listOf("Code", "Date", "Category", "Description", "Amount"),
                    list.map { listOf(it.transactionCode, DhakaTime.formatDate(it.dateMillis, AppLanguage.EN), it.category, it.description, "৳ ${it.amount}") },
                    "Total Income: ${AppStrings.currency(list.sumOf { it.amount }, lang)}"
                )
            }
            ReportType.MONTHLY_EXPENSE -> {
                val list = transactions.filter { it.type == TransactionType.EXPENSE && matchesPeriod(it.month, it.year) }
                ReportOutput(
                    listOf("Code", "Date", "Category", "Description", "Amount"),
                    list.map { listOf(it.transactionCode, DhakaTime.formatDate(it.dateMillis, AppLanguage.EN), it.category, it.description, "৳ ${it.amount}") },
                    "Total Expenses: ${AppStrings.currency(list.sumOf { it.amount }, lang)}"
                )
            }
            ReportType.SERVICE_CHARGE_COLLECTION -> {
                val list = serviceCharges.filter { matchesPeriod(it.month, it.year) && (floorFilter == null || it.floorNumber == floorFilter) }
                ReportOutput(
                    listOf("Apt", "Tenant", "Period", "Total Due", "Paid", "Status"),
                    list.map { listOf(it.apartmentNumber, it.tenantName, "${it.month}/${it.year}", "৳ ${it.totalDue}", "৳ ${it.amountPaid}", it.paymentStatus.name) },
                    "Collected: ${AppStrings.currency(list.sumOf { it.amountPaid }, lang)}"
                )
            }
            ReportType.OUTSTANDING_SERVICE_CHARGE -> {
                val list = serviceCharges.filter { it.dueAmount > 0.0 && (floorFilter == null || it.floorNumber == floorFilter) }
                ReportOutput(
                    listOf("Apt", "Tenant", "Period", "Total", "Paid", "Remaining Due"),
                    list.map { listOf(it.apartmentNumber, it.tenantName, "${it.month}/${it.year}", "৳ ${it.totalDue}", "৳ ${it.amountPaid}", "৳ ${it.dueAmount}") },
                    "Total Outstanding: ${AppStrings.currency(list.sumOf { it.dueAmount }, lang)}"
                )
            }
            ReportType.STAFF_SALARY -> {
                val list = salaryRecords.filter { matchesPeriod(it.month, it.year) }
                ReportOutput(
                    listOf("Staff", "Designation", "Period", "Payable", "Paid", "Status"),
                    list.map { listOf(it.staffName, it.designation, "${it.month}/${it.year}", "৳ ${it.totalPayable}", "৳ ${it.amountPaid}", it.paymentStatus.name) },
                    "Total Paid: ${AppStrings.currency(list.sumOf { it.amountPaid }, lang)}"
                )
            }
            ReportType.GAS_CONSUMPTION -> {
                val list = gasReadings.filter { matchesPeriod(it.month, it.year) && (floorFilter == null || it.floorNumber == floorFilter) }
                ReportOutput(
                    listOf("Floor", "Apt", "Meter", "Period", "Open", "Close", "Usage", "Cost"),
                    list.map { listOf("F${it.floorNumber}", it.apartmentNumber, it.gasMeterNumber, "${it.month}/${it.year}", "${it.openingReading}", "${it.closingReading}", "${it.consumption}", "৳ ${it.totalCost}") },
                    "Total Usage: ${list.sumOf { it.consumption }} | Total Cost: ${AppStrings.currency(list.sumOf { it.totalCost }, lang)}"
                )
            }
            ReportType.DESCO_ELECTRICITY -> {
                val list = descoReadings.filter { matchesPeriod(it.month, it.year) && (floorFilter == null || it.floorNumber == floorFilter) }
                ReportOutput(
                    listOf("Floor", "Apt", "Meter", "Period", "kWh", "Bill", "Status"),
                    list.map { listOf("F${it.floorNumber}", it.apartmentNumber, it.descoMeterNumber, "${it.month}/${it.year}", "${it.consumption}", "৳ ${it.electricityBill}", it.paymentStatus.name) },
                    "Total kWh: ${list.sumOf { it.consumption }} | Total Bill: ${AppStrings.currency(list.sumOf { it.electricityBill }, lang)}"
                )
            }
            ReportType.GENERATOR_FUEL -> {
                val list = fuelConsumptions.filter { matchesPeriod(it.month, it.year) }
                ReportOutput(
                    listOf("Date", "Opening (L)", "Added (L)", "Consumed (L)", "Closing (L)", "Hours"),
                    list.map { listOf(DhakaTime.formatDate(it.dateMillis, AppLanguage.EN), "${it.openingBalance}", "${it.fuelAdded}", "${it.fuelConsumed}", "${it.closingBalance}", "${it.runningHours}") },
                    "Total Consumed: ${list.sumOf { it.fuelConsumed }} L"
                )
            }
            ReportType.GENERATOR_EXPENSE -> {
                val fp = fuelPurchases.filter { matchesPeriod(it.month, it.year) }
                val gm = generatorMaintenance.filter { matchesPeriod(DhakaTime.monthOf(it.maintenanceDateMillis), DhakaTime.yearOf(it.maintenanceDateMillis)) }
                val rows = fp.map { listOf(DhakaTime.formatDate(it.dateMillis, AppLanguage.EN), "Fuel Purchase", "${it.quantityLiters} L", "৳ ${it.totalCost}") } +
                    gm.map { listOf(DhakaTime.formatDate(it.maintenanceDateMillis, AppLanguage.EN), "Maintenance", it.maintenanceType, "৳ ${it.totalCost}") }
                val total = fp.sumOf { it.totalCost } + gm.sumOf { it.totalCost }
                ReportOutput(listOf("Date", "Type", "Details", "Cost"), rows, "Total Generator Expense: ${AppStrings.currency(total, lang)}")
            }
            ReportType.LIFT_SERVICING -> {
                ReportOutput(
                    listOf("Lift", "Company", "Last Service", "Next Service", "Type", "Cost"),
                    liftServices.map { listOf(it.liftName, it.serviceCompany, DhakaTime.formatDate(it.lastServiceDateMillis, AppLanguage.EN), DhakaTime.formatDate(it.nextServiceDateMillis, AppLanguage.EN), it.serviceType, "৳ ${it.serviceCost}") },
                    "Total Lift Cost: ${AppStrings.currency(liftServices.sumOf { it.serviceCost }, lang)}"
                )
            }
            ReportType.ANNUAL_FINANCIAL -> {
                val rows = (1..12).map { m ->
                    val inc = transactions.filter { it.year == selectedYear && it.month == m && it.type == TransactionType.INCOME }.sumOf { it.amount }
                    val exp = transactions.filter { it.year == selectedYear && it.month == m && it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                    listOf(AppStrings.monthName(m, lang), "৳ $inc", "৳ $exp", "৳ ${inc - exp}")
                }
                val totalInc = transactions.filter { it.year == selectedYear && it.type == TransactionType.INCOME }.sumOf { it.amount }
                val totalExp = transactions.filter { it.year == selectedYear && it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                ReportOutput(listOf("Month", "Income", "Expense", "Net"), rows, "Annual Net ($selectedYear): ${AppStrings.currency(totalInc - totalExp, lang)}")
            }
            ReportType.FIVE_YEAR_COMPARISON -> {
                val rows = (settings.calendarStartYear..settings.calendarEndYear).map { y ->
                    val inc = transactions.filter { it.year == y && it.type == TransactionType.INCOME }.sumOf { it.amount }
                    val exp = transactions.filter { it.year == y && it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                    listOf(y.toString(), "৳ $inc", "৳ $exp", "৳ ${inc - exp}")
                }
                ReportOutput(listOf("Year", "Total Income", "Total Expense", "Net Balance"), rows, "${settings.calendarStartYear}–${settings.calendarEndYear} Financial Comparison")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("রিপোর্ট ও বিশ্লেষণ (১২টি রিপোর্ট)", "Reports & Analytics", lang),
            subtitle = output.summary
        )

        DropdownSelector(
            label = AppStrings.t("রিপোর্টের ধরন নির্বাচন করুন", "Select Report Type", lang),
            options = ReportType.entries,
            selected = reportType,
            optionLabel = { it.label(lang) },
            onSelected = { reportType = it }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PeriodFilter.entries.forEach { pf ->
                FilterChip(
                    selected = periodFilter == pf,
                    onClick = { periodFilter = pf },
                    label = { Text(pf.label(lang)) }
                )
            }
        }

        if (availableFloors.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = floorFilter == null, onClick = { floorFilter = null }, label = { Text(AppStrings.t("সব ফ্লোর", "All Floors", lang)) })
                availableFloors.take(5).forEach { f ->
                    FilterChip(selected = floorFilter == f, onClick = { floorFilter = if (floorFilter == f) null else f }, label = { Text("F$f") })
                }
            }
        }

        MonthYearSelectorBar(selectedMonth, selectedYear, settings.calendarStartYear, settings.calendarEndYear, lang, onMonthYearChange)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SafCsvExportButton(
                label = AppStrings.t("CSV / Excel ডাউনলোড", "Export CSV / Excel", lang),
                suggestedFileName = "${reportType.name.lowercase()}_${selectedYear}_${selectedMonth}.csv",
                csvProvider = { ExportHelper.buildCsv(output.headers, output.rows) },
                onExported = onMessage,
                modifier = Modifier.weight(1f)
            )
            ActionSkyButton(
                text = AppStrings.t("PDF প্রিন্ট / সেভ", "Print / Save PDF", lang),
                icon = Icons.Default.PictureAsPdf,
                onClick = {
                    val th = output.headers.joinToString("") { "<th>$it</th>" }
                    val trs = output.rows.joinToString("") { r -> "<tr>" + r.joinToString("") { "<td>$it</td>" } + "</tr>" }
                    ExportHelper.printHtmlAsPdf(
                        context,
                        reportType.name,
                        reportType.label(lang),
                        "<table><tr>$th</tr>$trs</table><div class='summary'>${output.summary}</div>"
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (output.rows.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Assessment,
                title = AppStrings.t("কোনো তথ্য পাওয়া যায়নি", "No Data For Selected Filter", lang),
                description = AppStrings.t("অন্য মাস, বছর বা রিপোর্ট নির্বাচন করুন।", "Try another month, year, or add records first.", lang)
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(output.rows) { row ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            row.forEachIndexed { idx, cell ->
                                val h = output.headers.getOrElse(idx) { "" }
                                Text(
                                    text = "$h: $cell",
                                    style = if (idx == 0) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                                    fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
