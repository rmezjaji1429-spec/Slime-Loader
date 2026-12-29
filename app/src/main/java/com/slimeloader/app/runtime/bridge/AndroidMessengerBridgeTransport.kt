package com.slimeloader.app.runtime.bridge

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Messenger IPC client for the separately packaged .NET Android probe.
 * Android enforces the service's signature-level permission before binding.
 */
class AndroidMessengerBridgeTransport(
    context: Context,
    private val timeoutMs: Long = 5_000
) : BridgeTransport {
    private val appContext = context.applicationContext

    override suspend fun exchange(request: BridgeRequest): BridgeResponse {
        val validation = request.validate()
        if (validation !is BridgeValidation.Valid) {
            throw IllegalArgumentException((validation as BridgeValidation.Invalid).reason)
        }

        return withTimeout(timeoutMs) {
            suspendCancellableCoroutine { continuation ->
                val intent = Intent().setComponent(
                    ComponentName(
                        "com.slimeloader.managedprobe",
                        "com.slimeloader.managedprobe.BridgeService"
                    )
                )
                var bound = false
                var finished = false
                lateinit var connection: ServiceConnection

                fun unbind() {
                    if (bound) {
                        bound = false
                        runCatching { appContext.unbindService(connection) }
                    }
                }

                val replyMessenger = Messenger(
                    Handler(Looper.getMainLooper()) { incoming ->
                        if (!finished && continuation.isActive) {
                            finished = true
                            val data = incoming.data
                            val response = BridgeResponse(
                                protocolVersion = data.getInt("protocolVersion"),
                                requestId = data.getString("requestId").orEmpty(),
                                ok = data.getBoolean("ok"),
                                status = data.getString("status").orEmpty(),
                                payload = data.getString("payload").orEmpty(),
                                errorCode = data.getString("errorCode")
                            )
                            when (val result = response.validateFor(request)) {
                                BridgeValidation.Valid -> continuation.resume(response)
                                is BridgeValidation.Invalid ->
                                    continuation.resumeWithException(IllegalStateException(result.reason))
                            }
                            unbind()
                        }
                        true
                    }
                )

                connection = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                        if (finished || !continuation.isActive || binder == null) return
                        try {
                            val outgoing = Message.obtain(null, 1)
                            outgoing.data = Bundle().apply {
                                putInt("protocolVersion", request.protocolVersion)
                                putString("requestId", request.requestId)
                                putString("operation", request.operation)
                                putString("payload", request.payload)
                            }
                            outgoing.replyTo = replyMessenger
                            Messenger(binder).send(outgoing)
                        } catch (error: RemoteException) {
                            finished = true
                            continuation.resumeWithException(error)
                            unbind()
                        }
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        if (!finished && continuation.isActive) {
                            finished = true
                            continuation.resumeWithException(
                                IllegalStateException("Managed runtime service disconnected")
                            )
                        }
                    }
                }

                continuation.invokeOnCancellation { unbind() }
                bound = appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
                if (!bound && continuation.isActive) {
                    finished = true
                    continuation.resumeWithException(
                        IllegalStateException("Managed runtime probe is not installed or permission was denied")
                    )
                }
            }
        }
    }

    companion object {
        fun newRequest(operation: String, payload: String = "") =
            BridgeRequest(requestId = UUID.randomUUID().toString(), operation = operation, payload = payload)
    }
}
