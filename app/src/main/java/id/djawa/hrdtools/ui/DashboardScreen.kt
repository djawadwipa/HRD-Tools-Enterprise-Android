package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.djawa.hrdtools.HrdViewModel
import id.djawa.hrdtools.data.UserRole
import id.djawa.hrdtools.domain.AssessmentType
import java.text.SimpleDateFormat
import java.util.*

@Composable fun DashboardScreen(vm:HrdViewModel,onStart:()->Unit){
    val participants by vm.participants.collectAsStateWithLifecycle(); val results by vm.results.collectAsStateWithLifecycle(); val user by vm.currentUser.collectAsStateWithLifecycle(); val packages by vm.packages.collectAsStateWithLifecycle(); val company by vm.settings.companyName.collectAsStateWithLifecycle(initialValue = "Sinergi HRD Enterprise")
    val avg=if(results.isEmpty()) 0 else results.map{it.score}.average().toInt()
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=24.dp)){
        item{Box(Modifier.padding(horizontal=16.dp,vertical=8.dp)){BrandHeader(compact=true)}}
        item{Text(company,Modifier.padding(horizontal=20.dp),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold);Text("Selamat datang, ${user?.displayName ?: "Pengguna"} • ${user?.parsedRole?.label ?: "-"}",Modifier.padding(horizontal=20.dp),style=MaterialTheme.typography.bodyMedium)}
        item{Spacer(Modifier.height(12.dp));Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){MetricCard("Peserta",participants.size.toString(),Modifier.weight(1f));MetricCard("Tes",results.size.toString(),Modifier.weight(1f));MetricCard("Paket",packages.count{it.active}.toString(),Modifier.weight(1f))}}
        item{Spacer(Modifier.height(10.dp));Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){MetricCard("Skor rata-rata",avg.toString(),Modifier.weight(1f));MetricCard("Enterprise","Aktif",Modifier.weight(1f))}}
        item{Spacer(Modifier.height(18.dp));Card(Modifier.padding(horizontal=16.dp).fillMaxWidth()){Column(Modifier.padding(18.dp)){Text("Mulai Asesmen",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold);Text("Jalankan asesmen dengan timer persisten, proctoring, dan insight operasional secara offline.");Spacer(Modifier.height(12.dp));Button(onClick=onStart,enabled=user?.parsedRole != UserRole.CANDIDATE){Icon(Icons.Rounded.PlayArrow,null);Spacer(Modifier.width(8.dp));Text("Buka Asesmen")}}}}
        item{Text("Aktivitas terbaru",Modifier.padding(20.dp,22.dp,20.dp,8.dp),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)}
        if(results.isEmpty()) item{Text("Belum ada hasil. Tambahkan peserta atau aktifkan data demo.",Modifier.padding(horizontal=20.dp))}
        items(results.take(6)){r->val person=participants.firstOrNull{it.id==r.participantId};ListItem(headlineContent={Text("${AssessmentType.displayLabel(r.type, r.isLegacy)} • ${r.summary}")},supportingContent={Text("${person?.name?:"Peserta"} • ${SimpleDateFormat("dd MMM yyyy, HH:mm",Locale("id")).format(Date(r.completedAt))}")})}
    }
}
