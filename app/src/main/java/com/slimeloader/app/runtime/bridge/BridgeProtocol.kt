package com.slimeloader.app.runtime.bridge

/**
 * Versioned, transport-neutral contract between the Kotlin host and a future
 * managed-runtime adapter. This layer does not load assemblies or contact Terraria.
 */
object BridgeProtocol {
    const val VERSION = 1
    const val MAX_MESSAGE_CHARS = 16_384
    const val OP_HELLO = "runtime.hello"
    const val OP_HEALTH = "runtime.health"
    const val OP_COMPONENTS = "component.list"
    val allowedOperations = setOf(OP_HELLO, OP_HEALTH, OP_COMPONENTS)
}

data class BridgeRequest(
    val protocolVersion: Int = BridgeProtocol.VERSION,
    val requestId: String,
    val operation: String,
    val payload: String = ""
) {
    fun validate(): BridgeValidation {
        if (protocolVersion != BridgeProtocol.VERSION) return BridgeValidation.Invalid("Unsupported protocol version")
        if (requestId.isBlank() || requestId.length > 80) return BridgeValidation.Invalid("Invalid request id")
        if (operation !in BridgeProtocol.allowedOperations) return BridgeValidation.Invalid("Operation is not allowed")
        if (payload.length > BridgeProtocol.MAX_MESSAGE_CHARS) return BridgeValidation.Invalid("Payload exceeds limit")
        return BridgeValidation.Valid
    }
}

data class BridgeResponse(
    val protocolVersion: Int,
    val requestId: String,
    val ok: Boolean,
    val status: String,
    val payload: String = "",
    val errorCode: String? = null
) {
    fun validateFor(request: BridgeRequest): BridgeValidation {
        if (protocolVersion != BridgeProtocol.VERSION) return BridgeValidation.Invalid("Unsupported response version")
        if (requestId != request.requestId) return BridgeValidation.Invalid("Request id mismatch")
        if (status.isBlank() || status.length > 80) return BridgeValidation.Invalid("Invalid status")
        if (payload.length > BridgeProtocol.MAX_MESSAGE_CHARS) return BridgeValidation.Invalid("Payload exceeds limit")
        if (ok && errorCode != null) return BridgeValidation.Invalid("Successful response cannot contain an error")
        if (!ok && errorCode.isNullOrBlank()) return BridgeValidation.Invalid("Failed response requires an error code")
        return BridgeValidation.Valid
    }
}

sealed interface BridgeValidation {
    data object Valid : BridgeValidation
    data class Invalid(val reason: String) : BridgeValidation
}

/** The eventual Binder/IPC adapter will implement this interface. */
fun interface BridgeTransport {
    suspend fun exchange(request: BridgeRequest): BridgeResponse
}
