package com.slimeloader.app.runtime.bridge

import org.junit.Assert.assertEquals
import org.junit.Test

class BridgeProtocolTest {
    @Test fun acceptsKnownReadOnlyOperations() {
        val request = BridgeRequest(requestId = "test-1", operation = BridgeProtocol.OP_HELLO)
        assertEquals(BridgeValidation.Valid, request.validate())
    }

    @Test fun rejectsUnknownOperations() {
        val request = BridgeRequest(requestId = "test-2", operation = "assembly.load")
        assertEquals(BridgeValidation.Invalid("Operation is not allowed"), request.validate())
    }

    @Test fun rejectsOversizedPayloads() {
        val request = BridgeRequest(
            requestId = "test-3",
            operation = BridgeProtocol.OP_HEALTH,
            payload = "x".repeat(BridgeProtocol.MAX_MESSAGE_CHARS + 1)
        )
        assertEquals(BridgeValidation.Invalid("Payload exceeds limit"), request.validate())
    }

    @Test fun rejectsMismatchedResponseIds() {
        val request = BridgeRequest(requestId = "request-1", operation = BridgeProtocol.OP_HELLO)
        val response = BridgeResponse(1, "request-2", true, "ready")
        assertEquals(BridgeValidation.Invalid("Request id mismatch"), response.validateFor(request))
    }

    @Test fun rejectsFailureWithoutErrorCode() {
        val request = BridgeRequest(requestId = "request-1", operation = BridgeProtocol.OP_HELLO)
        val response = BridgeResponse(1, "request-1", false, "failed")
        assertEquals(BridgeValidation.Invalid("Failed response requires an error code"), response.validateFor(request))
    }
}
