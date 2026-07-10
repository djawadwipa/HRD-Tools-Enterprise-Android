package id.djawa.hrdtools.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable fun ScreenHeader(title:String,subtitle:String?=null){ Column(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=16.dp)){ Text(title,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold); if(subtitle!=null) Text(subtitle,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant) } }
@Composable fun MetricCard(label:String,value:String,modifier:Modifier=Modifier){ Card(modifier,shape=RoundedCornerShape(18.dp)){ Column(Modifier.padding(16.dp)){Text(label,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.height(6.dp));Text(value,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)} } }
@Composable fun ScoreBars(values:Map<String,Int>){ Column(verticalArrangement=Arrangement.spacedBy(10.dp)){ values.forEach{(k,v)->Column{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(k,fontWeight=FontWeight.SemiBold);Text("$v%")};LinearProgressIndicator(progress={v/100f},modifier=Modifier.fillMaxWidth())}} } }
