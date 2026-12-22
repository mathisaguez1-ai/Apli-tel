package com.phoneusage.tracker

import android.app.Activity
import android.app.AppOpsManager
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private lateinit var usageRepository: UsageRepository
    private lateinit var usageRange: TextView
    private lateinit var periodSelector: RadioGroup
    private lateinit var period24Button: RadioButton
    private lateinit var period30Button: RadioButton
    private lateinit var permissionCard: LinearLayout
    private lateinit var permissionButton: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var errorText: TextView
    private lateinit var totalText: TextView
    private lateinit var emptyText: TextView
    private lateinit var usageContainer: LinearLayout
    private lateinit var refreshButton: Button

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var selectedPeriod = UsagePeriod.LAST_24_HOURS
    private var loading = false
    private var destroyed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        usageRepository = UsageRepository(this)
        usageRange = findViewById(R.id.usageRange)
        periodSelector = findViewById(R.id.periodSelector)
        period24Button = findViewById(R.id.period24Button)
        period30Button = findViewById(R.id.period30Button)
        permissionCard = findViewById(R.id.permissionCard)
        permissionButton = findViewById(R.id.permissionButton)
        progressBar = findViewById(R.id.progressBar)
        errorText = findViewById(R.id.errorText)
        totalText = findViewById(R.id.totalText)
        emptyText = findViewById(R.id.emptyText)
        usageContainer = findViewById(R.id.usageContainer)
        refreshButton = findViewById(R.id.refreshButton)

        selectedPeriod = if (savedInstanceState?.getInt(STATE_PERIOD_DAYS) == UsagePeriod.LAST_30_DAYS.days) {
            UsagePeriod.LAST_30_DAYS
        } else {
            UsagePeriod.LAST_24_HOURS
        }
        periodSelector.check(
            if (selectedPeriod == UsagePeriod.LAST_30_DAYS) {
                R.id.period30Button
            } else {
                R.id.period24Button
            }
        )
        periodSelector.setOnCheckedChangeListener { _, checkedId ->
            val period = if (checkedId == R.id.period30Button) {
                UsagePeriod.LAST_30_DAYS
            } else {
                UsagePeriod.LAST_24_HOURS
            }
            if (period != selectedPeriod) {
                selectedPeriod = period
                loadUsage()
            }
        }

        refreshButton.setOnClickListener { loadUsage() }
        permissionButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasUsagePermission()) {
            loadUsage()
        } else {
            showPermissionRequired()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_PERIOD_DAYS, selectedPeriod.days)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        destroyed = true
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun loadUsage() {
        if (loading) return
        if (!hasUsagePermission()) {
            showPermissionRequired()
            return
        }

        loading = true
        setPeriodSelectorEnabled(false)
        progressBar.visibility = View.VISIBLE
        errorText.visibility = View.GONE
        emptyText.visibility = View.GONE
        permissionCard.visibility = View.GONE
        refreshButton.isEnabled = false

        val period = selectedPeriod
        val endTime = System.currentTimeMillis()
        val startTime = period.startTime(endTime)
        val historyStart = startTime - TimeUnit.DAYS.toMillis(1)

        executor.execute {
            try {
                val events = usageRepository.queryEvents(historyStart, endTime)
                val totals = UsageCalculator.calculate(events, startTime, endTime)
                val items = totals.map { (packageName, durationMillis) ->
                    AppUsageItem(
                        label = usageRepository.getAppLabel(packageName),
                        packageName = packageName,
                        durationMillis = durationMillis,
                        icon = usageRepository.getAppIcon(packageName)
                    )
                }.filter { it.durationMillis > 0 }
                    .sortedByDescending { it.durationMillis }

                mainHandler.post { showUsage(items, startTime, endTime) }
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to read usage statistics", exception)
                mainHandler.post { showError() }
            }
        }
    }

    private fun showUsage(items: List<AppUsageItem>, startTime: Long, endTime: Long) {
        if (destroyed) return
        loading = false
        setPeriodSelectorEnabled(true)
        progressBar.visibility = View.GONE
        refreshButton.isEnabled = true
        permissionCard.visibility = View.GONE
        usageRange.text = getString(
            R.string.usage_range,
            formatDate(startTime),
            formatDate(endTime)
        )
        usageContainer.removeAllViews()

        if (items.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            totalText.text = ""
            return
        }

        emptyText.visibility = View.GONE
        val inflater = LayoutInflater.from(this)
        items.forEach { item ->
            val row = inflater.inflate(R.layout.item_usage, usageContainer, false)
            val appIcon = row.findViewById<ImageView>(R.id.appIcon)
            if (item.icon == null) {
                appIcon.setImageResource(R.drawable.ic_launcher_legacy)
            } else {
                appIcon.setImageDrawable(item.icon)
            }
            row.findViewById<TextView>(R.id.appLabel).text = item.label
            row.findViewById<TextView>(R.id.packageName).text = item.packageName
            row.findViewById<TextView>(R.id.duration).text =
                DurationFormatter.format(item.durationMillis)
            usageContainer.addView(row)
        }
        totalText.text = getString(
            R.string.total_usage,
            DurationFormatter.format(items.sumOf { it.durationMillis })
        )
    }

    private fun showPermissionRequired() {
        if (destroyed) return
        loading = false
        setPeriodSelectorEnabled(true)
        progressBar.visibility = View.GONE
        refreshButton.isEnabled = true
        permissionCard.visibility = View.VISIBLE
        errorText.visibility = View.GONE
        emptyText.visibility = View.GONE
        usageRange.setText(
            if (selectedPeriod == UsagePeriod.LAST_30_DAYS) {
                R.string.last_30_days
            } else {
                R.string.last_24_hours
            }
        )
        totalText.text = ""
        usageContainer.removeAllViews()
    }

    private fun showError() {
        if (destroyed) return
        loading = false
        setPeriodSelectorEnabled(true)
        progressBar.visibility = View.GONE
        refreshButton.isEnabled = true
        errorText.visibility = View.VISIBLE
        emptyText.visibility = View.GONE
        totalText.text = ""
        usageContainer.removeAllViews()
    }

    private fun setPeriodSelectorEnabled(enabled: Boolean) {
        period24Button.isEnabled = enabled
        period30Button.isEnabled = enabled
    }

    private fun hasUsagePermission(): Boolean {
        val appOps = getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun formatDate(timestamp: Long): String {
        return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    private data class AppUsageItem(
        val label: String,
        val packageName: String,
        val durationMillis: Long,
        val icon: Drawable?
    )

    private companion object {
        const val TAG = "MainActivity"
        const val STATE_PERIOD_DAYS = "selected_period_days"
    }
}
