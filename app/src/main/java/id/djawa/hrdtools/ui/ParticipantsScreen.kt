package id.djawa.hrdtools.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.ParticipantEntity
import id.djawa.hrdtools.data.UserRole

@Composable fun ParticipantsScreen(vm:HrdViewModel){
    val context=LocalContext.current; val rows by vm.participants.collectAsStateWithLifecycle(); val user by vm.currentUser.collectAsStateWithLifecycle(); var editing by remember{mutableStateOf<ParticipantEntity?>(null)}; var show by remember{mutableStateOf(false)}; var message by remember{mutableStateOf("")}; var pending by remember{mutableStateOf<ByteArray?>(null)}; val canEdit=user?.role!=UserRole.VIEWER.name
    val importLauncher=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null) runCatching{context.contentResolver.openInputStream(uri)?.use{it.readBytes()}?:error("File tidak dapat dibuka")}.onSuccess{vm.importParticipants(it){msg->message=msg}}.onFailure{message=it.message?:"Impor gagal"}}
    val exportLauncher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->if(uri!=null) runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(pending?:byteArrayOf())}}.onSuccess{message="CSV peserta disimpan."}.onFailure{message=it.message?:"Ekspor gagal"}}
    Scaffold(floatingActionButton={if(canEdit)FloatingActionButton(onClick={editing=null;show=true}){Icon(Icons.Rounded.PersonAdd,null)}}){pad->
        LazyColumn(Modifier.fillMaxSize().padding(pad),contentPadding=PaddingValues(bottom=90.dp)){
            item{ScreenHeader("Peserta","Kelola profil kandidat dan batch asesmen.")}
            item{Row(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={importLauncher.launch(arrayOf("text/csv","text/comma-separated-values","text/plain"))},enabled=canEdit){Icon(Icons.Rounded.UploadFile,null);Text("Impor CSV")};OutlinedButton(onClick={vm.exportParticipants(onReady={pending=it;exportLauncher.launch("Sinergi-HRD-Participants.csv")},onError={message=it})}){Icon(Icons.Rounded.Download,null);Text("Ekspor")}}}
            if(message.isNotBlank())item{Text(message,Modifier.padding(16.dp),color=MaterialTheme.colorScheme.primary)}
            if(rows.isEmpty())item{Text("Belum ada peserta. Tekan tombol + atau impor CSV.",Modifier.padding(20.dp))}
            items(rows,key={it.id}){person->ListItem(headlineContent={Text(person.name)},supportingContent={Text("${person.code} • ${person.position.ifBlank{"Posisi belum diisi"}} • ${person.batch}")},leadingContent={Icon(Icons.Rounded.AccountCircle,null)},trailingContent={if(canEdit)Row{IconButton(onClick={editing=person;show=true}){Icon(Icons.Rounded.Edit,null)};IconButton(onClick={vm.deleteParticipant(person)}){Icon(Icons.Rounded.Delete,null)}}});HorizontalDivider()}
        }
    }
    if(show) ParticipantDialog(editing,onDismiss={show=false}){name,pos,batch->vm.saveParticipant(editing,name,pos,batch);show=false}
}

@Composable private fun ParticipantDialog(existing:ParticipantEntity?,onDismiss:()->Unit,onSave:(String,String,String)->Unit){var name by remember(existing){mutableStateOf(existing?.name.orEmpty())};var pos by remember(existing){mutableStateOf(existing?.position.orEmpty())};var batch by remember(existing){mutableStateOf(existing?.batch.orEmpty())};AlertDialog(onDismissRequest=onDismiss,title={Text(if(existing==null)"Tambah Peserta" else "Edit Peserta")},text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){OutlinedTextField(name,{name=it},label={Text("Nama lengkap")});OutlinedTextField(pos,{pos=it},label={Text("Posisi")});OutlinedTextField(batch,{batch=it},label={Text("Batch")})}},confirmButton={Button(onClick={onSave(name,pos,batch)},enabled=name.isNotBlank()){Text("Simpan")}},dismissButton={TextButton(onClick=onDismiss){Text("Batal")}})}
