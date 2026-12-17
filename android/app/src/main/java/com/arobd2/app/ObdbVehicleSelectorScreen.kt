package com.arobd2.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arobd2.app.data.obdb.ObdbRepository

/**
 * OBDb v3.2.2 araç seçici — vehicles_index.json içindeki araçlarda anlık arama.
 * Açılışta sadece indeks okunur; araç JSON'u burada yüklenmez.
 */
@Composable
fun ObdbVehicleSelectorScreen(
    onBack: () -> Unit,
    onSelected: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(Prefs.obdbVehicleName) }

    LaunchedEffect(Unit) { ObdbRepository.ensureIndex(context) }

    val all = ObdbRepository.vehicles.toList()
    val q = query.trim()
    val filtered = remember(q, all) {
        if (q.isBlank()) all else all.filter {
            it.name.contains(q, true) || it.label.contains(q, true)
        }
    }

    Box(Modifier.fillMaxSize().background(CockpitColors.bg)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = CockpitColors.header)
                }
                Column(Modifier.weight(1f)) {
                    Text("OBDb Araç Seçimi", color = CockpitColors.txt,
                        fontSize = 16.sp, fontWeight = FontWeight.Black)
                    Text("${all.size} araç · anlık arama · seçim kalıcı kaydedilir",
                        color = CockpitColors.sub, fontSize = 10.sp)
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = CockpitColors.header) },
                placeholder = { Text("Marka veya model ara… (ör. Toyota, Tesla, BMW)", fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CockpitColors.header,
                    unfocusedBorderColor = CockpitColors.line,
                    focusedTextColor = CockpitColors.txt,
                    unfocusedTextColor = CockpitColors.txt,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))
            Text(
                "Seçili: ${selected.ifBlank { "—" }}",
                color = CockpitColors.green, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(6.dp))
            if (!ObdbRepository.indexLoaded.value) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = CockpitColors.header)
                        Spacer(Modifier.height(10.dp))
                        Text("Araç indeksi okunuyor…", color = CockpitColors.sub, fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(filtered, key = { it.name }) { vehicle ->
                        val isSelected = vehicle.name == selected
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) CockpitColors.header else CockpitColors.card,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                Prefs.setObdbVehicle(vehicle.name)
                                selected = vehicle.name
                                Toast.makeText(context, "${vehicle.label} seçildi", Toast.LENGTH_SHORT).show()
                                onSelected(vehicle.name)
                            },
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("🚘", fontSize = 16.sp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(vehicle.label, color = if (isSelected) Color.White else CockpitColors.txt,
                                        fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(vehicle.name, color = if (isSelected) Color(0xFFD9F5F8) else CockpitColors.sub,
                                        fontSize = 10.sp, maxLines = 1)
                                }
                                if (isSelected) Icon(Icons.Filled.Check, null, tint = Color.White)
                            }
                        }
                    }
                }
            }

            Text("Veri: OBDb · CC BY-SA 4.0 · obdb@clutch.engineering",
                color = CockpitColors.sub, fontSize = 9.sp,
                modifier = Modifier.padding(vertical = 4.dp))
        }
    }
}
