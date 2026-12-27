package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CurrencyCode(
    val code: String,
    val symbol: String,
    val displayName: String,
    val region: String,
    val defaultLabel: String,
    val flagEmoji: String
) {
    NGN("NGN", "₦", "Nigerian Naira", "Lagos Corridor", "West Africa Ads Pool", "NG"),
    CNY("CNY", "¥", "Chinese Yuan", "Guangzhou Corridor", "Supplier & Sourcing Pool", "CN"),
    USD("USD", "$", "US Dollar", "Global Settlement", "International Reserve Pool", "US");

    companion object {
        fun fromCode(raw: String): CurrencyCode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: USD
    }
}

enum class TransactionType(val wire: String, val label: String) {
    CONVERT("CONVERT", "FX Swap"),
    ALLOCATE("ALLOCATE", "Pool Allocation"),
    EXPENSE("EXPENSE", "Marketing Spend"),
    INFLOW("INFLOW", "Trade Inflow"),
    TRANSFER("TRANSFER", "Fund Transfer");

    companion object {
        fun fromWire(raw: String): TransactionType =
            entries.firstOrNull { it.wire == raw } ?: EXPENSE
    }
}

enum class KycStatus(val wire: String, val label: String) {
    UNVERIFIED("UNVERIFIED", "Not Verified"),
    PENDING("PENDING", "Pending Review");

    companion object {
        fun fromWire(raw: String): KycStatus =
            entries.firstOrNull { it.wire == raw } ?: UNVERIFIED
    }
}

enum class KycStage(val wire: String, val label: String) {
    DRAFT("DRAFT", "Draft"),
    SUBMITTED("SUBMITTED", "Submitted for Review");

    companion object {
        fun fromWire(raw: String): KycStage =
            entries.firstOrNull { it.wire == raw } ?: DRAFT
    }
}

enum class KycDocumentType(val wire: String, val label: String) {
    BUSINESS_CERT("BUSINESS_CERT", "Business Registration"),
    TRADE_LICENSE("TRADE_LICENSE", "Import / Export License"),
    TAX_CLEARANCE("TAX_CLEARANCE", "Tax Compliance Cert"),
    PASSPORT_PREVIEW("PASSPORT_PREVIEW", "Director ID Cover");

    companion object {
        fun fromWire(raw: String): KycDocumentType =
            entries.firstOrNull { it.wire == raw } ?: BUSINESS_CERT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Gapman",
    val businessName: String = "GAPMAN Global Trade",
    val email: String = "",
    val defaultCurrency: String = CurrencyCode.USD.code,
    val kycStatus: String = KycStatus.UNVERIFIED.wire,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CurrencyWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currency: String = CurrencyCode.USD.code,
    val label: String = "",
    val balanceMinor: Long = 0L,
    val monthlyBudgetMinor: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val currencyCode: CurrencyCode get() = CurrencyCode.fromCode(currency)
    val balanceMajor: Double get() = balanceMinor / 100.0
    val budgetMajor: Double get() = monthlyBudgetMinor / 100.0
}

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.EXPENSE.wire,
    val title: String = "",
    val corridor: String = "",
    val sourceCurrency: String = CurrencyCode.USD.code,
    val sourceAmountMinor: Long = 0L,
    val targetCurrency: String = CurrencyCode.USD.code,
    val targetAmountMinor: Long = 0L,
    val rateApplied: Double = 1.0,
    val category: String = "Marketing",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val entryType: TransactionType get() = TransactionType.fromWire(type)
    val sourceCode: CurrencyCode get() = CurrencyCode.fromCode(sourceCurrency)
    val targetCode: CurrencyCode get() = CurrencyCode.fromCode(targetCurrency)
}

@Keep
@IgnoreExtraProperties
data class KycProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val businessName: String = "",
    val businessCountry: String = "",
    val registrationRef: String = "",
    val corridorFocus: String = "Nigeria ↔ China ↔ USA",
    val documentType: String = KycDocumentType.BUSINESS_CERT.wire,
    val documentFileName: String? = null,
    val verificationStage: String = KycStage.DRAFT.wire,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val stageEnum: KycStage get() = KycStage.fromWire(verificationStage)
    val documentTypeEnum: KycDocumentType get() = KycDocumentType.fromWire(documentType)
}

data class FxRates(
    val ngnPerUsd: Double,
    val cnyPerUsd: Double,
    val lastUpdatedLabel: String,
    val isLive: Boolean,
    val sourceLabel: String
) {
    fun rate(from: CurrencyCode, to: CurrencyCode): Double {
        if (from == to) return 1.0
        val fromPerUsd = perUsd(from)
        val toPerUsd = perUsd(to)
        return if (fromPerUsd > 0.0) toPerUsd / fromPerUsd else 1.0
    }

    fun convertMinor(amountMinor: Long, from: CurrencyCode, to: CurrencyCode): Long {
        if (from == to) return amountMinor
        val converted = amountMinor.toDouble() * rate(from, to)
        return kotlin.math.round(converted).toLong().coerceAtLeast(0L)
    }

    fun convertMajor(amountMajor: Double, from: CurrencyCode, to: CurrencyCode): Double =
        amountMajor * rate(from, to)

    private fun perUsd(code: CurrencyCode): Double = when (code) {
        CurrencyCode.USD -> 1.0
        CurrencyCode.NGN -> ngnPerUsd
        CurrencyCode.CNY -> cnyPerUsd
    }

    companion object {
        // Fallback reference values strictly used only if network is unavailable
        val Fallback = FxRates(
            ngnPerUsd = 1550.0,
            cnyPerUsd = 7.25,
            lastUpdatedLabel = "Offline reference",
            isLive = false,
            sourceLabel = "Cached Reference"
        )
    }
}

enum class CardPurpose(val wire: String, val label: String) {
    DIGITAL_ADS("DIGITAL_ADS", "Digital Ads"),
    SUPPLIER_PAY("SUPPLIER_PAY", "Supplier Quotes"),
    SAAS_TOOLS("SAAS_TOOLS", "Marketing SaaS"),
    TRAVEL_EVENTS("TRAVEL_EVENTS", "Trade Events");

    companion object {
        fun fromWire(raw: String): CardPurpose =
            entries.firstOrNull { it.wire == raw } ?: DIGITAL_ADS
    }
}

enum class CardStatus(val wire: String, val label: String) {
    REQUESTED("REQUESTED", "Draft Requested"),
    PAUSED("PAUSED", "Paused");

    companion object {
        fun fromWire(raw: String): CardStatus =
            entries.firstOrNull { it.wire == raw } ?: REQUESTED
    }
}

@Keep
@IgnoreExtraProperties
data class VirtualCardRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val currency: String = CurrencyCode.USD.code,
    val monthlyLimitMinor: Long = 0L,
    val purpose: String = CardPurpose.DIGITAL_ADS.wire,
    val holderName: String = "",
    val lastFour: String = "0000",
    val status: String = CardStatus.REQUESTED.wire,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val currencyCode: CurrencyCode get() = CurrencyCode.fromCode(currency)
    val purposeEnum: CardPurpose get() = CardPurpose.fromWire(purpose)
    val statusEnum: CardStatus get() = CardStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class TransferRecipient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val roleLabel: String = "",
    val currency: String = CurrencyCode.USD.code,
    val referenceTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val currencyCode: CurrencyCode get() = CurrencyCode.fromCode(currency)
}

data class PendingWorkspaceSetup(
    val displayName: String,
    val businessName: String,
    val defaultCurrency: CurrencyCode
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
