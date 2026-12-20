package com.example.core.infaq

import androidx.compose.runtime.Immutable
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriDate
import com.example.core.rezeki.RezekiNonTunaiRecord
import java.util.Date
import kotlin.math.abs
import kotlin.math.round

enum class VaultContributorSource(val label: String) {
    INCOME_ALLOCATION("Pemasukan"),
    EXPENSE_ROUND_UP("Round-Up"),
    NON_CASH_REZEKI("Rezeki Non-Tunai")
}

@Immutable
data class VaultContributorItem(
    val entryId: String,
    val date: Date,
    val hijriLabel: String,
    val description: String,
    val sourceType: VaultContributorSource,
    val accountName: String,
    val baseAmount: Double,
    val infaqAmount: Double,
    val effectiveRatePercent: Double
)

/**
 * Analisa komprehensif Spiritual Liquidity Index (SLI), Rasio Infaq terhadap Pendapatan,
 * rincian asal nominal infaq (hingga level per-transaksi), saldo bawaan periode kustom,
 * dan audit kewajiban infaq berdasarkan aturan aktif.
 */
@Immutable
data class InfaqSliComprehensiveAnalysis(
    // Basis Arus Kas
    val totalIncomeKasab: Double = 0.0,
    val totalIncomeNonKasab: Double = 0.0,
    val totalAllIncome: Double = 0.0,
    val totalConsumptionExpense: Double = 0.0,

    // Rincian Sumber Pembentuk Nominal Infaq (Vault & Non-Vault)
    val infaqFromIncomeAllocation: Double = 0.0,
    val infaqFromExpenseRoundUp: Double = 0.0,
    val infaqFromNonCashRezekiVault: Double = 0.0,
    val totalAllocatedToVault: Double = 0.0, // = totalPurifiedInfaq
    val vaultDisbursedAmount: Double = 0.0,
    val vaultRemainingPayable: Double = 0.0,

    // Konteks Periode Kustom & Saldo Bawaan (Carry-Over)
    val isCustomPeriodScoped: Boolean = false,
    val carryOverVaultBalance: Double = 0.0,
    val periodNetVaultChange: Double = 0.0,

    // Daftar Rincian Per-Transaksi Penyumbang Vault
    val vaultContributors: List<VaultContributorItem> = emptyList(),

    // Kanal Kedermawanan Langsung (Di luar aliran masuk Vault)
    val directSedekahSubuhAmount: Double = 0.0,
    val directExtraAndRezekiInfaqAmount: Double = 0.0,
    val zakatDisbursedAmount: Double = 0.0,
    val totalInfaqAllChannels: Double = 0.0,

    // 4 Rasio Persentase Transparan (Menjawab perbedaan basis Konsumsi vs Pendapatan)
    val sliConsumptionBasedPercent: Double = 0.0,        // Infaq Vault / Belanja Konsumsi * 100
    val infaqToTotalIncomePercent: Double = 0.0,         // Infaq Vault / Total Pendapatan * 100
    val infaqToKasabIncomePercent: Double = 0.0,         // Infaq Vault / Pendapatan Kasab * 100
    val allChannelsToTotalIncomePercent: Double = 0.0,   // (Infaq Vault + Sedekah Langsung) / Total Pendapatan * 100
    val allChannelsConsumptionSliPercent: Double = 0.0,  // (Infaq Vault + Sedekah Langsung) / Belanja Konsumsi * 100

    // Audit Target & Nominal yang Harus Dibayarkan berdasarkan InfaqRule
    val kasabRuleRatePercent: Double = 5.0,
    val nonKasabRuleRatePercent: Double = 10.0,
    val expectedInfaqFromKasabRules: Double = 0.0,
    val expectedInfaqFromNonKasabRules: Double = 0.0,
    val expectedRikazAndSyubhatObligation: Double = 0.0,
    val expectedTotalInfaqFromIncomeRules: Double = 0.0,
    val expectedBlendedIncomeRatePercent: Double = 0.0,
    val allocationGapAgainstRules: Double = 0.0, // (+) lebih dari target aturan, (-) kurang dari target aturan
    val underAllocationShortfall: Double = 0.0,  // Kekurangan alokasi terhadap target aturan (>= 0)
    val combinedMustPayAmount: Double = 0.0      // Sisa Vault yang belum disalurkan + Kekurangan alokasi aturan
) {
    val isSliUsingZeroConsumptionFallback: Boolean
        get() = totalConsumptionExpense <= 0.0 && totalAllocatedToVault > 0.0

    val sliGapPercentagePoints: Double
        get() = sliConsumptionBasedPercent - infaqToTotalIncomePercent

    val isMeetingIncomeRuleTarget: Boolean
        get() = underAllocationShortfall <= 0.5
}

object InfaqSliAnalysisCalculator {

    private fun formatHijriShortLabel(entry: JournalEntry): String {
        val monthName = HijriDate.monthNames.getOrElse(entry.hijriMonth - 1) { "Bln ${entry.hijriMonth}" }
        return "${entry.hijriDay} $monthName ${entry.hijriYear} H"
    }

    fun analyze(
        accounts: List<Account>,
        journalEntries: List<JournalEntry>,
        rules: List<InfaqRule>,
        totalIncomeKasab: Double,
        totalIncomeNonKasab: Double,
        totalConsumptionExpense: Double,
        totalPurifiedInfaq: Double,
        virtualInfaqVaultBalance: Double,
        rezekiNonTunaiList: List<RezekiNonTunaiRecord> = emptyList(),
        isCustomPeriodScoped: Boolean = false,
        carryOverVaultBalance: Double = 0.0
    ): InfaqSliComprehensiveAnalysis {
        val accountCategoryMap = accounts.associate { it.id to it.category }
        val accountNameMap = accounts.associate { it.id to it.name }
        val rezekiByEntryId = rezekiNonTunaiList
            .filter { !it.paidJournalEntryId.isNullOrBlank() }
            .associateBy { it.paidJournalEntryId!! }

        val totalAllIncome = (totalIncomeKasab + totalIncomeNonKasab).coerceAtLeast(0.0)

        var infaqFromIncomeAllocation = 0.0
        var infaqFromExpenseRoundUp = 0.0
        var infaqFromNonCashRezekiVault = 0.0
        var vaultDisbursedAmount = 0.0

        var directSedekahSubuhAmount = 0.0
        var directExtraAndRezekiInfaqAmount = 0.0
        var zakatDisbursedAmount = 0.0

        var rikazInflowAmount = 0.0
        var syubhatInflowAmount = 0.0
        var regularNonKasabInflowAmount = 0.0

        val contributors = mutableListOf<VaultContributorItem>()

        for (entry in journalEntries) {
            val isZakatEntry = entry.description.contains("zakat", ignoreCase = true)

            when (entry.transactionType) {
                "INFLOW" -> {
                    var entryVaultCredit = 0.0
                    var entryIncomeBase = 0.0
                    var primaryIncomeAccountName: String? = null

                    for (line in entry.lines) {
                        if (line.accountId == "acc_vault" && line.credit > 0.0) {
                            infaqFromIncomeAllocation += line.credit
                            entryVaultCredit += line.credit
                        }
                        val cat = accountCategoryMap[line.accountId]
                        if (line.credit > 0.0 && (cat == AccountCategory.INCOME_KASAB || cat == AccountCategory.INCOME_NON_KASAB)) {
                            entryIncomeBase += line.credit
                            if (primaryIncomeAccountName == null) {
                                primaryIncomeAccountName = accountNameMap[line.accountId]
                            }
                        }
                        if (line.credit > 0.0 && cat == AccountCategory.INCOME_NON_KASAB) {
                            when (line.accountId) {
                                "acc_rikaz" -> rikazInflowAmount += line.credit
                                "acc_syubhat" -> syubhatInflowAmount += line.credit
                                else -> regularNonKasabInflowAmount += line.credit
                            }
                        }
                    }

                    if (entryVaultCredit > 0.0) {
                        val effectiveBase = if (entryIncomeBase > 0.0) {
                            entryIncomeBase
                        } else {
                            entry.lines
                                .filter { it.debit > 0.0 && accountCategoryMap[it.accountId] == AccountCategory.ASSET }
                                .sumOf { it.debit }
                                .takeIf { it > 0.0 }
                                ?: (entry.totalDebit - entryVaultCredit).coerceAtLeast(0.0)
                        }
                        val ratePct = if (effectiveBase > 0.0) (entryVaultCredit / effectiveBase) * 100.0 else 0.0
                        contributors.add(
                            VaultContributorItem(
                                entryId = entry.id,
                                date = entry.gregorianDate,
                                hijriLabel = formatHijriShortLabel(entry),
                                description = entry.description.ifBlank { "Pemasukan Rezeki" },
                                sourceType = VaultContributorSource.INCOME_ALLOCATION,
                                accountName = primaryIncomeAccountName ?: "Pemasukan",
                                baseAmount = effectiveBase,
                                infaqAmount = entryVaultCredit,
                                effectiveRatePercent = ratePct
                            )
                        )
                    }
                }

                "EXPENSE" -> {
                    var entryVaultCredit = 0.0
                    var entryExpenseBase = 0.0
                    var primaryExpenseAccountName: String? = null

                    for (line in entry.lines) {
                        if (line.accountId == "acc_vault" && line.credit > 0.0) {
                            infaqFromExpenseRoundUp += line.credit
                            entryVaultCredit += line.credit
                        }
                        if ((line.accountId == "acc_disbursed" || line.accountId == "acc_sedekah_extra") && line.debit > 0.0) {
                            directSedekahSubuhAmount += line.debit
                        } else if (line.debit > 0.0 && accountCategoryMap[line.accountId] == AccountCategory.EXPENSE) {
                            entryExpenseBase += line.debit
                            if (primaryExpenseAccountName == null) {
                                primaryExpenseAccountName = accountNameMap[line.accountId]
                            }
                        }
                    }

                    if (entryVaultCredit > 0.0) {
                        val effectiveBase = if (entryExpenseBase > 0.0) {
                            entryExpenseBase
                        } else {
                            (entry.totalDebit - entryVaultCredit).coerceAtLeast(0.0)
                        }
                        val cleanDesc = entry.description
                            .replace(Regex("""\s*\(Round-up:.*?\)$"""), "")
                            .ifBlank { "Belanja Konsumsi" }
                        val ratePct = if (effectiveBase > 0.0) (entryVaultCredit / effectiveBase) * 100.0 else 0.0
                        contributors.add(
                            VaultContributorItem(
                                entryId = entry.id,
                                date = entry.gregorianDate,
                                hijriLabel = formatHijriShortLabel(entry),
                                description = cleanDesc,
                                sourceType = VaultContributorSource.EXPENSE_ROUND_UP,
                                accountName = primaryExpenseAccountName ?: "Belanja Round-Up",
                                baseAmount = effectiveBase,
                                infaqAmount = entryVaultCredit,
                                effectiveRatePercent = ratePct
                            )
                        )
                    }
                }

                "INFAQ_PAYOUT" -> {
                    var entryVaultCredit = 0.0
                    for (line in entry.lines) {
                        if (line.accountId == "acc_vault") {
                            if (line.credit > 0.0) {
                                infaqFromNonCashRezekiVault += line.credit
                                entryVaultCredit += line.credit
                            }
                            if (line.debit > 0.0) vaultDisbursedAmount += line.debit
                        } else if (
                            (line.accountId == "acc_disbursed" ||
                                line.accountId == "acc_sedekah_extra" ||
                                line.accountId == "acc_infaq_expense") && line.debit > 0.0
                        ) {
                            if (isZakatEntry) {
                                zakatDisbursedAmount += line.debit
                            } else {
                                directExtraAndRezekiInfaqAmount += line.debit
                            }
                        }
                    }

                    if (entryVaultCredit > 0.0) {
                        val rezekiMatch = rezekiByEntryId[entry.id]
                        val baseEst = rezekiMatch?.estimatedValue ?: 0.0
                        val ratePct = when {
                            baseEst > 0.0 -> (entryVaultCredit / baseEst) * 100.0
                            rezekiMatch != null -> rezekiMatch.suggestedInfaqRate * 100.0
                            else -> 0.0
                        }
                        contributors.add(
                            VaultContributorItem(
                                entryId = entry.id,
                                date = entry.gregorianDate,
                                hijriLabel = formatHijriShortLabel(entry),
                                description = rezekiMatch?.title?.ifBlank { entry.description } ?: entry.description.ifBlank { "Infaq Rezeki Non-Tunai" },
                                sourceType = VaultContributorSource.NON_CASH_REZEKI,
                                accountName = rezekiMatch?.category?.displayName ?: "Rezeki Non-Tunai",
                                baseAmount = baseEst,
                                infaqAmount = entryVaultCredit,
                                effectiveRatePercent = ratePct
                            )
                        )
                    }
                }
            }
        }

        val sortedContributors = contributors.sortedByDescending { it.date.time }
        val totalAllocatedToVault = totalPurifiedInfaq.coerceAtLeast(0.0)
        val periodNetVaultChange = totalAllocatedToVault - vaultDisbursedAmount
        val vaultRemainingPayable = virtualInfaqVaultBalance.coerceAtLeast(0.0)
        val totalInfaqAllChannels = totalAllocatedToVault + directSedekahSubuhAmount + directExtraAndRezekiInfaqAmount

        // Rasio SLI (Infaq / Konsumsi)
        val sliConsumptionBasedPercent = if (totalConsumptionExpense <= 0.0) {
            if (totalAllocatedToVault > 0.0) 100.0 else 0.0
        } else {
            (totalAllocatedToVault / totalConsumptionExpense) * 100.0
        }

        val allChannelsConsumptionSliPercent = if (totalConsumptionExpense <= 0.0) {
            if (totalInfaqAllChannels > 0.0) 100.0 else 0.0
        } else {
            (totalInfaqAllChannels / totalConsumptionExpense) * 100.0
        }

        // Rasio terhadap Total Pendapatan (Kasab + Non-Kasab)
        val infaqToTotalIncomePercent = if (totalAllIncome > 0.0) {
            (totalAllocatedToVault / totalAllIncome) * 100.0
        } else 0.0

        val infaqToKasabIncomePercent = if (totalIncomeKasab > 0.0) {
            (totalAllocatedToVault / totalIncomeKasab) * 100.0
        } else 0.0

        val allChannelsToTotalIncomePercent = if (totalAllIncome > 0.0) {
            (totalInfaqAllChannels / totalAllIncome) * 100.0
        } else 0.0

        // Hitung target aturan aktif (InfaqRule)
        val kasabRuleRate = rules
            .firstOrNull { it.targetCategory == AccountCategory.INCOME_KASAB && it.calculationType == InfaqCalculationType.PERCENTAGE }
            ?.rate ?: 0.05

        val nonKasabRuleRate = rules
            .firstOrNull { it.targetCategory == AccountCategory.INCOME_NON_KASAB && it.calculationType == InfaqCalculationType.PERCENTAGE }
            ?.rate ?: 0.10

        val rikazRate = rules
            .firstOrNull { it.calculationType == InfaqCalculationType.RIKAZ }
            ?.rate ?: 0.20

        val syubhatRate = rules
            .firstOrNull { it.calculationType == InfaqCalculationType.SYUBHAT }
            ?.rate ?: 1.00

        // Jika `regularNonKasabInflowAmount` belum terakumulasi karena perbedaan mapping, fallback ke selisih totalIncomeNonKasab
        val nonRikazSyubhatNonKasab = if (regularNonKasabInflowAmount > 0.0) {
            regularNonKasabInflowAmount
        } else {
            (totalIncomeNonKasab - rikazInflowAmount - syubhatInflowAmount).coerceAtLeast(0.0)
        }

        val expectedFromKasab = round(totalIncomeKasab * kasabRuleRate)
        val expectedFromRegularNonKasab = round(nonRikazSyubhatNonKasab * nonKasabRuleRate)
        val expectedRikazAndSyubhat = round((rikazInflowAmount * rikazRate) + (syubhatInflowAmount * syubhatRate))
        val expectedTotalFromIncomeRules = expectedFromKasab + expectedFromRegularNonKasab + expectedRikazAndSyubhat

        val expectedBlendedIncomeRatePercent = if (totalAllIncome > 0.0) {
            (expectedTotalFromIncomeRules / totalAllIncome) * 100.0
        } else {
            kasabRuleRate * 100.0
        }

        val allocationGapAgainstRules = totalAllocatedToVault - expectedTotalFromIncomeRules
        val underAllocationShortfall = if (allocationGapAgainstRules < 0.0) abs(allocationGapAgainstRules) else 0.0
        val combinedMustPayAmount = vaultRemainingPayable + underAllocationShortfall

        return InfaqSliComprehensiveAnalysis(
            totalIncomeKasab = totalIncomeKasab,
            totalIncomeNonKasab = totalIncomeNonKasab,
            totalAllIncome = totalAllIncome,
            totalConsumptionExpense = totalConsumptionExpense,
            infaqFromIncomeAllocation = infaqFromIncomeAllocation,
            infaqFromExpenseRoundUp = infaqFromExpenseRoundUp,
            infaqFromNonCashRezekiVault = infaqFromNonCashRezekiVault,
            totalAllocatedToVault = totalAllocatedToVault,
            vaultDisbursedAmount = vaultDisbursedAmount,
            vaultRemainingPayable = vaultRemainingPayable,
            isCustomPeriodScoped = isCustomPeriodScoped,
            carryOverVaultBalance = carryOverVaultBalance,
            periodNetVaultChange = periodNetVaultChange,
            vaultContributors = sortedContributors,
            directSedekahSubuhAmount = directSedekahSubuhAmount,
            directExtraAndRezekiInfaqAmount = directExtraAndRezekiInfaqAmount,
            zakatDisbursedAmount = zakatDisbursedAmount,
            totalInfaqAllChannels = totalInfaqAllChannels,
            sliConsumptionBasedPercent = sliConsumptionBasedPercent,
            infaqToTotalIncomePercent = infaqToTotalIncomePercent,
            infaqToKasabIncomePercent = infaqToKasabIncomePercent,
            allChannelsToTotalIncomePercent = allChannelsToTotalIncomePercent,
            allChannelsConsumptionSliPercent = allChannelsConsumptionSliPercent,
            kasabRuleRatePercent = kasabRuleRate * 100.0,
            nonKasabRuleRatePercent = nonKasabRuleRate * 100.0,
            expectedInfaqFromKasabRules = expectedFromKasab,
            expectedInfaqFromNonKasabRules = expectedFromRegularNonKasab,
            expectedRikazAndSyubhatObligation = expectedRikazAndSyubhat,
            expectedTotalInfaqFromIncomeRules = expectedTotalFromIncomeRules,
            expectedBlendedIncomeRatePercent = expectedBlendedIncomeRatePercent,
            allocationGapAgainstRules = allocationGapAgainstRules,
            underAllocationShortfall = underAllocationShortfall,
            combinedMustPayAmount = combinedMustPayAmount
        )
    }
}
