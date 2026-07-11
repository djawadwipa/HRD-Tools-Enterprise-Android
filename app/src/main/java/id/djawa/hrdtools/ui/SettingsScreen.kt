package id.djawa.hrdtools.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.UserRole
import id.djawa.hrdtools.settings.SettingsRepository
import kotlinx.coroutines.launch

@Composable fun SettingsScreen(vm:HrdViewModel,settings:SettingsRepository,dark:Boolean,onAbout:()->Unit,onEnterprise:()->Unit){
    val context=LocalContext.current;val scope=rememberCoroutineScope();val snackbar=remember{SnackbarHostState()};val user by vm.currentUser.collectAsStateWithLifecycle();var confirmClear by remember{mutableStateOf(false)};var pendingBackup by remember{mutableStateOf<ByteArray?>(null)}
    val createBackupLauncher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->if(uri!=null)runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(pendingBackup?:byteArrayOf())}?:error("Penyimpanan tidak dapat dibuka.")}.onSuccess{scope.launch{snackbar.showSnackbar("Backup berhasil disimpan.")}}.onFailure{scope.launch{snackbar.showSnackbar(it.message?:"Backup gagal.")}}}
    val restoreLauncher=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)runCatching{context.contentResolver.openInputStream(uri)?.use{it.readBytes()}?:error("File tidak dapat dibuka.")}.onSuccess{bytes->vm.restoreBackup(bytes,onSuccess={scope.launch{snackbar.showSnackbar("Database berhasil dipulihkan.")}},onError={scope.launch{snackbar.showSnackbar(it)}})}.onFailure{scope.launch{snackbar.showSnackbar(it.message?:"Restore gagal.")}}}
    Scaffold(snackbarHost={SnackbarHost(snackbar)}){padding->LazyColumn(Modifier.fillMaxSize().padding(padding),contentPadding=PaddingValues(bottom=24.dp)){
        item{ScreenHeader("Pengaturan","Enterprise, keamanan, backup, branding, dan developer.")}
        item{ListItem(headlineContent={Text("Akun aktif")},supportingContent={Text("${user?.displayName?:"-"} • ${user?.parsedRole?.label?:"-"}")},leadingContent={Icon(Icons.Rounded.AccountCircle,null)},trailingContent={TextButton(onClick={vm.logout()}){Text("Logout")}})}
        item{ListItem(headlineContent={Text("Dark mode")},supportingContent={Text("Gunakan tampilan gelap")},leadingContent={Icon(Icons.Rounded.DarkMode,null)},trailingContent={Switch(dark,{scope.launch{settings.setDarkMode(it)}})})}
        item{Card(onClick=onEnterprise,Modifier.padding(16.dp).fillMaxWidth()){Row(Modifier.padding(18.dp)){Icon(Icons.Rounded.BusinessCenter,null,tint=MaterialTheme.colorScheme.primary);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Enterprise Center",style=MaterialTheme.typography.titleMedium);Text("Proctoring, Operational Fit, KPI, kompensasi, pengguna, dan audit")};Icon(Icons.Rounded.ChevronRight,null)}}}
        item{Text("Backup & Restore",style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(20.dp,10.dp,20.dp,8.dp))}
        item{Button(onClick={vm.createBackup(onReady={pendingBackup=it;createBackupLauncher.launch("Sinergi-HRD-Enterprise-Backup.json")},onError={scope.launch{snackbar.showSnackbar(it)}})},enabled=user?.parsedRole==UserRole.ADMIN,modifier=Modifier.padding(horizontal=20.dp).fillMaxWidth()){Icon(Icons.Rounded.Backup,null);Spacer(Modifier.width(8.dp));Text("Backup Seluruh Data")}}
        item{Spacer(Modifier.height(10.dp));OutlinedButton(onClick={restoreLauncher.launch(arrayOf("application/json","text/plain"))},enabled=user?.parsedRole==UserRole.ADMIN,modifier=Modifier.padding(horizontal=20.dp).fillMaxWidth()){Icon(Icons.Rounded.Restore,null);Spacer(Modifier.width(8.dp));Text("Restore dari JSON")}}
        item{Text("Data Simulasi",style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(20.dp,22.dp,20.dp,8.dp))}
        item{Button(onClick={vm.seedDemo();scope.launch{snackbar.showSnackbar("Data demo dibuat.")}},enabled=user?.parsedRole!=UserRole.CANDIDATE,modifier=Modifier.padding(horizontal=20.dp).fillMaxWidth()){Text("Buat / Reset Data Demo")}}
        item{Spacer(Modifier.height(10.dp));OutlinedButton(onClick={vm.clearDemo();scope.launch{snackbar.showSnackbar("Data demo dihapus.")}},enabled=user?.parsedRole!=UserRole.CANDIDATE,modifier=Modifier.padding(horizontal=20.dp).fillMaxWidth()){Text("Hapus Data Demo")}}
        item{Spacer(Modifier.height(20.dp));Button(onClick=onAbout,modifier=Modifier.padding(horizontal=20.dp).fillMaxWidth()){Text("Tentang Sinergi HRD")}}
        if(user?.parsedRole==UserRole.ADMIN)item{Spacer(Modifier.height(20.dp));OutlinedButton(onClick={confirmClear=true},modifier=Modifier.padding(horizontal=20.dp).fillMaxWidth()){Icon(Icons.Rounded.DeleteForever,null);Spacer(Modifier.width(8.dp));Text("Hapus Data Operasional")}}
        item{Spacer(Modifier.height(16.dp));Card(Modifier.padding(horizontal=20.dp)){Text("Hasil asesmen bersifat indikatif, bukan diagnosis psikologis dan bukan satu-satunya dasar keputusan ketenagakerjaan.",Modifier.padding(16.dp))}}
    }}
    if(confirmClear)AlertDialog(onDismissRequest={confirmClear=false},title={Text("Hapus data operasional?")},text={Text("Peserta, hasil, proctoring, KPI, Operational Fit, kompensasi, paket, dan assignment akan dihapus. Akun pengguna dan audit keamanan tetap dipertahankan.")},confirmButton={TextButton(onClick={vm.clearAll{scope.launch{snackbar.showSnackbar(it)}};confirmClear=false}){Text("Hapus")}},dismissButton={TextButton(onClick={confirmClear=false}){Text("Batal")}})
}
