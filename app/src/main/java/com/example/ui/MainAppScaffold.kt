package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.RolePermissions
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserRole
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.util.AppLanguage
import com.example.util.AppStrings
import kotlinx.coroutines.launch

data class NavMenuItem(
    val route: String,
    val labelBn: String,
    val labelEn: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    user: UserEntity,
    viewModel: BuildingViewModel
) {
    val lang by viewModel.language.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()

    val users by viewModel.users.collectAsStateWithLifecycle()
    val floors by viewModel.floors.collectAsStateWithLifecycle()
    val apartments by viewModel.apartments.collectAsStateWithLifecycle()
    val apartmentHistory by viewModel.apartmentHistory.collectAsStateWithLifecycle()
    val gasReadings by viewModel.gasReadings.collectAsStateWithLifecycle()
    val descoReadings by viewModel.descoReadings.collectAsStateWithLifecycle()
    val serviceCharges by viewModel.serviceCharges.collectAsStateWithLifecycle()
    val serviceChargePayments by viewModel.serviceChargePayments.collectAsStateWithLifecycle()
    val staff by viewModel.staff.collectAsStateWithLifecycle()
    val salaryRecords by viewModel.salaryRecords.collectAsStateWithLifecycle()
    val fuelPurchases by viewModel.fuelPurchases.collectAsStateWithLifecycle()
    val fuelConsumptions by viewModel.fuelConsumptions.collectAsStateWithLifecycle()
    val generatorMaintenance by viewModel.generatorMaintenance.collectAsStateWithLifecycle()
    val lifts by viewModel.lifts.collectAsStateWithLifecycle()
    val liftServices by viewModel.liftServices.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val openingBalances by viewModel.openingBalances.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val smartAlerts by viewModel.smartAlerts.collectAsStateWithLifecycle()
    val complaints by viewModel.complaints.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var localToast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(localToast) {
        localToast?.let {
            snackbarHostState.showSnackbar(it)
            localToast = null
        }
    }

    val role = user.role
    val menuItems = remember(role) {
        listOfNotNull(
            NavMenuItem("dashboard", "ড্যাশবোর্ড", "Dashboard", Icons.Default.Dashboard),
            NavMenuItem("building_info", "ভবনের তথ্য", "Building Information", Icons.Default.Domain),
            if (RolePermissions.canManageFloorsAndApartments(role) || role == UserRole.SECURITY_GUARD)
                NavMenuItem("floors_apartments", "ফ্লোর ও ফ্ল্যাট", "Floors & Apartments", Icons.Default.Apartment) else null,
            if (RolePermissions.canViewResidentsDirectory(role))
                NavMenuItem("residents", "বাসিন্দা তালিকা", "Residents", Icons.Default.Groups) else null,
            if (RolePermissions.canManageUtilities(role))
                NavMenuItem("gas", "গ্যাস ব্যবস্থাপনা", "Gas Management", Icons.Default.LocalFireDepartment) else null,
            if (RolePermissions.canManageUtilities(role))
                NavMenuItem("desco", "ডেসকো বিদ্যুৎ", "DESCO Management", Icons.Default.ElectricBolt) else null,
            if (RolePermissions.canManageServiceCharges(role) || role == UserRole.RESIDENT)
                NavMenuItem("service_charges", "সার্ভিস চার্জ", "Service Charges", Icons.Default.ReceiptLong) else null,
            if (RolePermissions.canManageStaffSalaries(role))
                NavMenuItem("staff_salaries", "কর্মচারী ও বেতন", "Staff & Salaries", Icons.Default.Badge) else null,
            if (RolePermissions.canManageGeneratorAndLift(role))
                NavMenuItem("generator", "জেনারেটর ও জ্বালানি", "Generator Management", Icons.Default.Power) else null,
            if (RolePermissions.canManageGeneratorAndLift(role))
                NavMenuItem("lift", "লিফট ব্যবস্থাপনা", "Lift Management", Icons.Default.Elevator) else null,
            if (RolePermissions.canManageTransactions(role))
                NavMenuItem("income_expenses", "আয়-ব্যয় হিসাব", "Income & Expenses", Icons.Default.AccountBalanceWallet) else null,
            NavMenuItem("calendar", "৫-বছর ক্যালেন্ডার", "Five-Year Calendar", Icons.Default.CalendarMonth),
            if (RolePermissions.canViewFinances(role))
                NavMenuItem("reports", "রিপোর্ট ও বিশ্লেষণ", "Reports & Analytics", Icons.Default.Assessment) else null,
            NavMenuItem("notices_complaints", "নোটিশ ও অভিযোগ", "Notices & Complaints", Icons.Default.Campaign),
            NavMenuItem("notifications", "বিজ্ঞপ্তি কেন্দ্র", "Notifications", Icons.Default.Notifications),
            if (RolePermissions.canManageUsersAndSettings(role))
                NavMenuItem("user_management", "ব্যবহারকারী ও রোল", "User Management", Icons.Default.AdminPanelSettings) else null,
            NavMenuItem("settings", "সেটিংস", "Settings", Icons.Default.Settings)
        )
    }

    var currentRoute by remember { mutableStateOf("dashboard") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    if (currentRoute != "dashboard") {
        BackHandler { currentRoute = "dashboard" }
    }

    val alertBadgeCount = smartAlerts.size + notifications.count { !it.isRead }

    val drawerContent: @Composable () -> Unit = {
        ModalDrawerSheet(
            modifier = Modifier.width(300.dp),
            drawerContainerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BrandDarkGreen)
                    .padding(18.dp)
            ) {
                Text(
                    text = settings.buildingNameBn,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = BrandWhite
                )
                Text(
                    text = "${user.fullName} • ${user.role.label(lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandLightGreen
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                menuItems.forEach { item ->
                    NavigationDrawerItem(
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(AppStrings.t(item.labelBn, item.labelEn, lang), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = currentRoute == item.route,
                        onClick = {
                            currentRoute = item.route
                            scope.launch { drawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = BrandLightGreen,
                            selectedIconColor = BrandDarkGreen,
                            selectedTextColor = BrandDarkGreen
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
            HorizontalDivider()
            NavigationDrawerItem(
                icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = StatusUnpaidText) },
                label = { Text(AppStrings.t("লগআউট", "Sign Out", lang), color = StatusUnpaidText, fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = { viewModel.logout() },
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            val activeItem = menuItems.firstOrNull { it.route == currentRoute }
                            Text(
                                text = activeItem?.let { AppStrings.t(it.labelBn, it.labelEn, lang) } ?: settings.buildingNameBn,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            if (!isWideScreen) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_btn")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Menu")
                                }
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = { viewModel.toggleLanguage() },
                                colors = ButtonDefaults.textButtonColors(contentColor = BrandWhite),
                                modifier = Modifier.testTag("topbar_lang_btn")
                            ) {
                                Text(if (lang == AppLanguage.BN) "EN" else "বাংলা", fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { currentRoute = "notifications" },
                                modifier = Modifier.testTag("topbar_notify_btn")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (alertBadgeCount > 0) {
                                            Badge(containerColor = AccentLightOrange, contentColor = AccentOnLightOrange) {
                                                Text(alertBadgeCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = BrandGreen,
                            titleContentColor = BrandWhite,
                            navigationIconContentColor = BrandWhite,
                            actionIconContentColor = BrandWhite
                        )
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        val bottomShortcuts = listOfNotNull(
                            menuItems.firstOrNull { it.route == "dashboard" },
                            menuItems.firstOrNull { it.route == "service_charges" }
                                ?: menuItems.firstOrNull { it.route == "building_info" },
                            menuItems.firstOrNull { it.route == "calendar" },
                            menuItems.firstOrNull { it.route == "notices_complaints" }
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            bottomShortcuts.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = { currentRoute = item.route },
                                    icon = { Icon(item.icon, contentDescription = item.labelEn) },
                                    label = {
                                        Text(
                                            AppStrings.t(item.labelBn, item.labelEn, lang),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = BrandDarkGreen,
                                        selectedTextColor = BrandDarkGreen,
                                        indicatorColor = BrandLightGreen
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (currentRoute) {
                        "dashboard" -> DashboardScreen(
                            user = user,
                            settings = settings,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            floors = floors,
                            apartments = apartments,
                            serviceCharges = serviceCharges,
                            salaryRecords = salaryRecords,
                            fuelConsumptions = fuelConsumptions,
                            liftServices = liftServices,
                            transactions = transactions,
                            complaints = complaints,
                            notices = notices,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onNavigateRoute = { currentRoute = it }
                        )
                        "building_info" -> BuildingInfoScreen(settings = settings, currentRole = role, lang = lang)
                        "floors_apartments" -> FloorsApartmentsScreen(
                            user = user,
                            floors = floors,
                            apartments = apartments,
                            historyList = apartmentHistory,
                            lang = lang,
                            onAddFloor = viewModel::addFloor,
                            onDeleteFloor = viewModel::deleteFloor,
                            onSaveApartment = viewModel::saveApartment,
                            onDeleteApartment = viewModel::deleteApartment
                        )
                        "residents" -> ResidentsScreen(apartments = apartments, lang = lang)
                        "gas" -> GasManagementScreen(
                            user = user,
                            apartments = apartments,
                            gasReadings = gasReadings,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            minYear = settings.calendarStartYear,
                            maxYear = settings.calendarEndYear,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onSaveGasReading = viewModel::saveGasReading,
                            onDeleteGasReading = viewModel::deleteGasReading,
                            onMessage = { localToast = it }
                        )
                        "desco" -> DescoManagementScreen(
                            user = user,
                            apartments = apartments,
                            descoReadings = descoReadings,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            minYear = settings.calendarStartYear,
                            maxYear = settings.calendarEndYear,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onSaveDescoReading = viewModel::saveDescoReading,
                            onDeleteDescoReading = viewModel::deleteDescoReading,
                            onMessage = { localToast = it }
                        )
                        "service_charges" -> ServiceChargeScreen(
                            user = user,
                            apartments = apartments,
                            serviceCharges = serviceCharges,
                            payments = serviceChargePayments,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            minYear = settings.calendarStartYear,
                            maxYear = settings.calendarEndYear,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onCreateServiceCharge = viewModel::createServiceCharge,
                            onGenerateBulk = viewModel::generateMonthlyServiceCharges,
                            onRecordPayment = viewModel::recordServiceChargePayment,
                            onDeleteServiceCharge = viewModel::deleteServiceCharge,
                            onMessage = { localToast = it }
                        )
                        "staff_salaries" -> StaffSalaryScreen(
                            user = user,
                            staffList = staff,
                            salaryRecords = salaryRecords,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            minYear = settings.calendarStartYear,
                            maxYear = settings.calendarEndYear,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onSaveStaff = viewModel::saveStaff,
                            onDeleteStaff = viewModel::deleteStaff,
                            onSaveSalary = viewModel::saveSalaryRecord,
                            onDeleteSalary = viewModel::deleteSalaryRecord
                        )
                        "generator" -> GeneratorScreen(
                            user = user,
                            purchases = fuelPurchases,
                            consumptions = fuelConsumptions,
                            maintenances = generatorMaintenance,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            minYear = settings.calendarStartYear,
                            maxYear = settings.calendarEndYear,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onAddPurchase = viewModel::addFuelPurchase,
                            onAddConsumption = viewModel::addFuelConsumption,
                            onAddMaintenance = viewModel::addGeneratorMaintenance
                        )
                        "lift" -> LiftScreen(
                            user = user,
                            lifts = lifts,
                            services = liftServices,
                            lang = lang,
                            onSaveLift = viewModel::saveLift,
                            onAddService = viewModel::addLiftService
                        )
                        "income_expenses" -> IncomeExpensesScreen(
                            user = user,
                            transactions = transactions,
                            openingBalances = openingBalances,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            minYear = settings.calendarStartYear,
                            maxYear = settings.calendarEndYear,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onSaveTransaction = viewModel::saveTransaction,
                            onDeleteTransaction = viewModel::deleteTransaction,
                            onSetOpeningBalance = viewModel::setOpeningBalance,
                            onMessage = { localToast = it }
                        )
                        "calendar" -> FiveYearCalendarScreen(
                            user = user,
                            settings = settings,
                            events = calendarEvents,
                            liftServices = liftServices,
                            transactions = transactions,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onAddEvent = viewModel::addCalendarEvent,
                            onDeleteEvent = viewModel::deleteCalendarEvent
                        )
                        "reports" -> ReportsScreen(
                            settings = settings,
                            apartments = apartments,
                            transactions = transactions,
                            serviceCharges = serviceCharges,
                            salaryRecords = salaryRecords,
                            gasReadings = gasReadings,
                            descoReadings = descoReadings,
                            fuelPurchases = fuelPurchases,
                            fuelConsumptions = fuelConsumptions,
                            generatorMaintenance = generatorMaintenance,
                            liftServices = liftServices,
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            lang = lang,
                            onMonthYearChange = viewModel::setMonthYear,
                            onMessage = { localToast = it }
                        )
                        "notices_complaints" -> NoticesComplaintsScreen(
                            user = user,
                            apartments = apartments,
                            notices = notices,
                            complaints = complaints,
                            lang = lang,
                            onPublishNotice = viewModel::publishNotice,
                            onDeleteNotice = viewModel::deleteNotice,
                            onSubmitComplaint = viewModel::submitComplaint,
                            onUpdateComplaint = viewModel::updateComplaintStatus
                        )
                        "notifications" -> NotificationsScreen(
                            smartAlerts = smartAlerts,
                            notifications = notifications,
                            lang = lang,
                            onMarkRead = viewModel::markNotificationRead,
                            onMarkAllRead = viewModel::markAllNotificationsRead
                        )
                        "user_management" -> UserManagementScreen(
                            currentUser = user,
                            users = users,
                            apartments = apartments,
                            auditLogs = auditLogs,
                            lang = lang,
                            onCreateUser = viewModel::createUser,
                            onUpdateUser = viewModel::updateUser,
                            onResetPassword = viewModel::resetPassword
                        )
                        "settings" -> SettingsScreen(
                            user = user,
                            settings = settings,
                            lang = lang,
                            darkMode = darkMode,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onToggleDarkMode = viewModel::setDarkMode,
                            onSaveSettings = viewModel::updateSettings,
                            onBuildBackupJson = viewModel::buildBackupJson,
                            onRestoreBackupJson = viewModel::restoreFromBackupJson,
                            onMessage = { localToast = it }
                        )
                    }
                }
            }
        }

        if (isWideScreen) {
            PermanentNavigationDrawer(drawerContent = {
                PermanentDrawerSheet(modifier = Modifier.width(280.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(BrandDarkGreen).padding(18.dp)
                    ) {
                        Text(settings.buildingNameBn, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = BrandWhite)
                        Text("${user.fullName} • ${user.role.label(lang)}", style = MaterialTheme.typography.bodySmall, color = BrandLightGreen)
                    }
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(8.dp)
                    ) {
                        menuItems.forEach { item ->
                            NavigationDrawerItem(
                                icon = { Icon(item.icon, contentDescription = null) },
                                label = { Text(AppStrings.t(item.labelBn, item.labelEn, lang)) },
                                selected = currentRoute == item.route,
                                onClick = { currentRoute = item.route }
                            )
                        }
                    }
                    HorizontalDivider()
                    NavigationDrawerItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = StatusUnpaidText) },
                        label = { Text(AppStrings.t("লগআউট", "Sign Out", lang), color = StatusUnpaidText) },
                        selected = false,
                        onClick = { viewModel.logout() },
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }) {
                mainScaffold()
            }
        } else {
            ModalNavigationDrawer(drawerState = drawerState, drawerContent = drawerContent) {
                mainScaffold()
            }
        }
    }
}
