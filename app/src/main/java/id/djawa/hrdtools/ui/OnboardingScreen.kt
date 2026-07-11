package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable fun OnboardingScreen(onComplete: suspend () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    val data=listOf(
        Triple(Icons.Rounded.People,"Selamat Datang di Sinergi HRD","Satu aplikasi untuk memetakan preferensi kerja, perilaku kerja, penalaran nonklinis, serta kecepatan dan akurasi kerja."),
        Triple(Icons.Rounded.Assessment,"Empat Asesmen","16 Tipe Preferensi Kerja, 4 Gaya Perilaku Kerja, Tes Penalaran Kognitif Nonklinis, serta Tes Kecepatan dan Akurasi Kerja."),
        Triple(Icons.Rounded.Security,"Privasi Data","Data asesmen disimpan lokal. Aplikasi tidak membaca kontak, SMS, atau mengunggah data secara diam-diam."),
        Triple(Icons.Rounded.Gavel,"Penggunaan Bertanggung Jawab","Hasil bersifat indikatif dan bukan diagnosis psikologis. Jangan gunakan sebagai satu-satunya dasar keputusan ketenagakerjaan.")
    )
    val item=data[page]
    Surface(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize().padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceBetween) {
        Spacer(Modifier.height(12.dp))
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Icon(item.first,null,Modifier.size(92.dp),tint=MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(28.dp)); Text(item.second,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
            Spacer(Modifier.height(16.dp)); Text(item.third,style=MaterialTheme.typography.bodyLarge,textAlign=TextAlign.Center)
            if(page==3){ Spacer(Modifier.height(20.dp)); Row(verticalAlignment=Alignment.CenterVertically){ Checkbox(agreed,{agreed=it}); Text("Saya memahami dan menyetujui disclaimer asesmen.") } }
        }
        Column(Modifier.fillMaxWidth()) {
            LinearProgressIndicator(progress={ (page+1)/4f },modifier=Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp)); Button(onClick={ if(page<3) page++ else scope.launch{onComplete()} },enabled=page<3||agreed,modifier=Modifier.fillMaxWidth()) { Text(if(page<3) "Lanjut" else "Mulai Menggunakan") }
            if(page>0) TextButton(onClick={page--},modifier=Modifier.fillMaxWidth()){Text("Kembali")}
        }
    } }
}
