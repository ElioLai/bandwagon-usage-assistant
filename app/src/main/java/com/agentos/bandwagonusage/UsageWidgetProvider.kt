package com.agentos.bandwagonusage

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class UsageWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ActionRefresh) refresh(context)
    }

    companion object {
        const val ActionRefresh = "com.agentos.bandwagonusage.REFRESH_WIDGET"

        fun refresh(context: Context) {
            val appContext = context.applicationContext
            updateWidgets(appContext, error = "刷新中...")
            Thread {
                val credentials = loadCredentials(appContext)
                if (!credentials.isComplete) {
                    updateWidgets(appContext, error = "请先在 App 设置 API")
                    return@Thread
                }
                runCatching { fetchUsage(credentials) }
                    .onSuccess {
                        updateWidgets(appContext, it)
                        maybeNotifyThreshold(appContext, it)
                    }
                    .onFailure {
                        updateWidgets(appContext, error = "更新失败")
                    }
            }.start()
        }
    }
}
