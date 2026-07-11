@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package id.djawa.hrdtools.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.djawa.hrdtools.BuildConfig
import id.djawa.hrdtools.R

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val developerName = stringResource(R.string.developer_name)
    val developerEmail = stringResource(R.string.developer_email)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tentang Aplikasi") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandHeader(compact = true)
            Text(
                "Sinergi HRD",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text("Pengembangan Potensi & Pemberdayaan Manusia")
            Spacer(Modifier.height(22.dp))

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "Developer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Nick Name: $developerName")
                    Text("Email: $developerEmail")
                    Text("Versi: ${BuildConfig.VERSION_NAME}")
                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val emailIntent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.parse("mailto:$developerEmail")
                            ).apply {
                                putExtra(
                                    Intent.EXTRA_SUBJECT,
                                    "Sinergi HRD – Pertanyaan dan Dukungan"
                                )
                            }
                            runCatching { context.startActivity(emailIntent) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Kirim Email")
                    }

                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(developerEmail))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Salin Alamat Email")
                    }

                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Sinergi HRD Enterprise — aplikasi asesmen dan insight operasional native Android oleh $developerName."
                                )
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Bagikan aplikasi")
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Bagikan Aplikasi")
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("Batasan Psikometrik", fontWeight = FontWeight.Bold)
                    Text(
                        "Empat instrumen Sinergi HRD merupakan instrumen pilot non-diagnostik. " +
                            "Hasil menggambarkan kecenderungan atau performa pada kondisi tes, bukan label permanen. " +
                            "Untuk keputusan berisiko tinggi, gabungkan dengan wawancara terstruktur, work sample, " +
                            "rekam kinerja, validasi psikometrik, dan tenaga profesional yang berwenang."
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("© 2026 $developerName", style = MaterialTheme.typography.bodySmall)
        }
    }
}
