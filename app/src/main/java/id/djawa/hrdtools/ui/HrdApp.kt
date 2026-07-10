package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.domain.AssessmentType
import id.djawa.hrdtools.settings.SettingsRepository

private data class Tab(val route:String,val label:String,val icon:ImageVector)
private val tabs=listOf(Tab("dashboard","Dashboard",Icons.Rounded.Dashboard),Tab("participants","Peserta",Icons.Rounded.People),Tab("assessments","Asesmen",Icons.Rounded.Assessment),Tab("reports","Laporan",Icons.Rounded.Description),Tab("settings","Pengaturan",Icons.Rounded.Settings))

@Composable fun HrdApp(vm:HrdViewModel,settings:SettingsRepository,dark:Boolean){
    val nav=rememberNavController();val back by nav.currentBackStackEntryAsState();val route=back?.destination?.route.orEmpty();val showBar=tabs.any{it.route==route}
    Scaffold(bottomBar={if(showBar)NavigationBar{tabs.forEach{tab->NavigationBarItem(selected=route==tab.route,onClick={nav.navigate(tab.route){popUpTo(nav.graph.findStartDestination().id){saveState=true};launchSingleTop=true;restoreState=true}},icon={Icon(tab.icon,null)},label={Text(tab.label)})}}}){pad->
        NavHost(nav,"dashboard",Modifier.padding(pad)){
            composable("dashboard"){DashboardScreen(vm){nav.navigate("assessments")}}
            composable("participants"){ParticipantsScreen(vm)}
            composable("assessments"){AssessmentsScreen(vm,onOpen={type,id->nav.navigate("test/${type.name}/$id")},onPackage={packageId,participantId->vm.assignPackage(packageId,participantId,0L,onSuccess={nav.navigate("package/$packageId/$participantId")},onError={})})}
            composable("reports"){ReportsScreen(vm)}
            composable("settings"){SettingsScreen(vm,settings,dark,onAbout={nav.navigate("about")},onEnterprise={nav.navigate("enterprise")})}
            composable("about"){AboutScreen{nav.popBackStack()}}
            composable("enterprise"){EnterpriseHubScreen(vm,{nav.popBackStack()},{nav.navigate("users")},{nav.navigate("packages")},{nav.navigate("compare")},{nav.navigate("audit")},{nav.navigate("security")})}
            composable("users"){UserManagementScreen(vm){nav.popBackStack()}}
            composable("packages"){PackagesScreen(vm){nav.popBackStack()}}
            composable("compare"){ComparisonScreen(vm){nav.popBackStack()}}
            composable("audit"){AuditScreen(vm){nav.popBackStack()}}
            composable("security"){SecurityCenterScreen(vm){nav.popBackStack()}}
            composable("package/{packageId}/{participantId}",arguments=listOf(navArgument("packageId"){type=NavType.LongType},navArgument("participantId"){type=NavType.LongType})){entry->val packageId=entry.arguments?.getLong("packageId")?:0L;val participantId=entry.arguments?.getLong("participantId")?:0L;PackageRunnerScreen(vm,packageId,participantId,onBack={nav.popBackStack()},onOpen={type,id->nav.navigate("test/${type.name}/$id")})}
            composable("test/{type}/{participantId}",arguments=listOf(navArgument("type"){type=NavType.StringType},navArgument("participantId"){type=NavType.LongType})){entry->val type=AssessmentType.valueOf(entry.arguments?.getString("type")!!);val id=entry.arguments?.getLong("participantId")?:0L;if(type==AssessmentType.TYPING)TypingTestScreen(vm,id){nav.popBackStack()}else QuestionnaireScreen(vm,type,id){nav.popBackStack()}}
        }
    }
}
