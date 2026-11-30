package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DhakaTime

@Composable
fun DashboardScreen(
    user: UserEntity,
    settings: BuildingSettingsEntity,
    selectedMonth: Int,
    selectedYear: Int,
    floors: List<FloorEntity>,
    apartments: List<ApartmentEntity>,
    serviceCharges: List<ServiceChargeEntity>,
    salaryRecords: List<SalaryRecordEntity>,
    fuelConsumptions: List<FuelConsumptionEntity>,
    liftServices: List<LiftServiceEntity>,
    transactions: List<TransactionEntity>,
    complaints: List<ComplaintEntity>,
    notices: List<BuildingNoticeEntity>,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    val canViewFinances = RolePermissions.canViewFinances(user.role)
    val isResident = user.role == UserRole.RESIDENT

    val totalFloors = floors.size
    val totalApartments = apartments.size
    val occupiedApts = apartments.count { it.status == ApartmentStatus.OCCUPIED }
    val vacantApts = apartments.count { it.status == ApartmentStatus.VACANT }
    val totalResidents = apartments.filter { it.status == ApartmentStatus.OCCUPIED }.sumOf { it.familyMembersCount }

    val monthCharges = serviceCharges.filter { it.month == selectedMonth && it.year == selectedYear }
    val currentMonthScCollection = monthCharges.sumOf { it.amountPaid }
    val pendingScList = monthCharges.filter { it.paymentStatus != PaymentStatus.PAID }

    val monthTransactions = transactions.filter { it.month == selectedMonth && it.year == selectedYear }
    val monthIncome = monthTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val monthExpenses = monthTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

    val monthSalaries = salaryRecords
        .filter { it.month == selectedMonth && it.year == selectedYear }
        .sumOf { it.amountPaid }

    val currentFuelBalance = fuelConsumptions.firstOrNull()?.closingBalance ?: 0.0
    val pendingMaintenance = complaints.count { it.status != ComplaintStatus.RESOLVED }

    // 6-month / 12-month Annual Overview
    val annualChartData = remember(transactions, selectedYear, lang) {
        (1..12).map { m ->
            val mTx = transactions.filter { it.year == selectedYear && it.month == m }
            MonthlyBarData(
                label = AppStrings.shortMonthName(m, lang),
                income = mTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                expense = mTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            )
        }
    }

    val annualIncome = transactions.filter { it.year == selectedYear && it.type == TransactionType.INCOME }.sumOf { it.amount }
    val annualExpense = transactions.filter { it.year == selectedYear && it.type == TransactionType.EXPENSE }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header Banner
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = BrandDarkGreen)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(BrandDarkGreen, BrandGreen))
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = AppStrings.t("স্বাগতম, ${user.fullName}", "Welcome, ${user.fullName}", lang),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = BrandWhite
                    )
                    Text(
                        text = "${settings.buildingNameBn} • ${user.role.label(lang)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrandLightGreen
                    )
                    if (isResident && user.linkedApartmentId != null) {
                        val myApt = apartments.firstOrNull { it.id == user.linkedApartmentId }
                        if (myApt != null) {
                            Spacer(Modifier.height(4.dp))
                            Surface(color = BrandWhite.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = AppStrings.t(
                                        "আপনার ফ্ল্যাট: ${myApt.apartmentNumber} (তলা ${myApt.floorNumber})",
                                        "Your Apartment: ${myApt.apartmentNumber} (Floor ${myApt.floorNumber})",
                                        lang
                                    ),
                                    color = BrandWhite,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Month & Year Filter
        MonthYearSelectorBar(
            month = selectedMonth,
            year = selectedYear,
            minYear = settings.calendarStartYear,
            maxYear = settings.calendarEndYear,
            lang = lang,
            onChanged = onMonthYearChange
        )

        if (isResident) {
            // Resident Dashboard (Privacy-isolated: only own apartment, own bills, notices, complaints)
            val myCharges = serviceCharges.filter { it.apartmentId == user.linkedApartmentId }
            val myUnpaid = myCharges.sumOf { it.dueAmount }
            val myPaid = myCharges.sumOf { it.amountPaid }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiStatCard(
                    title = AppStrings.t("আপনার বকেয়া", "Your Due", lang),
                    value = AppStrings.currency(myUnpaid, lang),
                    icon = Icons.Default.ReceiptLong,
                    accentColor = if (myUnpaid > 0) StatusUnpaidText else BrandGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateRoute("service_charges") }
                )
                KpiStatCard(
                    title = AppStrings.t("মোট পরিশোধ", "Total Paid", lang),
                    value = AppStrings.currency(myPaid, lang),
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateRoute("service_charges") }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiStatCard(
                    title = AppStrings.t("সচল নোটিশ", "Active Notices", lang),
                    value = AppStrings.num(notices.size, lang),
                    icon = Icons.Default.Campaign,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateRoute("notices_complaints") }
                )
                KpiStatCard(
                    title = AppStrings.t("আপনার অভিযোগ", "Your Complaints", lang),
                    value = AppStrings.num(complaints.count { it.residentUserId == user.id }, lang),
                    icon = Icons.Default.ReportProblem,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateRoute("notices_complaints") }
                )
            }
        } else {
            // Management / Guard KPI Cards
            SectionHeader(
                title = AppStrings.t("ভবনের সারসংক্ষেপ", "Building Overview", lang),
                subtitle = "${AppStrings.monthName(selectedMonth, lang)} ${AppStrings.num(selectedYear, lang)}"
            )

            // 10 KPI Cards in clean 2-column rows
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                    title = AppStrings.t("মোট ফ্লোর", "Total Floors", lang),
                    value = AppStrings.num(totalFloors, lang),
                    icon = Icons.Default.Layers,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateRoute("floors_apartments") }
                )
                KpiStatCard(
                    title = AppStrings.t("মোট ফ্ল্যাট", "Total Apartments", lang),
                    value = AppStrings.num(totalApartments, lang),
                    icon = Icons.Default.Apartment,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateRoute("floors_apartments") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                    title = AppStrings.t("ভাড়া/বসবাসরত ফ্ল্যাট", "Occupied Apartments", lang),
                    value = AppStrings.num(occupiedApts, lang),
                    icon = Icons.Default.Home,
                    accentColor = BrandGreen,
                    modifier = Modifier.weight(1f)
                )
                KpiStatCard(
                    title = AppStrings.t("খালি ফ্ল্যাট", "Vacant Apartments", lang),
                    value = AppStrings.num(vacantApts, lang),
                    icon = Icons.Default.MeetingRoom,
                    accentColor = StatusPartialText,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard(
                    title = AppStrings.t("মোট বাসিন্দা", "Total Residents", lang),
                    value = AppStrings.num(totalResidents, lang),
                    icon = Icons.Default.Groups,
                    modifier = Modifier.weight(1f),
                    onClick = { if (RolePermissions.canViewResidentsDirectory(user.role)) onNavigateRoute("residents") }
                )
                KpiStatCard(
                    title = AppStrings.t("অপেক্ষমাণ কাজ", "Pending Maintenance", lang),
                    value = AppStrings.num(pendingMaintenance, lang),
                    icon = Icons.Default.Build,
                    accentColor = if (pendingMaintenance > 0) StatusPartialText else BrandGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateRoute("notices_complaints") }
                )
            }

            if (canViewFinances) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatCard(
                        title = AppStrings.t("চলতি মাসের চার্জ আদায়", "Service Charge Collected", lang),
                        value = AppStrings.currency(currentMonthScCollection, lang),
                        icon = Icons.Default.Payments,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("service_charges") }
                    )
                    KpiStatCard(
                        title = AppStrings.t("মোট মাসিক ব্যয়", "Total Monthly Expenses", lang),
                        value = AppStrings.currency(monthExpenses, lang),
                        icon = Icons.Default.TrendingDown,
                        accentColor = StatusUnpaidText,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("income_expenses") }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatCard(
                        title = AppStrings.t("মোট মাসিক বেতন", "Total Monthly Salaries", lang),
                        value = AppStrings.currency(monthSalaries, lang),
                        icon = Icons.Default.Badge,
                        accentColor = StatusInfoText,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("staff_salaries") }
                    )
                    KpiStatCard(
                        title = AppStrings.t("জেনারেটর জ্বালানি", "Generator Fuel Balance", lang),
                        value = "${AppStrings.num(currentFuelBalance, lang)} L",
                        icon = Icons.Default.LocalGasStation,
                        accentColor = if (currentFuelBalance <= settings.lowFuelThresholdLiters && fuelConsumptions.isNotEmpty()) StatusUnpaidText else BrandGreen,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateRoute("generator") }
                    )
                }

                // Income vs Expense Chart & Annual Overview
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = AppStrings.t("মাসিক ও বার্ষিক আয় বনাম ব্যয়", "Monthly & Annual Income vs Expense", lang),
                            subtitle = "${AppStrings.t("বছর", "Year", lang)} ${AppStrings.num(selectedYear, lang)}"
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(color = BrandLightGreen, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(AppStrings.t("বার্ষিক আয়", "Annual Income", lang), style = MaterialTheme.typography.labelSmall)
                                    Text(AppStrings.currency(annualIncome, lang), fontWeight = FontWeight.Bold, color = BrandDarkGreen)
                                }
                            }
                            Surface(color = StatusPartialBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(AppStrings.t("বার্ষিক ব্যয়", "Annual Expense", lang), style = MaterialTheme.typography.labelSmall)
                                    Text(AppStrings.currency(annualExpense, lang), fontWeight = FontWeight.Bold, color = StatusPartialText)
                                }
                            }
                        }
                        if (transactions.none { it.year == selectedYear }) {
                            Text(
                                text = AppStrings.t("এই বছরে কোনো লেনদেন এখনো যুক্ত হয়নি।", "No financial transactions recorded for this year yet.", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            IncomeExpenseBarChart(data = annualChartData, lang = lang)
                        }
                    }
                }

                // Pending Service Charge Payments
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(
                            title = AppStrings.t("বকেয়া সার্ভিস চার্জ", "Pending Service Charges", lang),
                            action = {
                                TextButton(onClick = { onNavigateRoute("service_charges") }) {
                                    Text(AppStrings.t("সব দেখুন", "View All", lang))
                                }
                            }
                        )
                        if (pendingScList.isEmpty()) {
                            Text(
                                text = AppStrings.t("নির্বাচিত মাসে কোনো বকেয়া সার্ভিস চার্জ নেই।", "No pending service charges for the selected month.", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            pendingScList.take(5).forEach { sc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${sc.apartmentNumber} — ${sc.tenantName}", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            AppStrings.t("বাকি: ${AppStrings.currency(sc.dueAmount, lang)}", "Due: ${AppStrings.currency(sc.dueAmount, lang)}", lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusUnpaidText
                                        )
                                    }
                                    StatusBadge(
                                        label = sc.paymentStatus.label(lang),
                                        bgColor = if (sc.paymentStatus == PaymentStatus.PARTIAL) StatusPartialBg else StatusUnpaidBg,
                                        textColor = if (sc.paymentStatus == PaymentStatus.PARTIAL) StatusPartialText else StatusUnpaidText
                                    )
                                }
                            }
                        }
                    }
                }

                // Recent Transactions
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(
                            title = AppStrings.t("সাম্প্রতিক লেনদেন", "Recent Transactions", lang),
                            action = {
                                TextButton(onClick = { onNavigateRoute("income_expenses") }) {
                                    Text(AppStrings.t("সব দেখুন", "View All", lang))
                                }
                            }
                        )
                        if (transactions.isEmpty()) {
                            Text(
                                text = AppStrings.t("এখনো কোনো আয় বা ব্যয় যুক্ত হয়নি।", "No transactions recorded yet.", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            transactions.take(5).forEach { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.description, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${tx.category} • ${DhakaTime.formatDate(tx.dateMillis, lang)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = (if (tx.type == TransactionType.INCOME) "+ " else "- ") + AppStrings.currency(tx.amount, lang),
                                        fontWeight = FontWeight.Bold,
                                        color = if (tx.type == TransactionType.INCOME) BrandGreen else StatusUnpaidText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Lift Servicing Dates (visible to all except strict private filter; safe non-financial info)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = AppStrings.t("আসন্ন লিফট সার্ভিসিং", "Upcoming Lift Servicing", lang),
                    action = {
                        if (RolePermissions.canManageGeneratorAndLift(user.role)) {
                            TextButton(onClick = { onNavigateRoute("lift") }) {
                                Text(AppStrings.t("ব্যবস্থাপনা", "Manage", lang))
                            }
                        }
                    }
                )
                if (liftServices.isEmpty()) {
                    Text(
                        text = AppStrings.t("কোনো লিফট সার্ভিসিং তারিখ যুক্ত নেই।", "No lift servicing dates scheduled yet.", lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    liftServices.take(4).forEach { svc ->
                        val isOverdue = svc.nextServiceDateMillis < DhakaTime.nowMillis()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(svc.liftName, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${svc.serviceCompany} • ${DhakaTime.formatDate(svc.nextServiceDateMillis, lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                label = if (isOverdue) AppStrings.t("মেয়াদোত্তীর্ণ", "Overdue", lang) else AppStrings.t("নির্ধারিত", "Scheduled", lang),
                                bgColor = if (isOverdue) StatusUnpaidBg else StatusInfoBg,
                                textColor = if (isOverdue) StatusUnpaidText else StatusInfoText
                            )
                        }
                    }
                }
            }
        }

        // Important Notices
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = AppStrings.t("গুরুত্বপূর্ণ নোটিশ", "Important Notices", lang),
                    action = {
                        TextButton(onClick = { onNavigateRoute("notices_complaints") }) {
                            Text(AppStrings.t("সব দেখুন", "View All", lang))
                        }
                    }
                )
                if (notices.isEmpty()) {
                    Text(
                        text = AppStrings.t("কোনো নোটিশ প্রকাশিত হয়নি।", "No building notices published yet.", lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    notices.take(3).forEach { n ->
                        Surface(color = BrandLightGreen, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(n.title, fontWeight = FontWeight.Bold, color = BrandDarkGreen)
                                    StatusBadge(
                                        label = n.priority.label(lang),
                                        bgColor = if (n.priority == NoticePriority.URGENT) StatusUnpaidBg else BrandWhite,
                                        textColor = if (n.priority == NoticePriority.URGENT) StatusUnpaidText else BrandDarkGreen
                                    )
                                }
                                Text(n.content, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Quick Module Shortcuts
        QuickModuleGrid(user.role, lang, onNavigateRoute)
    }
}

private data class QuickShortcut(val route: String, val labelBn: String, val labelEn: String, val icon: ImageVector)

@Composable
private fun QuickModuleGrid(role: UserRole, lang: AppLanguage, onNavigate: (String) -> Unit) {
    val all = listOfNotNull(
        QuickShortcut("building_info", "ভবনের তথ্য", "Building Info", Icons.Default.Domain),
        if (RolePermissions.canManageFloorsAndApartments(role) || role == UserRole.SECURITY_GUARD) QuickShortcut("floors_apartments", "ফ্লোর ও ফ্ল্যাট", "Floors & Apts", Icons.Default.Apartment) else null,
        if (RolePermissions.canManageUtilities(role)) QuickShortcut("gas", "গ্যাস", "Gas", Icons.Default.LocalFireDepartment) else null,
        if (RolePermissions.canManageUtilities(role)) QuickShortcut("desco", "ডেসকো", "DESCO", Icons.Default.ElectricBolt) else null,
        if (RolePermissions.canManageServiceCharges(role) || role == UserRole.RESIDENT) QuickShortcut("service_charges", "সার্ভিস চার্জ", "Service Charge", Icons.Default.ReceiptLong) else null,
        if (RolePermissions.canManageStaffSalaries(role)) QuickShortcut("staff_salaries", "কর্মচারী ও বেতন", "Staff & Salary", Icons.Default.Badge) else null,
        if (RolePermissions.canManageGeneratorAndLift(role)) QuickShortcut("generator", "জেনারেটর", "Generator", Icons.Default.Power) else null,
        if (RolePermissions.canManageGeneratorAndLift(role)) QuickShortcut("lift", "লিফট", "Lifts", Icons.Default.Elevator) else null,
        if (RolePermissions.canManageTransactions(role)) QuickShortcut("income_expenses", "আয়-ব্যয়", "Accounts", Icons.Default.AccountBalanceWallet) else null,
        QuickShortcut("calendar", "৫-বছর ক্যালেন্ডার", "5-Yr Calendar", Icons.Default.CalendarMonth),
        if (RolePermissions.canViewFinances(role)) QuickShortcut("reports", "রিপোর্ট", "Reports", Icons.Default.Assessment) else null,
        QuickShortcut("notices_complaints", "নোটিশ ও অভিযোগ", "Notices", Icons.Default.Campaign)
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = AppStrings.t("দ্রুত নেভিগেশন", "Quick Access", lang))
        all.chunked(3).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 84.dp)
                            .clickable { onNavigate(item.route) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(BrandLightGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(item.icon, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = AppStrings.t(item.labelBn, item.labelEn, lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2
                            )
                        }
                    }
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
