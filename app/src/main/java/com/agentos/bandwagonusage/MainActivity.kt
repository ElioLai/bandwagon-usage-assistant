package com.agentos.bandwagonusage

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            BandwagonUsageApp()
        }
    }
}

private val AppBackground = Color(0xFFF4F3F1)
private val AppSurface = Color(0xFFFBFAF8)
private val AppTopBar = Color(0xFF2B211B)
private val AppPrimary = Color(0xFF6F4A35)
private val AppPrimaryDark = Color(0xFF2B211B)
private val AppAccent = Color(0xFFFFC400)
private val AppWarning = Color(0xFFD7832F)
private val AppDanger = Color(0xFFC8524A)
private val AppMutedText = Color(0xFF8A8179)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BandwagonUsageApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var credentials by remember { mutableStateOf(loadCredentials(context)) }
    var draftVeid by remember { mutableStateOf(credentials.veid) }
    var draftApiKey by remember { mutableStateOf(credentials.apiKey) }
    var usage by remember { mutableStateOf<UsageInfo?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(!credentials.isComplete) }

    fun refresh() {
        if (!credentials.isComplete) {
            showSettings = true
            error = "请先填写 VEID 和 API Key"
            return
        }
        loading = true
        error = null
        scope.launch {
            runCatching { fetchUsageAsync(credentials) }
                .onSuccess {
                    usage = it
                    maybeNotifyThreshold(context, it)
                    updateWidgets(context, it)
                }
                .onFailure { error = it.message ?: "更新失败" }
            loading = false
        }
    }

    LaunchedEffect(credentials) {
        if (credentials.isComplete && usage == null) refresh()
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = AppBackground
        ) {
            Scaffold(
                containerColor = AppBackground,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        "Bandwagon",
                                        color = AppAccent,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 22.sp
                                    )
                                    Text(
                                        "HOST",
                                        color = Color(0xFFE8E5E1),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp
                                    )
                                }
                                Text(
                                    "KiwiVM 流量",
                                    color = Color(0xFFE8E0D8),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        },
                        actions = {
                            TextButton(onClick = { showSettings = !showSettings }) {
                                Text(if (showSettings) "收起" else "设置", color = AppAccent)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = AppTopBar)
                    )
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showSettings) {
                        SettingsCard(
                            veid = draftVeid,
                            apiKey = draftApiKey,
                            onVeidChange = { draftVeid = it.trim() },
                            onApiKeyChange = { draftApiKey = it.trim() },
                            onSave = {
                                credentials = Credentials(draftVeid, draftApiKey)
                                saveCredentials(context, credentials)
                                showSettings = false
                                usage = null
                                refresh()
                            }
                        )
                    }

                    UsageCard(usage = usage, loading = loading, error = error)

                    ServiceStatusCard(usage = usage)

                    Button(
                        onClick = { refresh() },
                        enabled = !loading,
                        modifier = Modifier
                            .fillMaxWidth(0.52f)
                            .align(Alignment.CenterHorizontally),
                        colors = ButtonDefaults.buttonColors(containerColor = AppPrimary)
                    ) {
                        Text(if (loading) "刷新中" else "刷新")
                    }

                    TipCard()
                }
            }
        }
    }
}

private suspend fun fetchUsageAsync(credentials: Credentials): UsageInfo =
    withContext(Dispatchers.IO) { fetchUsage(credentials) }

@Composable
private fun SettingsCard(
    veid: String,
    apiKey: String,
    onVeidChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("API 设置", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = veid,
                onValueChange = onVeidChange,
                label = { Text("KiwiVM VEID") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = onApiKeyChange,
                label = { Text("API Key") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = onSave,
                enabled = veid.isNotBlank() && apiKey.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppPrimary)
            ) {
                Text("保存并刷新")
            }
        }
    }
}

@Composable
private fun UsageCard(
    usage: UsageInfo?,
    loading: Boolean,
    error: String?
) {
    val percent = usage?.percent ?: 0.0
    val progressColor = when {
        percent >= 90 -> AppDanger
        percent >= 75 -> AppWarning
        else -> AppAccent
    }
    val usageText = if (usage == null) "-- / --GB" else "${usage.usedGb.fmt()} / ${usage.totalGb.fmtGbLimit()}"
    val usageTextSize = when {
        usageText.length >= 22 -> 18.sp
        usageText.length >= 19 -> 20.sp
        else -> 24.sp
    }

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text("本月用量", style = MaterialTheme.typography.labelLarge, color = AppMutedText)
                    Text(
                        usageText,
                        fontSize = usageTextSize,
                        fontWeight = FontWeight.Bold,
                        color = AppPrimaryDark,
                        maxLines = 2
                    )
                }
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = AppAccent)
                } else {
                    UsageRing(percent = percent, color = progressColor)
                }
            }

            LinearProgressIndicator(
                progress = { (percent / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = progressColor,
                trackColor = Color(0xFFE6E0DA),
                strokeCap = StrokeCap.Round
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Metric("剩余", usage?.let { it.leftGb.fmtGb() } ?: "--")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Metric("已用", usage?.let { "${it.percent.fmt()}%" } ?: "--")
                    Metric("重置", usage?.resetDate ?: "--")
                }
            }

            Text(
                when {
                    error != null -> "错误：$error"
                    usage != null -> "最后更新：${usage.updatedAt}"
                    else -> "填写 API 后点击刷新。"
                },
                color = if (error != null) AppDanger else Color(0xFF6F7B75),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ServiceStatusCard(usage: UsageInfo?) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("服务状态", fontWeight = FontWeight.Bold, color = AppPrimaryDark)
                StatusPill(usage?.status ?: "--")
            }
            StatusRow("IP", usage?.ip ?: "--", "SSH", usage?.sshPort ?: "--")
            StatusRow("系统", usage?.os ?: "--", "磁盘", usage?.disk ?: "--")
            StatusRow("RAM", usage?.ram ?: "--", "Swap", usage?.swap ?: "--")
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val running = status == "运行中"
    Box(
        modifier = Modifier
            .background(
                if (running) Color(0xFFFFF1BF) else Color(0xFFE9E4DE),
                RoundedCornerShape(99.dp)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            status,
            color = if (running) Color(0xFF6F4A00) else Color(0xFF5F534A),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StatusRow(label1: String, value1: String, label2: String, value2: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StatusMetric(label1, value1, Modifier.weight(1f))
        StatusMetric(label2, value2, Modifier.weight(1f))
    }
}

@Composable
private fun StatusMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AppMutedText)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            color = AppPrimaryDark,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun UsageRing(percent: Double, color: Color) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(58.dp)) {
        Canvas(modifier = Modifier.size(58.dp)) {
            val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = Color(0xFFE6E0DA),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()),
                style = stroke
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = (percent / 100.0 * 360.0).toFloat().coerceIn(0f, 360f),
                useCenter = false,
                topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()),
                style = stroke
            )
        }
        Text("${percent.fmt0()}%", fontWeight = FontWeight.Bold, color = AppPrimaryDark, fontSize = 13.sp)
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AppMutedText)
        Spacer(Modifier.height(2.dp))
        Text(value, fontWeight = FontWeight.Bold, color = AppPrimaryDark, fontSize = 15.sp)
    }
}

@Composable
private fun TipCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFE9E4DE), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            "只读查询接口；API Key 仅保存在本机。",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF5F534A)
        )
    }
}
