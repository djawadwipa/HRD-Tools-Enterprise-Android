package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.UserRole
import id.djawa.hrdtools.domain.AssessmentType
import id.djawa.hrdtools.settings.SettingsRepository

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val candidateTabs = listOf(
    Tab("candidate_home", "Beranda", Icons.Rounded.Home),
    Tab("candidate_assessments", "Asesmen Saya", Icons.Rounded.Assignment),
    Tab("candidate_results", "Hasil Saya", Icons.Rounded.Assessment),
    Tab("candidate_profile", "Profil", Icons.Rounded.Person)
)

private val hrdTabs = listOf(
    Tab("dashboard", "Dashboard", Icons.Rounded.Dashboard),
    Tab("participants", "Kandidat", Icons.Rounded.People),
    Tab("assessments", "Asesmen", Icons.Rounded.Assessment),
    Tab("reports", "Laporan", Icons.Rounded.Description),
    Tab("settings", "Perusahaan", Icons.Rounded.Business)
)

private val adminTabs = listOf(
    Tab("dashboard", "Sistem", Icons.Rounded.Dashboard),
    Tab("enterprise", "Perusahaan", Icons.Rounded.BusinessCenter),
    Tab("users", "Pengguna", Icons.Rounded.AdminPanelSettings),
    Tab("audit", "Audit", Icons.Rounded.History),
    Tab("settings", "Setelan", Icons.Rounded.Settings)
)

@Composable
fun HrdApp(
    vm: HrdViewModel,
    settings: SettingsRepository,
    dark: Boolean,
    activeAssessmentType: String,
    activeParticipantId: Long,
    activeAssessmentUserId: Long,
    onBiometricRequest: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    val nav = rememberNavController()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val scopedParticipants by vm.participants.collectAsStateWithLifecycle()
    val scopedPackages by vm.packages.collectAsStateWithLifecycle()
    if (user == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val activeUser = requireNotNull(user)
    val role = activeUser.parsedRole
    val tabs = when (role) {
        UserRole.CANDIDATE -> candidateTabs
        UserRole.COMPANY_HRD -> hrdTabs
        UserRole.ADMIN -> adminTabs
    }
    val backStackEntry by nav.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route.orEmpty()
    val showBottomBar = tabs.any { it.route == route }
    val resumableType = AssessmentType.fromStored(activeAssessmentType)
    val roleHome = when (role) {
        UserRole.CANDIDATE -> "candidate_home"
        else -> "dashboard"
    }
    val startRoute = if (
        resumableType != null &&
        activeParticipantId > 0L &&
        activeAssessmentUserId == activeUser.id
    ) {
        "test/${resumableType.name}/$activeParticipantId"
    } else roleHome

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 10.sp,
                                    lineHeight = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = startRoute, modifier = Modifier.padding(padding)) {
            if (role == UserRole.CANDIDATE) {
                composable("candidate_home") {
                    CandidateDashboardScreen(
                        vm,
                        onOpenAssessments = { nav.navigate("candidate_assessments") },
                        onOpenResults = { nav.navigate("candidate_results") }
                    )
                }
                composable("candidate_assessments") {
                    AssessmentsScreen(
                        vm = vm,
                        onOpen = { type, participantId -> nav.navigate("test/${type.name}/$participantId") },
                        onPackage = { packageId, participantId -> nav.navigate("package/$packageId/$participantId") }
                    )
                }
                composable("candidate_results") { ReportsScreen(vm) }
                composable("candidate_profile") { CandidateProfileScreen(vm) }
            } else {
                composable("dashboard") {
                    DashboardScreen(vm) { nav.navigate("assessments") }
                }
                composable("settings") {
                    SettingsScreen(
                        vm = vm,
                        settings = settings,
                        dark = dark,
                        onAbout = { nav.navigate("about") },
                        onEnterprise = { nav.navigate("enterprise") }
                    )
                }
                composable("about") { AboutScreen { nav.popBackStack() } }
                composable("enterprise") {
                    EnterpriseHubScreen(
                        vm = vm,
                        onBack = { nav.navigate("dashboard") { launchSingleTop = true } },
                        onCandidates = { nav.navigate("participants") },
                        onUsers = { if (role == UserRole.ADMIN) nav.navigate("users") },
                        onPackages = { nav.navigate("packages") },
                        onCompare = { nav.navigate("compare") },
                        onAudit = { if (role == UserRole.ADMIN) nav.navigate("audit") },
                        onSecurity = { nav.navigate("security") },
                        onIntegrity = { nav.navigate("integrity") },
                        onOperational = { nav.navigate("operational") },
                        onCompensation = { if (role == UserRole.ADMIN) nav.navigate("compensation") },
                        onCalibration = { if (role == UserRole.ADMIN) nav.navigate("calibration") }
                    )
                }
                composable("packages") { PackagesScreen(vm) { nav.popBackStack() } }
                composable("compare") { ComparisonScreen(vm) { nav.popBackStack() } }
                composable("integrity") { IntegrityDashboardScreen(vm) { nav.popBackStack() } }
                composable("operational") { OperationalInsightScreen(vm) { nav.popBackStack() } }
                composable("security") {
                    SecurityCenterScreen(
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onBiometricRequest = onBiometricRequest
                    )
                }
                composable("participants") { ParticipantsScreen(vm) }
                composable("assessments") {
                    AssessmentsScreen(
                        vm = vm,
                        onOpen = { type, participantId -> nav.navigate("test/${type.name}/$participantId") },
                        onPackage = { packageId, participantId ->
                            vm.assignPackage(
                                packageId = packageId,
                                participantId = participantId,
                                dueAt = 0L,
                                onSuccess = { nav.navigate("package/$packageId/$participantId") },
                                onError = {}
                            )
                        }
                    )
                }
                composable("reports") { ReportsScreen(vm) }

                if (role == UserRole.ADMIN) {
                    composable("users") { UserManagementScreen(vm) { nav.navigate("enterprise") } }
                    composable("audit") { AuditScreen(vm) { nav.navigate("enterprise") } }
                    composable("compensation") { CompensationDesignerScreen(vm) { nav.popBackStack() } }
                    composable("calibration") { PerformanceCalibrationScreen(vm) { nav.popBackStack() } }
                }
            }

            composable(
                route = "package/{packageId}/{participantId}",
                arguments = listOf(
                    navArgument("packageId") { type = NavType.LongType },
                    navArgument("participantId") { type = NavType.LongType }
                )
            ) { entry ->
                val packageId = entry.arguments?.getLong("packageId") ?: 0L
                val participantId = entry.arguments?.getLong("participantId") ?: 0L
                val permitted = scopedParticipants.any { it.id == participantId } &&
                    scopedPackages.any { it.id == packageId }
                if (permitted) {
                    PackageRunnerScreen(
                        vm = vm,
                        packageId = packageId,
                        participantId = participantId,
                        onBack = { nav.popBackStack() },
                        onOpen = { type, id -> nav.navigate("test/${type.name}/$id") }
                    )
                } else {
                    AccessDeniedScreen(onBack = { nav.popBackStack() })
                }
            }
            composable(
                route = "test/{type}/{participantId}",
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("participantId") { type = NavType.LongType }
                )
            ) { entry ->
                val type = AssessmentType.valueOf(requireNotNull(entry.arguments?.getString("type")))
                val participantId = entry.arguments?.getLong("participantId") ?: 0L
                val returnRoute = if (role == UserRole.CANDIDATE) "candidate_assessments" else "assessments"
                val finishAndReturn: () -> Unit = {
                    nav.navigate(returnRoute) {
                        popUpTo(returnRoute) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                if (scopedParticipants.none { it.id == participantId }) {
                    AccessDeniedScreen(onBack = { nav.popBackStack() })
                } else if (type == AssessmentType.SPEED_ACCURACY) {
                    SpeedAccuracyScreen(vm, participantId, finishAndReturn)
                } else {
                    QuestionnaireScreen(vm, type, participantId, finishAndReturn)
                }
            }
        }
    }
}


@Composable
private fun AccessDeniedScreen(onBack: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(Modifier.padding(24.dp).widthIn(max = 460.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text("Akses ditolak", style = MaterialTheme.typography.headlineSmall)
                Text("Akun ini tidak memiliki kewenangan untuk membuka peserta, paket, atau sesi tersebut.")
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Kembali") }
            }
        }
    }
}
