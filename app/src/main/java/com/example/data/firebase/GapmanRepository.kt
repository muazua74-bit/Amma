package com.example.data.firebase

import com.example.data.model.CardPurpose
import com.example.data.model.CardStatus
import com.example.data.model.CurrencyCode
import com.example.data.model.CurrencyWallet
import com.example.data.model.KycDocumentType
import com.example.data.model.KycProfile
import com.example.data.model.KycStage
import com.example.data.model.KycStatus
import com.example.data.model.LedgerEntry
import com.example.data.model.TransactionType
import com.example.data.model.TransferRecipient
import com.example.data.model.UserProfile
import com.example.data.model.VirtualCardRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GapmanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun walletsCol(uid: String) = userDoc(uid).collection("wallets")
    private fun transactionsCol(uid: String) = userDoc(uid).collection("transactions")
    private fun kycDoc(uid: String) = userDoc(uid).collection("kyc").document(KYC_DOC_ID)
    private fun cardsCol(uid: String) = userDoc(uid).collection("cards")
    private fun recipientsCol(uid: String) = userDoc(uid).collection("recipients")

    // --- Real-time Observation Flows ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeWallets(userId: String): Flow<List<CurrencyWallet>> = flow {
        val path = "users/$userId/wallets"
        emitAll(
            walletsCol(userId)
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(
                        CurrencyWallet::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    // Keep deterministic corridor order: USD, NGN, CNY
                    val order = listOf(CurrencyCode.USD, CurrencyCode.NGN, CurrencyCode.CNY)
                    list.sortedBy { order.indexOf(it.currencyCode).takeIf { idx -> idx >= 0 } ?: 99 }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<LedgerEntry>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            transactionsCol(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeKycProfile(userId: String): Flow<KycProfile?> = flow {
        val path = "users/$userId/kyc/$KYC_DOC_ID"
        emitAll(
            kycDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            KycProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeCards(userId: String): Flow<List<VirtualCardRequest>> = flow {
        val path = "users/$userId/cards"
        emitAll(
            cardsCol(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VirtualCardRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRecipients(userId: String): Flow<List<TransferRecipient>> = flow {
        val path = "users/$userId/recipients"
        emitAll(
            recipientsCol(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TransferRecipient::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    // --- Initialization ---

    suspend fun ensureWorkspaceInitialized(
        userId: String,
        googleDisplayName: String?,
        googleEmail: String?,
        preferredDisplayName: String? = null,
        preferredBusinessName: String? = null,
        preferredCurrency: CurrencyCode = CurrencyCode.USD
    ): Result<Unit> {
        val basePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            val profileRef = userDoc(uid)
            val profileSnap = profileRef.get().await()
            val batch = db.batch()
            var hasWrites = false

            if (!profileSnap.exists()) {
                val safeDisplayName = preferredDisplayName
                    ?.trim()
                    ?.take(60)
                    ?.takeIf { it.isNotEmpty() }
                    ?: googleDisplayName
                        ?.trim()
                        ?.take(60)
                        ?.takeIf { it.isNotEmpty() }
                    ?: "Gapman"
                val safeBusinessName = preferredBusinessName
                    ?.trim()
                    ?.take(80)
                    ?.takeIf { it.isNotEmpty() }
                    ?: "GAPMAN Global Trade"
                val safeEmail = googleEmail?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeDisplayName,
                    "businessName" to safeBusinessName,
                    "defaultCurrency" to preferredCurrency.code,
                    "kycStatus" to KycStatus.UNVERIFIED.wire,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail != null) {
                    payload["email"] = safeEmail
                }
                batch.set(profileRef, payload)
                hasWrites = true
            }

            for (currency in CurrencyCode.entries) {
                val walletRef = walletsCol(uid).document(currency.code)
                val walletSnap = walletRef.get().await()
                if (!walletSnap.exists()) {
                    val defaultBudgetMinor = when (currency) {
                        CurrencyCode.USD -> 500000L // $5,000.00 target pool
                        CurrencyCode.NGN -> 750000000L // ₦7,500,000.00 target pool
                        CurrencyCode.CNY -> 3500000L // ¥35,000.00 target pool
                    }
                    val walletPayload = mapOf(
                        "userId" to uid,
                        "currency" to currency.code,
                        "label" to currency.defaultLabel,
                        "balanceMinor" to 0L,
                        "monthlyBudgetMinor" to defaultBudgetMinor,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(walletRef, walletPayload)
                    hasWrites = true
                }
            }

            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    // --- Profile Mutations ---

    suspend fun updateProfile(
        displayName: String,
        businessName: String,
        defaultCurrency: CurrencyCode
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanName = displayName.trim().take(60)
            val cleanBusiness = businessName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            require(cleanBusiness.isNotEmpty()) { "Business name cannot be empty." }
            userDoc(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "businessName" to cleanBusiness,
                    "defaultCurrency" to defaultCurrency.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDefaultCurrency(defaultCurrency: CurrencyCode): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "defaultCurrency" to defaultCurrency.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Wallet Mutations ---

    suspend fun updateWalletBudgetAndLabel(
        currency: CurrencyCode,
        label: String,
        monthlyBudgetMinor: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wallets/${currency.code}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/wallets/${currency.code}"
            val cleanLabel = label.trim().take(40)
            require(cleanLabel.isNotEmpty()) { "Pool label is required." }
            require(monthlyBudgetMinor in 0L..MAX_MINOR_AMOUNT) { "Budget must be non-negative." }

            walletsCol(uid).document(currency.code).update(
                mapOf(
                    "label" to cleanLabel,
                    "monthlyBudgetMinor" to monthlyBudgetMinor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Ledger & Atomic Balance Mutations ---

    suspend fun recordSingleCurrencyEntry(
        type: TransactionType,
        currency: CurrencyCode,
        amountMinor: Long,
        title: String,
        category: String,
        note: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            require(type != TransactionType.CONVERT) { "Use executeConversion for FX swaps." }
            require(amountMinor in 1L..MAX_MINOR_AMOUNT) { "Amount must be greater than zero." }
            val cleanTitle = title.trim().take(80)
            val cleanCategory = category.trim().take(40).ifEmpty { "Marketing" }
            val cleanNote = note?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            require(cleanTitle.isNotEmpty()) { "Entry title is required." }

            val walletRef = walletsCol(uid).document(currency.code)
            val txRef = transactionsCol(uid).document()
            path = txRef.path

            db.runTransaction { txn ->
                val walletSnap = txn.get(walletRef)
                val currentBalance = walletSnap.getLong("balanceMinor") ?: 0L
                val nextBalance = when (type) {
                    TransactionType.INFLOW, TransactionType.ALLOCATE ->
                        (currentBalance + amountMinor).coerceAtMost(MAX_MINOR_AMOUNT)
                    TransactionType.EXPENSE, TransactionType.TRANSFER -> {
                        if (currentBalance < amountMinor) {
                            throw IllegalStateException(
                                "Insufficient ${currency.code} pool balance. Add an allocation first."
                            )
                        }
                        currentBalance - amountMinor
                    }
                    TransactionType.CONVERT -> currentBalance
                }

                txn.update(
                    walletRef,
                    mapOf(
                        "balanceMinor" to nextBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "type" to type.wire,
                    "title" to cleanTitle,
                    "corridor" to currency.region.take(40),
                    "sourceCurrency" to currency.code,
                    "sourceAmountMinor" to amountMinor,
                    "targetCurrency" to currency.code,
                    "targetAmountMinor" to amountMinor,
                    "rateApplied" to 1.0,
                    "category" to cleanCategory,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote != null) payload["note"] = cleanNote
                txn.set(txRef, payload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun executeConversion(
        fromCurrency: CurrencyCode,
        toCurrency: CurrencyCode,
        sourceAmountMinor: Long,
        targetAmountMinor: Long,
        rateApplied: Double,
        note: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            require(fromCurrency != toCurrency) { "Choose two different currencies." }
            require(sourceAmountMinor in 1L..MAX_MINOR_AMOUNT) { "Enter a valid source amount." }
            require(targetAmountMinor in 1L..MAX_MINOR_AMOUNT) { "Converted amount is out of range." }
            require(rateApplied > 0.0 && rateApplied <= 1_000_000.0) { "Invalid exchange rate." }

            val cleanNote = note?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            val fromRef = walletsCol(uid).document(fromCurrency.code)
            val toRef = walletsCol(uid).document(toCurrency.code)
            val txRef = transactionsCol(uid).document()
            path = txRef.path

            db.runTransaction { txn ->
                val fromSnap = txn.get(fromRef)
                val toSnap = txn.get(toRef)
                val fromBalance = fromSnap.getLong("balanceMinor") ?: 0L
                val toBalance = toSnap.getLong("balanceMinor") ?: 0L

                if (fromBalance < sourceAmountMinor) {
                    throw IllegalStateException(
                        "Insufficient ${fromCurrency.code} pool balance for this conversion."
                    )
                }

                txn.update(
                    fromRef,
                    mapOf(
                        "balanceMinor" to (fromBalance - sourceAmountMinor),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.update(
                    toRef,
                    mapOf(
                        "balanceMinor" to (toBalance + targetAmountMinor).coerceAtMost(MAX_MINOR_AMOUNT),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val corridor = "${fromCurrency.code} → ${toCurrency.code}"
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "type" to TransactionType.CONVERT.wire,
                    "title" to "$corridor Pool Swap",
                    "corridor" to corridor,
                    "sourceCurrency" to fromCurrency.code,
                    "sourceAmountMinor" to sourceAmountMinor,
                    "targetCurrency" to toCurrency.code,
                    "targetAmountMinor" to targetAmountMinor,
                    "rateApplied" to rateApplied,
                    "category" to "FX Swap",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote != null) payload["note"] = cleanNote
                txn.set(txRef, payload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "Transaction ID is blank." }
            docPath = "users/$uid/transactions/$transactionId"
            transactionsCol(uid).document(transactionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- KYC / Compliance Profile ---

    suspend fun saveKycProfile(
        fullName: String,
        businessName: String,
        businessCountry: String,
        registrationRef: String,
        corridorFocus: String,
        documentType: KycDocumentType,
        documentFileName: String?,
        submitForReview: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/kyc/$KYC_DOC_ID"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/kyc/$KYC_DOC_ID"

            val cleanFullName = fullName.trim().take(80)
            val cleanBusiness = businessName.trim().take(100)
            val cleanCountry = businessCountry.trim().take(60)
            val cleanRef = registrationRef.trim().take(40)
            val cleanCorridor = corridorFocus.trim().take(80)
            val cleanFile = documentFileName?.trim()?.take(120)?.takeIf { it.isNotEmpty() }

            require(cleanFullName.length >= 2) { "Full name must be at least 2 characters." }
            require(cleanBusiness.length >= 2) { "Business name must be at least 2 characters." }
            require(cleanCountry.length >= 2) { "Operating country is required." }
            require(cleanRef.length >= 2) { "Workspace reference code is required." }
            require(cleanCorridor.length >= 2) { "Primary trade corridor is required." }

            val stage = if (submitForReview) KycStage.SUBMITTED else KycStage.DRAFT
            val kycRef = kycDoc(uid)
            val profileRef = userDoc(uid)

            val existingKyc = kycRef.get().await()
            val profileSnap = profileRef.get().await()
            val batch = db.batch()

            if (!existingKyc.exists()) {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to cleanFullName,
                    "businessName" to cleanBusiness,
                    "businessCountry" to cleanCountry,
                    "registrationRef" to cleanRef,
                    "corridorFocus" to cleanCorridor,
                    "documentType" to documentType.wire,
                    "verificationStage" to stage.wire,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanFile != null) createMap["documentFileName"] = cleanFile
                batch.set(kycRef, createMap)
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "fullName" to cleanFullName,
                    "businessName" to cleanBusiness,
                    "businessCountry" to cleanCountry,
                    "registrationRef" to cleanRef,
                    "corridorFocus" to cleanCorridor,
                    "documentType" to documentType.wire,
                    "verificationStage" to stage.wire,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanFile != null) updateMap["documentFileName"] = cleanFile
                batch.update(kycRef, updateMap)
            }

            if (submitForReview && profileSnap.exists()) {
                val currentStatus = profileSnap.getString("kycStatus")
                if (currentStatus == KycStatus.UNVERIFIED.wire) {
                    batch.update(
                        profileRef,
                        mapOf(
                            "kycStatus" to KycStatus.PENDING.wire,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Simulated Fund Transfer Planner ---

    suspend fun recordTransfer(
        recipientName: String,
        referenceTag: String,
        fromCurrency: CurrencyCode,
        toCurrency: CurrencyCode,
        sourceAmountMinor: Long,
        targetAmountMinor: Long,
        rateApplied: Double,
        note: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            val cleanRecipient = recipientName.trim().take(60)
            val cleanRef = referenceTag.trim().take(40)
            val cleanNote = note?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            require(cleanRecipient.length >= 2) { "Recipient name must be at least 2 characters." }
            require(sourceAmountMinor in 1L..MAX_MINOR_AMOUNT) { "Enter a valid transfer amount." }
            require(targetAmountMinor in 1L..MAX_MINOR_AMOUNT) { "Converted transfer amount is invalid." }
            require(rateApplied > 0.0 && rateApplied <= 1_000_000.0) { "Invalid exchange rate." }

            val walletRef = walletsCol(uid).document(fromCurrency.code)
            val txRef = transactionsCol(uid).document()
            path = txRef.path

            db.runTransaction { txn ->
                val walletSnap = txn.get(walletRef)
                val balance = walletSnap.getLong("balanceMinor") ?: 0L
                if (balance < sourceAmountMinor) {
                    throw IllegalStateException(
                        "Insufficient ${fromCurrency.code} pool balance for this transfer draft."
                    )
                }
                txn.update(
                    walletRef,
                    mapOf(
                        "balanceMinor" to (balance - sourceAmountMinor),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val title = "Transfer to $cleanRecipient".take(80)
                val corridor = if (fromCurrency == toCurrency) {
                    "${fromCurrency.code} • ${cleanRef.ifEmpty { "Local" }}".take(40)
                } else {
                    "${fromCurrency.code} → ${toCurrency.code}"
                }
                val combinedNote = buildString {
                    if (cleanRef.isNotEmpty()) append("Ref: ").append(cleanRef)
                    if (cleanNote != null) {
                        if (isNotEmpty()) append(" • ")
                        append(cleanNote)
                    }
                }.take(240).takeIf { it.isNotEmpty() }

                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "type" to TransactionType.TRANSFER.wire,
                    "title" to title,
                    "corridor" to corridor,
                    "sourceCurrency" to fromCurrency.code,
                    "sourceAmountMinor" to sourceAmountMinor,
                    "targetCurrency" to toCurrency.code,
                    "targetAmountMinor" to targetAmountMinor,
                    "rateApplied" to rateApplied,
                    "category" to "Transfer",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (combinedNote != null) payload["note"] = combinedNote
                txn.set(txRef, payload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRecipient(
        name: String,
        roleLabel: String,
        currency: CurrencyCode,
        referenceTag: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recipients"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            val cleanRole = roleLabel.trim().take(40)
            val cleanRef = referenceTag.trim().take(40)
            require(cleanName.length >= 2) { "Contact name must be at least 2 characters." }
            require(cleanRole.length >= 2) { "Role or corridor label is required." }
            require(cleanRef.length >= 2) { "Workspace reference tag is required." }

            val ref = recipientsCol(uid).document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "roleLabel" to cleanRole,
                    "currency" to currency.code,
                    "referenceTag" to cleanRef,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRecipient(recipientId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recipients/$recipientId"
        return try {
            val uid = requireUserId()
            require(recipientId.isNotBlank()) { "Recipient ID is blank." }
            docPath = "users/$uid/recipients/$recipientId"
            recipientsCol(uid).document(recipientId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Virtual Campaign Card Requests ---

    suspend fun requestVirtualCard(
        label: String,
        currency: CurrencyCode,
        monthlyLimitMinor: Long,
        purpose: CardPurpose,
        holderName: String,
        notes: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cards"
        return try {
            val uid = requireUserId()
            val cleanLabel = label.trim().take(50)
            val cleanHolder = holderName.trim().take(60)
            val cleanNotes = notes?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            require(cleanLabel.length >= 2) { "Card label must be at least 2 characters." }
            require(cleanHolder.length >= 2) { "Cardholder name must be at least 2 characters." }
            require(monthlyLimitMinor in 1L..MAX_MINOR_AMOUNT) { "Monthly limit must be greater than zero." }

            // Purely decorative masked preview digits (never a real payment card number)
            val previewLastFour = (1000..9999).random().toString()
            val ref = cardsCol(uid).document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "label" to cleanLabel,
                "currency" to currency.code,
                "monthlyLimitMinor" to monthlyLimitMinor,
                "purpose" to purpose.wire,
                "holderName" to cleanHolder,
                "lastFour" to previewLastFour,
                "status" to CardStatus.REQUESTED.wire,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNotes != null) payload["notes"] = cleanNotes
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCardStatus(cardId: String, currentStatus: CardStatus): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cards/$cardId"
        return try {
            val uid = requireUserId()
            require(cardId.isNotBlank()) { "Card ID is blank." }
            docPath = "users/$uid/cards/$cardId"
            val nextStatus = if (currentStatus == CardStatus.REQUESTED) {
                CardStatus.PAUSED
            } else {
                CardStatus.REQUESTED
            }
            cardsCol(uid).document(cardId).update(
                mapOf(
                    "status" to nextStatus.wire,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCardRequest(cardId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cards/$cardId"
        return try {
            val uid = requireUserId()
            require(cardId.isNotBlank()) { "Card ID is blank." }
            docPath = "users/$uid/cards/$cardId"
            cardsCol(uid).document(cardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val KYC_DOC_ID = "profile"
        private const val MAX_MINOR_AMOUNT = 10_000_000_000_000L
    }
}
