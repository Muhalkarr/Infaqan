package com.example.core.zakat

import androidx.compose.runtime.Immutable
import com.example.core.ibadah.IbadahGoal
import com.example.core.qardh.QardhRecord
import com.example.core.qardh.QardhStatus
import com.example.core.qardh.QardhType
import com.example.core.shariah.HaulCalculationMethod
import com.example.core.shariah.ShariahRulesConfig
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletType
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.round

enum class NisabReferenceStandard(val title: String, val subtitle: String) {
    GOLD_85G("Nisab Emas (85g)", "Standar BAZNAS / Jumhur setara 85 gram emas murni"),
    SILVER_595G("Nisab Perak (595g)", "Standar Mazhab Hanafi / maslahat mustahiq setara 595 gram perak"),
    LOWER_OF_GOLD_SILVER("Ambang Terendah (Emas / Perak)", "Otomatis memilih nilai ambang paling rendah demi kehati-hatian (ihtiyath)")
}

enum class ZakatWalletRole(val label: String) {
    ZAKAT_MANDATORY_RESERVE("Rekening Khusus Zakat Wajib"),
    ZAKATABLE_WEALTH("Harta Kena Zakat"),
    EXCLUDED_EARMARKED("Dikecualikan / Non-Zakat")
}

@Immutable
data class ZakatReserveAutoConfig(
    val primaryZakatWalletId: String = "",
    val zakatReserveWalletIds: Set<String> = emptySet(),
    val excludedWalletIds: Set<String> = emptySet(),
    val nisabStandard: NisabReferenceStandard = NisabReferenceStandard.GOLD_85G,
    val silverPricePerGram: Double = 18000.0,
    val includeIbadahGoalsInMaal: Boolean = true,
    val includePhysicalGoldInMaal: Boolean = true,
    val includePhysicalSilverInMaal: Boolean = true,
    val includeQardhReceivables: Boolean = true,
    val deductQardhDebts: Boolean = true,
    val includeAccruedProfesiInTarget: Boolean = false,
    val includeAccruedPerniagaanInTarget: Boolean = false,
    val includeFitrahInTarget: Boolean = false,
    val includeRikazInTarget: Boolean = false,
    val includeAgricultureInTarget: Boolean = false,
    val includeLivestockInTarget: Boolean = false,
    val includeMiningInTarget: Boolean = false,
    val includeMustaghallatInTarget: Boolean = false,
    val autoProvisionOnIncome: Boolean = false,
    val autoProvisionRate: Double = 0.025,
    val autoSyncOnLaunch: Boolean = true,
    val lastAutoProvisionMillis: Long = 0L
) {
    fun toJson(): String = try {
        configAdapter.toJson(this)
    } catch (_: Exception) {
        "{}"
    }

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        private val configAdapter = moshi.adapter(ZakatReserveAutoConfig::class.java)

        fun fromJson(jsonStr: String?): ZakatReserveAutoConfig {
            if (jsonStr.isNullOrBlank()) return ZakatReserveAutoConfig()
            return try {
                val parsed = configAdapter.fromJson(jsonStr) ?: ZakatReserveAutoConfig()
                parsed.copy(
                    silverPricePerGram = parsed.silverPricePerGram.coerceAtLeast(1000.0),
                    autoProvisionRate = parsed.autoProvisionRate.coerceIn(0.0, 0.25)
                )
            } catch (_: Exception) {
                ZakatReserveAutoConfig()
            }
        }
    }
}

@Immutable
data class ZakatWalletClassification(
    val wallet: WalletAccount,
    val balance: Double,
    val role: ZakatWalletRole,
    val isPrimaryZakatAccount: Boolean
)

@Immutable
data class ZakatMaalAutoSummary(
    val nisabGoldThreshold: Double,
    val nisabSilverThreshold: Double,
    val activeNisabThreshold: Double,
    val activeNisabLabel: String,
    val zakatableWalletsBalance: Double,
    val zakatReserveAccountBalance: Double,
    val excludedWalletsBalance: Double,
    val ibadahGoalsIncludedBalance: Double,
    val physicalGoldValue: Double,
    val physicalSilverValue: Double = 0.0,
    val qardhReceivablesBalance: Double,
    val shortTermDebtDeduction: Double,
    val grossZakatableWealth: Double,
    val netZakatableWealth: Double,
    val nisabProgressFraction: Float,
    val isNisabReached: Boolean,
    val shortageToNisab: Double,
    val haulTargetDays: Int,
    val haulElapsedDays: Int,
    val haulRemainingDays: Int,
    val isHaulFulfilled: Boolean,
    val applicableRatePercent: Double,
    val calculatedZakatMaalAnnual: Double,
    val additionalMandatoryZakat: Double,
    val commoditiesMandatoryZakat: Double = 0.0,
    val totalMandatoryZakatObligation: Double,
    val reserveCoverageRatio: Float,
    val reserveShortfallAmount: Double,
    val reserveSurplusAmount: Double,
    val recommendedMonthlyAutoSave: Double,
    val walletClassifications: List<ZakatWalletClassification>,
    val primaryZakatWallet: WalletAccount?
)

object ZakatMaalAccountEngine {

    private const val ONE_DAY_MILLIS = 86_400_000L

    fun isZakatReserveWallet(
        wallet: WalletAccount,
        config: ZakatReserveAutoConfig
    ): Boolean {
        return wallet.type == WalletType.ZAKAT_MANDATORY ||
            wallet.linkedAccountId == "acc_zakat_reserve" ||
            wallet.linkedAccountId.startsWith("acc_custom_zakat") ||
            wallet.id in config.zakatReserveWalletIds ||
            wallet.id == config.primaryZakatWalletId
    }

    fun evaluate(
        wallets: List<WalletAccount>,
        accountBalances: Map<String, Double>,
        ibadahGoals: List<IbadahGoal>,
        qardhRecords: List<QardhRecord>,
        zakatMaal: ZakatMaalCalculation,
        zakatProfesi: ZakatProfesiCalculation,
        zakatPerniagaan: ZakatPerniagaanCalculation,
        zakatFitrah: ZakatFitrahFamilyCalculation,
        zakatRikaz: ZakatRikazCalculation,
        goldPricePerGram: Double,
        shariahConfig: ShariahRulesConfig,
        haulStartDateMillis: Long?,
        config: ZakatReserveAutoConfig,
        commodities: ZakatCommoditiesState = ZakatCommoditiesState(),
        nowMillis: Long = System.currentTimeMillis()
    ): ZakatMaalAutoSummary {
        val effectiveGoldPrice = goldPricePerGram.coerceAtLeast(1000.0)
        val effectiveSilverPrice = config.silverPricePerGram
            .takeIf { it > 0.0 }
            ?: shariahConfig.defaultSilverPricePerGram.coerceAtLeast(1000.0)

        val nisabGoldThreshold = round(shariahConfig.goldNisabGram * effectiveGoldPrice)
        val nisabSilverThreshold = round(shariahConfig.silverNisabGram * effectiveSilverPrice)
        val (activeNisabThreshold, activeNisabLabel) = when (config.nisabStandard) {
            NisabReferenceStandard.GOLD_85G -> nisabGoldThreshold to "Nisab Emas (${shariahConfig.goldNisabGram.toInt()}g)"
            NisabReferenceStandard.SILVER_595G -> nisabSilverThreshold to "Nisab Perak (${shariahConfig.silverNisabGram.toInt()}g)"
            NisabReferenceStandard.LOWER_OF_GOLD_SILVER -> {
                if (nisabSilverThreshold <= nisabGoldThreshold) {
                    nisabSilverThreshold to "Ambang Terendah (Perak ${shariahConfig.silverNisabGram.toInt()}g)"
                } else {
                    nisabGoldThreshold to "Ambang Terendah (Emas ${shariahConfig.goldNisabGram.toInt()}g)"
                }
            }
        }

        val resolvedPrimaryId = config.primaryZakatWalletId
            .takeIf { id -> id.isNotBlank() && wallets.any { it.id == id } }
            ?: wallets.firstOrNull { isZakatReserveWallet(it, config) }?.id
            ?: ""

        var zakatableWalletsBalance = 0.0
        var zakatReserveAccountBalance = 0.0
        var excludedWalletsBalance = 0.0
        val countedLinkedAccounts = mutableSetOf<String>()

        val classifications = wallets.map { wallet ->
            val rawBalance = (accountBalances[wallet.linkedAccountId] ?: 0.0).coerceAtLeast(0.0)
            val isReserve = isZakatReserveWallet(wallet, config)
            val role = when {
                isReserve -> ZakatWalletRole.ZAKAT_MANDATORY_RESERVE
                wallet.id in config.excludedWalletIds -> ZakatWalletRole.EXCLUDED_EARMARKED
                else -> ZakatWalletRole.ZAKATABLE_WEALTH
            }

            if (countedLinkedAccounts.add(wallet.linkedAccountId)) {
                when (role) {
                    ZakatWalletRole.ZAKAT_MANDATORY_RESERVE -> zakatReserveAccountBalance += rawBalance
                    ZakatWalletRole.EXCLUDED_EARMARKED -> excludedWalletsBalance += rawBalance
                    ZakatWalletRole.ZAKATABLE_WEALTH -> zakatableWalletsBalance += rawBalance
                }
            }

            ZakatWalletClassification(
                wallet = wallet,
                balance = rawBalance,
                role = role,
                isPrimaryZakatAccount = wallet.id == resolvedPrimaryId && isReserve
            )
        }

        val primaryZakatWallet = classifications
            .firstOrNull { it.isPrimaryZakatAccount }?.wallet
            ?: classifications.firstOrNull { it.role == ZakatWalletRole.ZAKAT_MANDATORY_RESERVE }?.wallet

        val ibadahGoalsIncludedBalance = if (config.includeIbadahGoalsInMaal) {
            ibadahGoals.sumOf { it.currentAccumulated }.coerceAtLeast(0.0)
        } else {
            0.0
        }

        val physicalGoldValue = if (config.includePhysicalGoldInMaal) {
            round((zakatMaal.goldWeightGrams.coerceAtLeast(0.0)) * effectiveGoldPrice)
        } else {
            0.0
        }

        val physicalSilverValue = if (config.includePhysicalSilverInMaal) {
            commodities.physicalSilverValue(effectiveSilverPrice)
        } else {
            0.0
        }

        val qardhReceivablesBalance = if (config.includeQardhReceivables) {
            qardhRecords
                .filter {
                    it.type == QardhType.PIUTANG_SAYA &&
                        it.status != QardhStatus.LUNAS &&
                        it.status != QardhStatus.DIIKHLASKAN_SEDEKAH
                }
                .sumOf { it.remainingAmount }
                .coerceAtLeast(0.0)
        } else {
            0.0
        }

        val shortTermDebtDeduction = if (config.deductQardhDebts) {
            qardhRecords
                .filter {
                    it.type == QardhType.HUTANG_SAYA &&
                        it.status != QardhStatus.LUNAS &&
                        it.status != QardhStatus.DIIKHLASKAN_SEDEKAH
                }
                .sumOf { it.remainingAmount }
                .coerceAtLeast(0.0)
        } else {
            0.0
        }

        // Harta zakat wajib di Rekening Zakat Mandatory dikecualikan agar tidak kena zakat ganda.
        val grossZakatableWealth = (
            zakatableWalletsBalance +
                ibadahGoalsIncludedBalance +
                physicalGoldValue +
                physicalSilverValue +
                qardhReceivablesBalance
            ).coerceAtLeast(0.0)

        val netZakatableWealth = (grossZakatableWealth - shortTermDebtDeduction).coerceAtLeast(0.0)

        val nisabProgressFraction = if (activeNisabThreshold > 0.0) {
            (netZakatableWealth / activeNisabThreshold).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        val isNisabReached = activeNisabThreshold > 0.0 && netZakatableWealth >= activeNisabThreshold
        val shortageToNisab = (activeNisabThreshold - netZakatableWealth).coerceAtLeast(0.0)

        val isLunar = shariahConfig.haulCalculationMethod != HaulCalculationMethod.MASEHI
        val haulTargetDays = shariahConfig.haulCalculationMethod.days
        val effectiveHaulStart = zakatMaal.haulStartDateMillis.takeIf { it > 0L }
            ?: haulStartDateMillis?.takeIf { it > 0L }
            ?: 0L

        val haulElapsedDays = if (effectiveHaulStart > 0L && nowMillis >= effectiveHaulStart) {
            ((nowMillis - effectiveHaulStart) / ONE_DAY_MILLIS).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val haulRemainingDays = if (effectiveHaulStart > 0L) {
            (haulTargetDays - haulElapsedDays).coerceAtLeast(0)
        } else {
            haulTargetDays
        }
        val isHaulFulfilled = if (effectiveHaulStart > 0L) {
            haulRemainingDays == 0
        } else {
            zakatMaal.isHaulFulfilled
        }

        val applicableRatePercent = if (shariahConfig.zakatPercentage != 2.5) {
            shariahConfig.zakatPercentage
        } else if (isLunar) {
            2.5
        } else {
            2.577
        }
        val applicableRate = applicableRatePercent / 100.0

        val calculatedZakatMaalAnnual = if (isNisabReached && isHaulFulfilled) {
            round(netZakatableWealth * applicableRate)
        } else {
            0.0
        }

        var additionalMandatoryZakat = 0.0
        if (config.includeAccruedProfesiInTarget) {
            additionalMandatoryZakat += zakatProfesi.zakatAmount
        }
        if (config.includeAccruedPerniagaanInTarget) {
            additionalMandatoryZakat += zakatPerniagaan.zakatAmount
        }
        if (config.includeFitrahInTarget) {
            additionalMandatoryZakat += zakatFitrah.totalFitrahRupiah
        }
        if (config.includeRikazInTarget) {
            additionalMandatoryZakat += zakatRikaz.zakatAmount
        }

        var commoditiesMandatoryZakat = 0.0
        if (config.includeAgricultureInTarget) {
            commoditiesMandatoryZakat += commodities.agriculture.zakatRupiah
        }
        if (config.includeLivestockInTarget) {
            commoditiesMandatoryZakat += commodities.livestock.totalEstimatedZakatRupiah
        }
        if (config.includeMiningInTarget) {
            commoditiesMandatoryZakat += commodities.mining.zakatAmount(effectiveGoldPrice)
        }
        if (config.includeMustaghallatInTarget) {
            commoditiesMandatoryZakat += commodities.mustaghallat.zakatAmount(effectiveGoldPrice)
        }
        additionalMandatoryZakat += commoditiesMandatoryZakat

        val totalMandatoryZakatObligation = round(calculatedZakatMaalAnnual + additionalMandatoryZakat)
        val reserveCoverageRatio = if (totalMandatoryZakatObligation > 0.0) {
            (zakatReserveAccountBalance / totalMandatoryZakatObligation).toFloat().coerceIn(0f, 1f)
        } else if (zakatReserveAccountBalance > 0.0) {
            1f
        } else {
            0f
        }
        val reserveShortfallAmount = (totalMandatoryZakatObligation - zakatReserveAccountBalance).coerceAtLeast(0.0)
        val reserveSurplusAmount = (zakatReserveAccountBalance - totalMandatoryZakatObligation).coerceAtLeast(0.0)

        val estimatedMonthsRemaining = if (haulRemainingDays > 0) {
            min(12.0, ceil(haulRemainingDays / 30.0)).coerceAtLeast(1.0)
        } else {
            1.0
        }
        val targetForMonthlyPlan = if (calculatedZakatMaalAnnual > 0.0) {
            reserveShortfallAmount
        } else if (isNisabReached && !isHaulFulfilled) {
            val projectedZakatAtHaul = round(netZakatableWealth * applicableRate) + additionalMandatoryZakat
            (projectedZakatAtHaul - zakatReserveAccountBalance).coerceAtLeast(0.0)
        } else {
            reserveShortfallAmount
        }
        val recommendedMonthlyAutoSave = if (targetForMonthlyPlan > 0.0) {
            round(targetForMonthlyPlan / estimatedMonthsRemaining)
        } else {
            0.0
        }

        return ZakatMaalAutoSummary(
            nisabGoldThreshold = nisabGoldThreshold,
            nisabSilverThreshold = nisabSilverThreshold,
            activeNisabThreshold = activeNisabThreshold,
            activeNisabLabel = activeNisabLabel,
            zakatableWalletsBalance = zakatableWalletsBalance,
            zakatReserveAccountBalance = zakatReserveAccountBalance,
            excludedWalletsBalance = excludedWalletsBalance,
            ibadahGoalsIncludedBalance = ibadahGoalsIncludedBalance,
            physicalGoldValue = physicalGoldValue,
            physicalSilverValue = physicalSilverValue,
            qardhReceivablesBalance = qardhReceivablesBalance,
            shortTermDebtDeduction = shortTermDebtDeduction,
            grossZakatableWealth = grossZakatableWealth,
            netZakatableWealth = netZakatableWealth,
            nisabProgressFraction = nisabProgressFraction,
            isNisabReached = isNisabReached,
            shortageToNisab = shortageToNisab,
            haulTargetDays = haulTargetDays,
            haulElapsedDays = haulElapsedDays,
            haulRemainingDays = haulRemainingDays,
            isHaulFulfilled = isHaulFulfilled,
            applicableRatePercent = applicableRatePercent,
            calculatedZakatMaalAnnual = calculatedZakatMaalAnnual,
            additionalMandatoryZakat = additionalMandatoryZakat,
            commoditiesMandatoryZakat = commoditiesMandatoryZakat,
            totalMandatoryZakatObligation = totalMandatoryZakatObligation,
            reserveCoverageRatio = reserveCoverageRatio,
            reserveShortfallAmount = reserveShortfallAmount,
            reserveSurplusAmount = reserveSurplusAmount,
            recommendedMonthlyAutoSave = recommendedMonthlyAutoSave,
            walletClassifications = classifications,
            primaryZakatWallet = primaryZakatWallet
        )
    }

    fun calculateAutoIncomeReserveAmount(
        grossIncome: Double,
        config: ZakatReserveAutoConfig
    ): Double {
        if (!config.autoProvisionOnIncome || grossIncome <= 0.0 || config.autoProvisionRate <= 0.0) {
            return 0.0
        }
        return round(grossIncome * config.autoProvisionRate.coerceIn(0.0, 0.25))
    }
}
