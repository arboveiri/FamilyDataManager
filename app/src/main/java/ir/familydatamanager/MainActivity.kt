package ir.familydatamanager

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ir.familydatamanager.data.DeviceQuota
import ir.familydatamanager.data.QuotaRepository
import ir.familydatamanager.network.HomeWifiReader
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = QuotaRepository(applicationContext)
        setContent {
            MaterialTheme {
                FamilyManagerScreen(repository, HomeWifiReader(applicationContext))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FamilyManagerScreen(repository: QuotaRepository, wifiReader: HomeWifiReader) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf(listOf<DeviceQuota>()) }
    var homeSsid by remember { mutableStateOf("") }
    var currentSsid by remember { mutableStateOf("برای بررسی شبکه، دکمه را بزنید") }
    var newName by remember { mutableStateOf("") }
    var newLimitMb by remember { mutableStateOf("500") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        currentSsid = if (results.values.all { it }) wifiReader.readSsid()
        else "مجوز لازم داده نشد؛ مجوز مکان و دستگاه‌های نزدیک را فعال کنید"
    }

    fun checkWifiAndRead() {
        val required = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) currentSsid = wifiReader.readSsid()
        else {
            currentSsid = "در حال درخواست مجوز..."
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    LaunchedEffect(Unit) { repository.devices.collect { devices = it } }

    Scaffold(topBar = { TopAppBar(title = { Text("Family Data Manager") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("نسخه اولیه – پنل محلی آزمایشی", style = MaterialTheme.typography.titleMedium)
                Text(
                    "این نسخه هنوز اینترنت را قطع نمی‌کند؛ فعلاً ساختار سهمیه و تشخیص وای‌فای را آماده می‌کند.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item {
                OutlinedTextField(
                    value = homeSsid, onValueChange = { homeSsid = it },
                    label = { Text("SSID وای‌فای منزل") }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = { scope.launch { repository.setHomeSsid(homeSsid.trim()) } },
                    enabled = homeSsid.isNotBlank()
                ) { Text("ذخیره SSID") }
                OutlinedButton(onClick = { checkWifiAndRead() }) { Text("بررسی وای‌فای فعلی") }
                Text("شبکه فعلی: $currentSsid")
            }
            item {
                HorizontalDivider()
                Text("افزودن دستگاه", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it },
                    label = { Text("نام عضو خانواده") }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newLimitMb, onValueChange = { newLimitMb = it.filter(Char::isDigit) },
                    label = { Text("سهمیه روزانه (MB)") }, modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val limit = newLimitMb.toLongOrNull() ?: 0L
                        if (newName.isNotBlank() && limit > 0) {
                            scope.launch {
                                repository.addDevice(DeviceQuota(
                                    id = java.util.UUID.randomUUID().toString(),
                                    name = newName.trim(),
                                    dailyLimitBytes = limit * 1024L * 1024L,
                                    usedBytes = 0L
                                ))
                                newName = ""
                            }
                        }
                    },
                    enabled = newName.isNotBlank() && (newLimitMb.toLongOrNull() ?: 0L) > 0
                ) { Text("افزودن") }
            }
            item { Text("دستگاه‌ها", style = MaterialTheme.typography.titleMedium) }
            items(devices, key = { it.id }) { device ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(device.name, style = MaterialTheme.typography.titleMedium)
                        Text("سهمیه: ${device.dailyLimitBytes / (1024L * 1024L)} MB")
                        Text("مصرف ثبت‌شده: ${device.usedBytes / (1024L * 1024L)} MB")
                        Text(if (device.usedBytes >= device.dailyLimitBytes) "سهمیه تمام شده" else "در محدوده سهمیه")
                        TextButton(onClick = {
                            scope.launch { repository.removeDevice(device.id) }
                        }) { Text("حذف از فهرست") }
                    }
                }
            }
        }
    }
}
