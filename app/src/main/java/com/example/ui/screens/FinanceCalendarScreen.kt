package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DhakaTime
import com.example.util.ExportHelper

private val INCOME_CATEGORIES = listOf(
    "Monthly Service Charges",
    "Other Collections",
    "Additional Income",
    "Other Receipts"
)

private val EXPENSE_CATEGORIES = listOf(
    "Security Guard Salary",
    "Manager Salary",
    "Cleaner Salary",
    "Generator Fuel",
    "Generator Maintenance",
    "Lift Servicing",
    "Electricity / Common Area Bills",
    "Plumbing",
    "Electrical Repairs",
    "Cleaning Supplies",
    "Building Repairs",
    "Other Expenses"
)

@Composable
fun IncomeExpensesScreen(
    user: UserEntity,
    transactions: List<TransactionEntity>,
    openingBalances: List<OpeningBalanceEntity>,
    selectedMonth: Int,
    selectedYear: Int,
    minYear: Int,
    maxYear: Int,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onSaveTransaction: (Long, TransactionType, String, String, Double, String, String, String) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onSetOpeningBalance: (Int, Int, Double) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val canManage = RolePermissions.canManageTransactions(user.role)
    var showAddDialog by remember { mutableStateOf(false) }
    var showOpeningDialog by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val periodKey = "$selectedYear-${selectedMonth.toString().padStart(2, '0')}"
    val openingBalance = openingBalances.firstOrNull { it.periodKey == periodKey }?.openingBalance ?: 0.0

    val monthTx = remember(transactions, selectedMonth, selectedYear) {
        transactions.filter { it.month == selectedMonth && it.year == selectedYear }
    }
    val totalIncome = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val totalExpense = monthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val monthlyBalance = totalIncome - totalExpense
    val closingBalance = openingBalance + monthlyBalance

    val expenseByCategory = remember(monthTx) {
        monthTx.filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .map { (cat, list) -> cat.take(10) to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
            .take(6)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("আয় ও ব্যয় হিসাব (ক্যাশবুক)", "Income & Expense Ledger", lang),
            action = if (canManage) {
                {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActionSkyButton(text = AppStrings.t("ওপেনিং", "Opening", lang), onClick = { showOpeningDialog = true })
                        ActionOrangeButton(text = AppStrings.t("+ এন্ট্রি", "+ Entry", lang), onClick = { showAddDialog = true }, testTag = "add_tx_btn")
                    }
                }
            } else null
        )

        MonthYearSelectorBar(selectedMonth, selectedYear, minYear, maxYear, lang, onMonthYearChange)

        // Cashbook Summary Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStatCard(AppStrings.t("প্রারম্ভিক", "Opening", lang), AppStrings.currency(openingBalance, lang), Icons.Default.AccountBalance, Modifier.weight(1f))
            KpiStatCard(AppStrings.t("মোট আয়", "Total Income", lang), AppStrings.currency(totalIncome, lang), Icons.Default.TrendingUp, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStatCard(AppStrings.t("মোট ব্যয়", "Total Expense", lang), AppStrings.currency(totalExpense, lang), Icons.Default.TrendingDown, Modifier.weight(1f), accentColor = StatusUnpaidText)
            KpiStatCard(
                AppStrings.t("সমাপনী ব্যালেন্স", "Closing Balance", lang),
                AppStrings.currency(closingBalance, lang),
                Icons.Default.AccountBalanceWallet,
                Modifier.weight(1f),
                accentColor = if (closingBalance >= 0) BrandGreen else StatusUnpaidText
            )
        }

        if (expenseByCategory.isNotEmpty()) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(12.dp)) {
                    Text(AppStrings.t("খাত অনুযায়ী ব্যয়", "Expense Breakdown by Category", lang), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    SingleSeriesBarChart(items = expenseByCategory, barColor = StatusPartialText)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SafCsvExportButton(
                label = AppStrings.t("CSV / Excel", "CSV / Excel", lang),
                suggestedFileName = "cashbook_${selectedYear}_${selectedMonth}.csv",
                csvProvider = {
                    ExportHelper.buildCsv(
                        listOf("Code", "Date", "Type", "Category", "Description", "Amount", "Method", "Entered By"),
                        monthTx.map {
                            listOf(
                                it.transactionCode, DhakaTime.formatDate(it.dateMillis, AppLanguage.EN),
                                it.type.name, it.category, it.description, it.amount.toString(),
                                it.paymentMethod, it.enteredBy
                            )
                        }
                    )
                },
                onExported = onMessage,
                modifier = Modifier.weight(1f)
            )
            ActionSkyButton(
                text = AppStrings.t("প্রিন্ট / PDF", "Print / PDF", lang),
                icon = Icons.Default.Print,
                onClick = {
                    val rows = monthTx.joinToString("") {
                        "<tr><td>${it.transactionCode}</td><td>${DhakaTime.formatDate(it.dateMillis, AppLanguage.EN)}</td><td>${it.type.name}</td><td>${it.category}</td><td>${it.description}</td><td>৳ ${it.amount}</td></tr>"
                    }
                    ExportHelper.printHtmlAsPdf(
                        context,
                        "Cashbook_${selectedYear}_${selectedMonth}",
                        "Monthly Cashbook — ${AppStrings.monthName(selectedMonth, lang)} $selectedYear",
                        "<table><tr><th>ID</th><th>Date</th><th>Type</th><th>Category</th><th>Description</th><th>Amount</th></tr>$rows</table><div class='summary'>Opening: ৳ $openingBalance | Income: ৳ $totalIncome | Expense: ৳ $totalExpense | Closing: ৳ $closingBalance</div>"
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (monthTx.isEmpty()) {
            EmptyStateCard(Icons.Default.AccountBalanceWallet, AppStrings.t("এই মাসে কোনো লেনদেন নেই", "No Transactions This Month", lang), AppStrings.t("আয় ও ব্যয়ের সকল লেনদেন '+ এন্ট্রি' দিয়ে যুক্ত করুন।", "Add income or expense entries using '+ Entry'.", lang))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(monthTx, key = { it.id }) { tx ->
                    val isIncome = tx.type == TransactionType.INCOME
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(tx.description, fontWeight = FontWeight.Bold)
                                Text("${tx.category} • ${tx.paymentMethod} • ${DhakaTime.formatDate(tx.dateMillis, lang)}", style = MaterialTheme.typography.bodySmall)
                                Text("${tx.transactionCode} • ${tx.enteredBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = (if (isIncome) "+ " else "- ") + AppStrings.currency(tx.amount, lang),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncome) BrandGreen else StatusUnpaidText
                                )
                                if (canManage) {
                                    IconButton(onClick = { deletingTx = tx }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusUnpaidText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOpeningDialog) {
        var openAmt by remember { mutableStateOf(openingBalance.toString()) }
        AlertDialog(
            onDismissRequest = { showOpeningDialog = false },
            title = { Text("${AppStrings.t("প্রারম্ভিক ব্যালেন্স", "Opening Balance", lang)} ($selectedMonth/$selectedYear)") },
            text = {
                OutlinedTextField(
                    value = openAmt,
                    onValueChange = { openAmt = it },
                    label = { Text(AppStrings.t("প্রারম্ভিক টাকা (৳)", "Opening Balance (৳)", lang)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("সংরক্ষণ", "Save", lang),
                    onClick = {
                        onSetOpeningBalance(selectedMonth, selectedYear, openAmt.toDoubleOrNull() ?: 0.0)
                        showOpeningDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showOpeningDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    if (showAddDialog) {
        var txType by remember { mutableStateOf(TransactionType.EXPENSE) }
        var category by remember { mutableStateOf(EXPENSE_CATEGORIES.first()) }
        var desc by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("Cash") }
        var remarks by remember { mutableStateOf("") }
        var attachmentUri by remember { mutableStateOf("") }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) attachmentUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(AppStrings.t("নতুন লেনদেন যোগ করুন", "Add Transaction", lang)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = txType == TransactionType.INCOME,
                            onClick = { txType = TransactionType.INCOME; category = INCOME_CATEGORIES.first() },
                            label = { Text(TransactionType.INCOME.label(lang)) }
                        )
                        FilterChip(
                            selected = txType == TransactionType.EXPENSE,
                            onClick = { txType = TransactionType.EXPENSE; category = EXPENSE_CATEGORIES.first() },
                            label = { Text(TransactionType.EXPENSE.label(lang)) }
                        )
                    }
                    DropdownSelector(
                        label = AppStrings.t("ক্যাটাগরি", "Category", lang),
                        options = if (txType == TransactionType.INCOME) INCOME_CATEGORIES else EXPENSE_CATEGORIES,
                        selected = category,
                        optionLabel = { it },
                        onSelected = { category = it }
                    )
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(AppStrings.t("বিবরণ*", "Description*", lang)) })
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text(AppStrings.t("পরিমাণ (৳)*", "Amount (৳)*", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    DropdownSelector(
                        label = AppStrings.t("পেমেন্ট মাধ্যম", "Payment Method", lang),
                        options = listOf("Cash", "bKash", "Nagad", "Bank Transfer", "Cheque"),
                        selected = method,
                        optionLabel = { it },
                        onSelected = { method = it }
                    )
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (attachmentUri.isBlank()) AppStrings.t("রসিদ ছবি সংযুক্ত করুন", "Attach Receipt Photo", lang) else AppStrings.t("ছবি সংযুক্ত হয়েছে ✓", "Photo Attached ✓", lang))
                    }
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text(AppStrings.t("মন্তব্য", "Remarks", lang)) })
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("সংরক্ষণ", "Save", lang),
                    enabled = desc.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        val cal = DhakaTime.currentCalendar().apply {
                            set(selectedYear, selectedMonth - 1, 15.coerceAtMost(DhakaTime.daysInMonth(selectedMonth, selectedYear)))
                        }
                        onSaveTransaction(cal.timeInMillis, txType, category, desc, amount.toDoubleOrNull() ?: 0.0, method, attachmentUri, remarks)
                        showAddDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = AppStrings.t("লেনদেন মুছবেন?", "Delete Transaction?", lang),
            message = "${tx.transactionCode}: ${tx.description}",
            lang = lang,
            onConfirm = { onDeleteTransaction(tx); deletingTx = null },
            onDismiss = { deletingTx = null }
        )
    }
}

@Composable
fun FiveYearCalendarScreen(
    user: UserEntity,
    settings: BuildingSettingsEntity,
    events: List<CalendarEventEntity>,
    liftServices: List<LiftServiceEntity>,
    transactions: List<TransactionEntity>,
    selectedMonth: Int,
    selectedYear: Int,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onAddEvent: (String, String, Long, CalendarEventType, Boolean) -> Unit,
    onDeleteEvent: (CalendarEventEntity) -> Unit
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0=Monthly, 1=Yearly, 2=Daily
    var selectedDay by remember { mutableIntStateOf(1) }
    var showAddEvent by remember { mutableStateOf(false) }

    val yearsRange = remember(settings.calendarStartYear, settings.calendarEndYear) {
        (settings.calendarStartYear..settings.calendarEndYear).toList()
    }
    val activeYear = selectedYear.coerceIn(settings.calendarStartYear, settings.calendarEndYear)
    val daysInMonth = DhakaTime.daysInMonth(selectedMonth, activeYear)
    val startOffset = DhakaTime.firstDayOfWeekOffset(selectedMonth, activeYear)
    val isLeap = DhakaTime.isLeapYear(activeYear)

    // Combine user calendar events + automated system reminder dates for the selected month
    val monthEvents = remember(events, selectedMonth, activeYear) {
        events.filter { it.month == selectedMonth && it.year == activeYear }
    }
    val monthLiftDates = remember(liftServices, selectedMonth, activeYear) {
        liftServices.filter {
            DhakaTime.monthOf(it.nextServiceDateMillis) == selectedMonth &&
                DhakaTime.yearOf(it.nextServiceDateMillis) == activeYear
        }
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("পাঁচ বছরের ক্যালেন্ডার (${AppStrings.num(settings.calendarStartYear, lang)}–${AppStrings.num(settings.calendarEndYear, lang)})", "5-Year Calendar (${settings.calendarStartYear}–${settings.calendarEndYear})", lang),
            subtitle = if (isLeap) AppStrings.t("${AppStrings.num(activeYear, lang)} (অধিবর্ষ / Leap Year)", "$activeYear (Leap Year)", lang) else AppStrings.t("হিসাবরক্ষণ ও রিমাইন্ডার ক্যালেন্ডার", "Accounting Period & Reminder Calendar", lang),
            action = {
                ActionOrangeButton(text = AppStrings.t("+ ইভেন্ট", "+ Event", lang), onClick = { showAddEvent = true }, testTag = "add_cal_event_btn")
            }
        )

        // Year Pills across 2026-2030+
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            yearsRange.forEach { y ->
                FilterChip(
                    selected = y == activeYear,
                    onClick = { onMonthYearChange(selectedMonth, y) },
                    label = { Text(AppStrings.num(y, lang)) }
                )
            }
        }

        TabRow(selectedTabIndex = viewMode) {
            Tab(selected = viewMode == 0, onClick = { viewMode = 0 }, text = { Text(AppStrings.t("মাসিক", "Monthly", lang)) })
            Tab(selected = viewMode == 1, onClick = { viewMode = 1 }, text = { Text(AppStrings.t("বার্ষিক", "Yearly", lang)) })
            Tab(selected = viewMode == 2, onClick = { viewMode = 2 }, text = { Text(AppStrings.t("দৈনিক", "Daily", lang)) })
        }

        when (viewMode) {
            0 -> {
                MonthYearSelectorBar(selectedMonth, activeYear, settings.calendarStartYear, settings.calendarEndYear, lang, onMonthYearChange)

                // Automated monthly building schedule banner
                Surface(color = BrandLightGreen, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(AppStrings.t("নির্ধারিত মাসিক সময়সূচী", "Monthly Accounting & Utility Dates", lang), fontWeight = FontWeight.Bold, color = BrandDarkGreen)
                        Text(
                            AppStrings.t(
                                "• বেতন প্রদান: ${AppStrings.num(settings.salaryNotifyDay, lang)} তারিখ • সার্ভিস চার্জ: ${AppStrings.num(settings.serviceChargeNotifyDay, lang)} তারিখ • গ্যাস ও ডেসকো রিডিং: ${AppStrings.num(settings.gasNotifyDay, lang)} তারিখ",
                                "• Salaries: Day ${settings.salaryNotifyDay} • Service Charge: Day ${settings.serviceChargeNotifyDay} • Gas/DESCO: Day ${settings.gasNotifyDay}",
                                lang
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandDarkGreen
                        )
                    }
                }

                // Weekday headers + Monthly Grid
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            AppStrings.weekDaysShort(lang).forEach { wd ->
                                Text(wd, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BrandDarkGreen)
                            }
                        }
                        val totalCells = startOffset + daysInMonth
                        val rows = (totalCells + 6) / 7
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - startOffset + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val hasCustom = monthEvents.any { DhakaTime.dayOfMonth(it.eventDateMillis) == dayNum }
                                        val hasSystem = dayNum == settings.salaryNotifyDay ||
                                            dayNum == settings.serviceChargeNotifyDay ||
                                            dayNum == settings.gasNotifyDay ||
                                            dayNum == settings.descoNotifyDay ||
                                            monthLiftDates.any { DhakaTime.dayOfMonth(it.nextServiceDateMillis) == dayNum }
                                        val isSelected = selectedDay == dayNum
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) BrandGreen else if (hasCustom || hasSystem) BrandLightGreen else MaterialTheme.colorScheme.surface)
                                                .clickable {
                                                    selectedDay = dayNum
                                                    viewMode = 2
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = AppStrings.num(dayNum, lang),
                                                    color = if (isSelected) BrandWhite else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (isSelected || hasCustom || hasSystem) FontWeight.Bold else FontWeight.Normal,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                if (hasCustom || hasSystem) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSelected) BrandWhite else if (hasCustom) AccentOnLightOrange else BrandGreen)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).height(44.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // Yearly 12-month overview
                (1..12).chunked(3).forEach { rowMonths ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowMonths.forEach { m ->
                            val evtCount = events.count { it.year == activeYear && it.month == m }
                            val txCount = transactions.count { it.year == activeYear && it.month == m }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = if (m == selectedMonth) BrandLightGreen else MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, if (m == selectedMonth) BrandGreen else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1f).clickable {
                                    onMonthYearChange(m, activeYear)
                                    viewMode = 0
                                }
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(AppStrings.monthName(m, lang), fontWeight = FontWeight.Bold, color = BrandDarkGreen)
                                    Text("${AppStrings.num(DhakaTime.daysInMonth(m, activeYear), lang)} ${AppStrings.t("দিন", "days", lang)}", style = MaterialTheme.typography.labelSmall)
                                    Text("${AppStrings.t("ইভেন্ট", "Events", lang)}: ${AppStrings.num(evtCount, lang)}", style = MaterialTheme.typography.labelSmall, color = BrandGreen)
                                    if (RolePermissions.canViewFinances(user.role)) {
                                        Text("${AppStrings.t("লেনদেন", "Tx", lang)}: ${AppStrings.num(txCount, lang)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                // Daily Detail View
                val safeDay = selectedDay.coerceIn(1, daysInMonth)
                val dayEvents = monthEvents.filter { DhakaTime.dayOfMonth(it.eventDateMillis) == safeDay }
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { selectedDay = (safeDay - 1).coerceAtLeast(1) }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Prev day")
                            }
                            Text(
                                "${AppStrings.num(safeDay, lang)} ${AppStrings.monthName(selectedMonth, lang)}, ${AppStrings.num(activeYear, lang)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { selectedDay = (safeDay + 1).coerceAtMost(daysInMonth) }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next day")
                            }
                        }
                        if (safeDay == settings.salaryNotifyDay) {
                            StatusBadge(AppStrings.t("বেতন পরিশোধের তারিখ", "Staff Salary Payment Day", lang), StatusInfoBg, StatusInfoText)
                        }
                        if (safeDay == settings.serviceChargeNotifyDay) {
                            StatusBadge(AppStrings.t("সার্ভিস চার্জ আদায়ের তারিখ", "Service Charge Collection Day", lang), StatusPaidBg, StatusPaidText)
                        }
                        if (safeDay == settings.gasNotifyDay || safeDay == settings.descoNotifyDay) {
                            StatusBadge(AppStrings.t("গ্যাস ও ডেসকো মিটার আপডেট", "Gas & DESCO Reading Update", lang), StatusPartialBg, StatusPartialText)
                        }
                        if (dayEvents.isEmpty()) {
                            Text(AppStrings.t("এই দিনে কোনো কাস্টম ইভেন্ট নেই।", "No custom events for this date.", lang), style = MaterialTheme.typography.bodySmall)
                        } else {
                            dayEvents.forEach { ev ->
                                Surface(color = BrandLightGreen, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(ev.title, fontWeight = FontWeight.Bold, color = BrandDarkGreen)
                                            Text("${ev.eventType.label(lang)} • ${ev.description}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { onDeleteEvent(ev) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusUnpaidText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEvent) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var day by remember { mutableStateOf(selectedDay.coerceIn(1, daysInMonth).toString()) }
        var type by remember { mutableStateOf(CalendarEventType.GENERAL) }
        var reminder by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddEvent = false },
            title = { Text(AppStrings.t("ক্যালেন্ডার ইভেন্ট যোগ", "Add Calendar Event", lang)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(AppStrings.t("শিরোনাম*", "Event Title*", lang)) }, singleLine = true)
                    OutlinedTextField(value = day, onValueChange = { day = it }, label = { Text("${AppStrings.t("দিন", "Day", lang)} (1-$daysInMonth)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    DropdownSelector(
                        label = AppStrings.t("ধরন", "Event Type", lang),
                        options = CalendarEventType.entries,
                        selected = type,
                        optionLabel = { it.label(lang) },
                        onSelected = { type = it }
                    )
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(AppStrings.t("বিবরণ", "Description", lang)) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = reminder, onCheckedChange = { reminder = it })
                        Text(AppStrings.t("রিমাইন্ডার সক্রিয় রাখুন", "Enable Reminder", lang))
                    }
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("সংরক্ষণ", "Save", lang),
                    enabled = title.isNotBlank(),
                    onClick = {
                        val d = (day.toIntOrNull() ?: 1).coerceIn(1, daysInMonth)
                        val millis = DhakaTime.toDayBounds(d, selectedMonth, activeYear).first
                        onAddEvent(title, desc, millis, type, reminder)
                        showAddEvent = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAddEvent = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }
}
