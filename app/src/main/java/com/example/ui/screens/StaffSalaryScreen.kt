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

@Composable
fun StaffSalaryScreen(
    user: UserEntity,
    staffList: List<StaffEntity>,
    salaryRecords: List<SalaryRecordEntity>,
    selectedMonth: Int,
    selectedYear: Int,
    minYear: Int,
    maxYear: Int,
    lang: AppLanguage,
    onMonthYearChange: (Int, Int) -> Unit,
    onSaveStaff: (StaffEntity) -> Unit,
    onDeleteStaff: (StaffEntity) -> Unit,
    onSaveSalary: (StaffEntity, Int, Int, Double, Double, Double, Double, String, String, Long) -> Unit,
    onDeleteSalary: (SalaryRecordEntity) -> Unit
) {
    val canManage = RolePermissions.canManageStaffSalaries(user.role)
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Salaries, 1=Staff
    var showStaffDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffEntity?>(null) }
    var deletingStaff by remember { mutableStateOf<StaffEntity?>(null) }

    var showSalaryDialog by remember { mutableStateOf(false) }
    var editingSalary by remember { mutableStateOf<SalaryRecordEntity?>(null) }
    var deletingSalary by remember { mutableStateOf<SalaryRecordEntity?>(null) }

    val monthSalaries = remember(salaryRecords, selectedMonth, selectedYear) {
        salaryRecords.filter { it.month == selectedMonth && it.year == selectedYear }
    }
    val totalPayable = monthSalaries.sumOf { it.totalPayable }
    val totalPaid = monthSalaries.sumOf { it.amountPaid }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("কর্মচারী ও মাসিক বেতন", "Staff & Salary Management", lang),
            action = if (canManage) {
                {
                    ActionOrangeButton(
                        text = if (selectedTab == 0) AppStrings.t("+ বেতন", "+ Salary", lang) else AppStrings.t("+ কর্মচারী", "+ Staff", lang),
                        onClick = {
                            if (selectedTab == 0) {
                                editingSalary = null; showSalaryDialog = true
                            } else {
                                editingStaff = null; showStaffDialog = true
                            }
                        },
                        testTag = "add_staff_salary_btn"
                    )
                }
            } else null
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(AppStrings.t("মাসিক বেতন", "Monthly Salaries", lang)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(AppStrings.t("কর্মচারী তালিকা", "Staff Directory", lang)) })
        }

        if (selectedTab == 0) {
            MonthYearSelectorBar(selectedMonth, selectedYear, minYear, maxYear, lang, onMonthYearChange)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStatCard(AppStrings.t("মোট প্রদেয় বেতন", "Total Payable", lang), AppStrings.currency(totalPayable, lang), Icons.Default.Badge, Modifier.weight(1f))
                KpiStatCard(AppStrings.t("পরিশোধিত", "Paid", lang), AppStrings.currency(totalPaid, lang), Icons.Default.CheckCircle, Modifier.weight(1f))
            }

            if (monthSalaries.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Payments,
                    title = AppStrings.t("এই মাসের বেতন রেকর্ড নেই", "No Salary Records This Month", lang),
                    description = AppStrings.t(
                        "কর্মচারী যোগ করার পর প্রতি মাসের বেতন, বোনাস ও কর্তন রেকর্ড করুন।",
                        "Add staff first, then record monthly salary, bonus, and deductions.",
                        lang
                    )
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(monthSalaries, key = { it.id }) { rec ->
                        val (bg, txt) = when (rec.paymentStatus) {
                            PaymentStatus.PAID -> StatusPaidBg to StatusPaidText
                            PaymentStatus.PARTIAL -> StatusPartialBg to StatusPartialText
                            PaymentStatus.UNPAID -> StatusUnpaidBg to StatusUnpaidText
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${rec.staffName} (${rec.designation})", fontWeight = FontWeight.Bold)
                                    StatusBadge(rec.paymentStatus.label(lang), bg, txt)
                                }
                                Text(
                                    "${AppStrings.t("মূল", "Basic", lang)}: ${AppStrings.currency(rec.basicSalary, lang)} + ${AppStrings.t("বোনাস", "Bonus", lang)}: ${AppStrings.currency(rec.bonus, lang)} - ${AppStrings.t("কর্তন", "Ded", lang)}: ${AppStrings.currency(rec.deduction, lang)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "${AppStrings.t("মোট প্রদেয়", "Payable", lang)}: ${AppStrings.currency(rec.totalPayable, lang)} | ${AppStrings.t("পরিশোধ", "Paid", lang)}: ${AppStrings.currency(rec.amountPaid, lang)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandDarkGreen
                                )
                                if (canManage) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { editingSalary = rec; showSalaryDialog = true }) { Text(AppStrings.t("আপডেট", "Edit", lang)) }
                                        TextButton(onClick = { deletingSalary = rec }) { Text(AppStrings.t("মুছুন", "Delete", lang), color = StatusUnpaidText) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (staffList.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Badge,
                    title = AppStrings.t("কোনো কর্মচারী যুক্ত নেই", "No Staff Added", lang),
                    description = AppStrings.t(
                        "নিরাপত্তা প্রহরী, ম্যানেজার, পরিচ্ছন্নতাকর্মী ও রক্ষণাবেক্ষণ কর্মীদের তথ্য যোগ করুন।",
                        "Add Security Guards, Building Manager, Cleaners, and Maintenance Staff.",
                        lang
                    ),
                    actionLabel = if (canManage) AppStrings.t("কর্মচারী যোগ করুন", "Add Staff", lang) else null,
                    onAction = if (canManage) { { editingStaff = null; showStaffDialog = true } } else null
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(staffList, key = { it.id }) { st ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(st.fullName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    StatusBadge(
                                        label = if (st.isActive) AppStrings.t("সক্রিয়", "Active", lang) else AppStrings.t("নিষ্ক্রিয়", "Inactive", lang),
                                        bgColor = if (st.isActive) StatusPaidBg else StatusPartialBg,
                                        textColor = if (st.isActive) StatusPaidText else StatusPartialText
                                    )
                                }
                                Text("${st.category.label(lang)} • ${st.designation} • 📞 ${st.phoneNumber}", style = MaterialTheme.typography.bodySmall)
                                Text("${AppStrings.t("মাসিক বেতন", "Monthly Salary", lang)}: ${AppStrings.currency(st.monthlySalary, lang)}", fontWeight = FontWeight.SemiBold, color = BrandGreen)
                                if (canManage) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { editingStaff = st; showStaffDialog = true }) { Text(AppStrings.t("সম্পাদনা", "Edit", lang)) }
                                        TextButton(onClick = { deletingStaff = st }) { Text(AppStrings.t("মুছুন", "Delete", lang), color = StatusUnpaidText) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStaffDialog) {
        StaffFormDialog(
            initial = editingStaff,
            lang = lang,
            onDismiss = { showStaffDialog = false },
            onSave = { onSaveStaff(it); showStaffDialog = false }
        )
    }

    if (showSalaryDialog) {
        SalaryFormDialog(
            staffList = staffList.filter { it.isActive || it.id == editingSalary?.staffId },
            initial = editingSalary,
            month = selectedMonth,
            year = selectedYear,
            lang = lang,
            onDismiss = { showSalaryDialog = false },
            onSave = { st, basic, bonus, ded, paid, method, rem ->
                onSaveSalary(st, selectedMonth, selectedYear, basic, bonus, ded, paid, method, rem, editingSalary?.id ?: 0L)
                showSalaryDialog = false
            }
        )
    }

    deletingStaff?.let { st ->
        ConfirmDeleteDialog(
            title = AppStrings.t("কর্মচারী মুছবেন?", "Delete Staff?", lang),
            message = st.fullName,
            lang = lang,
            onConfirm = { onDeleteStaff(st); deletingStaff = null },
            onDismiss = { deletingStaff = null }
        )
    }

    deletingSalary?.let { s ->
        ConfirmDeleteDialog(
            title = AppStrings.t("বেতন রেকর্ড মুছবেন?", "Delete Salary Record?", lang),
            message = "${s.staffName} (${s.month}/${s.year})",
            lang = lang,
            onConfirm = { onDeleteSalary(s); deletingSalary = null },
            onDismiss = { deletingSalary = null }
        )
    }
}

@Composable
private fun StaffFormDialog(
    initial: StaffEntity?,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (StaffEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.fullName ?: "") }
    var phone by remember { mutableStateOf(initial?.phoneNumber ?: "") }
    var designation by remember { mutableStateOf(initial?.designation ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: StaffCategory.SECURITY_GUARD) }
    var joiningDate by remember { mutableStateOf(initial?.joiningDate ?: "") }
    var salary by remember { mutableStateOf(initial?.monthlySalary?.toString() ?: "") }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) AppStrings.t("নতুন কর্মচারী", "Add Staff", lang) else AppStrings.t("কর্মচারী সম্পাদনা", "Edit Staff", lang)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(AppStrings.t("পূর্ণ নাম*", "Full Name*", lang)) }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(AppStrings.t("মোবাইল নম্বর", "Phone", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                DropdownSelector(
                    label = AppStrings.t("বিভাগ", "Category", lang),
                    options = StaffCategory.entries,
                    selected = category,
                    optionLabel = { it.label(lang) },
                    onSelected = { category = it }
                )
                OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text(AppStrings.t("পদবি", "Designation", lang)) }, singleLine = true)
                OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text(AppStrings.t("মাসিক বেতন (৳)", "Monthly Salary (৳)", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = joiningDate, onValueChange = { joiningDate = it }, label = { Text(AppStrings.t("যোগদানের তারিখ", "Joining Date", lang)) }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text(AppStrings.t("সক্রিয় কর্মচারী", "Active Status", lang))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(AppStrings.t("নোট", "Notes", lang)) })
            }
        },
        confirmButton = {
            PrimaryGreenButton(
                text = AppStrings.t("সংরক্ষণ", "Save", lang),
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        StaffEntity(
                            id = initial?.id ?: 0L,
                            fullName = name.trim(),
                            phoneNumber = phone.trim(),
                            designation = designation.ifBlank { category.label(lang) },
                            category = category,
                            joiningDate = joiningDate.trim(),
                            monthlySalary = salary.toDoubleOrNull() ?: 0.0,
                            isActive = isActive,
                            notes = notes.trim()
                        )
                    )
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
    )
}

@Composable
private fun SalaryFormDialog(
    staffList: List<StaffEntity>,
    initial: SalaryRecordEntity?,
    month: Int,
    year: Int,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (StaffEntity, Double, Double, Double, Double, String, String) -> Unit
) {
    var selectedStaff by remember { mutableStateOf(staffList.firstOrNull { it.id == initial?.staffId } ?: staffList.firstOrNull()) }
    var basic by remember { mutableStateOf((initial?.basicSalary ?: selectedStaff?.monthlySalary ?: 0.0).toString()) }
    var bonus by remember { mutableStateOf((initial?.bonus ?: 0.0).toString()) }
    var deduction by remember { mutableStateOf((initial?.deduction ?: 0.0).toString()) }
    var paid by remember { mutableStateOf((initial?.amountPaid ?: initial?.totalPayable ?: selectedStaff?.monthlySalary ?: 0.0).toString()) }
    var method by remember { mutableStateOf(initial?.paymentMethod?.ifBlank { "Cash" } ?: "Cash") }
    var remarks by remember { mutableStateOf(initial?.remarks ?: "") }

    val bVal = basic.toDoubleOrNull() ?: 0.0
    val bonVal = bonus.toDoubleOrNull() ?: 0.0
    val dedVal = deduction.toDoubleOrNull() ?: 0.0
    val totalPayable = (bVal + bonVal - dedVal).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${AppStrings.t("বেতন এন্ট্রি", "Salary Entry", lang)} ($month/$year)") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (staffList.isEmpty()) {
                    Text(AppStrings.t("প্রথমে কর্মচারী যোগ করুন।", "Add staff members first.", lang), color = StatusUnpaidText)
                } else {
                    DropdownSelector(
                        label = AppStrings.t("কর্মচারী", "Staff", lang),
                        options = staffList,
                        selected = selectedStaff,
                        optionLabel = { "${it.fullName} (${it.designation})" },
                        onSelected = {
                            selectedStaff = it
                            if (initial == null) {
                                basic = it.monthlySalary.toString()
                                paid = it.monthlySalary.toString()
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = basic, onValueChange = { basic = it }, label = { Text(AppStrings.t("মূল বেতন", "Basic", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = bonus, onValueChange = { bonus = it }, label = { Text(AppStrings.t("বোনাস", "Bonus", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = deduction, onValueChange = { deduction = it }, label = { Text(AppStrings.t("কর্তন", "Deduction", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = paid, onValueChange = { paid = it }, label = { Text(AppStrings.t("পরিশোধ", "Paid", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Surface(color = BrandLightGreen, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${AppStrings.t("মোট প্রদেয়", "Total Payable", lang)}: ${AppStrings.currency(totalPayable, lang)}",
                            fontWeight = FontWeight.Bold,
                            color = BrandDarkGreen,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    DropdownSelector(
                        label = AppStrings.t("মাধ্যম", "Method", lang),
                        options = listOf("Cash", "bKash", "Nagad", "Bank Transfer"),
                        selected = method,
                        optionLabel = { it },
                        onSelected = { method = it }
                    )
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text(AppStrings.t("মন্তব্য", "Remarks", lang)) })
                }
            }
        },
        confirmButton = {
            PrimaryGreenButton(
                text = AppStrings.t("সংরক্ষণ", "Save", lang),
                enabled = selectedStaff != null,
                onClick = { selectedStaff?.let { onSave(it, bVal, bonVal, dedVal, paid.toDoubleOrNull() ?: 0.0, method, remarks) } }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
    )
}
