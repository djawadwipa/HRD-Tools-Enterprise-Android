@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.domain.QuestionBank
import id.djawa.hrdtools.domain.Scoring
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable fun TypingTestScreen(vm:HrdViewModel,participantId:Long,onBack:()->Unit){
    var duration by rememberSaveable{mutableIntStateOf(60)};var remaining by rememberSaveable{mutableIntStateOf(duration)};var typed by rememberSaveable{mutableStateOf("")};var running by rememberSaveable{mutableStateOf(false)};var completed by rememberSaveable{mutableStateOf(false)};var saved by rememberSaveable{mutableStateOf(false)};var confirmExit by remember{mutableStateOf(false)}
    val reference=remember{QuestionBank.typingTexts.first()};val elapsed=(duration-remaining).coerceAtLeast(1);val live=Scoring.typing(reference,typed,elapsed)
    fun finish(){running=false;completed=true;if(!saved){val r=Scoring.typing(reference,typed,elapsed);vm.saveResult(participantId,"TYPING",r.netWpm,"${r.netWpm.roundToInt()} WPM","Gross ${r.grossWpm.roundToInt()} WPM • CPM ${r.cpm.roundToInt()} • Akurasi ${r.accuracy.roundToInt()}% • Error ${r.errors}");saved=true}}
    LaunchedEffect(running){if(running){while(remaining>0&&running){delay(1000);remaining--};if(remaining<=0&&running)finish()}}
    BackHandler(enabled=running){confirmExit=true}
    Scaffold(topBar={TopAppBar(title={Text("Typing Test")},navigationIcon={IconButton(onClick={if(running)confirmExit=true else onBack()}){Icon(Icons.Rounded.ArrowBack,null)}})}){pad->Column(Modifier.fillMaxSize().padding(pad).padding(18.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){if(!running&&!completed){Text("Pilih durasi",fontWeight=FontWeight.Bold);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(30,60,180,300).forEach{FilterChip(selected=duration==it,onClick={duration=it;remaining=it},label={Text(if(it<60)"$it dtk" else "${it/60} mnt")})}}};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){MetricCard("Waktu","$remaining dtk",Modifier.weight(1f));MetricCard("Net WPM",live.netWpm.roundToInt().toString(),Modifier.weight(1f));MetricCard("Akurasi","${live.accuracy.roundToInt()}%",Modifier.weight(1f))};Card(Modifier.fillMaxWidth()){Text(reference,Modifier.padding(18.dp),fontFamily=FontFamily.Monospace,style=MaterialTheme.typography.bodyLarge)};OutlinedTextField(value=typed,onValueChange={if(running&&it.length<=reference.length)typed=it},label={Text("Ketik teks di sini")},enabled=running,modifier=Modifier.fillMaxWidth().heightIn(min=170.dp),textStyle=LocalTextStyle.current.copy(fontFamily=FontFamily.Monospace));when{completed->{val r=Scoring.typing(reference,typed,elapsed);Card(Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp)){Text("Hasil",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold);Text("Net WPM: ${r.netWpm.roundToInt()}");Text("Gross WPM: ${r.grossWpm.roundToInt()}");Text("CPM: ${r.cpm.roundToInt()}");Text("Akurasi: ${r.accuracy.roundToInt()}%");Text("Kesalahan: ${r.errors}")}};Button(onClick=onBack,Modifier.fillMaxWidth()){Text("Simpan & Kembali")};OutlinedButton(onClick={typed="";remaining=duration;completed=false;saved=false},Modifier.fillMaxWidth()){Text("Ulangi")}};running->{OutlinedButton(onClick={finish()},Modifier.fillMaxWidth()){Text("Akhiri Tes")}};else->{Button(onClick={typed="";remaining=duration;running=true;completed=false;saved=false},Modifier.fillMaxWidth()){Text("Mulai Typing Test")}}};Text("Rumus: Gross WPM = karakter ÷ 5 ÷ menit. Net WPM mengurangi kesalahan per menit.",style=MaterialTheme.typography.bodySmall)}}
    if(confirmExit)AlertDialog(onDismissRequest={confirmExit=false},title={Text("Hentikan tes?")},text={Text("Hasil sementara tidak akan disimpan.")},confirmButton={TextButton(onClick=onBack){Text("Keluar")}},dismissButton={TextButton(onClick={confirmExit=false}){Text("Lanjutkan")}})
}
