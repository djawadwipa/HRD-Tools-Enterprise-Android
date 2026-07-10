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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 12.dp else 20.dp, vertical = if (compact) 8.dp else 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(
                if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                    R.drawable.logo_horizontal_dark
                } else {
                    R.drawable.logo_horizontal_light
                }
            ),
            contentDescription = "Logo Sinergi HRD",
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 76.dp else 128.dp),
            contentScale = ContentScale.Fit
        )
        if (!compact) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Enterprise Talent & Operational Insight",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Developed by Djawa Dwipa",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun androidx.compose.ui.graphics.Color.luminance(): Float =
    red * 0.2126f + green * 0.7152f + blue * 0.0722f
