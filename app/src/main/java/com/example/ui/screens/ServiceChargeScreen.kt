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
fun ServiceChargeScreen(
    user: UserEntity,
    apartments: List<ApartmentEntity>,
    serviceCharges: List<ServiceChargeEntity>,
    payments: List<ServiceChargePaymentEntity>,
    selectedMonth: Int,
    selectedYear: Int,
    minYear: Int,
    maxYear: Int,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onCreateServiceCharge: (ApartmentEntity, Int, Int, Double, Double, Double, String) -> Unit,
    onGenerateBulk: (Int, Int, Double) -> Unit,
    onRecordPayment: (ServiceChargeEntity, Double, String, String, String) -> Unit,
    onDeleteServiceCharge: (ServiceChargeEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val canManage = RolePermissions.canManageServiceCharges(user.role)
    val isResident = user.role == UserRole.RESIDENT

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Bills, 1=Payment History
    var filterStatus by remember { mutableStateOf<PaymentStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var payingCharge by remember { mutableStateOf<ServiceChargeEntity?>(null) }
    var receiptCharge by remember { mutableStateOf<ServiceChargeEntity?>(null) }
    var deletingCharge by remember { mutableStateOf<ServiceChargeEntity?>(null) }

    val visibleCharges = remember(serviceCharges, selectedMonth, selectedYear, filterStatus, isResident, user.linkedApartmentId) {
        serviceCharges.filter { sc ->
            val roleMatch = !isResident || sc.apartmentId == user.linkedApartmentId
            val periodMatch = isResident || (sc.month == selectedMonth && sc.year == selectedYear)
            val statusMatch = filterStatus == null || sc.paymentStatus == filterStatus
            roleMatch && periodMatch && statusMatch
        }
    }

    val visiblePayments = remember(payments, isResident, user.linkedApartmentId) {
        if (isResident) payments.filter { it.apartmentId == user.linkedApartmentId } else payments
    }

    val totalDue = visibleCharges.sumOf { it.totalDue }
    val totalCollected = visibleCharges.sumOf { it.amountPaid }
    val totalOutstanding = visibleCharges.sumOf { it.dueAmount }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("মাসিক সার্ভিস চার্জ", "Service Charge Management", lang),
            action = if (canManage) {
                {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActionSkyButton(
                            text = AppStrings.t("বাল্ক বিল", "Bulk Gen", lang),
                            onClick = { showBulkDialog = true },
                            testTag = "bulk_sc_btn"
                        )
                        ActionOrangeButton(
                            text = AppStrings.t("+ চার্জ", "+ Charge", lang),
                            onClick = { showCreateDialog = true },
                            testTag = "add_sc_btn"
                        )
                    }
                }
            } else null
        )

        if (!isResident) {
            MonthYearSelectorBar(selectedMonth, selectedYear, minYear, maxYear, lang, onMonthYearChange)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStatCard(AppStrings.t("মোট বিল", "Total Billed", lang), AppStrings.currency(totalDue, lang), Icons.Default.ReceiptLong, Modifier.weight(1f))
            KpiStatCard(AppStrings.t("আদায়কৃত", "Collected", lang), AppStrings.currency(totalCollected, lang), Icons.Default.CheckCircle, Modifier.weight(1f))
            KpiStatCard(AppStrings.t("বকেয়া", "Outstanding", lang), AppStrings.currency(totalOutstanding, lang), Icons.Default.PendingActions, Modifier.weight(1f), accentColor = StatusUnpaidText)
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(AppStrings.t("বিল তালিকা", "Bills", lang)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(AppStrings.t("পেমেন্ট ইতিহাস", "Payment History", lang)) })
        }

        if (selectedTab == 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text(AppStrings.t("সব", "All", lang)) })
                FilterChip(selected = filterStatus == PaymentStatus.UNPAID, onClick = { filterStatus = PaymentStatus.UNPAID }, label = { Text(PaymentStatus.UNPAID.label(lang)) })
                FilterChip(selected = filterStatus == PaymentStatus.PARTIAL, onClick = { filterStatus = PaymentStatus.PARTIAL }, label = { Text(PaymentStatus.PARTIAL.label(lang)) })
                FilterChip(selected = filterStatus == PaymentStatus.PAID, onClick = { filterStatus = PaymentStatus.PAID }, label = { Text(PaymentStatus.PAID.label(lang)) })
            }

            if (canManage) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SafCsvExportButton(
                        label = AppStrings.t("CSV এক্সপোর্ট", "Export CSV", lang),
                        suggestedFileName = "service_charges_${selectedYear}_${selectedMonth}.csv",
                        csvProvider = {
                            ExportHelper.buildCsv(
                                listOf("Apt", "Tenant", "Month", "Year", "Monthly", "Additional", "Discount", "Total Due", "Paid", "Remaining", "Status"),
                                visibleCharges.map {
                                    listOf(
                                        it.apartmentNumber, it.tenantName, it.month.toString(), it.year.toString(),
                                        it.monthlyCharge.toString(), it.additionalCharges.toString(), it.discount.toString(),
                                        it.totalDue.toString(), it.amountPaid.toString(), it.dueAmount.toString(), it.paymentStatus.name
                                    )
                                }
                            )
                        },
                        onExported = onMessage,
                        modifier = Modifier.weight(1f)
                    )
                    ActionSkyButton(
                        text = AppStrings.t("স্টেটমেন্ট PDF", "Statement PDF", lang),
                        icon = Icons.Default.Print,
                        onClick = {
                            val rows = visibleCharges.joinToString("") {
                                "<tr><td>${it.apartmentNumber}</td><td>${it.tenantName}</td><td>৳ ${it.totalDue}</td><td>৳ ${it.amountPaid}</td><td>৳ ${it.dueAmount}</td><td>${it.paymentStatus.name}</td></tr>"
                            }
                            ExportHelper.printHtmlAsPdf(
                                context,
                                "ServiceCharge_${selectedYear}_${selectedMonth}",
                                "Service Charge Statement — ${AppStrings.monthName(selectedMonth, lang)} $selectedYear",
                                "<table><tr><th>Apt</th><th>Tenant</th><th>Total Due</th><th>Paid</th><th>Due</th><th>Status</th></tr>$rows</table><div class='summary'>Collected: ৳ $totalCollected | Outstanding: ৳ $totalOutstanding</div>"
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (visibleCharges.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.ReceiptLong,
                    title = AppStrings.t("কোনো সার্ভিস চার্জ বিল নেই", "No Service Charge Records", lang),
                    description = AppStrings.t(
                        "অ্যাডমিন '+ চার্জ' অথবা 'বাল্ক বিল' ব্যবহার করে ফ্ল্যাটের মাসিক চার্জ তৈরি করতে পারবেন।",
                        "Create monthly service charges using '+ Charge' or 'Bulk Gen'.",
                        lang
                    )
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(visibleCharges, key = { it.id }) { sc ->
                        val (bg, txt) = when (sc.paymentStatus) {
                            PaymentStatus.PAID -> StatusPaidBg to StatusPaidText
                            PaymentStatus.PARTIAL -> StatusPartialBg to StatusPartialText
                            PaymentStatus.UNPAID -> StatusUnpaidBg to StatusUnpaidText
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${AppStrings.t("ফ্ল্যাট", "Apt", lang)} ${sc.apartmentNumber} — ${sc.tenantName}", fontWeight = FontWeight.Bold)
                                    StatusBadge(sc.paymentStatus.label(lang), bg, txt)
                                }
                                Text(
                                    "${AppStrings.monthName(sc.month, lang)} ${AppStrings.num(sc.year, lang)} | ${AppStrings.t("মোট", "Total", lang)}: ${AppStrings.currency(sc.totalDue, lang)} | ${AppStrings.t("জমা", "Paid", lang)}: ${AppStrings.currency(sc.amountPaid, lang)} | ${AppStrings.t("বাকি", "Due", lang)}: ${AppStrings.currency(sc.dueAmount, lang)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { receiptCharge = sc }) {
                                        Text(AppStrings.t("রসিদ", "Receipt", lang))
                                    }
                                    if (canManage && sc.dueAmount > 0.0) {
                                        ActionOrangeButton(
                                            text = AppStrings.t("পেমেন্ট নিন", "Record Pay", lang),
                                            onClick = { payingCharge = sc },
                                            testTag = "record_pay_btn_${sc.id}"
                                        )
                                    }
                                    if (canManage) {
                                        IconButton(onClick = { deletingCharge = sc }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusUnpaidText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (visiblePayments.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = AppStrings.t("কোনো পেমেন্ট ইতিহাস নেই", "No Payment History", lang),
                    description = AppStrings.t("পেমেন্ট গ্রহণ করা হলে এখানে বিস্তারিত জমা থাকবে।", "Recorded payments will appear here.", lang)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(visiblePayments, key = { it.id }) { p ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${AppStrings.t("ফ্ল্যাট", "Apt", lang)} ${p.apartmentNumber} (${AppStrings.monthName(p.month, lang)} ${p.year})", fontWeight = FontWeight.Bold)
                                    Text("${p.paymentMethod} • ${p.transactionRef.ifBlank { "-" }} • ${DhakaTime.formatDate(p.paymentDateMillis, lang)}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(AppStrings.currency(p.amount, lang), fontWeight = FontWeight.Bold, color = BrandGreen)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateServiceChargeDialog(
            apartments = apartments,
            month = selectedMonth,
            year = selectedYear,
            lang = lang,
            onDismiss = { showCreateDialog = false },
            onSave = { apt, mChg, addChg, disc, rem ->
                onCreateServiceCharge(apt, selectedMonth, selectedYear, mChg, addChg, disc, rem)
                showCreateDialog = false
            }
        )
    }

    if (showBulkDialog) {
        var fallbackAmt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBulkDialog = false },
            title = { Text(AppStrings.t("সকল ফ্ল্যাটের মাসিক বিল তৈরি", "Generate Monthly Bills", lang)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        AppStrings.t(
                            "যেসব ফ্ল্যাটে ডিফল্ট চার্জ সেট করা আছে সেগুলো স্বয়ংক্রিয়ভাবে ব্যবহৃত হবে; বাকি ফ্ল্যাটের জন্য নিচের চার্জ ব্যবহৃত হবে (ডুপ্লিকেট তৈরি হবে না)।",
                            "Uses each apartment's default charge or the fallback amount below (skips existing bills).",
                            lang
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = fallbackAmt,
                        onValueChange = { fallbackAmt = it },
                        label = { Text(AppStrings.t("সাধারণ মাসিক চার্জ (৳)", "Fallback Monthly Charge (৳)", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = AppStrings.t("তৈরি করুন", "Generate", lang),
                    onClick = {
                        onGenerateBulk(selectedMonth, selectedYear, fallbackAmt.toDoubleOrNull() ?: 0.0)
                        showBulkDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showBulkDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    payingCharge?.let { sc ->
        RecordPaymentDialog(
            charge = sc,
            lang = lang,
            onDismiss = { payingCharge = null },
            onSave = { amt, method, ref, rem ->
                onRecordPayment(sc, amt, method, ref, rem)
                payingCharge = null
            }
        )
    }

    receiptCharge?.let { sc ->
        AlertDialog(
            onDismissRequest = { receiptCharge = null },
            title = { Text(AppStrings.t("সার্ভিস চার্জ রসিদ", "Service Charge Receipt", lang), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("সাতটি তারার তিমির (Satti Tarar Timir)", fontWeight = FontWeight.Bold, color = BrandDarkGreen)
                    Text("${AppStrings.t("ফ্ল্যাট", "Apartment", lang)}: ${sc.apartmentNumber} (${sc.tenantName})")
                    Text("${AppStrings.t("মাস", "Period", lang)}: ${AppStrings.monthName(sc.month, lang)} ${sc.year}")
                    HorizontalDivider()
                    Text("${AppStrings.t("মাসিক চার্জ", "Monthly Charge", lang)}: ${AppStrings.currency(sc.monthlyCharge, lang)}")
                    Text("${AppStrings.t("অতিরিক্ত চার্জ", "Additional", lang)}: ${AppStrings.currency(sc.additionalCharges, lang)}")
                    Text("${AppStrings.t("ছাড়", "Discount", lang)}: ${AppStrings.currency(sc.discount, lang)}")
                    Text("${AppStrings.t("মোট প্রদেয়", "Total Due", lang)}: ${AppStrings.currency(sc.totalDue, lang)}", fontWeight = FontWeight.Bold)
                    Text("${AppStrings.t("পরিশোধিত", "Amount Paid", lang)}: ${AppStrings.currency(sc.amountPaid, lang)}", color = BrandGreen)
                    Text("${AppStrings.t("বকেয়া", "Remaining Due", lang)}: ${AppStrings.currency(sc.dueAmount, lang)}", color = StatusUnpaidText)
                    Text("${AppStrings.t("মাধ্যম / রেফারেন্স", "Method / Ref", lang)}: ${sc.paymentMethod.ifBlank { "-" }} / ${sc.transactionRef.ifBlank { "-" }}")
                }
            },
            confirmButton = {
                ActionSkyButton(
                    text = AppStrings.t("প্রিন্ট / PDF", "Print / PDF", lang),
                    icon = Icons.Default.Print,
                    onClick = {
                        ExportHelper.printHtmlAsPdf(
                            context,
                            "Receipt_${sc.apartmentNumber}_${sc.year}_${sc.month}",
                            "Official Payment Receipt — Apt ${sc.apartmentNumber}",
                            """
                            <div class="summary">
                              <p><strong>Apartment:</strong> ${sc.apartmentNumber} (${sc.tenantName})</p>
                              <p><strong>Billing Period:</strong> ${AppStrings.monthName(sc.month, lang)} ${sc.year}</p>
                              <p><strong>Monthly Charge:</strong> ৳ ${sc.monthlyCharge}</p>
                              <p><strong>Additional Charges:</strong> ৳ ${sc.additionalCharges} | <strong>Discount:</strong> ৳ ${sc.discount}</p>
                              <p><strong>Total Due:</strong> ৳ ${sc.totalDue}</p>
                              <p><strong>Amount Paid:</strong> ৳ ${sc.amountPaid}</p>
                              <p><strong>Remaining Due:</strong> ৳ ${sc.dueAmount}</p>
                              <p><strong>Status:</strong> ${sc.paymentStatus.name} | <strong>Ref:</strong> ${sc.transactionRef}</p>
                            </div>
                            """.trimIndent()
                        )
                    }
                )
            },
            dismissButton = { TextButton(onClick = { receiptCharge = null }) { Text(AppStrings.t("বন্ধ", "Close", lang)) } }
        )
    }

    deletingCharge?.let { sc ->
        ConfirmDeleteDialog(
            title = AppStrings.t("বিল মুছবেন?", "Delete Bill?", lang),
            message = "${sc.apartmentNumber} (${sc.month}/${sc.year})",
            lang = lang,
            onConfirm = { onDeleteServiceCharge(sc); deletingCharge = null },
            onDismiss = { deletingCharge = null }
        )
    }
}

@Composable
private fun CreateServiceChargeDialog(
    apartments: List<ApartmentEntity>,
    month: Int,
    year: Int,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (ApartmentEntity, Double, Double, Double, String) -> Unit
) {
    var selectedApt by remember { mutableStateOf(apartments.firstOrNull()) }
    var monthly by remember { mutableStateOf(selectedApt?.defaultServiceCharge?.takeIf { it > 0 }?.toString() ?: "") }
    var additional by remember { mutableStateOf("0") }
    var discount by remember { mutableStateOf("0") }
    var remarks by remember { mutableStateOf("") }

    val mVal = monthly.toDoubleOrNull() ?: 0.0
    val aVal = additional.toDoubleOrNull() ?: 0.0
    val dVal = discount.toDoubleOrNull() ?: 0.0
    val total = (mVal + aVal - dVal).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${AppStrings.t("নতুন সার্ভিস চার্জ", "New Service Charge", lang)} ($month/$year)") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (apartments.isEmpty()) {
                    Text(AppStrings.t("প্রথমে ফ্ল্যাট যোগ করুন।", "Add apartments first.", lang), color = StatusUnpaidText)
                } else {
                    DropdownSelector(
                        label = AppStrings.t("ফ্ল্যাট", "Apartment", lang),
                        options = apartments,
                        selected = selectedApt,
                        optionLabel = { "${it.apartmentNumber} (${it.tenantFullName.ifBlank { "Vacant" }})" },
                        onSelected = {
                            selectedApt = it
                            if (it.defaultServiceCharge > 0) monthly = it.defaultServiceCharge.toString()
                        }
                    )
                    OutlinedTextField(
                        value = monthly,
                        onValueChange = { monthly = it },
                        label = { Text(AppStrings.t("মাসিক চার্জ (৳)", "Monthly Charge (৳)", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = additional,
                            onValueChange = { additional = it },
                            label = { Text(AppStrings.t("অতিরিক্ত (৳)", "Additional", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = discount,
                            onValueChange = { discount = it },
                            label = { Text(AppStrings.t("ছাড় (৳)", "Discount", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Surface(color = BrandLightGreen, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${AppStrings.t("মোট প্রদেয়", "Total Due", lang)}: ${AppStrings.currency(total, lang)}",
                            fontWeight = FontWeight.Bold,
                            color = BrandDarkGreen,
                            modifier = Modifier.padding(10.dp)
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
                enabled = selectedApt != null && monthly.isNotBlank(),
                onClick = { selectedApt?.let { onSave(it, mVal, aVal, dVal, remarks) } }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
    )
}

@Composable
private fun RecordPaymentDialog(
    charge: ServiceChargeEntity,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (Double, String, String, String) -> Unit
) {
    var amount by remember { mutableStateOf(charge.dueAmount.toString()) }
    var method by remember { mutableStateOf("Cash") }
    var ref by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${AppStrings.t("পেমেন্ট গ্রহণ", "Record Payment", lang)} — ${charge.apartmentNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${AppStrings.t("বকেয়া পরিমাণ", "Remaining Due", lang)}: ${AppStrings.currency(charge.dueAmount, lang)}", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(AppStrings.t("জমা পরিমাণ (৳)", "Amount Paid (৳)", lang)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                DropdownSelector(
                    label = AppStrings.t("পেমেন্ট মাধ্যম", "Payment Method", lang),
                    options = listOf("Cash", "bKash", "Nagad", "Bank Transfer", "Cheque"),
                    selected = method,
                    optionLabel = { it },
                    onSelected = { method = it }
                )
                OutlinedTextField(
                    value = ref,
                    onValueChange = { ref = it },
                    label = { Text(AppStrings.t("ট্রানজেকশন রেফারেন্স", "Transaction Ref", lang)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text(AppStrings.t("মন্তব্য", "Remarks", lang)) }
                )
            }
        },
        confirmButton = {
            PrimaryGreenButton(
                text = AppStrings.t("নিশ্চিত করুন", "Confirm Pay", lang),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = { onSave(amount.toDoubleOrNull() ?: 0.0, method, ref, remarks) }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
    )
}
