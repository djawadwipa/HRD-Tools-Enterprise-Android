package id.djawa.hrdtools.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.djawa.hrdtools.R

@Composable
fun BrandHeader(modifier: Modifier = Modifier, compact: Boolean = false) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(if (MaterialTheme.colorScheme.background.luminance() < 0.5f) R.drawable.logo_horizontal_dark else R.drawable.logo_horizontal_light),
            contentDescription = "HRD Tools",
            modifier = Modifier.fillMaxWidth().height(if (compact) 70.dp else 110.dp),
            contentScale = ContentScale.Fit
        )
        if (!compact) {
            Text("Enterprise Talent Assessment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Developed by Djawa Dwipa", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun androidx.compose.ui.graphics.Color.luminance(): Float =
    (red * 0.2126f + green * 0.7152f + blue * 0.0722f)
