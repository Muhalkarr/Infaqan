package com.example.core.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.core.database.AmanahDatabase
import com.example.core.database.SettingsEntity
import com.example.core.debug.AppDebugLogger
import com.example.core.gold.GoldPriceManager
import com.example.core.gold.OnlineMarketRateSync
import com.example.core.sync.FamilyLedgerManager
import com.example.core.util.AmanahFormatters
import com.example.core.wallet.WalletCurrencyConfig
import java.util.concurrent.TimeUnit

/**
 * Worker latar belakang opsional harian untuk:
 * 1) Menyinkronkan harga emas XAU/IDR (saat perangkat terhubung ke jaringan)
 * 2) Menyinkronkan kurs valas dompet asing ke IDR (saat perangkat terhubung ke jaringan)
 * 3) Mengirim pengingat lokal bila ada antrean persetujuan pengeluaran Kas Keluarga yang tertunda
 */
class MarketAndApprovalSyncWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = loadConfig(appContext)
            if (!prefs.autoSyncGoldDaily && !prefs.autoSyncFxDaily && !prefs.notifyPendingApprovals) {
                return Result.success()
            }

            if (prefs.autoSyncGoldDaily) {
                val res = OnlineMarketRateSync.fetchLatestGoldPricePerGramIdr(appContext)
                res.onSuccess { price ->
                    GoldPriceManager.updateGoldPrice(appContext, price, source = "Sinkron Harian Otomatis")
                    AppDebugLogger.i("MarketSyncWorker", "Harga emas otomatis diperbarui: Rp ${AmanahFormatters.formatInteger(price)}/gr")
                }
            }

            if (prefs.autoSyncFxDaily) {
                runCatching {
                    val dao = AmanahDatabase.getDatabase(appContext).settingsDao()
                    val rawJson = dao.getSettingByKey("wallet_currency_rates_json")?.value
                    var currencyCfg = WalletCurrencyConfig.fromJson(rawJson)
                    val targetCodes = currencyCfg.ratesByWalletId.values
                        .map { it.currencyCode }
                        .filter { it != "IDR" }
                        .toSet()
                    if (targetCodes.isNotEmpty()) {
                        OnlineMarketRateSync.fetchLatestFxRatesToIdr(appContext, targetCodes).onSuccess { rates ->
                            currencyCfg.ratesByWalletId.forEach { (walletId, rate) ->
                                val updatedRate = rates[rate.currencyCode]
                                if (updatedRate != null && updatedRate > 0.0) {
                                    currencyCfg = currencyCfg.withWalletRate(walletId, rate.currencyCode, updatedRate)
                                }
                            }
                            dao.insertOrUpdate(SettingsEntity("wallet_currency_rates_json", currencyCfg.toJson()))
                            AppDebugLogger.i("MarketSyncWorker", "Kurs valas otomatis diperbarui (${rates.size} mata uang)")
                        }
                    }
                }
            }

            if (prefs.notifyPendingApprovals) {
                val cached = FamilyLedgerManager.readWidgetCache(appContext)
                if (cached.hasActiveFamily && cached.pendingApprovals > 0) {
                    postPendingApprovalNotification(appContext, cached.familyName, cached.pendingApprovals)
                }
            }

            Result.success()
        } catch (e: Exception) {
            AppDebugLogger.e("MarketSyncWorker", "Sinkronisasi harian gagal: ${e.message}", e)
            Result.retry()
        }
    }

    data class Config(
        val autoSyncGoldDaily: Boolean = false,
        val notifyPendingApprovals: Boolean = true,
        val autoSyncFxDaily: Boolean = false
    )

    companion object {
        private const val PREFS_NAME = "amanah_market_worker_prefs"
        private const val KEY_AUTO_GOLD = "auto_sync_gold_daily"
        private const val KEY_AUTO_FX = "auto_sync_fx_daily"
        private const val KEY_APPROVAL_ALERTS = "notify_pending_approvals"
        private const val WORK_NAME = "AmanahMarketAndApprovalDailySync"
        const val CHANNEL_ID = "amanah_family_market_sync_channel"
        private const val NOTIF_ID_APPROVAL = 4101

        fun loadConfig(context: Context): Config {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return Config(
                autoSyncGoldDaily = sp.getBoolean(KEY_AUTO_GOLD, false),
                notifyPendingApprovals = sp.getBoolean(KEY_APPROVAL_ALERTS, true),
                autoSyncFxDaily = sp.getBoolean(KEY_AUTO_FX, false)
            )
        }

        fun updateConfig(
            context: Context,
            autoSyncGoldDaily: Boolean = loadConfig(context).autoSyncGoldDaily,
            notifyPendingApprovals: Boolean = loadConfig(context).notifyPendingApprovals,
            autoSyncFxDaily: Boolean = loadConfig(context).autoSyncFxDaily
        ): Config {
            val appCtx = context.applicationContext
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_AUTO_GOLD, autoSyncGoldDaily)
                .putBoolean(KEY_APPROVAL_ALERTS, notifyPendingApprovals)
                .putBoolean(KEY_AUTO_FX, autoSyncFxDaily)
                .apply()
            val updated = Config(
                autoSyncGoldDaily = autoSyncGoldDaily,
                notifyPendingApprovals = notifyPendingApprovals,
                autoSyncFxDaily = autoSyncFxDaily
            )
            scheduleOrCancel(appCtx, updated)
            return updated
        }

        fun scheduleOrCancel(context: Context, config: Config = loadConfig(context)) {
            runCatching {
                val wm = WorkManager.getInstance(context.applicationContext)
                if (!config.autoSyncGoldDaily && !config.autoSyncFxDaily && !config.notifyPendingApprovals) {
                    wm.cancelUniqueWork(WORK_NAME)
                    return
                }
                val constraintsBuilder = Constraints.Builder().setRequiresBatteryNotLow(true)
                if (config.autoSyncGoldDaily || config.autoSyncFxDaily) {
                    constraintsBuilder.setRequiredNetworkType(NetworkType.CONNECTED)
                }
                val req = PeriodicWorkRequestBuilder<MarketAndApprovalSyncWorker>(24, TimeUnit.HOURS)
                    .setConstraints(constraintsBuilder.build())
                    .build()
                wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
            }
        }

        fun postPendingApprovalNotification(context: Context, familyName: String, pendingCount: Int) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Persetujuan Kas Keluarga & Sinkron Emas",
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                    nm.createNotificationChannel(channel)
                }
                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("widget_destination", "BACKUP_RESTORE")
                }
                val pi = PendingIntent.getActivity(
                    context,
                    NOTIF_ID_APPROVAL,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("$pendingCount Pengeluaran Menunggu Persetujuan")
                    .setContentText("Ketuk untuk meninjau antrean persetujuan pada ${familyName.ifBlank { "Kas Keluarga" }}.")
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build()
                nm.notify(NOTIF_ID_APPROVAL, notif)
            }
        }
    }
}
