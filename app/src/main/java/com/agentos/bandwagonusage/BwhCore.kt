package com.agentos.bandwagonusage

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

internal const val ApiUrl = "https://api.64clouds.com/v1/getLiveServiceInfo"
internal const val PrefName = "bandwagon_usage"
internal const val KeyVeid = "veid"
internal const val KeyApiKey = "api_key"

private const val ChannelId = "bandwagon_usage_alerts"
private const val KeyLastAlertLevel = "last_alert_level"
private const val KeyLastAlertReset = "last_alert_reset"

data class UsageInfo(
    val usedGb: Double,
    val totalGb: Double,
    val leftGb: Double,
    val percent: Double,
    val resetDate: String,
    val updatedAt: String,
    val status: String,
    val sshPort: String,
    val os: String,
    val ip: String,
    val ram: String,
    val swap: String,
    val disk: String
)

data class Credentials(
    val veid: String,
    val apiKey: String
) {
    val isComplete: Boolean = veid.isNotBlank() && apiKey.isNotBlank()
}

internal fun loadCredentials(context: Context): Credentials {
    val prefs = context.getSharedPreferences(PrefName, Context.MODE_PRIVATE)
    return Credentials(
        veid = prefs.getString(KeyVeid, "").orEmpty(),
        apiKey = prefs.getString(KeyApiKey, "").orEmpty()
    )
}

internal fun saveCredentials(context: Context, credentials: Credentials) {
    context.getSharedPreferences(PrefName, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyVeid, credentials.veid)
        .putString(KeyApiKey, credentials.apiKey)
        .apply()
}

internal fun fetchUsage(credentials: Credentials): UsageInfo {
    val body = "veid=${credentials.veid.urlEncode()}&api_key=${credentials.apiKey.urlEncode()}"
    val connection = (URL(ApiUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 10000
        readTimeout = 20000
        doOutput = true
        setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
    }

    try {
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val response = if (status in 200..299) {
            connection.inputStream.bufferedReader().use { it.readText() }
        } else {
            connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        }
        if (status !in 200..299) error("HTTP $status $response")

        val json = JSONObject(response)
        val apiError = json.optInt("error", 0)
        if (apiError != 0) error(json.optString("message", "API error $apiError"))

        val multiplier = json.optDouble("monthly_data_multiplier", 1.0)
        val used = json.optDouble("data_counter", 0.0) * multiplier / 1024.0 / 1024.0 / 1024.0
        val total = json.optDouble("plan_monthly_data", 0.0) * multiplier / 1024.0 / 1024.0 / 1024.0
        val left = max(total - used, 0.0)
        val percent = if (total > 0.0) used / total * 100.0 else 0.0
        val resetDate = json.optLong("data_next_reset", 0L).formatDate()

        return UsageInfo(
            usedGb = used,
            totalGb = total,
            leftGb = left,
            percent = percent,
            resetDate = resetDate,
            updatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date()),
            status = json.optStatus(),
            sshPort = json.optAny("ssh_port", "sshPort"),
            os = json.optAny("os", "operating_system", "template", "installed_os"),
            ip = json.optIp(),
            ram = formatMemory(
                availableKb = json.optDoubleOrNull("mem_available_kb"),
                totalKb = json.optDoubleOrNull("plan_ram")?.div(1024.0)
            ),
            swap = formatMemory(
                availableKb = json.optDoubleOrNull("swap_available_kb"),
                totalKb = json.optDoubleOrNull("swap_total_kb")
                    ?: json.optDoubleOrNull("plan_swap")?.div(1024.0)
            ),
            disk = formatDisk(
                usedBytes = json.optDoubleOrNull("ve_used_disk_space_b"),
                quotaGb = json.optDoubleOrNull("ve_disk_quota_gb")
                    ?: json.optDoubleOrNull("plan_disk")?.div(1024.0 * 1024.0 * 1024.0)
            )
        )
    } finally {
        connection.disconnect()
    }
}

internal fun maybeNotifyThreshold(context: Context, usage: UsageInfo) {
    val level = when {
        usage.percent >= 80.0 -> 80
        usage.percent >= 50.0 -> 50
        else -> 0
    }
    val prefs = context.getSharedPreferences(PrefName, Context.MODE_PRIVATE)
    if (level == 0) {
        prefs.edit().putInt(KeyLastAlertLevel, 0).putString(KeyLastAlertReset, usage.resetDate).apply()
        return
    }

    val lastLevel = prefs.getInt(KeyLastAlertLevel, 0)
    val lastReset = prefs.getString(KeyLastAlertReset, "")
    if (lastReset == usage.resetDate && lastLevel >= level) return

    if (Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }

    val manager = context.getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= 26) {
        manager.createNotificationChannel(
            NotificationChannel(ChannelId, "搬瓦工流量提醒", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    val intent = Intent(context, MainActivity::class.java)
    val pendingIntent = PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val text = "已用 ${usage.percent.fmt()}%，剩余 ${usage.leftGb.fmtGb()}，重置 ${usage.resetDate}"
    val notification = NotificationCompat.Builder(context, ChannelId)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("搬瓦工流量超过 $level%")
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .build()
    manager.notify(level, notification)

    prefs.edit()
        .putInt(KeyLastAlertLevel, level)
        .putString(KeyLastAlertReset, usage.resetDate)
        .apply()
}

internal fun updateWidgets(context: Context, usage: UsageInfo? = null, error: String? = null) {
    val manager = AppWidgetManager.getInstance(context)
    val ids = manager.getAppWidgetIds(ComponentName(context, UsageWidgetProvider::class.java))
    if (ids.isEmpty()) return

    ids.forEach { id ->
        val views = RemoteViews(context.packageName, R.layout.bwh_usage_widget)
        if (usage != null) {
            views.setTextViewText(R.id.widget_usage, "${usage.usedGb.fmt()} / ${usage.totalGb.fmtGbLimit()}")
            views.setTextViewText(R.id.widget_left, "剩余 ${usage.leftGb.fmtGb()} · ${usage.percent.fmt()}%")
            views.setTextViewText(R.id.widget_reset, "重置 ${usage.resetDate}")
        } else {
            views.setTextViewText(R.id.widget_usage, "-- / -- GB")
            views.setTextViewText(R.id.widget_left, error ?: "点击刷新")
            views.setTextViewText(R.id.widget_reset, "重置 --")
        }
        val intent = Intent(context, UsageWidgetProvider::class.java).apply {
            action = UsageWidgetProvider.ActionRefresh
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        manager.updateAppWidget(id, views)
    }
}

private fun JSONObject.optStatus(): String {
    val raw = optAny("ve_status", "status", "state")
    return when (raw.lowercase(Locale.US)) {
        "running", "online", "active" -> "运行中"
        "stopped", "offline" -> "已停止"
        "" -> "--"
        else -> raw
    }
}

private fun JSONObject.optIp(): String {
    val direct = optAny("ip", "ip_address", "main_ip")
    if (direct.isNotBlank() && direct != "--") return direct
    val addresses = opt("ip_addresses")
    if (addresses is JSONArray && addresses.length() > 0) return addresses.optString(0, "--")
    if (addresses is String && addresses.isNotBlank()) return addresses
    return "--"
}

private fun JSONObject.optAny(vararg keys: String): String {
    keys.forEach { key ->
        if (has(key) && !isNull(key)) {
            val value = opt(key)
            if (value is JSONArray && value.length() > 0) return value.optString(0, "--")
            val text = value?.toString().orEmpty().trim()
            if (text.isNotBlank() && text != "null") return text
        }
    }
    return "--"
}

private fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    return runCatching { optDouble(key) }.getOrNull()?.takeIf { !it.isNaN() }
}

private fun formatMemory(availableKb: Double?, totalKb: Double?): String {
    if (availableKb == null || totalKb == null || totalKb <= 0.0) return "--"
    val totalMb = totalKb / 1024.0
    val usedMb = max(totalKb - availableKb, 0.0) / 1024.0
    return "${usedMb.fmt()} / ${totalMb.fmt()} MB"
}

private fun formatDisk(usedBytes: Double?, quotaGb: Double?): String {
    if (usedBytes == null || quotaGb == null || quotaGb <= 0.0) return "--"
    return "${(usedBytes / 1024.0 / 1024.0 / 1024.0).fmtGb()} / ${quotaGb.fmtGbLimit()}"
}

internal fun String.urlEncode(): String = URLEncoder.encode(this, "UTF-8")

internal fun Long.formatDate(): String {
    if (this <= 0L) return "未知"
    return SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(this * 1000L))
}

internal fun Double.fmt(): String = String.format(Locale.US, "%.2f", this)

internal fun Double.fmt0(): String = String.format(Locale.US, "%.0f", this)

internal fun Double.fmtGb(): String = "${fmt()}GB"

internal fun Double.fmtGbLimit(): String {
    val rounded = kotlin.math.round(this)
    if (abs(this - rounded) < 0.005) return String.format(Locale.US, "%.0fGB", rounded)
    return "${fmt().trimEnd('0').trimEnd('.')}GB"
}
