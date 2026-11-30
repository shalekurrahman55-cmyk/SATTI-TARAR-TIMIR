package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings

@Composable
fun FloorsApartmentsScreen(
    user: UserEntity,
    floors: List<FloorEntity>,
    apartments: List<ApartmentEntity>,
    historyList: List<ApartmentHistoryEntity>,
    lang: AppLanguage,
    onAddFloor: (Int, String, String) -> Unit,
    onDeleteFloor: (FloorEntity) -> Unit,
    onSaveApartment: (ApartmentEntity) -> Unit,
    onDeleteApartment: (ApartmentEntity) -> Unit
) {
    val canEdit = RolePermissions.canManageFloorsAndApartments(user.role)
    val canViewPhone = RolePermissions.canViewResidentsDirectory(user.role)

    var searchQuery by remember { mutableStateOf("") }
    var selectedFloorFilter by remember { mutableStateOf<Int?>(null) }
    var showAddFloorDialog by remember { mutableStateOf(false) }
    var editingApartment by remember { mutableStateOf<ApartmentEntity?>(null) }
    var showApartmentDialog by remember { mutableStateOf(false) }
    var viewingHistoryApt by remember { mutableStateOf<ApartmentEntity?>(null) }
    var deletingApt by remember { mutableStateOf<ApartmentEntity?>(null) }

    val filteredApartments = remember(apartments, searchQuery, selectedFloorFilter, canViewPhone) {
        apartments.filter { apt ->
            val matchesFloor = selectedFloorFilter == null || apt.floorNumber == selectedFloorFilter
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                apt.apartmentNumber.lowercase().contains(q) ||
                apt.tenantFullName.lowercase().contains(q) ||
                apt.floorNumber.toString() == q ||
                (canViewPhone && apt.phoneNumber.lowercase().contains(q))
            matchesFloor && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(
            title = AppStrings.t("ফ্লোর ও ফ্ল্যাট ব্যবস্থাপনা", "Floors & Apartments", lang),
            subtitle = AppStrings.t(
                "ফ্লোর: ${AppStrings.num(floors.size, lang)} | ফ্ল্যাট: ${AppStrings.num(apartments.size, lang)}",
                "Floors: ${floors.size} | Apartments: ${apartments.size}",
                lang
            ),
            action = if (canEdit) {
                {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionSkyButton(
                            text = AppStrings.t("+ ফ্লোর", "+ Floor", lang),
                            onClick = { showAddFloorDialog = true },
                            testTag = "add_floor_btn"
                        )
                        ActionOrangeButton(
                            text = AppStrings.t("+ ফ্ল্যাট", "+ Apt", lang),
                            onClick = {
                                editingApartment = null
                                showApartmentDialog = true
                            },
                            testTag = "add_apartment_btn"
                        )
                    }
                }
            } else null
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text(AppStrings.t("নাম, মোবাইল, ফ্লোর বা ফ্ল্যাট খুঁজুন...", "Search by name, phone, floor or apt...", lang)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("apartment_search_input")
        )

        // Floor chips
        if (floors.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFloorFilter == null,
                    onClick = { selectedFloorFilter = null },
                    label = { Text(AppStrings.t("সব ফ্লোর", "All Floors", lang)) }
                )
                floors.take(6).forEach { floor ->
                    FilterChip(
                        selected = selectedFloorFilter == floor.floorNumber,
                        onClick = {
                            selectedFloorFilter = if (selectedFloorFilter == floor.floorNumber) null else floor.floorNumber
                        },
                        label = { Text("${AppStrings.t("তলা", "F", lang)} ${AppStrings.num(floor.floorNumber, lang)}") }
                    )
                }
            }
        }

        if (filteredApartments.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Apartment,
                title = AppStrings.t("কোনো ফ্ল্যাট পাওয়া যায়নি", "No Apartments Yet", lang),
                description = AppStrings.t(
                    "ভবনের আসল ফ্লোর এবং ফ্ল্যাটের তথ্য যুক্ত করে ব্যবস্থাপনা শুরু করুন।",
                    "Add your building's actual floors and apartments to start managing tenants and meters.",
                    lang
                ),
                actionLabel = if (canEdit) AppStrings.t("প্রথম ফ্ল্যাট যোগ করুন", "Add First Apartment", lang) else null,
                onAction = if (canEdit) {
                    {
                        editingApartment = null
                        showApartmentDialog = true
                    }
                } else null
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredApartments, key = { it.id }) { apt ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().clickable { viewingHistoryApt = apt }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${AppStrings.t("ফ্ল্যাট", "Apt", lang)} ${apt.apartmentNumber} (${AppStrings.t("তলা", "Floor", lang)} ${AppStrings.num(apt.floorNumber, lang)})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusBadge(
                                    label = apt.status.label(lang),
                                    bgColor = if (apt.status == ApartmentStatus.OCCUPIED) StatusPaidBg else StatusPartialBg,
                                    textColor = if (apt.status == ApartmentStatus.OCCUPIED) StatusPaidText else StatusPartialText
                                )
                            }
                            if (apt.tenantFullName.isNotBlank()) {
                                Text(
                                    text = "${AppStrings.t("বাসিন্দা", "Tenant", lang)}: ${apt.tenantFullName}" +
                                        if (canViewPhone && apt.phoneNumber.isNotBlank()) " • ${apt.phoneNumber}" else "",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (apt.gasMeterNumber.isNotBlank()) {
                                    Text(
                                        "${AppStrings.t("গ্যাস", "Gas", lang)}: ${apt.gasMeterNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (apt.descoMeterNumber.isNotBlank()) {
                                    Text(
                                        "DESCO: ${apt.descoMeterNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (canEdit) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { viewingHistoryApt = apt }) {
                                        Text(AppStrings.t("ইতিহাস", "History", lang))
                                    }
                                    TextButton(onClick = {
                                        editingApartment = apt
                                        showApartmentDialog = true
                                    }) {
                                        Text(AppStrings.t("সম্পাদনা", "Edit", lang))
                                    }
                                    TextButton(onClick = { deletingApt = apt }) {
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

    if (showAddFloorDialog) {
        FloorFormDialog(
            lang = lang,
            onDismiss = { showAddFloorDialog = false },
            onSave = { num, name, notes ->
                onAddFloor(num, name, notes)
                showAddFloorDialog = false
            }
        )
    }

    if (showApartmentDialog) {
        ApartmentFormDialog(
            initial = editingApartment,
            floors = floors,
            lang = lang,
            onDismiss = { showApartmentDialog = false },
            onSave = {
                onSaveApartment(it)
                showApartmentDialog = false
            }
        )
    }

    viewingHistoryApt?.let { apt ->
        val aptHistory = historyList.filter { it.apartmentId == apt.id }
        AlertDialog(
            onDismissRequest = { viewingHistoryApt = null },
            title = { Text("${AppStrings.t("ফ্ল্যাট", "Apt", lang)} ${apt.apartmentNumber} — ${AppStrings.t("বিস্তারিত ও ইতিহাস", "Details & History", lang)}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${AppStrings.t("আয়তন", "Size", lang)}: ${apt.sizeSqFt} sq.ft")
                    Text("${AppStrings.t("সদস্য সংখ্যা", "Family Members", lang)}: ${apt.familyMembersCount}")
                    Text("${AppStrings.t("ওঠার তারিখ", "Move-in", lang)}: ${apt.moveInDate.ifBlank { "-" }}")
                    Text("${AppStrings.t("ছাড়ার তারিখ", "Move-out", lang)}: ${apt.moveOutDate.ifBlank { "-" }}")
                    Text("${AppStrings.t("ডিফল্ট সার্ভিস চার্জ", "Default Service Charge", lang)}: ${AppStrings.currency(apt.defaultServiceCharge, lang)}")
                    if (canViewPhone) {
                        Text("${AppStrings.t("ফোন", "Phone", lang)}: ${apt.phoneNumber.ifBlank { "-" }} / ${apt.altPhoneNumber.ifBlank { "-" }}")
                    }
                    if (apt.notes.isNotBlank()) Text("${AppStrings.t("নোট", "Notes", lang)}: ${apt.notes}")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(AppStrings.t("বাসিন্দা পরিবর্তনের ইতিহাস", "Tenant History", lang), fontWeight = FontWeight.Bold)
                    if (aptHistory.isEmpty()) {
                        Text(AppStrings.t("কোনো ইতিহাস নেই", "No history entries yet", lang), style = MaterialTheme.typography.bodySmall)
                    } else {
                        aptHistory.forEach { h ->
                            Text("• ${h.tenantName} (${h.moveInDate} - ${h.moveOutDate.ifBlank { "Present" }})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingHistoryApt = null }) {
                    Text(AppStrings.t("বন্ধ করুন", "Close", lang))
                }
            }
        )
    }

    deletingApt?.let { apt ->
        ConfirmDeleteDialog(
            title = AppStrings.t("ফ্ল্যাট মুছে ফেলবেন?", "Delete Apartment?", lang),
            message = AppStrings.t("ফ্ল্যাট ${apt.apartmentNumber} মুছে ফেলার আগে নিশ্চিত হোন।", "Confirm deleting apartment ${apt.apartmentNumber}.", lang),
            lang = lang,
            onConfirm = {
                onDeleteApartment(apt)
                deletingApt = null
            },
            onDismiss = { deletingApt = null }
        )
    }
}

@Composable
private fun FloorFormDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (Int, String, String) -> Unit
) {
    var floorNum by remember { mutableStateOf("") }
    var floorName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(AppStrings.t("নতুন ফ্লোর যোগ করুন", "Add New Floor", lang), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = floorNum,
                    onValueChange = { floorNum = it },
                    label = { Text(AppStrings.t("ফ্লোর নম্বর (যেমন ১, ২...)", "Floor Number (e.g. 1, 2...)", lang)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = floorName,
                    onValueChange = { floorName = it },
                    label = { Text(AppStrings.t("ফ্লোরের নাম (ঐচ্ছিক)", "Floor Name (Optional)", lang)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(AppStrings.t("নোট", "Notes", lang)) }
                )
            }
        },
        confirmButton = {
            PrimaryGreenButton(
                text = AppStrings.t("সংরক্ষণ", "Save", lang),
                onClick = {
                    val num = floorNum.toIntOrNull() ?: return@PrimaryGreenButton
                    onSave(num, floorName, notes)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.t("বাতিল", "Cancel", lang)) }
        }
    )
}

@Composable
private fun ApartmentFormDialog(
    initial: ApartmentEntity?,
    floors: List<FloorEntity>,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (ApartmentEntity) -> Unit
) {
    var floorNum by remember { mutableStateOf((initial?.floorNumber ?: floors.firstOrNull()?.floorNumber ?: 1).toString()) }
    var aptNum by remember { mutableStateOf(initial?.apartmentNumber ?: "") }
    var sizeSqFt by remember { mutableStateOf(if (initial != null && initial.sizeSqFt > 0) initial.sizeSqFt.toString() else "") }
    var status by remember { mutableStateOf(initial?.status ?: ApartmentStatus.OCCUPIED) }
    var tenantName by remember { mutableStateOf(initial?.tenantFullName ?: "") }
    var phone by remember { mutableStateOf(initial?.phoneNumber ?: "") }
    var altPhone by remember { mutableStateOf(initial?.altPhoneNumber ?: "") }
    var members by remember { mutableStateOf(if (initial != null && initial.familyMembersCount > 0) initial.familyMembersCount.toString() else "") }
    var moveIn by remember { mutableStateOf(initial?.moveInDate ?: "") }
    var moveOut by remember { mutableStateOf(initial?.moveOutDate ?: "") }
    var gasMeter by remember { mutableStateOf(initial?.gasMeterNumber ?: "") }
    var descoMeter by remember { mutableStateOf(initial?.descoMeterNumber ?: "") }
    var defaultSc by remember { mutableStateOf(if (initial != null && initial.defaultServiceCharge > 0) initial.defaultServiceCharge.toString() else "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) AppStrings.t("নতুন ফ্ল্যাট যোগ করুন", "Add Apartment", lang)
                else AppStrings.t("ফ্ল্যাট সম্পাদনা", "Edit Apartment", lang),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = floorNum,
                        onValueChange = { floorNum = it },
                        label = { Text(AppStrings.t("ফ্লোর নং", "Floor #", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = aptNum,
                        onValueChange = { aptNum = it },
                        label = { Text(AppStrings.t("ফ্ল্যাট নং*", "Apt #*", lang)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sizeSqFt,
                        onValueChange = { sizeSqFt = it },
                        label = { Text(AppStrings.t("আয়তন (বর্গফুট)", "Size (sq.ft)", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = defaultSc,
                        onValueChange = { defaultSc = it },
                        label = { Text(AppStrings.t("সার্ভিস চার্জ (৳)", "Service Chg", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                DropdownSelector(
                    label = AppStrings.t("অবস্থা", "Status", lang),
                    options = ApartmentStatus.entries,
                    selected = status,
                    optionLabel = { it.label(lang) },
                    onSelected = { status = it }
                )
                OutlinedTextField(
                    value = tenantName,
                    onValueChange = { tenantName = it },
                    label = { Text(AppStrings.t("ভাড়াটিয়া / মালিকের নাম", "Tenant Full Name", lang)) },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(AppStrings.t("মোবাইল নং", "Phone", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = altPhone,
                        onValueChange = { altPhone = it },
                        label = { Text(AppStrings.t("বিকল্প ফোন", "Alt Phone", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = members,
                        onValueChange = { members = it },
                        label = { Text(AppStrings.t("পরিবার সদস্য", "Members", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = moveIn,
                        onValueChange = { moveIn = it },
                        label = { Text(AppStrings.t("ওঠার তারিখ", "Move-in", lang)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = moveOut,
                    onValueChange = { moveOut = it },
                    label = { Text(AppStrings.t("ছাড়ার তারিখ", "Move-out", lang)) },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gasMeter,
                        onValueChange = { gasMeter = it },
                        label = { Text(AppStrings.t("গ্যাস মিটার নং", "Gas Meter #", lang)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = descoMeter,
                        onValueChange = { descoMeter = it },
                        label = { Text(AppStrings.t("ডেসকো মিটার নং", "DESCO Meter #", lang)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(AppStrings.t("নোট / মন্তব্য", "Notes", lang)) }
                )
            }
        },
        confirmButton = {
            PrimaryGreenButton(
                text = AppStrings.t("সংরক্ষণ করুন", "Save", lang),
                onClick = {
                    val fNum = floorNum.toIntOrNull() ?: 1
                    val floorId = floors.firstOrNull { it.floorNumber == fNum }?.id ?: 0L
                    if (aptNum.isNotBlank()) {
                        onSave(
                            ApartmentEntity(
                                id = initial?.id ?: 0L,
                                floorId = floorId,
                                floorNumber = fNum,
                                apartmentNumber = aptNum.trim(),
                                sizeSqFt = sizeSqFt.toDoubleOrNull() ?: 0.0,
                                status = status,
                                tenantFullName = tenantName.trim(),
                                phoneNumber = phone.trim(),
                                altPhoneNumber = altPhone.trim(),
                                familyMembersCount = members.toIntOrNull() ?: 0,
                                moveInDate = moveIn.trim(),
                                moveOutDate = moveOut.trim(),
                                gasMeterNumber = gasMeter.trim(),
                                descoMeterNumber = descoMeter.trim(),
                                defaultServiceCharge = defaultSc.toDoubleOrNull() ?: 0.0,
                                notes = notes.trim()
                            )
                        )
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.t("বাতিল", "Cancel", lang)) }
        }
    )
}

@Composable
fun ResidentsScreen(
    apartments: List<ApartmentEntity>,
    lang: AppLanguage
) {
    var query by remember { mutableStateOf("") }
    val occupied = remember(apartments, query) {
        apartments.filter { it.status == ApartmentStatus.OCCUPIED && it.tenantFullName.isNotBlank() }
            .filter {
                val q = query.trim().lowercase()
                q.isEmpty() || it.tenantFullName.lowercase().contains(q) ||
                    it.apartmentNumber.lowercase().contains(q) ||
                    it.phoneNumber.lowercase().contains(q)
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("বাসিন্দা ও ভাড়াটিয়া তালিকা", "Residents Directory", lang),
            subtitle = AppStrings.t("মোট পরিবার: ${AppStrings.num(occupied.size, lang)}", "Total Households: ${occupied.size}", lang)
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(AppStrings.t("বাসিন্দার নাম, ফ্ল্যাট বা মোবাইল খুঁজুন...", "Search resident, apartment or phone...", lang)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (occupied.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Groups,
                title = AppStrings.t("কোনো বাসিন্দা পাওয়া যায়নি", "No Residents Listed", lang),
                description = AppStrings.t(
                    "ফ্লোর ও ফ্ল্যাট সেকশন থেকে ভাড়াটিয়ার তথ্য যোগ করলে এখানে প্রদর্শিত হবে।",
                    "Occupied apartments with tenant details will appear here automatically.",
                    lang
                )
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(occupied, key = { it.id }) { apt ->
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(apt.tenantFullName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${AppStrings.t("ফ্ল্যাট", "Apt", lang)} ${apt.apartmentNumber} (${AppStrings.t("তলা", "Floor", lang)} ${AppStrings.num(apt.floorNumber, lang)}) • ${AppStrings.t("সদস্য", "Members", lang)}: ${AppStrings.num(apt.familyMembersCount, lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (apt.phoneNumber.isNotBlank()) {
                                    Text("📞 ${apt.phoneNumber}", style = MaterialTheme.typography.bodySmall, color = BrandGreen)
                                }
                            }
                            if (apt.moveInDate.isNotBlank()) {
                                StatusBadge(
                                    label = apt.moveInDate,
                                    bgColor = BrandLightGreen,
                                    textColor = BrandDarkGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
