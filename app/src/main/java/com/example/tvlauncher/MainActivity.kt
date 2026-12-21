package com.example.tvlauncher

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var grid: RecyclerView
    private var shown: List<ComponentName> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        grid = findViewById(R.id.apps)
        grid.layoutManager = GridLayoutManager(this, 5)
        findViewById<View>(R.id.settings).setOnClickListener {
            open(Intent(Settings.ACTION_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        // Перечитываем список: приложения могли установить или удалить
        thread {
            val apps = queryApps()
            runOnUiThread { show(apps) }
        }
    }

    // На домашнем экране кнопка «Назад» ничего не делает
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = Unit

    private fun queryApps(): List<AppEntry> {
        val pm = packageManager
        return listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
            .flatMap { category ->
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
            }
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val activity = info.activityInfo
                val banner = activity.loadBanner(pm) ?: activity.applicationInfo.loadBanner(pm)
                AppEntry(
                    label = info.loadLabel(pm).toString(),
                    component = ComponentName(activity.packageName, activity.name),
                    image = banner ?: info.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun show(apps: List<AppEntry>) {
        val components = apps.map { it.component }
        // Если ничего не изменилось, сохраняем текущий фокус
        if (components == shown) return
        shown = components
        grid.adapter = AppAdapter(apps) { app ->
            open(
                Intent(Intent.ACTION_MAIN)
                    .setComponent(app.component)
                    .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            )
        }
        grid.post { grid.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus() }
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Toast.makeText(this, R.string.launch_error, Toast.LENGTH_SHORT).show()
        }
    }
}
