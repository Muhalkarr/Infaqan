package com.example.core.sync

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.core.auth.FirebaseSafeInitializer
import com.example.core.calendar.HijriCalendarEngine
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.Date
import java.util.UUID

@Keep
@IgnoreExtraProperties
@Immutable
data class FamilyLedgerGroup(
    val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val memberUids: List<String> = emptyList(),
    val readOnlyMemberUids: List<String> = emptyList(),
    val monthlyBudgetIdr: Double = 0.0,
    val approvalThresholdIdr: Double = 0.0,
    val sharedNote: String = "",
    val updatedAtMillis: Long = 0L
) {
    fun isMemberReadOnly(uid: String): Boolean {
        return uid.isNotBlank() && uid != ownerUid && uid in readOnlyMemberUids
    }
}

@Keep
@IgnoreExtraProperties
@Immutable
data class FamilySharedGoal(
    val id: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val targetHijri: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val isCompleted: Boolean = false,
    val updatedAtMillis: Long = 0L
) {
    val progressRatio: Float
        get() = if (targetAmount > 0.0) (currentAmount / targetAmount).toFloat().coerceIn(0f, 1f) else 0f
}

@Immutable
data class MemberContributionSummary(
    val uid: String,
    val displayName: String,
    val expenseTotal: Double,
    val incomeTotal: Double,
    val infaqTotal: Double,
    val entryCount: Int
)

@Immutable
data class FamilyMonthlyBudgetSummary(
    val monthlyBudgetIdr: Double,
    val spentThisMonthIdr: Double,
    val remainingIdr: Double,
    val progressRatio: Float,
    val isOverBudget: Boolean,
    val memberContributions: List<MemberContributionSummary>
)

@Keep
@IgnoreExtraProperties
@Immutable
data class FamilySharedEntry(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val title: String = "",
    val categoryLabel: String = "",
    val entryType: String = "EXPENSE",
    val amount: Double = 0.0,
    val currencyCode: String = "IDR",
    val walletName: String = "",
    val hijriDateString: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val approvalStatus: String = "APPROVED",
    val approvedByUid: String = "",
    val approvedByName: String = ""
) {
    val isPendingApproval: Boolean get() = approvalStatus == "PENDING"
    val isRejected: Boolean get() = approvalStatus == "REJECTED"
}

@Immutable
data class FamilyLedgerUiState(
    val isLoading: Boolean = false,
    val activeFamily: FamilyLedgerGroup? = null,
    val sharedEntries: List<FamilySharedEntry> = emptyList(),
    val sharedGoals: List<FamilySharedGoal> = emptyList(),
    val errorMessage: String? = null
) {
    val totalSharedIncome: Double
        get() = sharedEntries.filter { it.entryType == "INCOME" && !it.isRejected }.sumOf { it.amount }
    val totalSharedExpense: Double
        get() = sharedEntries.filter { it.entryType == "EXPENSE" && !it.isRejected }.sumOf { it.amount }
    val totalSharedInfaq: Double
        get() = sharedEntries.filter { it.entryType == "INFAQ" && !it.isRejected }.sumOf { it.amount }
    val pendingApprovalCount: Int
        get() = sharedEntries.count { it.isPendingApproval }
}

class FamilyLedgerManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(FamilyLedgerUiState())
    val state: StateFlow<FamilyLedgerUiState> = _state.asStateFlow()

    private var familyListener: ListenerRegistration? = null
    private var entriesListener: ListenerRegistration? = null
    private var goalsListener: ListenerRegistration? = null
    private var listeningFamilyId: String? = null

    companion object {
        private const val TAG = "FamilyLedgerManager"
        private const val INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private const val MAX_FAMILY_MEMBERS = 15
        private const val WIDGET_CACHE_PREFS = "amanah_family_widget_cache"
        private const val KEY_CACHE_ACTIVE = "has_active_family"
        private const val KEY_CACHE_NAME = "family_name"
        private const val KEY_CACHE_BUDGET = "monthly_budget_idr"
        private const val KEY_CACHE_SPENT = "spent_this_month_idr"
        private const val KEY_CACHE_PENDING = "pending_approvals"
        private const val KEY_CACHE_MEMBERS = "member_count"

        data class CachedFamilyBudget(
            val hasActiveFamily: Boolean = false,
            val familyName: String = "",
            val monthlyBudgetIdr: Double = 0.0,
            val spentThisMonthIdr: Double = 0.0,
            val pendingApprovals: Int = 0,
            val memberCount: Int = 0
        )

        fun readWidgetCache(context: Context): CachedFamilyBudget {
            val sp = context.applicationContext.getSharedPreferences(WIDGET_CACHE_PREFS, Context.MODE_PRIVATE)
            return CachedFamilyBudget(
                hasActiveFamily = sp.getBoolean(KEY_CACHE_ACTIVE, false),
                familyName = sp.getString(KEY_CACHE_NAME, "") ?: "",
                monthlyBudgetIdr = sp.getFloat(KEY_CACHE_BUDGET, 0f).toDouble(),
                spentThisMonthIdr = sp.getFloat(KEY_CACHE_SPENT, 0f).toDouble(),
                pendingApprovals = sp.getInt(KEY_CACHE_PENDING, 0),
                memberCount = sp.getInt(KEY_CACHE_MEMBERS, 0)
            )
        }

        private fun writeWidgetCache(context: Context, group: FamilyLedgerGroup?, entries: List<FamilySharedEntry>) {
            val sp = context.applicationContext.getSharedPreferences(WIDGET_CACHE_PREFS, Context.MODE_PRIVATE)
            if (group == null) {
                sp.edit().putBoolean(KEY_CACHE_ACTIVE, false).apply()
                return
            }
            val activeEntries = entries.filter { !it.isRejected }
            val summary = computeMonthlyBudgetSummary(activeEntries, group.monthlyBudgetIdr)
            sp.edit()
                .putBoolean(KEY_CACHE_ACTIVE, true)
                .putString(KEY_CACHE_NAME, group.name)
                .putFloat(KEY_CACHE_BUDGET, group.monthlyBudgetIdr.toFloat())
                .putFloat(KEY_CACHE_SPENT, summary.spentThisMonthIdr.toFloat())
                .putInt(KEY_CACHE_PENDING, entries.count { it.isPendingApproval })
                .putInt(KEY_CACHE_MEMBERS, group.memberUids.size)
                .apply()
            com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(context)
        }

        fun generateInviteCode(): String {
            val rnd = SecureRandom()
            return buildString(6) {
                repeat(6) {
                    append(INVITE_ALPHABET[rnd.nextInt(INVITE_ALPHABET.length)])
                }
            }
        }

        fun normalizeInviteCode(raw: String): String {
            return raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        }

        fun computeMonthlyBudgetSummary(
            entries: List<FamilySharedEntry>,
            monthlyBudgetIdr: Double,
            nowMillis: Long = System.currentTimeMillis()
        ): FamilyMonthlyBudgetSummary {
            val nowCal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
            val targetYear = nowCal.get(java.util.Calendar.YEAR)
            val targetMonth = nowCal.get(java.util.Calendar.MONTH)

            val monthEntries = entries.filter { e ->
                val c = java.util.Calendar.getInstance().apply { timeInMillis = e.dateMillis }
                c.get(java.util.Calendar.YEAR) == targetYear && c.get(java.util.Calendar.MONTH) == targetMonth
            }
            val spent = monthEntries.filter { it.entryType == "EXPENSE" }.sumOf { it.amount }
            val cleanBudget = monthlyBudgetIdr.coerceAtLeast(0.0)
            val remaining = cleanBudget - spent
            val ratio = if (cleanBudget > 0.0) (spent / cleanBudget).toFloat().coerceIn(0f, 1f) else 0f

            val byMember = monthEntries
                .groupBy { it.authorUid.ifBlank { it.authorName } }
                .map { (key, list) ->
                    MemberContributionSummary(
                        uid = list.firstOrNull()?.authorUid ?: key,
                        displayName = list.firstOrNull()?.authorName?.ifBlank { "Anggota" } ?: "Anggota",
                        expenseTotal = list.filter { it.entryType == "EXPENSE" }.sumOf { it.amount },
                        incomeTotal = list.filter { it.entryType == "INCOME" }.sumOf { it.amount },
                        infaqTotal = list.filter { it.entryType == "INFAQ" }.sumOf { it.amount },
                        entryCount = list.size
                    )
                }
                .sortedByDescending { it.expenseTotal + it.infaqTotal + it.incomeTotal }

            return FamilyMonthlyBudgetSummary(
                monthlyBudgetIdr = cleanBudget,
                spentThisMonthIdr = spent,
                remainingIdr = remaining,
                progressRatio = ratio,
                isOverBudget = cleanBudget > 0.0 && spent > cleanBudget,
                memberContributions = byMember
            )
        }
    }

    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseSafeInitializer.init(appContext)
            val dbId = appContext.getString(R.string.firestore_database_id)
            if (dbId.isNotBlank()) {
                FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
            } else null
        } catch (e: Throwable) {
            Log.e(TAG, "Firestore init failed: ${e.message}", e)
            null
        }
    }

    private fun requireValidUser(userId: String): Result<FirebaseFirestore> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Cloud Firestore belum siap."))
        if (userId.isBlank() || userId.startsWith("guest_")) {
            return Result.failure(IllegalStateException("Masuk dengan akun Google untuk menggunakan Buku Kas Keluarga."))
        }
        return Result.success(fs)
    }

    fun stopListening() {
        familyListener?.remove()
        entriesListener?.remove()
        goalsListener?.remove()
        familyListener = null
        entriesListener = null
        goalsListener = null
        listeningFamilyId = null
        _state.value = FamilyLedgerUiState()
        writeWidgetCache(appContext, null, emptyList())
    }

    suspend fun loadUserActiveFamily(userId: String): Result<FamilyLedgerGroup?> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        try {
            val querySnap = fs.collection("amanah_families")
                .whereArrayContains("memberUids", userId)
                .limit(1)
                .get()
                .await()

            val doc = querySnap.documents.firstOrNull()
            if (doc == null) {
                stopListening()
                _state.value = FamilyLedgerUiState(isLoading = false, activeFamily = null)
                return@withContext Result.success(null)
            }

            val group = docToGroup(doc)
            attachListeners(fs, group.id)
            _state.value = _state.value.copy(isLoading = false, activeFamily = group)
            Result.success(group)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "loadUserActiveFamily failed: ${e.message}", e)
            _state.value = _state.value.copy(isLoading = false, errorMessage = e.localizedMessage)
            Result.failure(e)
        }
    }

    suspend fun createFamilyGroup(
        userId: String,
        ownerDisplayName: String,
        familyName: String,
        sharedNote: String = ""
    ): Result<FamilyLedgerGroup> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val cleanName = familyName.trim().take(100)
        if (cleanName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Nama kelompok keluarga wajib diisi."))
        }
        val safeOwnerName = ownerDisplayName.trim().ifBlank { "Pengurus Keluarga" }.take(100)
        val cleanNote = sharedNote.trim().take(500)

        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        try {
            val familyId = "fam_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val inviteCode = generateInviteCode()
            val nowMillis = System.currentTimeMillis()

            val familyPayload = hashMapOf<String, Any>(
                "id" to familyId,
                "name" to cleanName,
                "inviteCode" to inviteCode,
                "ownerUid" to userId,
                "ownerName" to safeOwnerName,
                "memberUids" to listOf(userId),
                "readOnlyMemberUids" to emptyList<String>(),
                "monthlyBudgetIdr" to 0.0,
                "approvalThresholdIdr" to 0.0,
                "sharedNote" to cleanNote,
                "updatedAtMillis" to nowMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val invitePayload = hashMapOf<String, Any>(
                "inviteCode" to inviteCode,
                "familyId" to familyId,
                "familyName" to cleanName,
                "ownerUid" to userId,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = fs.batch()
            batch.set(fs.collection("amanah_families").document(familyId), familyPayload)
            batch.set(fs.collection("amanah_family_invites").document(inviteCode), invitePayload)
            batch.commit().await()

            val group = FamilyLedgerGroup(
                id = familyId,
                name = cleanName,
                inviteCode = inviteCode,
                ownerUid = userId,
                ownerName = safeOwnerName,
                memberUids = listOf(userId),
                readOnlyMemberUids = emptyList(),
                monthlyBudgetIdr = 0.0,
                sharedNote = cleanNote,
                updatedAtMillis = nowMillis
            )
            attachListeners(fs, familyId)
            _state.value = _state.value.copy(isLoading = false, activeFamily = group)
            Result.success(group)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "createFamilyGroup failed: ${e.message}", e)
            _state.value = _state.value.copy(isLoading = false, errorMessage = e.localizedMessage)
            Result.failure(e)
        }
    }

    suspend fun joinFamilyByInviteCode(
        userId: String,
        rawInviteCode: String
    ): Result<FamilyLedgerGroup> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val inviteCode = normalizeInviteCode(rawInviteCode)
        if (inviteCode.length !in 4..12) {
            return@withContext Result.failure(IllegalArgumentException("Kode undangan tidak valid (4-12 huruf/angka)."))
        }

        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        try {
            val inviteDoc = fs.collection("amanah_family_invites").document(inviteCode).get().await()
            if (!inviteDoc.exists()) {
                _state.value = _state.value.copy(isLoading = false)
                return@withContext Result.failure(IllegalStateException("Kode undangan '$inviteCode' tidak ditemukan."))
            }
            val familyId = inviteDoc.getString("familyId").orEmpty()
            if (familyId.isBlank()) {
                _state.value = _state.value.copy(isLoading = false)
                return@withContext Result.failure(IllegalStateException("Data undangan tidak lengkap."))
            }

            fs.collection("amanah_families").document(familyId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(userId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            val famDoc = fs.collection("amanah_families").document(familyId).get().await()
            val group = docToGroup(famDoc)
            if (group.memberUids.size > MAX_FAMILY_MEMBERS) {
                return@withContext Result.failure(IllegalStateException("Kapasitas maksimal anggota keluarga ($MAX_FAMILY_MEMBERS) telah tercapai."))
            }
            attachListeners(fs, group.id)
            _state.value = _state.value.copy(isLoading = false, activeFamily = group)
            Result.success(group)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "joinFamilyByInviteCode failed: ${e.message}", e)
            _state.value = _state.value.copy(isLoading = false, errorMessage = e.localizedMessage)
            Result.failure(e)
        }
    }

    suspend fun publishSharedEntry(
        userId: String,
        authorName: String,
        title: String,
        categoryLabel: String,
        entryType: String,
        amount: Double,
        currencyCode: String = "IDR",
        walletName: String = "",
        hijriOffset: Int = 0
    ): Result<FamilySharedEntry> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Belum tergabung dalam kelompok kas keluarga."))
        if (activeFam.isMemberReadOnly(userId)) {
            return@withContext Result.failure(IllegalStateException("Peran Anda disetel Hanya Baca oleh pengurus keluarga."))
        }
        val cleanTitle = title.trim().take(150)
        if (cleanTitle.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Judul catatan keluarga wajib diisi."))
        }
        val cleanAmount = amount.coerceAtLeast(0.0)
        val entryId = "fentry_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val now = System.currentTimeMillis()
        val hijriStr = HijriCalendarEngine.fromGregorian(date = Date(now), manualOffsetDays = hijriOffset).toString()
        val safeAuthor = authorName.trim().ifBlank { "Anggota Keluarga" }.take(100)
        val safeCategory = categoryLabel.trim().ifBlank { "Umum" }.take(80)
        val safeWallet = walletName.trim().take(100)
        val safeCurrency = currencyCode.trim().uppercase().ifBlank { "IDR" }.take(6)

        val needsApproval = entryType == "EXPENSE"
            && activeFam.ownerUid != userId
            && activeFam.approvalThresholdIdr > 0.0
            && cleanAmount > activeFam.approvalThresholdIdr
        val approvalStatus = if (needsApproval) "PENDING" else "APPROVED"

        try {
            val payload = hashMapOf<String, Any>(
                "id" to entryId,
                "authorUid" to userId,
                "authorName" to safeAuthor,
                "title" to cleanTitle,
                "categoryLabel" to safeCategory,
                "entryType" to entryType,
                "amount" to cleanAmount,
                "currencyCode" to safeCurrency,
                "walletName" to safeWallet,
                "hijriDateString" to hijriStr,
                "dateMillis" to now,
                "approvalStatus" to approvalStatus,
                "approvedByUid" to if (needsApproval) "" else userId,
                "approvedByName" to if (needsApproval) "" else safeAuthor,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            fs.collection("amanah_families")
                .document(activeFam.id)
                .collection("shared_entries")
                .document(entryId)
                .set(payload)
                .await()

            val entry = FamilySharedEntry(
                id = entryId,
                authorUid = userId,
                authorName = safeAuthor,
                title = cleanTitle,
                categoryLabel = safeCategory,
                entryType = entryType,
                amount = cleanAmount,
                currencyCode = safeCurrency,
                walletName = safeWallet,
                hijriDateString = hijriStr,
                dateMillis = now,
                approvalStatus = approvalStatus,
                approvedByUid = if (needsApproval) "" else userId,
                approvedByName = if (needsApproval) "" else safeAuthor
            )
            Result.success(entry)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "publishSharedEntry failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedEntry(userId: String, entryId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.isMemberReadOnly(userId)) {
            return@withContext Result.failure(IllegalStateException("Peran Hanya Baca tidak dapat menghapus catatan keluarga."))
        }
        try {
            fs.collection("amanah_families")
                .document(activeFam.id)
                .collection("shared_entries")
                .document(entryId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "deleteSharedEntry failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateMonthlyBudget(userId: String, budgetIdr: Double): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.ownerUid != userId) {
            return@withContext Result.failure(IllegalStateException("Hanya pengurus utama keluarga yang dapat mengubah anggaran bulanan."))
        }
        val cleanBudget = budgetIdr.coerceAtLeast(0.0)
        try {
            fs.collection("amanah_families")
                .document(activeFam.id)
                .update(
                    mapOf(
                        "monthlyBudgetIdr" to cleanBudget,
                        "updatedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            _state.value = _state.value.copy(activeFamily = activeFam.copy(monthlyBudgetIdr = cleanBudget))
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "updateMonthlyBudget failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun setMemberReadOnly(
        userId: String,
        targetMemberUid: String,
        readOnly: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.ownerUid != userId) {
            return@withContext Result.failure(IllegalStateException("Hanya pengurus utama keluarga yang dapat mengatur izin anggota."))
        }
        if (targetMemberUid.isBlank() || targetMemberUid == activeFam.ownerUid) {
            return@withContext Result.failure(IllegalArgumentException("Pengurus utama tidak dapat dibatasi menjadi hanya baca."))
        }
        if (targetMemberUid !in activeFam.memberUids) {
            return@withContext Result.failure(IllegalArgumentException("Anggota tidak ditemukan dalam kelompok."))
        }
        val nextReadOnly = if (readOnly) {
            (activeFam.readOnlyMemberUids + targetMemberUid).distinct().take(MAX_FAMILY_MEMBERS)
        } else {
            activeFam.readOnlyMemberUids.filterNot { it == targetMemberUid }
        }
        try {
            fs.collection("amanah_families")
                .document(activeFam.id)
                .update(
                    mapOf(
                        "readOnlyMemberUids" to nextReadOnly,
                        "updatedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            _state.value = _state.value.copy(activeFamily = activeFam.copy(readOnlyMemberUids = nextReadOnly))
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "setMemberReadOnly failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateApprovalThreshold(userId: String, thresholdIdr: Double): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.ownerUid != userId) {
            return@withContext Result.failure(IllegalStateException("Hanya pengurus utama yang dapat mengatur batas persetujuan."))
        }
        val cleanThreshold = thresholdIdr.coerceAtLeast(0.0)
        try {
            fs.collection("amanah_families")
                .document(activeFam.id)
                .update(
                    mapOf(
                        "approvalThresholdIdr" to cleanThreshold,
                        "updatedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            val updated = activeFam.copy(approvalThresholdIdr = cleanThreshold)
            _state.value = _state.value.copy(activeFamily = updated)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "updateApprovalThreshold failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun reviewSharedEntryApproval(
        userId: String,
        reviewerName: String,
        entryId: String,
        approve: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.ownerUid != userId) {
            return@withContext Result.failure(IllegalStateException("Hanya pengurus utama yang dapat menyetujui atau menolak pengeluaran."))
        }
        val status = if (approve) "APPROVED" else "REJECTED"
        val safeReviewer = reviewerName.trim().ifBlank { "Pengurus" }.take(100)
        try {
            fs.collection("amanah_families")
                .document(activeFam.id)
                .collection("shared_entries")
                .document(entryId)
                .update(
                    mapOf(
                        "approvalStatus" to status,
                        "approvedByUid" to userId,
                        "approvedByName" to safeReviewer,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "reviewSharedEntryApproval failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun removeFamilyMember(userId: String, targetMemberUid: String): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.ownerUid != userId) {
            return@withContext Result.failure(IllegalStateException("Hanya pengurus utama yang dapat mengeluarkan anggota."))
        }
        if (targetMemberUid.isBlank() || targetMemberUid == activeFam.ownerUid) {
            return@withContext Result.failure(IllegalArgumentException("Pengurus utama tidak dapat dikeluarkan dari grup."))
        }
        val nextMembers = activeFam.memberUids.filterNot { it == targetMemberUid }
        val nextReadOnly = activeFam.readOnlyMemberUids.filterNot { it == targetMemberUid }
        try {
            fs.collection("amanah_families")
                .document(activeFam.id)
                .update(
                    mapOf(
                        "memberUids" to nextMembers,
                        "readOnlyMemberUids" to nextReadOnly,
                        "updatedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            val updated = activeFam.copy(memberUids = nextMembers, readOnlyMemberUids = nextReadOnly)
            _state.value = _state.value.copy(activeFamily = updated)
            writeWidgetCache(appContext, updated, _state.value.sharedEntries)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "removeFamilyMember failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun createSharedGoal(
        userId: String,
        creatorName: String,
        title: String,
        targetAmount: Double,
        targetHijri: String = ""
    ): Result<FamilySharedGoal> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.isMemberReadOnly(userId)) {
            return@withContext Result.failure(IllegalStateException("Peran Hanya Baca tidak dapat membuat target bersama."))
        }
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isBlank() || targetAmount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Judul dan nominal target harus valid."))
        }
        val goalId = "fgoal_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val safeCreator = creatorName.trim().ifBlank { "Anggota" }.take(100)
        val safeHijri = targetHijri.trim().take(64)
        try {
            val payload = hashMapOf<String, Any>(
                "id" to goalId,
                "title" to cleanTitle,
                "targetAmount" to targetAmount,
                "currentAmount" to 0.0,
                "targetHijri" to safeHijri,
                "createdByUid" to userId,
                "createdByName" to safeCreator,
                "isCompleted" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            fs.collection("amanah_families")
                .document(activeFam.id)
                .collection("shared_goals")
                .document(goalId)
                .set(payload)
                .await()
            Result.success(
                FamilySharedGoal(
                    id = goalId,
                    title = cleanTitle,
                    targetAmount = targetAmount,
                    currentAmount = 0.0,
                    targetHijri = safeHijri,
                    createdByUid = userId,
                    createdByName = safeCreator,
                    isCompleted = false,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "createSharedGoal failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun contributeToSharedGoal(
        userId: String,
        goalId: String,
        deltaAmount: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.isMemberReadOnly(userId)) {
            return@withContext Result.failure(IllegalStateException("Peran Hanya Baca tidak dapat menambahkan kontribusi."))
        }
        val goal = _state.value.sharedGoals.firstOrNull { it.id == goalId }
            ?: return@withContext Result.failure(IllegalStateException("Target bersama tidak ditemukan."))
        val nextAmount = (goal.currentAmount + deltaAmount.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val completed = nextAmount >= goal.targetAmount && goal.targetAmount > 0.0
        try {
            fs.collection("amanah_families")
                .document(activeFam.id)
                .collection("shared_goals")
                .document(goalId)
                .update(
                    mapOf(
                        "currentAmount" to nextAmount,
                        "isCompleted" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "contributeToSharedGoal failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedGoal(userId: String, goalId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        if (activeFam.isMemberReadOnly(userId) && activeFam.ownerUid != userId) {
            return@withContext Result.failure(IllegalStateException("Peran Hanya Baca tidak dapat menghapus target."))
        }
        try {
            fs.collection("amanah_families")
                .document(activeFam.id)
                .collection("shared_goals")
                .document(goalId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "deleteSharedGoal failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun leaveOrDisbandFamily(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val fs = requireValidUser(userId).getOrElse { return@withContext Result.failure(it) }
        val activeFam = _state.value.activeFamily
            ?: return@withContext Result.failure(IllegalStateException("Tidak ada kelompok keluarga aktif."))
        try {
            if (activeFam.ownerUid == userId) {
                val entries = fs.collection("amanah_families")
                    .document(activeFam.id)
                    .collection("shared_entries")
                    .get()
                    .await()
                val goals = fs.collection("amanah_families")
                    .document(activeFam.id)
                    .collection("shared_goals")
                    .get()
                    .await()
                val batch = fs.batch()
                for (doc in entries.documents) {
                    batch.delete(doc.reference)
                }
                for (doc in goals.documents) {
                    batch.delete(doc.reference)
                }
                batch.delete(fs.collection("amanah_family_invites").document(activeFam.inviteCode))
                batch.delete(fs.collection("amanah_families").document(activeFam.id))
                batch.commit().await()
            } else {
                fs.collection("amanah_families")
                    .document(activeFam.id)
                    .update(
                        mapOf(
                            "memberUids" to FieldValue.arrayRemove(userId),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
            stopListening()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "leaveOrDisbandFamily failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun attachListeners(fs: FirebaseFirestore, familyId: String) {
        if (listeningFamilyId == familyId && familyListener != null && entriesListener != null && goalsListener != null) return
        familyListener?.remove()
        entriesListener?.remove()
        goalsListener?.remove()
        listeningFamilyId = familyId

        val famRef = fs.collection("amanah_families").document(familyId)
        familyListener = famRef.addSnapshotListener { snap, err ->
            if (err != null) {
                _state.value = _state.value.copy(errorMessage = err.localizedMessage)
                return@addSnapshotListener
            }
            if (snap == null || !snap.exists()) {
                stopListening()
                return@addSnapshotListener
            }
            val group = docToGroup(snap)
            _state.value = _state.value.copy(activeFamily = group)
            writeWidgetCache(appContext, group, _state.value.sharedEntries)
        }

        entriesListener = famRef.collection("shared_entries")
            .orderBy("dateMillis", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    _state.value = _state.value.copy(errorMessage = err.localizedMessage)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    try {
                        FamilySharedEntry(
                            id = doc.getString("id") ?: doc.id,
                            authorUid = doc.getString("authorUid") ?: "",
                            authorName = doc.getString("authorName") ?: "Anggota",
                            title = doc.getString("title") ?: "",
                            categoryLabel = doc.getString("categoryLabel") ?: "Umum",
                            entryType = doc.getString("entryType") ?: "EXPENSE",
                            amount = (doc.get("amount") as? Number)?.toDouble() ?: 0.0,
                            currencyCode = doc.getString("currencyCode") ?: "IDR",
                            walletName = doc.getString("walletName") ?: "",
                            hijriDateString = doc.getString("hijriDateString") ?: "",
                            dateMillis = (doc.get("dateMillis") as? Number)?.toLong() ?: 0L,
                            approvalStatus = doc.getString("approvalStatus") ?: "APPROVED",
                            approvedByUid = doc.getString("approvedByUid") ?: "",
                            approvedByName = doc.getString("approvedByName") ?: ""
                        )
                    } catch (_: Exception) {
                        null
                    }
                } ?: emptyList()
                _state.value = _state.value.copy(sharedEntries = list)
                writeWidgetCache(appContext, _state.value.activeFamily, list)
            }

        goalsListener = famRef.collection("shared_goals")
            .limit(30)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    _state.value = _state.value.copy(errorMessage = err.localizedMessage)
                    return@addSnapshotListener
                }
                val goals = snap?.documents?.mapNotNull { doc ->
                    try {
                        FamilySharedGoal(
                            id = doc.getString("id") ?: doc.id,
                            title = doc.getString("title") ?: "",
                            targetAmount = (doc.get("targetAmount") as? Number)?.toDouble() ?: 0.0,
                            currentAmount = (doc.get("currentAmount") as? Number)?.toDouble() ?: 0.0,
                            targetHijri = doc.getString("targetHijri") ?: "",
                            createdByUid = doc.getString("createdByUid") ?: "",
                            createdByName = doc.getString("createdByName") ?: "Anggota",
                            isCompleted = doc.getBoolean("isCompleted") ?: false,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    } catch (_: Exception) {
                        null
                    }
                }?.sortedWith(compareBy<FamilySharedGoal> { it.isCompleted }.thenByDescending { it.progressRatio })
                    ?: emptyList()
                _state.value = _state.value.copy(sharedGoals = goals)
            }
    }

    private fun docToGroup(doc: com.google.firebase.firestore.DocumentSnapshot): FamilyLedgerGroup {
        val rawMembers = (doc.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val rawReadOnly = (doc.get("readOnlyMemberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return FamilyLedgerGroup(
            id = doc.getString("id") ?: doc.id,
            name = doc.getString("name") ?: "Keluarga Amanah",
            inviteCode = doc.getString("inviteCode") ?: "",
            ownerUid = doc.getString("ownerUid") ?: "",
            ownerName = doc.getString("ownerName") ?: "Pengurus",
            memberUids = rawMembers,
            readOnlyMemberUids = rawReadOnly,
            monthlyBudgetIdr = (doc.get("monthlyBudgetIdr") as? Number)?.toDouble() ?: 0.0,
            approvalThresholdIdr = (doc.get("approvalThresholdIdr") as? Number)?.toDouble() ?: 0.0,
            sharedNote = doc.getString("sharedNote") ?: "",
            updatedAtMillis = (doc.get("updatedAtMillis") as? Number)?.toLong() ?: 0L
        )
    }
}
