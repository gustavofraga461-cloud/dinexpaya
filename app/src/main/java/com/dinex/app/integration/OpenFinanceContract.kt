package com.dinex.app.integration

import kotlinx.coroutines.flow.Flow

/** Provider-neutral contract. A certified provider implementation is intentionally not included. */
data class BankInstitution(val id: String, val displayName: String, val logoUrl: String? = null)
data class BankConnectionState(val institutionId: String, val institutionName: String, val status: Status, val lastSyncEpochMillis: Long? = null) {
    enum class Status { NOT_CONNECTED, PENDING_CONSENT, CONNECTED, EXPIRED, ERROR, DISCONNECTED }
}
data class BankAccountSnapshot(val externalId: String, val name: String, val accountType: String, val currency: String, val availableBalanceMinor: Long)
data class BankTransactionSnapshot(val externalId: String, val accountExternalId: String, val amountMinor: Long, val currency: String, val description: String, val bookedAtEpochMillis: Long, val direction: Direction) {
    enum class Direction { CREDIT, DEBIT }
}
data class ConsentSession(val authorizationUrl: String, val expiresAtEpochMillis: Long, val state: String)

interface OpenFinanceProvider {
    suspend fun listInstitutions(): List<BankInstitution>
    suspend fun beginConsent(institutionId: String, redirectUri: String): ConsentSession
    suspend fun completeConsent(state: String, authorizationCode: String): BankConnectionState
    fun observeConnections(): Flow<List<BankConnectionState>>
    suspend fun synchronize(connectionInstitutionId: String): List<BankAccountSnapshot>
    suspend fun fetchTransactions(connectionInstitutionId: String, accountExternalId: String, fromEpochMillis: Long, toEpochMillis: Long): List<BankTransactionSnapshot>
    suspend fun disconnect(connectionInstitutionId: String)
}
