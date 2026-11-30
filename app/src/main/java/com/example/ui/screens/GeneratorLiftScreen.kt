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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DhakaTime

@Composable
fun GeneratorScreen(
    user: UserEntity,
    purchases: List<FuelPurchaseEntity>,
    consumptions: List<FuelConsumptionEntity>,
    maintenances: List<GeneratorMaintenanceEntity>,
    selectedMonth: Int,
    selectedYear: Int,
    minYear: Int,
    maxYear: Int,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onAddPurchase: (Long, String, Double, Double, String, String, String) -> Unit,
    onAddConsumption: (Long, Double, Double, Double, Double, Boolean, String) -> Unit,
    onAddMaintenance: (Long, String, String, Double, Long?, String) -> Unit
) {
    val canManage = RolePermissions.canManageGeneratorAndLift(user.role)
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Consumption, 1=Purchases, 2=Maintenance
    var showPurchaseDialog by remember { mutableStateOf(false) }
    var showConsumptionDialog by remember { mutableStateOf(false) }
    var showMaintDialog by remember { mutableStateOf(false) }

    val currentBalance = consumptions.firstOrNull()?.closingBalance ?: 0.0
    val monthFuelCost = purchases.filter { it.month == selectedMonth && it.year == selectedYear }.sumOf { it.totalCost }
    val monthFuelUsed = consumptions.filter { it.month == selectedMonth && it.year == selectedYear }.sumOf { it.fuelConsumed }

    val annualFuelChart = remember(consumptions, selectedYear, lang) {
        (1..12).map { m ->
            val used = consumptions.filter { it.year == selectedYear && it.month == m }.sumOf { it.fuelConsumed }
            AppStrings.shortMonthName(m, lang) to used
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("জেনারেটর ও জ্বালানি", "Generator & Fuel Management", lang),
            action = if (canManage) {
                {
                    ActionOrangeButton(
                        text = when (selectedTab) {
                            0 -> AppStrings.t("+ ব্যবহার", "+ Usage", lang)
                            1 -> AppStrings.t("+ ক্রয়", "+ Purchase", lang)
                            else -> AppStrings.t("+ সার্ভিস", "+ Maint", lang)
                        },
                        onClick = {
                            when (selectedTab) {
                                0 -> showConsumptionDialog = true
                                1 -> showPurchaseDialog = true
                                else -> showMaintDialog = true
                            }
                        },
                        testTag = "generator_add_btn"
                    )
                }
            } else null
        )

        MonthYearSelectorBar(selectedMonth, selectedYear, minYear, maxYear, lang, onMonthYearChange)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStatCard(AppStrings.t("বর্তমান ব্যালেন্স", "Fuel Balance", lang), "${AppStrings.num(currentBalance, lang)} L", Icons.Default.LocalGasStation, Modifier.weight(1f))
            KpiStatCard(AppStrings.t("মাসিক ব্যবহার", "Month Used", lang), "${AppStrings.num(monthFuelUsed, lang)} L", Icons.Default.Speed, Modifier.weight(1f))
            KpiStatCard(AppStrings.t("মাসিক ক্রয় খরচ", "Fuel Spend", lang), AppStrings.currency(monthFuelCost, lang), Icons.Default.Payments, Modifier.weight(1f), accentColor = StatusPartialText)
        }

        if (consumptions.any { it.year == selectedYear && it.fuelConsumed > 0 }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(AppStrings.t("বার্ষিক জ্বালানি ব্যবহার (লিটার)", "Annual Fuel Usage (Liters)", lang), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    SingleSeriesBarChart(items = annualFuelChart, barColor = BrandDarkGreen)
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(AppStrings.t("ব্যবহার", "Usage", lang)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(AppStrings.t("ক্রয়", "Purchases", lang)) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(AppStrings.t("মেইনটেন্যান্স", "Maintenance", lang)) })
        }

        when (selectedTab) {
            0 -> {
                if (consumptions.isEmpty()) {
                    EmptyStateCard(Icons.Default.Speed, AppStrings.t("কোনো ব্যবহার রেকর্ড নেই", "No Consumption Records", lang), AppStrings.t("জেনারেটরের দৈনিক বা মাসিক জ্বালানি ব্যবহার যোগ করুন।", "Record fuel consumption and running hours.", lang))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(consumptions, key = { it.id }) { c ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(DhakaTime.formatDate(c.dateMillis, lang), fontWeight = FontWeight.Bold)
                                        Text("${AppStrings.t("সমাপনী", "Closing", lang)}: ${AppStrings.num(c.closingBalance, lang)} L", fontWeight = FontWeight.Bold, color = BrandGreen)
                                    }
                                    Text("${AppStrings.t("শুরু", "Open", lang)}: ${c.openingBalance} L + ${AppStrings.t("যোগ", "Added", lang)}: ${c.fuelAdded} L - ${AppStrings.t("ব্যয়", "Used", lang)}: ${c.fuelConsumed} L | ${c.runningHours} hrs", style = MaterialTheme.typography.bodySmall)
                                    if (c.notes.isNotBlank()) Text(c.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (purchases.isEmpty()) {
                    EmptyStateCard(Icons.Default.LocalGasStation, AppStrings.t("কোনো ক্রয় রেকর্ড নেই", "No Fuel Purchases", lang), AppStrings.t("ডিজেল/জ্বালানি ক্রয়ের রসিদ যোগ করুন।", "Record fuel purchases and supplier invoices.", lang))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(purchases, key = { it.id }) { p ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${p.fuelType} • ${AppStrings.num(p.quantityLiters, lang)} L", fontWeight = FontWeight.Bold)
                                        Text(AppStrings.currency(p.totalCost, lang), fontWeight = FontWeight.Bold, color = StatusPartialText)
                                    }
                                    Text("${DhakaTime.formatDate(p.dateMillis, lang)} • ${p.supplierName.ifBlank { "-" }} • Inv: ${p.invoiceNumber.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (maintenances.isEmpty()) {
                    EmptyStateCard(Icons.Default.Build, AppStrings.t("কোনো মেইনটেন্যান্স রেকর্ড নেই", "No Maintenance History", lang), AppStrings.t("জেনারেটর সার্ভিসিংয়ের তথ্য যোগ করুন।", "Log generator servicing & repairs.", lang))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(maintenances, key = { it.id }) { m ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(m.maintenanceType, fontWeight = FontWeight.Bold)
                                        Text(AppStrings.currency(m.totalCost, lang), fontWeight = FontWeight.Bold, color = StatusUnpaidText)
                                    }
                                    Text("${DhakaTime.formatDate(m.maintenanceDateMillis, lang)} • ${m.serviceProvider}", style = MaterialTheme.typography.bodySmall)
                                    if (m.nextMaintenanceDateMillis != null) {
                                        Text("${AppStrings.t("পরবর্তী তারিখ", "Next Date", lang)}: ${DhakaTime.formatDate(m.nextMaintenanceDateMillis, lang)}", style = MaterialTheme.typography.labelSmall, color = BrandGreen)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPurchaseDialog) {
        var fuelType by remember { mutableStateOf("Diesel") }
        var liters by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var supplier by remember { mutableStateOf("") }
        var invoice by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPurchaseDialog = false },
            title = { Text(AppStrings.t("জ্বালানি ক্রয়", "Fuel Purchase", lang)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fuelType, onValueChange = { fuelType = it }, label = { Text(AppStrings.t("জ্বালানির ধরন", "Fuel Type", lang)) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = liters, onValueChange = { liters = it }, label = { Text(AppStrings.t("পরিমাণ (লিটার)", "Liters", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text(AppStrings.t("প্রতি লিটার (৳)", "Price/L", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text(AppStrings.t("সরবরাহকারী", "Supplier", lang)) }, singleLine = true)
                    OutlinedTextField(value = invoice, onValueChange = { invoice = it }, label = { Text(AppStrings.t("ইনভয়েস নং", "Invoice #", lang)) }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(AppStrings.t("নোট", "Notes", lang)) })
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("সংরক্ষণ", "Save", lang),
                    enabled = (liters.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        onAddPurchase(DhakaTime.nowMillis(), fuelType, liters.toDoubleOrNull() ?: 0.0, price.toDoubleOrNull() ?: 0.0, supplier, invoice, notes)
                        showPurchaseDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showPurchaseDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    if (showConsumptionDialog) {
        var opening by remember { mutableStateOf(currentBalance.toString()) }
        var added by remember { mutableStateOf("0") }
        var consumed by remember { mutableStateOf("") }
        var hours by remember { mutableStateOf("") }
        var correction by remember { mutableStateOf(false) }
        var notes by remember { mutableStateOf("") }
        val openV = opening.toDoubleOrNull() ?: 0.0
        val addV = added.toDoubleOrNull() ?: 0.0
        val conV = consumed.toDoubleOrNull() ?: 0.0
        val closeV = openV + addV - conV

        AlertDialog(
            onDismissRequest = { showConsumptionDialog = false },
            title = { Text(AppStrings.t("জ্বালানি ব্যবহার এন্ট্রি", "Fuel Consumption", lang)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = opening, onValueChange = { opening = it }, label = { Text(AppStrings.t("শুরুর ব্যালেন্স", "Opening (L)", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = added, onValueChange = { added = it }, label = { Text(AppStrings.t("যোগ (লিটার)", "Added (L)", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = consumed, onValueChange = { consumed = it }, label = { Text(AppStrings.t("ব্যবহৃত (লিটার)", "Consumed (L)", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text(AppStrings.t("চালু সময় (ঘণ্টা)", "Hours", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Surface(color = if (closeV < 0) StatusUnpaidBg else BrandLightGreen, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${AppStrings.t("সমাপনী ব্যালেন্স", "Closing Balance", lang)}: ${AppStrings.num(closeV, lang)} L",
                            color = if (closeV < 0) StatusUnpaidText else BrandDarkGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (closeV < 0 && RolePermissions.canAuthorizeFuelCorrection(user.role)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = correction, onCheckedChange = { correction = it })
                            Text(AppStrings.t("অনুমোদিত সংশোধন এন্ট্রি (Authorize Negative Correction)", "Authorize negative correction", lang), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(AppStrings.t("নোট", "Notes", lang)) })
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("সংরক্ষণ", "Save", lang),
                    enabled = consumed.isNotBlank(),
                    onClick = {
                        onAddConsumption(DhakaTime.nowMillis(), openV, addV, conV, hours.toDoubleOrNull() ?: 0.0, correction, notes)
                        showConsumptionDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showConsumptionDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    if (showMaintDialog) {
        var type by remember { mutableStateOf("") }
        var provider by remember { mutableStateOf("") }
        var cost by remember { mutableStateOf("") }
        var daysUntilNext by remember { mutableStateOf("90") }
        var remarks by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMaintDialog = false },
            title = { Text(AppStrings.t("জেনারেটর মেইনটেন্যান্স", "Generator Maintenance", lang)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text(AppStrings.t("সার্ভিসের ধরন*", "Maintenance Type*", lang)) }, singleLine = true)
                    OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text(AppStrings.t("সেবা প্রদানকারী", "Service Provider", lang)) }, singleLine = true)
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text(AppStrings.t("মোট খরচ (৳)", "Total Cost (৳)", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = daysUntilNext, onValueChange = { daysUntilNext = it }, label = { Text(AppStrings.t("কত দিন পর পরবর্তী সার্ভিস", "Days Until Next Service", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text(AppStrings.t("মন্তব্য", "Remarks", lang)) })
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("সংরক্ষণ", "Save", lang),
                    enabled = type.isNotBlank(),
                    onClick = {
                        val now = DhakaTime.nowMillis()
                        val nextDays = daysUntilNext.toLongOrNull()
                        val nextMillis = nextDays?.let { now + it * 86_400_000L }
                        onAddMaintenance(now, type, provider, cost.toDoubleOrNull() ?: 0.0, nextMillis, remarks)
                        showMaintDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showMaintDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }
}

@Composable
fun LiftScreen(
    user: UserEntity,
    lifts: List<LiftRecordEntity>,
    services: List<LiftServiceEntity>,
    lang: AppLanguage,
    onSaveLift: (LiftRecordEntity) -> Unit,
    onAddService: (LiftServiceEntity) -> Unit
) {
    val canManage = RolePermissions.canManageGeneratorAndLift(user.role)
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Servicing Logs, 1=Lifts
    var showAddLift by remember { mutableStateOf(false) }
    var showAddService by remember { mutableStateOf(false) }

    val totalCost = services.sumOf { it.serviceCost }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("লিফট ও সার্ভিসিং ব্যবস্থাপনা", "Lift Servicing & Maintenance", lang),
            action = if (canManage) {
                {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActionSkyButton(text = AppStrings.t("+ লিফট", "+ Lift", lang), onClick = { showAddLift = true })
                        ActionOrangeButton(text = AppStrings.t("+ সার্ভিস", "+ Service", lang), onClick = { showAddService = true })
                    }
                }
            } else null
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStatCard(AppStrings.t("মোট লিফট", "Total Lifts", lang), AppStrings.num(lifts.size, lang), Icons.Default.Elevator, Modifier.weight(1f))
            KpiStatCard(AppStrings.t("সার্ভিসিং ব্যয়", "Total Service Cost", lang), AppStrings.currency(totalCost, lang), Icons.Default.Payments, Modifier.weight(1f), accentColor = StatusPartialText)
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(AppStrings.t("সার্ভিসিং ইতিহাস", "Service History", lang)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(AppStrings.t("লিফট তালিকা", "Lifts", lang)) })
        }

        if (selectedTab == 0) {
            if (services.isEmpty()) {
                EmptyStateCard(Icons.Default.Elevator, AppStrings.t("কোনো সার্ভিসিং রেকর্ড নেই", "No Lift Service Records", lang), AppStrings.t("লিফট যোগ করে সার্ভিসিং তারিখ, টেকনিশিয়ান ও খরচ সংরক্ষণ করুন।", "Add lifts and log servicing schedules and costs.", lang))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(services, key = { it.id }) { s ->
                        val isOverdue = s.nextServiceDateMillis < DhakaTime.nowMillis()
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${s.liftName} — ${s.serviceType}", fontWeight = FontWeight.Bold)
                                    StatusBadge(
                                        label = if (isOverdue) AppStrings.t("মেয়াদোত্তীর্ণ", "Overdue", lang) else AppStrings.t("আসন্ন", "Scheduled", lang),
                                        bgColor = if (isOverdue) StatusUnpaidBg else StatusPaidBg,
                                        textColor = if (isOverdue) StatusUnpaidText else StatusPaidText
                                    )
                                }
                                Text("${s.serviceCompany} • ${s.technicianName} (${s.contactNumber})", style = MaterialTheme.typography.bodySmall)
                                Text("${AppStrings.t("শেষ সার্ভিস", "Last", lang)}: ${DhakaTime.formatDate(s.lastServiceDateMillis, lang)} | ${AppStrings.t("পরবর্তী", "Next", lang)}: ${DhakaTime.formatDate(s.nextServiceDateMillis, lang)}", style = MaterialTheme.typography.bodySmall, color = BrandGreen)
                                Text("${AppStrings.t("খরচ", "Cost", lang)}: ${AppStrings.currency(s.serviceCost, lang)} | ${AppStrings.t("যন্ত্রাংশ", "Parts", lang)}: ${s.partsReplaced.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        } else {
            if (lifts.isEmpty()) {
                EmptyStateCard(Icons.Default.Elevator, AppStrings.t("কোনো লিফট যোগ করা হয়নি", "No Lifts Registered", lang), AppStrings.t("'+ লিফট' বাটনে চাপ দিয়ে ভবনের লিফট যোগ করুন।", "Tap '+ Lift' to register elevators in your building.", lang))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(lifts, key = { it.id }) { l ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(l.liftName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text("${l.serviceCompany} • ${l.technicianName} (${l.contactNumber})", style = MaterialTheme.typography.bodySmall)
                                if (l.warrantyDetails.isNotBlank()) Text("${AppStrings.t("ওয়ারেন্টি", "Warranty", lang)}: ${l.warrantyDetails}", style = MaterialTheme.typography.labelSmall, color = BrandGreen)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddLift) {
        var name by remember { mutableStateOf("") }
        var company by remember { mutableStateOf("") }
        var tech by remember { mutableStateOf("") }
        var contact by remember { mutableStateOf("") }
        var warranty by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddLift = false },
            title = { Text(AppStrings.t("নতুন লিফট যোগ করুন", "Add Lift", lang)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(AppStrings.t("লিফটের নাম/নম্বর*", "Lift Name / #*", lang)) }, singleLine = true)
                    OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text(AppStrings.t("সার্ভিস কোম্পানি", "Service Company", lang)) }, singleLine = true)
                    OutlinedTextField(value = tech, onValueChange = { tech = it }, label = { Text(AppStrings.t("টেকনিশিয়ান", "Technician", lang)) }, singleLine = true)
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(AppStrings.t("ফোন নম্বর", "Contact Number", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(value = warranty, onValueChange = { warranty = it }, label = { Text(AppStrings.t("ওয়ারেন্টি তথ্য", "Warranty Details", lang)) })
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("সংরক্ষণ", "Save", lang),
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSaveLift(LiftRecordEntity(liftName = name.trim(), serviceCompany = company.trim(), technicianName = tech.trim(), contactNumber = contact.trim(), warrantyDetails = warranty.trim()))
                        showAddLift = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAddLift = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    if (showAddService) {
        var selectedLift by remember { mutableStateOf(lifts.firstOrNull()) }
        var liftNameManual by remember { mutableStateOf("") }
        var serviceType by remember { mutableStateOf("Routine Monthly Servicing") }
        var cost by remember { mutableStateOf("0") }
        var parts by remember { mutableStateOf("") }
        var nextDays by remember { mutableStateOf("30") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddService = false },
            title = { Text(AppStrings.t("লিফট সার্ভিসিং রেকর্ড", "Log Lift Service", lang)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (lifts.isNotEmpty()) {
                        DropdownSelector(
                            label = AppStrings.t("লিফট", "Lift", lang),
                            options = lifts,
                            selected = selectedLift,
                            optionLabel = { it.liftName },
                            onSelected = { selectedLift = it }
                        )
                    } else {
                        OutlinedTextField(value = liftNameManual, onValueChange = { liftNameManual = it }, label = { Text(AppStrings.t("লিফটের নাম*", "Lift Name*", lang)) }, singleLine = true)
                    }
                    OutlinedTextField(value = serviceType, onValueChange = { serviceType = it }, label = { Text(AppStrings.t("সার্ভিসের ধরন", "Service Type", lang)) }, singleLine = true)
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text(AppStrings.t("খরচ (৳)", "Service Cost (৳)", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = parts, onValueChange = { parts = it }, label = { Text(AppStrings.t("পরিবর্তিত যন্ত্রাংশ", "Parts Replaced", lang)) }, singleLine = true)
                    OutlinedTextField(value = nextDays, onValueChange = { nextDays = it }, label = { Text(AppStrings.t("কত দিন পর পরবর্তী সার্ভিস", "Days Until Next Service", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(AppStrings.t("বিস্তারিত", "Maintenance Details", lang)) })
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("সংরক্ষণ", "Save", lang),
                    enabled = selectedLift != null || liftNameManual.isNotBlank(),
                    onClick = {
                        val now = DhakaTime.nowMillis()
                        val days = nextDays.toLongOrNull() ?: 30L
                        val l = selectedLift
                        onAddService(
                            LiftServiceEntity(
                                liftId = l?.id ?: 0L,
                                liftName = l?.liftName ?: liftNameManual.trim(),
                                serviceCompany = l?.serviceCompany ?: "",
                                technicianName = l?.technicianName ?: "",
                                contactNumber = l?.contactNumber ?: "",
                                lastServiceDateMillis = now,
                                nextServiceDateMillis = now + days * 86_400_000L,
                                serviceType = serviceType.trim(),
                                serviceCost = cost.toDoubleOrNull() ?: 0.0,
                                partsReplaced = parts.trim(),
                                maintenanceDetails = details.trim(),
                                warrantyDetails = l?.warrantyDetails ?: ""
                            )
                        )
                        showAddService = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAddService = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }
}
