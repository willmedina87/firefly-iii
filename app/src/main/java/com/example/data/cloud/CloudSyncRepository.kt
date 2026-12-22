package com.example.data.cloud

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.FireflyDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.PiggyBankEntity
import com.example.data.model.PiggyBankEventEntity
import com.example.data.model.RecurrenceEntity
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TransactionEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.UUID

data class CloudSyncStatus(
    val isConnected: Boolean = false,
    val isSyncing: Boolean = false,
    val userEmail: String = "",
    val userDisplayName: String = "",
    val activeLedgerId: String = "",
    val personalLedgerId: String = "",
    val ledgerName: String = "Meu Espaço",
    val inviteCode: String = "",
    val isLedgerOwner: Boolean = true,
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val errorMessage: String? = null
) {
    val isSharedWithPartner: Boolean get() = memberUids.size > 1
    val isInForeignLedger: Boolean get() = activeLedgerId.isNotBlank() && personalLedgerId.isNotBlank() && activeLedgerId != personalLedgerId
}

/**
 * Gerencia autenticação Google ativa, espaço compartilhado via código de convite
 * e sincronização bidirecional em tempo real entre Firestore e cache local Room.
 */
class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val localDb: FireflyDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, localDb: FireflyDatabase) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = localDb
    )

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val secureRandom = SecureRandom()

    private val _status = MutableStateFlow(CloudSyncStatus())
    val status: StateFlow<CloudSyncStatus> = _status.asStateFlow()

    private var ledgerListenerJob: Job? = null
    private var txListenerJob: Job? = null
    private var entityListenerJob: Job? = null
    private var lastKnownMemberUids: List<String> = emptyList()
    private var activeUserId: String? = null

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Usuário precisa estar autenticado com Google.")
    }

    fun generateLocalId(): Long {
        val tsPart = (System.currentTimeMillis() - 1_700_000_000_000L).coerceAtLeast(1L)
        val randPart = secureRandom.nextInt(65535).toLong()
        return ((tsPart shl 16) or randPart).coerceAtLeast(100_000L)
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet[secureRandom.nextInt(alphabet.length)])
            }
        }
    }

    private fun randomLedgerId(): String = "ldg_${UUID.randomUUID().toString().replace("-", "").take(20)}"

    /**
     * Inicializa o perfil do usuário e conecta os listeners em tempo real ao espaço ativo.
     * Se o espaço na nuvem estiver vazio e houver dados locais no aparelho, envia tudo automaticamente.
     */
    suspend fun bootstrapForSignedInUser(
        onNeedLocalPresets: suspend () -> Unit
    ): Result<CloudSyncStatus> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Não autenticado"))
        val uid = user.uid
        if (uid.isBlank()) return Result.failure(IllegalStateException("UID vazio"))

        activeUserId = uid
        _status.value = _status.value.copy(
            isSyncing = true,
            userEmail = user.email.orEmpty(),
            userDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "Usuário",
            errorMessage = null
        )

        return try {
            val profileRef = db.collection("users").document(uid)
            val profileSnap = profileRef.get().await()
            val displayName = _status.value.userDisplayName.take(120)

            var activeLedgerId: String
            var personalLedgerId: String

            if (!profileSnap.exists()) {
                personalLedgerId = randomLedgerId()
                activeLedgerId = personalLedgerId
                createPersonalLedgerAndInvite(personalLedgerId, uid, displayName)
                val userPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to user.email?.take(200),
                    "activeLedgerId" to activeLedgerId,
                    "personalLedgerId" to personalLedgerId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                profileRef.set(userPayload).await()
            } else {
                val profile = profileSnap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                personalLedgerId = profile?.personalLedgerId?.takeIf { it.isNotBlank() } ?: randomLedgerId()
                activeLedgerId = profile?.activeLedgerId?.takeIf { it.isNotBlank() } ?: personalLedgerId

                // Ensure personal ledger exists
                val activeSnap = try {
                    db.collection("ledgers").document(activeLedgerId).get().await()
                } catch (_: Exception) {
                    null
                }
                if (activeSnap == null || !activeSnap.exists()) {
                    // Fallback to personal ledger (e.g. removed from shared ledger)
                    activeLedgerId = personalLedgerId
                    val personalSnap = try {
                        db.collection("ledgers").document(personalLedgerId).get().await()
                    } catch (_: Exception) {
                        null
                    }
                    if (personalSnap == null || !personalSnap.exists()) {
                        createPersonalLedgerAndInvite(personalLedgerId, uid, displayName)
                    }
                    profileRef.update(
                        mapOf(
                            "activeLedgerId" to activeLedgerId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Read ledger metadata and sync initial data
            val ledgerSnap = db.collection("ledgers").document(activeLedgerId).get().await()
            val ledger = ledgerSnap.toObject(LedgerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalStateException("Espaço compartilhado indisponível.")

            lastKnownMemberUids = ledger.memberUids
            _status.value = _status.value.copy(
                isConnected = true,
                isSyncing = false,
                activeLedgerId = activeLedgerId,
                personalLedgerId = personalLedgerId,
                ledgerName = ledger.name,
                inviteCode = ledger.inviteCode,
                isLedgerOwner = ledger.ownerId == uid,
                memberUids = ledger.memberUids,
                memberNames = ledger.memberNames,
                errorMessage = null
            )

            // Check if cloud ledger already has entities; if empty, seed local presets & upload
            val existingEntities = db.collection("ledgers").document(activeLedgerId)
                .collection("entities")
                .whereArrayContains("memberUids", uid)
                .limit(1)
                .get()
                .await()

            if (existingEntities.isEmpty && ledger.ownerId == uid) {
                onNeedLocalPresets()
                uploadAllLocalDataToLedger(activeLedgerId, uid, ledger.memberUids)
            }

            startRealtimeListeners(activeLedgerId, uid)
            Result.success(_status.value)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            _status.value = _status.value.copy(
                isSyncing = false,
                errorMessage = e.localizedMessage ?: "Falha ao sincronizar com a nuvem."
            )
            Result.failure(e)
        }
    }

    private suspend fun createPersonalLedgerAndInvite(
        ledgerId: String,
        uid: String,
        displayName: String
    ) {
        val code = generateInviteCode()
        val ledgerName = "Finanças de ${displayName.substringBefore(" ").take(30)}"
        val ledgerMap = mapOf(
            "ownerId" to uid,
            "name" to ledgerName,
            "memberUids" to listOf(uid),
            "memberNames" to mapOf(uid to displayName.take(60)),
            "inviteCode" to code,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("ledgers").document(ledgerId).set(ledgerMap).await()

        val inviteMap = mapOf(
            "ledgerId" to ledgerId,
            "ownerId" to uid,
            "ledgerName" to ledgerName,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("invites").document(code).set(inviteMap).await()
    }

    fun stopListeners() {
        ledgerListenerJob?.cancel()
        txListenerJob?.cancel()
        entityListenerJob?.cancel()
        ledgerListenerJob = null
        txListenerJob = null
        entityListenerJob = null
        activeUserId = null
        _status.value = CloudSyncStatus()
    }

    private fun startRealtimeListeners(ledgerId: String, uid: String) {
        ledgerListenerJob?.cancel()
        txListenerJob?.cancel()
        entityListenerJob?.cancel()

        // 1. Observe Ledger metadata (detects when partner joins/leaves or invite code rotates)
        val ledgerRef = db.collection("ledgers").document(ledgerId)
        ledgerListenerJob = syncScope.launch {
            ledgerRef.snapshots()
                .map { snap -> snap.toObject(LedgerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, ledgerRef.path)
                        _status.value = _status.value.copy(
                            errorMessage = (fsErr ?: error).localizedMessage ?: "Erro na sincronização do espaço."
                        )
                    }
                }
                .collect { ledger ->
                    if (ledger != null) {
                        val previousMembers = lastKnownMemberUids
                        lastKnownMemberUids = ledger.memberUids
                        _status.value = _status.value.copy(
                            isConnected = true,
                            ledgerName = ledger.name,
                            inviteCode = ledger.inviteCode,
                            isLedgerOwner = ledger.ownerId == uid,
                            memberUids = ledger.memberUids,
                            memberNames = ledger.memberNames,
                            errorMessage = null
                        )
                        // When a new member joins or leaves, propagate updated memberUids to existing docs
                        if (previousMembers.toSet() != ledger.memberUids.toSet() && uid in ledger.memberUids) {
                            propagateMemberUidsToSubcollections(ledgerId, uid, ledger.memberUids)
                        }
                    }
                }
        }

        // 2. Observe Entities subcollection (scoped strictly via whereArrayContains)
        val entitiesQuery = ledgerRef.collection("entities")
            .whereArrayContains("memberUids", uid)
        entityListenerJob = syncScope.launch {
            entitiesQuery.snapshots()
                .map { qs -> qs.toObjects(LedgerEntityDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "ledgers/$ledgerId/entities")
                    }
                }
                .collect { docs ->
                    applyRemoteEntitiesToRoom(docs)
                }
        }

        // 3. Observe Transactions subcollection (scoped strictly via whereArrayContains)
        val txQuery = ledgerRef.collection("transactions")
            .whereArrayContains("memberUids", uid)
        txListenerJob = syncScope.launch {
            txQuery.snapshots()
                .map { qs -> qs.toObjects(LedgerTransactionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "ledgers/$ledgerId/transactions")
                    }
                }
                .collect { docs ->
                    applyRemoteTransactionsToRoom(docs)
                }
        }
    }

    private suspend fun applyRemoteEntitiesToRoom(docs: List<LedgerEntityDoc>) {
        val accounts = mutableListOf<AccountEntity>()
        val categories = mutableListOf<CategoryEntity>()
        val subcategories = mutableListOf<SubcategoryEntity>()
        val budgets = mutableListOf<BudgetEntity>()
        val piggyBanks = mutableListOf<PiggyBankEntity>()
        val piggyEvents = mutableListOf<PiggyBankEventEntity>()
        val bills = mutableListOf<BillEntity>()
        val recurrences = mutableListOf<RecurrenceEntity>()
        val tags = mutableListOf<TagEntity>()

        for (doc in docs) {
            if (doc.localId <= 0L) continue
            when (enumValues<LedgerEntityKind>().firstOrNull { it.name == doc.kind }) {
                LedgerEntityKind.ACCOUNT -> accounts.add(CloudEntityMapper.docToAccount(doc))
                LedgerEntityKind.CATEGORY -> categories.add(CloudEntityMapper.docToCategory(doc))
                LedgerEntityKind.SUBCATEGORY -> subcategories.add(CloudEntityMapper.docToSubcategory(doc))
                LedgerEntityKind.BUDGET -> budgets.add(CloudEntityMapper.docToBudget(doc))
                LedgerEntityKind.PIGGY_BANK -> piggyBanks.add(CloudEntityMapper.docToPiggyBank(doc))
                LedgerEntityKind.PIGGY_EVENT -> piggyEvents.add(CloudEntityMapper.docToPiggyEvent(doc))
                LedgerEntityKind.BILL -> bills.add(CloudEntityMapper.docToBill(doc))
                LedgerEntityKind.RECURRENCE -> recurrences.add(CloudEntityMapper.docToRecurrence(doc))
                LedgerEntityKind.TAG -> tags.add(CloudEntityMapper.docToTag(doc))
                null -> Unit
            }
        }

        // Sync each table: upsert remote items and remove locally deleted items
        syncTable(accounts.map { it.id }.toSet(), localDb.accountDao().getAllOnce().map { it.id }) { id ->
            localDb.accountDao().deleteById(id)
        }
        if (accounts.isNotEmpty()) localDb.accountDao().insertAll(accounts)

        syncTable(categories.map { it.id }.toSet(), localDb.categoryDao().getAllOnce().map { it.id }) { id ->
            localDb.categoryDao().deleteById(id)
        }
        if (categories.isNotEmpty()) localDb.categoryDao().insertAll(categories)

        syncTable(subcategories.map { it.id }.toSet(), localDb.subcategoryDao().getAllOnce().map { it.id }) { id ->
            localDb.subcategoryDao().deleteById(id)
        }
        if (subcategories.isNotEmpty()) localDb.subcategoryDao().insertAll(subcategories)

        syncTable(budgets.map { it.id }.toSet(), localDb.budgetDao().getAllOnce().map { it.id }) { id ->
            localDb.budgetDao().deleteById(id)
        }
        if (budgets.isNotEmpty()) localDb.budgetDao().insertAll(budgets)

        syncTable(piggyBanks.map { it.id }.toSet(), localDb.piggyBankDao().getAllOnce().map { it.id }) { id ->
            localDb.piggyBankDao().deleteById(id)
        }
        if (piggyBanks.isNotEmpty()) localDb.piggyBankDao().insertAll(piggyBanks)

        if (piggyEvents.isNotEmpty()) localDb.piggyBankDao().insertAllEvents(piggyEvents)

        syncTable(bills.map { it.id }.toSet(), localDb.billDao().getAllOnce().map { it.id }) { id ->
            localDb.billDao().deleteById(id)
        }
        if (bills.isNotEmpty()) localDb.billDao().insertAll(bills)

        syncTable(recurrences.map { it.id }.toSet(), localDb.recurrenceDao().getAllOnce().map { it.id }) { id ->
            localDb.recurrenceDao().deleteById(id)
        }
        if (recurrences.isNotEmpty()) localDb.recurrenceDao().insertAll(recurrences)

        syncTable(tags.map { it.id }.toSet(), localDb.tagDao().getAllOnce().map { it.id }) { id ->
            localDb.tagDao().deleteById(id)
        }
        if (tags.isNotEmpty()) localDb.tagDao().insertAll(tags)
    }

    private suspend fun applyRemoteTransactionsToRoom(docs: List<LedgerTransactionDoc>) {
        val remoteTxs = docs.mapNotNull { CloudEntityMapper.docToTransaction(it) }
        val remoteIds = remoteTxs.map { it.id }.toSet()
        val localIds = localDb.transactionDao().getAllOnce().map { it.id }
        syncTable(remoteIds, localIds) { id -> localDb.transactionDao().deleteById(id) }
        if (remoteTxs.isNotEmpty()) {
            localDb.transactionDao().insertAll(remoteTxs)
        }
    }

    private suspend fun syncTable(
        remoteIds: Set<Long>,
        localIds: List<Long>,
        deleteLocalById: suspend (Long) -> Unit
    ) {
        for (localId in localIds) {
            if (localId !in remoteIds) {
                deleteLocalById(localId)
            }
        }
    }

    private suspend fun clearLocalFinancialCache() {
        localDb.transactionDao().deleteAll()
        localDb.subcategoryDao().deleteAll()
        localDb.categoryDao().deleteAll()
        localDb.accountDao().deleteAll()
        localDb.budgetDao().deleteAll()
        localDb.piggyBankDao().deleteAllEvents()
        localDb.piggyBankDao().deleteAll()
        localDb.billDao().deleteAll()
        localDb.recurrenceDao().deleteAll()
        localDb.tagDao().deleteAll()
    }

    private suspend fun uploadAllLocalDataToLedger(
        ledgerId: String,
        uid: String,
        memberUids: List<String>
    ) {
        val ledgerRef = db.collection("ledgers").document(ledgerId)
        val batchOps = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

        localDb.accountDao().getAllOnce().forEach { a ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.ACCOUNT, a.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, a.id, LedgerEntityKind.ACCOUNT, a.name, CloudEntityMapper.accountPayload(a))
            )
        }
        localDb.categoryDao().getAllOnce().forEach { c ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.CATEGORY, c.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, c.id, LedgerEntityKind.CATEGORY, c.name, CloudEntityMapper.categoryPayload(c))
            )
        }
        localDb.subcategoryDao().getAllOnce().forEach { s ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.SUBCATEGORY, s.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, s.id, LedgerEntityKind.SUBCATEGORY, s.name, CloudEntityMapper.subcategoryPayload(s))
            )
        }
        localDb.budgetDao().getAllOnce().forEach { b ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.BUDGET, b.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, b.id, LedgerEntityKind.BUDGET, b.name, CloudEntityMapper.budgetPayload(b))
            )
        }
        localDb.piggyBankDao().getAllOnce().forEach { p ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.PIGGY_BANK, p.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, p.id, LedgerEntityKind.PIGGY_BANK, p.name, CloudEntityMapper.piggyBankPayload(p))
            )
        }
        localDb.piggyBankDao().getAllEventsOnce().forEach { e ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.PIGGY_EVENT, e.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, e.id, LedgerEntityKind.PIGGY_EVENT, e.note.ifBlank { "Movimentação" }, CloudEntityMapper.piggyEventPayload(e))
            )
        }
        localDb.billDao().getAllOnce().forEach { b ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.BILL, b.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, b.id, LedgerEntityKind.BILL, b.name, CloudEntityMapper.billPayload(b))
            )
        }
        localDb.recurrenceDao().getAllOnce().forEach { r ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.RECURRENCE, r.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, r.id, LedgerEntityKind.RECURRENCE, r.title, CloudEntityMapper.recurrencePayload(r))
            )
        }
        localDb.tagDao().getAllOnce().forEach { t ->
            batchOps.add(
                ledgerRef.collection("entities").document(CloudEntityMapper.entityDocId(LedgerEntityKind.TAG, t.id)) to
                    CloudEntityMapper.entityCreateMap(ledgerId, uid, memberUids, t.id, LedgerEntityKind.TAG, t.name, CloudEntityMapper.tagPayload(t))
            )
        }
        localDb.transactionDao().getAllOnce().forEach { tx ->
            batchOps.add(
                ledgerRef.collection("transactions").document(CloudEntityMapper.txDocId(tx.id)) to
                    CloudEntityMapper.transactionToCreateMap(tx, ledgerId, uid, memberUids)
            )
        }

        // Commit in chunks of 400 (Firestore batch limit is 500)
        batchOps.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
            batch.commit().await()
        }
    }

    private suspend fun propagateMemberUidsToSubcollections(
        ledgerId: String,
        uid: String,
        newMemberUids: List<String>
    ) {
        try {
            val ledgerRef = db.collection("ledgers").document(ledgerId)
            val entityDocs = ledgerRef.collection("entities")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val txDocs = ledgerRef.collection("transactions")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()

            val updates = (entityDocs.documents + txDocs.documents)
                .filter { doc ->
                    val current = (doc.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    current.toSet() != newMemberUids.toSet()
                }

            updates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "memberUids" to newMemberUids,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "ledgers/$ledgerId")
        }
    }

    // --- Invite Code & Shared Ledger Actions ---

    suspend fun joinLedgerByInviteCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (code.length != 6) {
            return Result.failure(IllegalArgumentException("O código de convite deve ter exatamente 6 letras ou números."))
        }
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val invitePath = "invites/$code"

        return try {
            val inviteSnap = db.collection("invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Código '$code' não encontrado."))
            }
            val invite = inviteSnap.toObject(LedgerInviteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Convite inválido."))
            if (!invite.active) {
                return Result.failure(IllegalArgumentException("Este código de convite foi desativado."))
            }

            val targetLedgerId = invite.ledgerId
            if (targetLedgerId == _status.value.activeLedgerId) {
                return Result.success("Você já está conectado a '${invite.ledgerName}'.")
            }

            val ledgerRef = db.collection("ledgers").document(targetLedgerId)
            val displayName = _status.value.userDisplayName.ifBlank { "Participante" }.take(60)

            // Join ledger via Action 2 in firestore.rules (only appends own uid to memberUids & memberNames)
            ledgerRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "memberNames.$uid" to displayName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Point user's activeLedgerId to the shared ledger
            db.collection("users").document(uid).update(
                mapOf(
                    "activeLedgerId" to targetLedgerId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            clearLocalFinancialCache()
            startRealtimeListeners(targetLedgerId, uid)
            Result.success("Conectado em tempo real a '${invite.ledgerName}'!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, invitePath)
            Result.failure(e)
        }
    }

    suspend fun regenerateInviteCode(): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val current = _status.value
        if (!current.isLedgerOwner || current.activeLedgerId.isBlank()) {
            return Result.failure(IllegalStateException("Apenas o criador do espaço pode gerar um novo código."))
        }
        val ledgerId = current.activeLedgerId
        val oldCode = current.inviteCode
        val newCode = generateInviteCode()

        return try {
            val inviteMap = mapOf(
                "ledgerId" to ledgerId,
                "ownerId" to uid,
                "ledgerName" to current.ledgerName.take(80),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("invites").document(newCode).set(inviteMap).await()
            db.collection("ledgers").document(ledgerId).update(
                mapOf(
                    "inviteCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (oldCode.length == 6 && oldCode != newCode) {
                runCatching { db.collection("invites").document(oldCode).delete().await() }
            }
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "ledgers/$ledgerId")
            Result.failure(e)
        }
    }

    suspend fun leaveSharedLedger(): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val current = _status.value
        if (!current.isInForeignLedger) {
            return Result.failure(IllegalStateException("Você já está no seu espaço pessoal."))
        }
        val oldLedgerId = current.activeLedgerId
        val personalLedgerId = current.personalLedgerId

        return try {
            // Leave shared ledger via Action 3 (self-removal)
            runCatching {
                db.collection("ledgers").document(oldLedgerId).update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "memberNames.$uid" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.collection("users").document(uid).update(
                mapOf(
                    "activeLedgerId" to personalLedgerId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            clearLocalFinancialCache()
            startRealtimeListeners(personalLedgerId, uid)
            Result.success("Você voltou para o seu espaço pessoal.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- Real-Time Write Propagators (called by FireflyRepository) ---

    suspend fun upsertTransaction(tx: TransactionEntity, isNew: Boolean): Result<Unit> {
        val ledgerId = _status.value.activeLedgerId
        val members = _status.value.memberUids
        val uid = auth.currentUser?.uid
        if (ledgerId.isBlank() || uid.isNullOrBlank() || members.isEmpty()) return Result.success(Unit)
        val docId = CloudEntityMapper.txDocId(tx.id)
        val docRef = db.collection("ledgers").document(ledgerId).collection("transactions").document(docId)

        return try {
            if (isNew) {
                docRef.set(CloudEntityMapper.transactionToCreateMap(tx, ledgerId, uid, members)).await()
            } else {
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(CloudEntityMapper.transactionToUpdateMap(tx)).await()
                } else {
                    docRef.set(CloudEntityMapper.transactionToCreateMap(tx, ledgerId, uid, members)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Log.w(TAG, "Cloud tx sync failed", e)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(localId: Long): Result<Unit> {
        val ledgerId = _status.value.activeLedgerId
        if (ledgerId.isBlank() || auth.currentUser?.uid.isNullOrBlank()) return Result.success(Unit)
        val docRef = db.collection("ledgers").document(ledgerId)
            .collection("transactions").document(CloudEntityMapper.txDocId(localId))
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertEntity(
        kind: LedgerEntityKind,
        localId: Long,
        name: String,
        payload: Map<String, Any?>,
        isNew: Boolean
    ): Result<Unit> {
        val ledgerId = _status.value.activeLedgerId
        val members = _status.value.memberUids
        val uid = auth.currentUser?.uid
        if (ledgerId.isBlank() || uid.isNullOrBlank() || members.isEmpty()) return Result.success(Unit)
        val docRef = db.collection("ledgers").document(ledgerId)
            .collection("entities").document(CloudEntityMapper.entityDocId(kind, localId))
        return try {
            if (isNew) {
                docRef.set(CloudEntityMapper.entityCreateMap(ledgerId, uid, members, localId, kind, name, payload)).await()
            } else {
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(CloudEntityMapper.entityUpdateMap(name, payload)).await()
                } else {
                    docRef.set(CloudEntityMapper.entityCreateMap(ledgerId, uid, members, localId, kind, name, payload)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteEntity(kind: LedgerEntityKind, localId: Long): Result<Unit> {
        val ledgerId = _status.value.activeLedgerId
        if (ledgerId.isBlank() || auth.currentUser?.uid.isNullOrBlank()) return Result.success(Unit)
        val docRef = db.collection("ledgers").document(ledgerId)
            .collection("entities").document(CloudEntityMapper.entityDocId(kind, localId))
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "CloudSyncRepo"
    }
}
