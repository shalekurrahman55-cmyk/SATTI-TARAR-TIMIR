package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DhakaTime
import com.example.util.ExportHelper

@Composable
fun GasManagementScreen(
    user: UserEntity,
    apartments: List<ApartmentEntity>,
    gasReadings: List<GasReadingEntity>,
    selectedMonth: Int,
    selectedYear: Int,
    minYear: Int,
    maxYear: Int,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onSaveGasReading: (ApartmentEntity, Int, Int, Double, Double, Double, String, Long) -> Unit,
    onDeleteGasReading: (GasReadingEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val canEdit = RolePermissions.canManageUtilities(user.role)
    var showAddDialog by remember { mutableStateOf(false) }
    var editingReading by remember { mutableStateOf<GasReadingEntity?>(null) }
    var deletingReading by remember { mutableStateOf<GasReadingEntity?>(null) }

    val daysInPeriod = DhakaTime.daysInMonth(selectedMonth, selectedYear)
    val monthReadings = remember(gasReadings, selectedMonth, selectedYear) {
        gasReadings.filter { it.month == selectedMonth && it.year == selectedYear }
    }
    val prevMonth = if (selectedMonth == 1) 12 else selectedMonth - 1
    val prevYear = if (selectedMonth == 1) selectedYear - 1 else selectedYear
    val prevMonthReadings = remember(gasReadings, prevMonth, prevYear) {
        gasReadings.filter { it.month == prevMonth && it.year == prevYear }
    }

    val totalConsumption = monthReadings.sumOf { it.consumption }
    val prevConsumption = prevMonthReadings.sumOf { it.consumption }
    val totalCost = monthReadings.sumOf { it.totalCost }
    val yearlyConsumption = gasReadings.filter { it.year == selectedYear }.sumOf { it.consumption }

    val floorTotals = remember(monthReadings) {
        monthReadings.groupBy { it.floorNumber }
            .toSortedMap()
            .map { (floor, list) -> "F$floor" to list.sumOf { it.consumption } }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("গ্যাস মিটার ও ব্যবহার", "Gas Management", lang),
            subtitle = AppStrings.t(
                "সময়কাল: ১–${AppStrings.num(daysInPeriod, lang)} ${AppStrings.monthName(selectedMonth, lang)}, ${AppStrings.num(selectedYear, lang)}",
                "Period: 1–$daysInPeriod ${AppStrings.monthName(selectedMonth, lang)} $selectedYear",
                lang
            ),
            action = if (canEdit) {
                {
                    ActionOrangeButton(
                        text = AppStrings.t("+ রিডিং", "+ Reading", lang),
                        onClick = { editingReading = null; showAddDialog = true },
                        testTag = "add_gas_btn"
                    )
                }
            } else null
        )

        MonthYearSelectorBar(selectedMonth, selectedYear, minYear, maxYear, lang, onMonthYearChange)

        // Summary Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStatCard(
                title = AppStrings.t("মাসিক গ্যাস ব্যবহার", "Monthly Usage", lang),
                value = "${AppStrings.num(totalConsumption, lang)} u",
                icon = Icons.Default.LocalFireDepartment,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                title = AppStrings.t("বার্ষিক ব্যবহার", "Yearly Usage", lang),
                value = "${AppStrings.num(yearlyConsumption, lang)} u",
                icon = Icons.Default.BarChart,
                accentColor = StatusInfoText,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                title = AppStrings.t("মাসিক খরচ", "Monthly Cost", lang),
                value = AppStrings.currency(totalCost, lang),
                icon = Icons.Default.Payments,
                accentColor = StatusPartialText,
                modifier = Modifier.weight(1f)
            )
        }

        if (prevConsumption > 0.0) {
            val diff = totalConsumption - prevConsumption
            Surface(color = BrandLightGreen, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = AppStrings.t(
                        "পূর্ববর্তী মাসের (${AppStrings.monthName(prevMonth, lang)}) তুলনায় পরিবর্তন: ${if (diff >= 0) "+" else ""}${AppStrings.num(diff, lang)} ইউনিট",
                        "vs Previous Month (${AppStrings.monthName(prevMonth, lang)}): ${if (diff >= 0) "+" else ""}${AppStrings.num(diff, lang)} units",
                        lang
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandDarkGreen,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (floorTotals.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(AppStrings.t("ফ্লোর অনুযায়ী গ্যাস ব্যবহার", "Floor-wise Gas Consumption", lang), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    SingleSeriesBarChart(items = floorTotals, barColor = BrandGreen)
                }
            }
        }

        // Export & Print Bar
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SafCsvExportButton(
                label = AppStrings.t("CSV এক্সপোর্ট", "Export CSV", lang),
                suggestedFileName = "gas_${selectedYear}_${selectedMonth}.csv",
                csvProvider = {
                    ExportHelper.buildCsv(
                        listOf("Floor", "Apartment", "Meter", "Month", "Year", "Opening", "Closing", "Consumption", "Rate", "Total Cost", "Updated By"),
                        monthReadings.map {
                            listOf(
                                it.floorNumber.toString(), it.apartmentNumber, it.gasMeterNumber,
                                it.month.toString(), it.year.toString(), it.openingReading.toString(),
                                it.closingReading.toString(), it.consumption.toString(),
                                it.ratePerUnit.toString(), it.totalCost.toString(), it.updatedBy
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
                    val rowsHtml = monthReadings.joinToString("") {
                        "<tr><td>${it.floorNumber}</td><td>${it.apartmentNumber}</td><td>${it.gasMeterNumber}</td><td>${it.openingReading}</td><td>${it.closingReading}</td><td>${it.consumption}</td><td>৳ ${it.totalCost}</td></tr>"
                    }
                    ExportHelper.printHtmlAsPdf(
                        context,
                        "Gas_Statement_${selectedYear}_${selectedMonth}",
                        "Gas Statement — ${AppStrings.monthName(selectedMonth, lang)} $selectedYear",
                        "<table><tr><th>Floor</th><th>Apt</th><th>Meter</th><th>Opening</th><th>Closing</th><th>Usage</th><th>Cost</th></tr>$rowsHtml</table><div class='summary'>Total Usage: $totalConsumption | Total Cost: ৳ $totalCost</div>"
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (monthReadings.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.LocalFireDepartment,
                title = AppStrings.t("এই মাসের গ্যাস রিডিং নেই", "No Gas Readings This Month", lang),
                description = AppStrings.t(
                    "পূর্ববর্তী মাসের ডেটা অক্ষুণ্ণ রেখে চলতি মাসের নতুন মিটার রিডিং যোগ করুন।",
                    "Add readings for this month without overwriting previous months.",
                    lang
                )
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(monthReadings, key = { it.id }) { item ->
                    val prevApt = prevMonthReadings.firstOrNull { it.apartmentId == item.apartmentId }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${AppStrings.t("ফ্ল্যাট", "Apt", lang)} ${item.apartmentNumber} (${AppStrings.t("মিটার", "Meter", lang)}: ${item.gasMeterNumber})",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${AppStrings.num(item.consumption, lang)} u",
                                    fontWeight = FontWeight.Bold,
                                    color = BrandGreen
                                )
                            }
                            Text(
                                "${AppStrings.t("শুরু", "Open", lang)}: ${AppStrings.num(item.openingReading, lang)} → ${AppStrings.t("শেষ", "Close", lang)}: ${AppStrings.num(item.closingReading, lang)} | ${AppStrings.t("খরচ", "Cost", lang)}: ${AppStrings.currency(item.totalCost, lang)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (prevApt != null) {
                                val delta = item.consumption - prevApt.consumption
                                Text(
                                    AppStrings.t(
                                        "গত মাস: ${AppStrings.num(prevApt.consumption, lang)} u (${if (delta >= 0) "+" else ""}${AppStrings.num(delta, lang)})",
                                        "Prev month: ${prevApt.consumption} u (${if (delta >= 0) "+" else ""}$delta)",
                                        lang
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (canEdit) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { editingReading = item; showAddDialog = true }) {
                                        Text(AppStrings.t("সম্পাদনা", "Edit", lang))
                                    }
                                    TextButton(onClick = { deletingReading = item }) {
                                        Text(AppStrings.t("মুছুন", "Delete", lang), color = StatusUnpaidText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        GasReadingDialog(
            apartments = apartments,
            initial = editingReading,
            month = selectedMonth,
            year = selectedYear,
            lang = lang,
            onDismiss = { showAddDialog = false },
            onSave = { apt, open, close, rate, rem ->
                onSaveGasReading(apt, selectedMonth, selectedYear, open, close, rate, rem, editingReading?.id ?: 0L)
                showAddDialog = false
            }
        )
    }

    deletingReading?.let { r ->
        ConfirmDeleteDialog(
            title = AppStrings.t("গ্যাস রিডিং মুছবেন?", "Delete Gas Reading?", lang),
            message = "${r.apartmentNumber} (${r.month}/${r.year})",
            lang = lang,
            onConfirm = { onDeleteGasReading(r); deletingReading = null },
            onDismiss = { deletingReading = null }
        )
    }
}

@Composable
private fun GasReadingDialog(
    apartments: List<ApartmentEntity>,
    initial: GasReadingEntity?,
    month: Int,
    year: Int,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (ApartmentEntity, Double, Double, Double, String) -> Unit
) {
    var selectedApt by remember {
        mutableStateOf(
            apartments.firstOrNull { it.id == initial?.apartmentId } ?: apartments.firstOrNull()
        )
    }
    var opening by remember { mutableStateOf(initial?.openingReading?.toString() ?: "") }
    var closing by remember { mutableStateOf(initial?.closingReading?.toString() ?: "") }
    var rate by remember { mutableStateOf(initial?.ratePerUnit?.toString() ?: "0") }
    var remarks by remember { mutableStateOf(initial?.remarks ?: "") }

    val openVal = opening.toDoubleOrNull() ?: 0.0
    val closeVal = closing.toDoubleOrNull() ?: 0.0
    val rateVal = rate.toDoubleOrNull() ?: 0.0
    val calcUsage = (closeVal - openVal).coerceAtLeast(0.0)
    val calcCost = calcUsage * rateVal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${AppStrings.t("গ্যাস রিডিং", "Gas Reading", lang)} (${AppStrings.monthName(month, lang)} $year)") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (apartments.isEmpty()) {
                    Text(AppStrings.t("প্রথমে ফ্ল্যাট যোগ করুন।", "Please add apartments first.", lang), color = StatusUnpaidText)
                } else {
                    DropdownSelector(
                        label = AppStrings.t("ফ্ল্যাট নির্বাচন করুন", "Select Apartment", lang),
                        options = apartments,
                        selected = selectedApt,
                        optionLabel = { "${it.apartmentNumber} (Meter: ${it.gasMeterNumber.ifBlank { "N/A" }})" },
                        onSelected = { selectedApt = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = opening,
                            onValueChange = { opening = it },
                            label = { Text(AppStrings.t("শুরুর রিডিং", "Opening", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = closing,
                            onValueChange = { closing = it },
                            label = { Text(AppStrings.t("শেষ রিডিং", "Closing", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { rate = it },
                        label = { Text(AppStrings.t("ইউনিট প্রতি দর (৳)", "Rate per Unit (৳)", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Surface(color = BrandLightGreen, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = AppStrings.t(
                                "ব্যবহার: ${AppStrings.num(calcUsage, lang)} ইউনিট | মোট খরচ: ${AppStrings.currency(calcCost, lang)}",
                                "Consumption: ${AppStrings.num(calcUsage, lang)} units | Cost: ${AppStrings.currency(calcCost, lang)}",
                                lang
                            ),
                            modifier = Modifier.padding(10.dp),
                            fontWeight = FontWeight.SemiBold,
                            color = BrandDarkGreen
                        )
                    }
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text(AppStrings.t("মন্তব্য", "Remarks", lang)) }
                    )
                }
            }
        },
        confirmButton = {
            PrimaryGreenButton(
                text = AppStrings.t("সংরক্ষণ", "Save", lang),
                enabled = selectedApt != null && closeVal >= openVal && closing.isNotBlank(),
                onClick = {
                    selectedApt?.let { onSave(it, openVal, closeVal, rateVal, remarks) }
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
    )
}

@Composable
fun DescoManagementScreen(
    user: UserEntity,
    apartments: List<ApartmentEntity>,
    descoReadings: List<DescoReadingEntity>,
    selectedMonth: Int,
    selectedYear: Int,
    minYear: Int,
    maxYear: Int,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onSaveDescoReading: (ApartmentEntity, Int, Int, Double, Double, Double, PaymentStatus, String, Long) -> Unit,
    onDeleteDescoReading: (DescoReadingEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val canEdit = RolePermissions.canManageUtilities(user.role)
    var showAddDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<DescoReadingEntity?>(null) }
    var deleting by remember { mutableStateOf<DescoReadingEntity?>(null) }

    val monthList = remember(descoReadings, selectedMonth, selectedYear) {
        descoReadings.filter { it.month == selectedMonth && it.year == selectedYear }
    }
    val totalKwh = monthList.sumOf { it.consumption }
    val totalBill = monthList.sumOf { it.electricityBill }
    val yearlyBill = descoReadings.filter { it.year == selectedYear }.sumOf { it.electricityBill }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("ডেসকো বিদ্যুৎ মিটার", "DESCO Electricity", lang),
            subtitle = AppStrings.t("পৃথক বিদ্যুৎ মিটার ও বিল রেকর্ড", "Separate Electricity Meter & Bill Records", lang),
            action = if (canEdit) {
                {
                    ActionOrangeButton(
                        text = AppStrings.t("+ ডেসকো", "+ DESCO", lang),
                        onClick = { editing = null; showAddDialog = true },
                        testTag = "add_desco_btn"
                    )
                }
            } else null
        )

        MonthYearSelectorBar(selectedMonth, selectedYear, minYear, maxYear, lang, onMonthYearChange)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStatCard(
                title = AppStrings.t("মাসিক ইউনিট", "Monthly kWh", lang),
                value = "${AppStrings.num(totalKwh, lang)} kWh",
                icon = Icons.Default.ElectricBolt,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                title = AppStrings.t("মাসিক বিল", "Monthly Bill", lang),
                value = AppStrings.currency(totalBill, lang),
                icon = Icons.Default.Receipt,
                accentColor = StatusPartialText,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                title = AppStrings.t("বার্ষিক বিল", "Yearly Bill", lang),
                value = AppStrings.currency(yearlyBill, lang),
                icon = Icons.Default.Assessment,
                accentColor = StatusInfoText,
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SafCsvExportButton(
                label = AppStrings.t("CSV এক্সপোর্ট", "Export CSV", lang),
                suggestedFileName = "desco_${selectedYear}_${selectedMonth}.csv",
                csvProvider = {
                    ExportHelper.buildCsv(
                        listOf("Floor", "Apartment", "DESCO Meter", "Month", "Year", "Opening", "Closing", "kWh", "Bill", "Status"),
                        monthList.map {
                            listOf(
                                it.floorNumber.toString(), it.apartmentNumber, it.descoMeterNumber,
                                it.month.toString(), it.year.toString(), it.openingReading.toString(),
                                it.closingReading.toString(), it.consumption.toString(),
                                it.electricityBill.toString(), it.paymentStatus.name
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
                    val rows = monthList.joinToString("") {
                        "<tr><td>${it.floorNumber}</td><td>${it.apartmentNumber}</td><td>${it.descoMeterNumber}</td><td>${it.openingReading}</td><td>${it.closingReading}</td><td>${it.consumption}</td><td>৳ ${it.electricityBill}</td><td>${it.paymentStatus.name}</td></tr>"
                    }
                    ExportHelper.printHtmlAsPdf(
                        context,
                        "DESCO_${selectedYear}_${selectedMonth}",
                        "DESCO Electricity Report — ${AppStrings.monthName(selectedMonth, lang)} $selectedYear",
                        "<table><tr><th>Floor</th><th>Apt</th><th>Meter</th><th>Open</th><th>Close</th><th>kWh</th><th>Bill</th><th>Status</th></tr>$rows</table>"
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (monthList.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.ElectricBolt,
                title = AppStrings.t("এই মাসের ডেসকো রেকর্ড নেই", "No DESCO Readings This Month", lang),
                description = AppStrings.t("ফ্ল্যাটগুলোর বিদ্যুৎ মিটার রিডিং ও বিল যোগ করুন।", "Add monthly DESCO meter readings and electricity bills.", lang)
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(monthList, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${AppStrings.t("ফ্ল্যাট", "Apt", lang)} ${item.apartmentNumber} (${item.descoMeterNumber})", fontWeight = FontWeight.Bold)
                                StatusBadge(
                                    label = item.paymentStatus.label(lang),
                                    bgColor = if (item.paymentStatus == PaymentStatus.PAID) StatusPaidBg else StatusUnpaidBg,
                                    textColor = if (item.paymentStatus == PaymentStatus.PAID) StatusPaidText else StatusUnpaidText
                                )
                            }
                            Text(
                                "${AppStrings.num(item.openingReading, lang)} → ${AppStrings.num(item.closingReading, lang)} = ${AppStrings.num(item.consumption, lang)} kWh | ${AppStrings.t("বিল", "Bill", lang)}: ${AppStrings.currency(item.electricityBill, lang)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (canEdit) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { editing = item; showAddDialog = true }) { Text(AppStrings.t("সম্পাদনা", "Edit", lang)) }
                                    TextButton(onClick = { deleting = item }) { Text(AppStrings.t("মুছুন", "Delete", lang), color = StatusUnpaidText) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DescoReadingDialog(
            apartments = apartments,
            initial = editing,
            month = selectedMonth,
            year = selectedYear,
            lang = lang,
            onDismiss = { showAddDialog = false },
            onSave = { apt, open, close, bill, status, rem ->
                onSaveDescoReading(apt, selectedMonth, selectedYear, open, close, bill, status, rem, editing?.id ?: 0L)
                showAddDialog = false
            }
        )
    }

    deleting?.let { r ->
        ConfirmDeleteDialog(
            title = AppStrings.t("ডেসকো রেকর্ড মুছবেন?", "Delete DESCO Record?", lang),
            message = "${r.apartmentNumber} (${r.month}/${r.year})",
            lang = lang,
            onConfirm = { onDeleteDescoReading(r); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun DescoReadingDialog(
    apartments: List<ApartmentEntity>,
    initial: DescoReadingEntity?,
    month: Int,
    year: Int,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (ApartmentEntity, Double, Double, Double, PaymentStatus, String) -> Unit
) {
    var selectedApt by remember { mutableStateOf(apartments.firstOrNull { it.id == initial?.apartmentId } ?: apartments.firstOrNull()) }
    var opening by remember { mutableStateOf(initial?.openingReading?.toString() ?: "") }
    var closing by remember { mutableStateOf(initial?.closingReading?.toString() ?: "") }
    var bill by remember { mutableStateOf(initial?.electricityBill?.toString() ?: "") }
    var status by remember { mutableStateOf(initial?.paymentStatus ?: PaymentStatus.UNPAID) }
    var remarks by remember { mutableStateOf(initial?.remarks ?: "") }

    val openVal = opening.toDoubleOrNull() ?: 0.0
    val closeVal = closing.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${AppStrings.t("ডেসকো রিডিং", "DESCO Reading", lang)} ($month/$year)") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (apartments.isEmpty()) {
                    Text(AppStrings.t("প্রথমে ফ্ল্যাট যোগ করুন।", "Add apartments first.", lang), color = StatusUnpaidText)
                } else {
                    DropdownSelector(
                        label = AppStrings.t("ফ্ল্যাট", "Apartment", lang),
                        options = apartments,
                        selected = selectedApt,
                        optionLabel = { "${it.apartmentNumber} (DESCO: ${it.descoMeterNumber.ifBlank { "N/A" }})" },
                        onSelected = { selectedApt = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = opening,
                            onValueChange = { opening = it },
                            label = { Text(AppStrings.t("শুরু", "Opening", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = closing,
                            onValueChange = { closing = it },
                            label = { Text(AppStrings.t("শেষ", "Closing", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = bill,
                        onValueChange = { bill = it },
                        label = { Text(AppStrings.t("বিদ্যুৎ বিল (৳)", "Electricity Bill (৳)", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    DropdownSelector(
                        label = AppStrings.t("পেমেন্ট অবস্থা", "Payment Status", lang),
                        options = listOf(PaymentStatus.UNPAID, PaymentStatus.PAID),
                        selected = status,
                        optionLabel = { it.label(lang) },
                        onSelected = { status = it }
                    )
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text(AppStrings.t("মন্তব্য", "Remarks", lang)) }
                    )
                }
            }
        },
        confirmButton = {
            PrimaryGreenButton(
                text = AppStrings.t("সংরক্ষণ", "Save", lang),
                enabled = selectedApt != null && closeVal >= openVal && closing.isNotBlank(),
                onClick = {
                    selectedApt?.let { onSave(it, openVal, closeVal, bill.toDoubleOrNull() ?: 0.0, status, remarks) }
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
    )
}
