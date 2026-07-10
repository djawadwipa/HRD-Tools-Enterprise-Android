package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.domain.AssessmentType
import id.djawa.hrdtools.settings.SettingsRepository

private data class Tab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val tabs = listOf(
    Tab("dashboard", "Beranda", Icons.Rounded.Dashboard),
    Tab("participants", "Peserta", Icons.Rounded.People),
    Tab("assessments", "Asesmen", Icons.Rounded.Assessment),
    Tab("reports", "Laporan", Icons.Rounded.Description),
    Tab("settings", "Setelan", Icons.Rounded.Settings)
)

@Composable
fun HrdApp(
    vm: HrdViewModel,
    settings: SettingsRepository,
    dark: Boolean,
    activeAssessmentType: String,
    activeParticipantId: Long,
    onBiometricRequest: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route.orEmpty()
    val showBottomBar = tabs.any { it.route == route }
    val resumableType = runCatching { AssessmentType.valueOf(activeAssessmentType) }.getOrNull()
    val startRoute = if (resumableType != null && activeParticipantId > 0L) {
        "test/${resumableType.name}/$activeParticipantId"
    } else {
        "dashboard"
    }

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
                                    fontSize = 11.sp,
                                    lineHeight = 12.sp,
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
        NavHost(
            navController = nav,
            startDestination = startRoute,
            modifier = Modifier.padding(padding)
        ) {
            composable("dashboard") {
                DashboardScreen(vm) { nav.navigate("assessments") }
            }
            composable("participants") { ParticipantsScreen(vm) }
            composable("assessments") {
                AssessmentsScreen(
                    vm = vm,
                    onOpen = { type, participantId ->
                        nav.navigate("test/${type.name}/$participantId")
                    },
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
                    onBack = { nav.popBackStack() },
                    onUsers = { nav.navigate("users") },
                    onPackages = { nav.navigate("packages") },
                    onCompare = { nav.navigate("compare") },
                    onAudit = { nav.navigate("audit") },
                    onSecurity = { nav.navigate("security") },
                    onIntegrity = { nav.navigate("integrity") },
                    onOperational = { nav.navigate("operational") },
                    onCompensation = { nav.navigate("compensation") },
                    onCalibration = { nav.navigate("calibration") }
                )
            }
            composable("users") { UserManagementScreen(vm) { nav.popBackStack() } }
            composable("packages") { PackagesScreen(vm) { nav.popBackStack() } }
            composable("compare") { ComparisonScreen(vm) { nav.popBackStack() } }
            composable("audit") { AuditScreen(vm) { nav.popBackStack() } }
            composable("integrity") { IntegrityDashboardScreen(vm) { nav.popBackStack() } }
            composable("operational") { OperationalInsightScreen(vm) { nav.popBackStack() } }
            composable("compensation") { CompensationDesignerScreen(vm) { nav.popBackStack() } }
            composable("calibration") { PerformanceCalibrationScreen(vm) { nav.popBackStack() } }
            composable("security") {
                SecurityCenterScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onBiometricRequest = onBiometricRequest
                )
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
                PackageRunnerScreen(
                    vm = vm,
                    packageId = packageId,
                    participantId = participantId,
                    onBack = { nav.popBackStack() },
                    onOpen = { type, id -> nav.navigate("test/${type.name}/$id") }
                )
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
                val finishAndReturn: () -> Unit = {
                    nav.navigate("assessments") {
                        popUpTo("assessments") { inclusive = true }
                        launchSingleTop = true
                    }
                }
                if (type == AssessmentType.TYPING) {
                    TypingTestScreen(vm, participantId, finishAndReturn)
                } else {
                    QuestionnaireScreen(vm, type, participantId, finishAndReturn)
                }
            }
        }
    }
}
