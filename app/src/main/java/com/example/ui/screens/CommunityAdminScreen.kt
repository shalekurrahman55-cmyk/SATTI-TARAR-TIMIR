package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.*
import com.example.ui.SmartAlert
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DhakaTime

@Composable
fun NoticesComplaintsScreen(
    user: UserEntity,
    apartments: List<ApartmentEntity>,
    notices: List<BuildingNoticeEntity>,
    complaints: List<ComplaintEntity>,
    lang: AppLanguage,
    onPublishNotice: (String, String, NoticePriority) -> Unit,
    onDeleteNotice: (BuildingNoticeEntity) -> Unit,
    onSubmitComplaint: (String, ComplaintCategory, String, String) -> Unit,
    onUpdateComplaint: (ComplaintEntity, ComplaintStatus, String) -> Unit
) {
    val canPublish = RolePermissions.canPublishNotices(user.role)
    val canManageComplaints = RolePermissions.canManageComplaints(user.role)
    val isResident = user.role == UserRole.RESIDENT

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Notices, 1=Complaints
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showComplaintDialog by remember { mutableStateOf(false) }
    var respondingComplaint by remember { mutableStateOf<ComplaintEntity?>(null) }

    val visibleComplaints = remember(complaints, isResident, user.id) {
        if (isResident) complaints.filter { it.residentUserId == user.id } else complaints
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("নোটিশ বোর্ড ও অভিযোগ", "Notices & Complaints", lang),
            action = {
                if (selectedTab == 0 && canPublish) {
                    ActionOrangeButton(text = AppStrings.t("+ নোটিশ", "+ Notice", lang), onClick = { showNoticeDialog = true })
                } else if (selectedTab == 1) {
                    ActionOrangeButton(text = AppStrings.t("+ অভিযোগ", "+ Complaint", lang), onClick = { showComplaintDialog = true })
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(AppStrings.t("নোটিশ বোর্ড", "Notices", lang)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(AppStrings.t("অভিযোগ ও পরামর্শ", "Complaints", lang)) })
        }

        if (selectedTab == 0) {
            if (notices.isEmpty()) {
                EmptyStateCard(Icons.Default.Campaign, AppStrings.t("কোনো নোটিশ নেই", "No Building Notices", lang), AppStrings.t("ভবন কর্তৃপক্ষের প্রকাশিত জরুরি ও সাধারণ নোটিশ এখানে দেখা যাবে।", "Building notices published by management appear here.", lang))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(notices, key = { it.id }) { n ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(n.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    StatusBadge(
                                        label = n.priority.label(lang),
                                        bgColor = if (n.priority == NoticePriority.URGENT) StatusUnpaidBg else BrandLightGreen,
                                        textColor = if (n.priority == NoticePriority.URGENT) StatusUnpaidText else BrandDarkGreen
                                    )
                                }
                                Text(n.content, style = MaterialTheme.typography.bodyMedium)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${n.publishedBy} • ${DhakaTime.formatDate(n.publishedDateMillis, lang)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (canPublish) {
                                        IconButton(onClick = { onDeleteNotice(n) }) {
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
            if (visibleComplaints.isEmpty()) {
                EmptyStateCard(Icons.Default.ReportProblem, AppStrings.t("কোনো অভিযোগ নেই", "No Complaints Submitted", lang), AppStrings.t("প্লাম্বিং, ইলেকট্রিক, লিফট বা সাধারণ সমস্যা ও পরামর্শ জমা দিন।", "Submit plumbing, electrical, lift issues, or suggestions.", lang))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(visibleComplaints, key = { it.id }) { c ->
                        val (bg, txt) = when (c.status) {
                            ComplaintStatus.PENDING -> StatusUnpaidBg to StatusUnpaidText
                            ComplaintStatus.IN_PROGRESS -> StatusPartialBg to StatusPartialText
                            ComplaintStatus.RESOLVED -> StatusPaidBg to StatusPaidText
                        }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${c.category.label(lang)} • ${AppStrings.t("ফ্ল্যাট", "Apt", lang)} ${c.apartmentNumber}", fontWeight = FontWeight.Bold)
                                    StatusBadge(c.status.label(lang), bg, txt)
                                }
                                Text(c.description, style = MaterialTheme.typography.bodyMedium)
                                if (c.imageUri.isNotBlank()) {
                                    AsyncImage(
                                        model = c.imageUri,
                                        contentDescription = "Complaint attachment",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                if (c.adminResponse.isNotBlank()) {
                                    Surface(color = BrandLightGreen, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text("${AppStrings.t("কর্তৃপক্ষের উত্তর", "Response", lang)}: ${c.adminResponse}", style = MaterialTheme.typography.bodySmall, color = BrandDarkGreen, modifier = Modifier.padding(10.dp))
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${c.residentName} • ${DhakaTime.formatDate(c.submissionDateMillis, lang)}", style = MaterialTheme.typography.labelSmall)
                                    if (canManageComplaints) {
                                        ActionSkyButton(text = AppStrings.t("উত্তর / স্ট্যাটাস", "Update", lang), onClick = { respondingComplaint = c })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNoticeDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf(NoticePriority.NORMAL) }
        AlertDialog(
            onDismissRequest = { showNoticeDialog = false },
            title = { Text(AppStrings.t("নতুন নোটিশ প্রকাশ", "Publish Building Notice", lang)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(AppStrings.t("শিরোনাম*", "Title*", lang)) }, singleLine = true)
                    DropdownSelector(AppStrings.t("গুরুত্ব", "Priority", lang), NoticePriority.entries, priority, { it.label(lang) }, { priority = it })
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text(AppStrings.t("বিস্তারিত*", "Content*", lang)) }, minLines = 3)
                }
            },
            confirmButton = {
                PrimaryGreenButton(text = AppStrings.t("প্রকাশ করুন", "Publish", lang), enabled = title.isNotBlank() && content.isNotBlank(), onClick = {
                    onPublishNotice(title, content, priority)
                    showNoticeDialog = false
                })
            },
            dismissButton = { TextButton(onClick = { showNoticeDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    if (showComplaintDialog) {
        val linkedApt = apartments.firstOrNull { it.id == user.linkedApartmentId }?.apartmentNumber ?: ""
        var aptNumber by remember { mutableStateOf(linkedApt) }
        var category by remember { mutableStateOf(ComplaintCategory.PLUMBING) }
        var desc by remember { mutableStateOf("") }
        var imageUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) imageUri = uri.toString()
        }
        AlertDialog(
            onDismissRequest = { showComplaintDialog = false },
            title = { Text(AppStrings.t("অভিযোগ / পরামর্শ জমা", "Submit Complaint / Suggestion", lang)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = aptNumber, onValueChange = { aptNumber = it }, label = { Text(AppStrings.t("ফ্ল্যাট নম্বর", "Apartment #", lang)) }, singleLine = true)
                    DropdownSelector(AppStrings.t("ধরন", "Category", lang), ComplaintCategory.entries, category, { it.label(lang) }, { category = it })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(AppStrings.t("সমস্যার বিবরণ*", "Description*", lang)) }, minLines = 3)
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Photo, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageUri.isBlank()) AppStrings.t("ছবি সংযুক্ত করুন", "Attach Photo", lang) else AppStrings.t("ছবি সংযুক্ত হয়েছে ✓", "Photo Attached ✓", lang))
                    }
                }
            },
            confirmButton = {
                PrimaryGreenButton(text = AppStrings.t("জমা দিন", "Submit", lang), enabled = desc.isNotBlank(), onClick = {
                    onSubmitComplaint(aptNumber, category, desc, imageUri)
                    showComplaintDialog = false
                })
            },
            dismissButton = { TextButton(onClick = { showComplaintDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    respondingComplaint?.let { c ->
        var status by remember { mutableStateOf(c.status) }
        var response by remember { mutableStateOf(c.adminResponse) }
        AlertDialog(
            onDismissRequest = { respondingComplaint = null },
            title = { Text(AppStrings.t("অভিযোগ আপডেট", "Update Complaint", lang)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(AppStrings.t("অবস্থা", "Status", lang), ComplaintStatus.entries, status, { it.label(lang) }, { status = it })
                    OutlinedTextField(value = response, onValueChange = { response = it }, label = { Text(AppStrings.t("ম্যানেজারের উত্তর", "Admin Response", lang)) }, minLines = 2)
                }
            },
            confirmButton = {
                PrimaryGreenButton(text = AppStrings.t("আপডেট", "Save", lang), onClick = {
                    onUpdateComplaint(c, status, response)
                    respondingComplaint = null
                })
            },
            dismissButton = { TextButton(onClick = { respondingComplaint = null }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }
}

@Composable
fun NotificationsScreen(
    smartAlerts: List<SmartAlert>,
    notifications: List<NotificationEntity>,
    lang: AppLanguage,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("বিজ্ঞপ্তি ও রিমাইন্ডার", "Notifications & Reminders", lang),
            action = if (notifications.any { !it.isRead }) {
                { ActionSkyButton(text = AppStrings.t("সব পঠিত", "Mark All Read", lang), onClick = onMarkAllRead) }
            } else null
        )

        if (smartAlerts.isEmpty() && notifications.isEmpty()) {
            EmptyStateCard(Icons.Default.NotificationsNone, AppStrings.t("কোনো নতুন বিজ্ঞপ্তি নেই", "All Caught Up", lang), AppStrings.t("গ্যাস, ডেসকো, সার্ভিস চার্জ, লিফট ও জেনারেটর সম্পর্কিত জরুরি সতর্কতা এখানে দেখা যাবে।", "Automatic reminders and announcements appear here.", lang))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(smartAlerts, key = { it.id }) { alert ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (alert.isUrgent) StatusUnpaidBg else BrandLightGreen),
                        border = BorderStroke(1.dp, if (alert.isUrgent) StatusUnpaidText.copy(alpha = 0.4f) else BrandGreen.copy(alpha = 0.4f))
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(if (alert.isUrgent) Icons.Default.Warning else Icons.Default.NotificationsActive, contentDescription = null, tint = if (alert.isUrgent) StatusUnpaidText else BrandDarkGreen)
                            Column {
                                Text(AppStrings.t(alert.titleBn, alert.titleEn, lang), fontWeight = FontWeight.Bold, color = if (alert.isUrgent) StatusUnpaidText else BrandDarkGreen)
                                Text(AppStrings.t(alert.detailBn, alert.detailEn, lang), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                items(notifications, key = { it.id }) { n ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (n.isRead) MaterialTheme.colorScheme.surface else StatusInfoBg),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(n.title, fontWeight = FontWeight.Bold)
                                Text(n.message, style = MaterialTheme.typography.bodySmall)
                                Text(DhakaTime.formatDateTime(n.createdAt, lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!n.isRead) {
                                TextButton(onClick = { onMarkRead(n.id) }) { Text(AppStrings.t("পঠিত", "Read", lang)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserManagementScreen(
    currentUser: UserEntity,
    users: List<UserEntity>,
    apartments: List<ApartmentEntity>,
    auditLogs: List<AuditLogEntity>,
    lang: AppLanguage,
    onCreateUser: (String, String, String, String, UserRole, Long?) -> Unit,
    onUpdateUser: (UserEntity, UserRole, Long?, Boolean) -> Unit,
    onResetPassword: (UserEntity, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Users, 1=Audit Logs
    var showAddDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = AppStrings.t("ব্যবহারকারী ও রোল ব্যবস্থাপনা", "User & Role Management", lang),
            action = {
                ActionOrangeButton(text = AppStrings.t("+ নতুন ইউজার", "+ Add User", lang), onClick = { showAddDialog = true }, testTag = "add_user_btn")
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(AppStrings.t("ব্যবহারকারী", "Users", lang)) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(AppStrings.t("অডিট লগ", "Audit Logs", lang)) })
        }

        if (selectedTab == 0) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(users, key = { it.id }) { u ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(u.fullName, fontWeight = FontWeight.Bold)
                                StatusBadge(
                                    label = if (u.isActive) u.role.label(lang) else AppStrings.t("নিষ্ক্রিয়", "Inactive", lang),
                                    bgColor = if (u.isActive) BrandLightGreen else StatusUnpaidBg,
                                    textColor = if (u.isActive) BrandDarkGreen else StatusUnpaidText
                                )
                            }
                            Text("${u.email} • ${u.phone.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                            if (u.role == UserRole.RESIDENT && u.linkedApartmentId != null) {
                                val apt = apartments.firstOrNull { it.id == u.linkedApartmentId }
                                if (apt != null) Text("${AppStrings.t("সংযুক্ত ফ্ল্যাট", "Linked Apt", lang)}: ${apt.apartmentNumber}", style = MaterialTheme.typography.labelSmall, color = BrandGreen)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { editingUser = u }) { Text(AppStrings.t("রোল / পাসওয়ার্ড", "Manage", lang)) }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(auditLogs, key = { it.id }) { log ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${log.action} (${log.entityType}) — ${log.userName}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(log.details, style = MaterialTheme.typography.bodySmall)
                            Text(DhakaTime.formatDateTime(log.timestampMillis, lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(UserRole.BUILDING_MANAGER) }
        var linkedApt by remember { mutableStateOf(apartments.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(AppStrings.t("নতুন ব্যবহারকারী তৈরি", "Create User Account", lang)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(AppStrings.t("পূর্ণ নাম*", "Full Name*", lang)) }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(AppStrings.t("ইমেইল*", "Email*", lang)) }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(AppStrings.t("ফোন", "Phone", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(AppStrings.t("পাসওয়ার্ড (৬+ অক্ষর ও সংখ্যা)*", "Password (6+ chars, letter+digit)*", lang)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    DropdownSelector(AppStrings.t("রোল", "Role", lang), UserRole.entries, role, { it.label(lang) }, { role = it })
                    if (role == UserRole.RESIDENT && apartments.isNotEmpty()) {
                        DropdownSelector(AppStrings.t("ফ্ল্যাট সংযুক্ত করুন", "Link Apartment", lang), apartments, linkedApt, { "${it.apartmentNumber} (${it.tenantFullName})" }, { linkedApt = it })
                    }
                }
            },
            confirmButton = {
                PrimaryGreenButton(text = AppStrings.t("তৈরি করুন", "Create", lang), enabled = name.isNotBlank() && email.isNotBlank() && password.isNotBlank(), onClick = {
                    onCreateUser(name, email, phone, password, role, if (role == UserRole.RESIDENT) linkedApt?.id else null)
                    showAddDialog = false
                })
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }

    editingUser?.let { target ->
        var role by remember { mutableStateOf(target.role) }
        var isActive by remember { mutableStateOf(target.isActive) }
        var linkedApt by remember { mutableStateOf(apartments.firstOrNull { it.id == target.linkedApartmentId } ?: apartments.firstOrNull()) }
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text(target.fullName) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(AppStrings.t("রোল", "Role", lang), UserRole.entries, role, { it.label(lang) }, { role = it })
                    if (role == UserRole.RESIDENT && apartments.isNotEmpty()) {
                        DropdownSelector(AppStrings.t("সংযুক্ত ফ্ল্যাট", "Linked Apartment", lang), apartments, linkedApt, { it.apartmentNumber }, { linkedApt = it })
                    }
                    if (target.id != currentUser.id) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                            Text(AppStrings.t("অ্যাকাউন্ট সক্রিয়", "Account Active", lang))
                        }
                    }
                    OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text(AppStrings.t("নতুন পাসওয়ার্ড (ঐচ্ছিক)", "New Password (Optional)", lang)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                PrimaryGreenButton(text = AppStrings.t("সংরক্ষণ", "Save", lang), onClick = {
                    onUpdateUser(target, role, if (role == UserRole.RESIDENT) linkedApt?.id else null, isActive)
                    if (newPass.isNotBlank()) onResetPassword(target, newPass)
                    editingUser = null
                })
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text(AppStrings.t("বাতিল", "Cancel", lang)) } }
        )
    }
}

@Composable
fun SettingsScreen(
    user: UserEntity,
    settings: BuildingSettingsEntity,
    lang: AppLanguage,
    darkMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSaveSettings: (BuildingSettingsEntity) -> Unit,
    onBuildBackupJson: () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isAdmin = RolePermissions.canManageUsersAndSettings(user.role)

    var nameBn by remember(settings) { mutableStateOf(settings.buildingNameBn) }
    var nameEn by remember(settings) { mutableStateOf(settings.buildingNameEn) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var mapsUrl by remember(settings) { mutableStateOf(settings.mapsUrl) }
    var startYear by remember(settings) { mutableStateOf(settings.calendarStartYear.toString()) }
    var endYear by remember(settings) { mutableStateOf(settings.calendarEndYear.toString()) }
    var gasDay by remember(settings) { mutableStateOf(settings.gasNotifyDay.toString()) }
    var descoDay by remember(settings) { mutableStateOf(settings.descoNotifyDay.toString()) }
    var scDay by remember(settings) { mutableStateOf(settings.serviceChargeNotifyDay.toString()) }
    var salaryDay by remember(settings) { mutableStateOf(settings.salaryNotifyDay.toString()) }
    var lowFuel by remember(settings) { mutableStateOf(settings.lowFuelThresholdLiters.toString()) }
    var liftDays by remember(settings) { mutableStateOf(settings.liftReminderDaysBefore.toString()) }
    var customQr by remember(settings) { mutableStateOf(settings.customQrImageUri) }
    var customLogo by remember(settings) { mutableStateOf(settings.customLogoUri) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) customLogo = uri.toString()
    }
    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) customQr = uri.toString()
    }
    val backupSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(onBuildBackupJson().toByteArray(Charsets.UTF_8)) }
                onMessage(AppStrings.t("সম্পূর্ণ ব্যাকআপ সংরক্ষিত হয়েছে", "Full JSON backup saved", lang))
            } catch (e: Exception) {
                onMessage(e.message ?: "Backup failed")
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (json.isNotBlank()) onRestoreBackupJson(json)
            } catch (e: Exception) {
                onMessage(e.message ?: "Restore failed")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(title = AppStrings.t("অ্যাপ ও ভবন সেটিংস", "Application Settings", lang))

        // Display & Language Card
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(AppStrings.t("ভাষা ও থিম", "Language & Theme", lang), fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(AppStrings.t("বর্তমান ভাষা: বাংলা", "Current Language: English", lang))
                    ActionSkyButton(text = if (lang == AppLanguage.BN) "Switch to English" else "বাংলায় পরিবর্তন", onClick = onToggleLanguage)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(AppStrings.t("ডার্ক মোড", "Dark Mode", lang))
                    Switch(checked = darkMode, onCheckedChange = onToggleDarkMode)
                }
            }
        }

        if (isAdmin) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(AppStrings.t("ভবন পরিচিতি ও মিডিয়া", "Building Identity & Media", lang), fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text(AppStrings.t("ভবনের নাম (বাংলা)", "Building Name (BN)", lang)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(AppStrings.t("ভবনের নাম (ইংরেজি)", "Building Name (EN)", lang)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(AppStrings.t("ঠিকানা", "Address", lang)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mapsUrl, onValueChange = { mapsUrl = it }, label = { Text("Google Maps URL") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                            Text(AppStrings.t("লোগো আপলোড", "Upload Logo", lang))
                        }
                        OutlinedButton(onClick = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                            Text(AppStrings.t("QR পরিবর্তন", "Upload QR", lang))
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(AppStrings.t("ক্যালেন্ডার ও বিজ্ঞপ্তি সেটিংস", "Calendar & Notification Rules", lang), fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startYear, onValueChange = { startYear = it }, label = { Text(AppStrings.t("শুরুর বছর", "Start Year", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = endYear, onValueChange = { endYear = it }, label = { Text(AppStrings.t("শেষ বছর", "End Year", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = salaryDay, onValueChange = { salaryDay = it }, label = { Text(AppStrings.t("বেতন তারিখ", "Salary Day", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = scDay, onValueChange = { scDay = it }, label = { Text(AppStrings.t("চার্জ তারিখ", "Charge Day", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = gasDay, onValueChange = { gasDay = it }, label = { Text(AppStrings.t("গ্যাস তারিখ", "Gas Day", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = descoDay, onValueChange = { descoDay = it }, label = { Text(AppStrings.t("ডেসকো তারিখ", "DESCO Day", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = lowFuel, onValueChange = { lowFuel = it }, label = { Text(AppStrings.t("কম জ্বালানি (লি.)", "Low Fuel (L)", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = liftDays, onValueChange = { liftDays = it }, label = { Text(AppStrings.t("লিফট সতর্কতা (দিন)", "Lift Alert Days", lang)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    }

                    Spacer(Modifier.height(6.dp))
                    PrimaryGreenButton(
                        text = AppStrings.t("সেটিংস সংরক্ষণ করুন", "Save All Settings", lang),
                        icon = Icons.Default.Save,
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    buildingNameBn = nameBn.ifBlank { settings.buildingNameBn },
                                    buildingNameEn = nameEn.ifBlank { settings.buildingNameEn },
                                    address = address.ifBlank { settings.address },
                                    mapsUrl = mapsUrl.ifBlank { settings.mapsUrl },
                                    customQrImageUri = customQr,
                                    customLogoUri = customLogo,
                                    calendarStartYear = startYear.toIntOrNull() ?: 2026,
                                    calendarEndYear = (endYear.toIntOrNull() ?: 2030).coerceAtLeast(startYear.toIntOrNull() ?: 2026),
                                    salaryNotifyDay = (salaryDay.toIntOrNull() ?: 1).coerceIn(1, 28),
                                    serviceChargeNotifyDay = (scDay.toIntOrNull() ?: 5).coerceIn(1, 28),
                                    gasNotifyDay = (gasDay.toIntOrNull() ?: 28).coerceIn(1, 28),
                                    descoNotifyDay = (descoDay.toIntOrNull() ?: 28).coerceIn(1, 28),
                                    lowFuelThresholdLiters = lowFuel.toDoubleOrNull() ?: 20.0,
                                    liftReminderDaysBefore = liftDays.toIntOrNull() ?: 7
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Backup & Recovery Card
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(AppStrings.t("ডেটাবেজ ব্যাকআপ ও পুনরুদ্ধার", "Database Backup & Recovery", lang), fontWeight = FontWeight.Bold)
                    Text(
                        AppStrings.t(
                            "ভবনের সকল ফ্লোর, ফ্ল্যাট, রিডিং, হিসাব ও লেনদেন JSON ফাইলে সংরক্ষণ করুন এবং প্রয়োজনে রিস্টোর করুন।",
                            "Export all building records to a JSON backup file or restore from a saved backup.",
                            lang
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionOrangeButton(
                            text = AppStrings.t("JSON ব্যাকআপ", "Export Backup", lang),
                            icon = Icons.Default.CloudDownload,
                            onClick = { backupSaveLauncher.launch("satti_tarar_timir_backup.json") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionSkyButton(
                            text = AppStrings.t("রিস্টোর করুন", "Restore JSON", lang),
                            icon = Icons.Default.Restore,
                            onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
