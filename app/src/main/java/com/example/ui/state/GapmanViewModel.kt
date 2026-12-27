package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.GapmanRepository
import com.example.data.model.CardPurpose
import com.example.data.model.CardStatus
import com.example.data.model.CurrencyCode
import com.example.data.model.CurrencyWallet
import com.example.data.model.FxRates
import com.example.data.model.KycDocumentType
import com.example.data.model.KycProfile
import com.example.data.model.LedgerEntry
import com.example.data.model.PendingWorkspaceSetup
import com.example.data.model.TransactionType
import com.example.data.model.TransferRecipient
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VirtualCardRequest
import com.example.data.remote.FxRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FxUiState(
    val rates: FxRates = FxRates.Fallback,
    val isRefreshing: Boolean = false
)

class GapmanViewModel(
    private val repository: GapmanRepository,
    private val fxRepository: FxRepository,
    private val currentUserId: String,
    googleDisplayName: String?,
    googleEmail: String?,
    pendingSetup: PendingWorkspaceSetup? = null
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> handleStreamError("profile", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val walletsState: StateFlow<UiState<List<CurrencyWallet>>> = repository.observeWallets(currentUserId)
        .map<List<CurrencyWallet>, UiState<List<CurrencyWallet>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("wallets", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<LedgerEntry>>> = repository.observeTransactions(currentUserId)
        .map<List<LedgerEntry>, UiState<List<LedgerEntry>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("transactions", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val kycState: StateFlow<UiState<KycProfile?>> = repository.observeKycProfile(currentUserId)
        .map<KycProfile?, UiState<KycProfile?>> { UiState.Success(it) }
        .catch { error -> handleStreamError("kyc", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val cardsState: StateFlow<UiState<List<VirtualCardRequest>>> = repository.observeCards(currentUserId)
        .map<List<VirtualCardRequest>, UiState<List<VirtualCardRequest>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("cards", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val recipientsState: StateFlow<UiState<List<TransferRecipient>>> = repository.observeRecipients(currentUserId)
        .map<List<TransferRecipient>, UiState<List<TransferRecipient>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("recipients", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _fxState = MutableStateFlow(FxUiState(isRefreshing = true))
    val fxState: StateFlow<FxUiState> = _fxState.asStateFlow()

    private val _isBalanceVisible = MutableStateFlow(true)
    val isBalanceVisible: StateFlow<Boolean> = _isBalanceVisible.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val initResult = repository.ensureWorkspaceInitialized(
                userId = currentUserId,
                googleDisplayName = googleDisplayName,
                googleEmail = googleEmail,
                preferredDisplayName = pendingSetup?.displayName,
                preferredBusinessName = pendingSetup?.businessName,
                preferredCurrency = pendingSetup?.defaultCurrency ?: CurrencyCode.USD
            )
            initResult.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Unable to initialize workspace")
            }
        }
        refreshFxRates()
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<UiState<T>>.handleStreamError(
        streamName: String,
        error: Throwable
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $streamName", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $streamName"))
    }

    fun toggleBalanceVisibility() {
        _isBalanceVisible.value = !_isBalanceVisible.value
    }

    fun refreshFxRates() {
        viewModelScope.launch {
            _fxState.value = _fxState.value.copy(isRefreshing = true)
            val updated = fxRepository.fetchLatestRates()
            _fxState.value = FxUiState(rates = updated, isRefreshing = false)
        }
    }

    fun setDefaultCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            repository.updateDefaultCurrency(currency)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update display currency") }
        }
    }

    fun updateProfile(displayName: String, businessName: String, defaultCurrency: CurrencyCode) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfile(displayName, businessName, defaultCurrency)
                .onSuccess { _events.tryEmit("Workspace profile saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save profile") }
            _isBusy.value = false
        }
    }

    fun updateWalletSettings(currency: CurrencyCode, label: String, monthlyBudgetMinor: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateWalletBudgetAndLabel(currency, label, monthlyBudgetMinor)
                .onSuccess { _events.tryEmit("${currency.code} pool settings updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update pool") }
            _isBusy.value = false
        }
    }

    fun recordEntry(
        type: TransactionType,
        currency: CurrencyCode,
        amountMinor: Long,
        title: String,
        category: String,
        note: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordSingleCurrencyEntry(type, currency, amountMinor, title, category, note)
                .onSuccess { _events.tryEmit("${type.label} recorded in ${currency.code}") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not record entry") }
            _isBusy.value = false
        }
    }

    fun convertBetweenPools(
        from: CurrencyCode,
        to: CurrencyCode,
        sourceAmountMinor: Long,
        note: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val currentRates = _fxState.value.rates
            val appliedRate = currentRates.rate(from, to)
            val targetAmountMinor = currentRates.convertMinor(sourceAmountMinor, from, to)
            repository.executeConversion(
                fromCurrency = from,
                toCurrency = to,
                sourceAmountMinor = sourceAmountMinor,
                targetAmountMinor = targetAmountMinor,
                rateApplied = appliedRate,
                note = note
            )
                .onSuccess { _events.tryEmit("Swapped ${from.code} → ${to.code}") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Conversion failed") }
            _isBusy.value = false
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteTransaction(txId)
                .onSuccess { _events.tryEmit("Ledger entry removed") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete entry") }
            _isBusy.value = false
        }
    }

    fun saveKyc(
        fullName: String,
        businessName: String,
        businessCountry: String,
        registrationRef: String,
        corridorFocus: String,
        documentType: KycDocumentType,
        documentFileName: String?,
        submitForReview: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveKycProfile(
                fullName = fullName,
                businessName = businessName,
                businessCountry = businessCountry,
                registrationRef = registrationRef,
                corridorFocus = corridorFocus,
                documentType = documentType,
                documentFileName = documentFileName,
                submitForReview = submitForReview
            )
                .onSuccess {
                    val msg = if (submitForReview) {
                        "Verification submitted for review"
                    } else {
                        "Verification draft saved"
                    }
                    _events.tryEmit(msg)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not save verification") }
            _isBusy.value = false
        }
    }

    fun submitTransfer(
        recipientName: String,
        referenceTag: String,
        from: CurrencyCode,
        to: CurrencyCode,
        sourceAmountMinor: Long,
        note: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val currentRates = _fxState.value.rates
            val appliedRate = currentRates.rate(from, to)
            val targetMinor = currentRates.convertMinor(sourceAmountMinor, from, to)
            repository.recordTransfer(
                recipientName = recipientName,
                referenceTag = referenceTag,
                fromCurrency = from,
                toCurrency = to,
                sourceAmountMinor = sourceAmountMinor,
                targetAmountMinor = targetMinor,
                rateApplied = appliedRate,
                note = note
            )
                .onSuccess { _events.tryEmit("Transfer draft logged to $recipientName") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Transfer draft failed") }
            _isBusy.value = false
        }
    }

    fun saveRecipient(
        name: String,
        roleLabel: String,
        currency: CurrencyCode,
        referenceTag: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveRecipient(name, roleLabel, currency, referenceTag)
                .onSuccess { _events.tryEmit("Saved partner contact: $name") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not save contact") }
            _isBusy.value = false
        }
    }

    fun deleteRecipient(recipientId: String) {
        viewModelScope.launch {
            repository.deleteRecipient(recipientId)
                .onSuccess { _events.tryEmit("Contact removed") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to remove contact") }
        }
    }

    fun requestVirtualCard(
        label: String,
        currency: CurrencyCode,
        monthlyLimitMinor: Long,
        purpose: CardPurpose,
        holderName: String,
        notes: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.requestVirtualCard(label, currency, monthlyLimitMinor, purpose, holderName, notes)
                .onSuccess { _events.tryEmit("Virtual card request saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not submit card request") }
            _isBusy.value = false
        }
    }

    fun toggleCardStatus(cardId: String, currentStatus: CardStatus) {
        viewModelScope.launch {
            repository.toggleCardStatus(cardId, currentStatus)
                .onSuccess {
                    val msg = if (currentStatus == CardStatus.REQUESTED) "Card request paused" else "Card request resumed"
                    _events.tryEmit(msg)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update card status") }
        }
    }

    fun deleteCardRequest(cardId: String) {
        viewModelScope.launch {
            repository.deleteCardRequest(cardId)
                .onSuccess { _events.tryEmit("Virtual card request removed") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not remove card request") }
        }
    }

    private companion object {
        const val TAG = "GapmanVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
