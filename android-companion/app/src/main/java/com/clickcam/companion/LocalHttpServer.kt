package com.clickcam.companion

import java.io.BufferedInputStream
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class HttpResponsePayload(
    val statusCode: Int,
    val statusText: String,
    val jsonBody: String
)

class LocalHttpServer(
    private val port: Int = ClickCamPrefs.DEFAULT_PORT,
    private val isCameraReady: () -> Boolean,
    private val getLens: () -> String,
    private val getFlash: () -> String,
    private val getMode: () -> String = { CaptureMode.PHOTO.wireValue },
    private val isRecording: () -> Boolean = { false },
    private val getCredits: () -> Int = { MonetizationConfig.INITIAL_CREDITS },
    private val isPro: () -> Boolean = { false },
    private val onShutterRequest: () -> CaptureResult,
    private val onSwitchLensRequest: () -> String
) {
    private val running = AtomicBoolean(false)
    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var workers: ExecutorService? = null

    val boundPort: Int
        get() = serverSocket?.localPort ?: -1

    fun isRunning(): Boolean = running.get()

    @Synchronized
    fun start() {
        if (running.get()) return

        val socket = ServerSocket(port, 16, InetAddress.getByName("127.0.0.1"))
        serverSocket = socket
        workers = Executors.newCachedThreadPool()
        running.set(true)

        acceptThread = Thread({
            while (running.get() && !socket.isClosed) {
                try {
                    val client = socket.accept()
                    workers?.execute { handleClient(client) }
                } catch (_: IOException) {
                    if (!running.get()) break
                }
            }
        }, "ClickCamHttpAccept").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        running.set(false)
        try {
            serverSocket?.close()
        } catch (_: IOException) {}
        serverSocket = null
        workers?.shutdownNow()
        workers = null
        acceptThread = null
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            try {
                sock.soTimeout = 10000
                val input = BufferedInputStream(sock.getInputStream())
                val requestLine = readLine(input) ?: return
                val parts = requestLine.trim().split(" ")
                if (parts.size < 2) {
                    writeResponse(
                        sock,
                        HttpResponsePayload(400, "Bad Request", """{"ok":false,"error":"bad_request"}""")
                    )
                    return
                }

                val method = parts[0].uppercase()
                val rawPath = parts[1]
                val path = rawPath.substringBefore("?")

                var contentLength = 0
                while (true) {
                    val headerLine = readLine(input) ?: break
                    if (headerLine.isEmpty()) break
                    val colon = headerLine.indexOf(':')
                    if (colon > 0) {
                        val name = headerLine.substring(0, colon).trim().lowercase()
                        val value = headerLine.substring(colon + 1).trim()
                        if (name == "content-length") {
                            contentLength = value.toIntOrNull()?.coerceIn(0, 65536) ?: 0
                        }
                    }
                }

                if (contentLength > 0) {
                    val discard = ByteArray(contentLength)
                    var readTotal = 0
                    while (readTotal < contentLength) {
                        val n = input.read(discard, readTotal, contentLength - readTotal)
                        if (n <= 0) break
                        readTotal += n
                    }
                }

                val response = route(method, path)
                writeResponse(sock, response)
            } catch (_: SocketTimeoutException) {
                // Ignore idle client timeout
            } catch (_: IOException) {
                // Ignore client disconnect
            }
        }
    }

    private fun route(method: String, path: String): HttpResponsePayload {
        return when {
            method == "GET" && path == "/ping" -> {
                val ready = isCameraReady()
                val lens = escapeJson(getLens())
                val flash = escapeJson(getFlash())
                val mode = escapeJson(getMode())
                val recording = isRecording()
                val credits = getCredits()
                val pro = isPro()
                HttpResponsePayload(
                    200,
                    "OK",
                    """{"ok":true,"service":"clickcam","version":"1.5.1","cameraReady":$ready,"accessibilityEnabled":$ready,"lens":"$lens","flash":"$flash","mode":"$mode","recording":$recording,"credits":$credits,"isPro":$pro}"""
                )
            }

            (method == "POST" || method == "GET") && path == "/shutter" -> {
                if (!isCameraReady()) {
                    HttpResponsePayload(
                        503,
                        "Service Unavailable",
                        """{"ok":false,"error":"camera_not_ready","detail":"Abra o app ClickCam e permita a câmera"}"""
                    )
                } else {
                    val result = onShutterRequest()
                    val detailEscaped = escapeJson(result.detail)
                    val methodEscaped = escapeJson(result.method)
                    val uriField = result.savedUri?.let { ""","savedUri":"${escapeJson(it)}"""" } ?: ""
                    val credits = getCredits()
                    val pro = isPro()
                    if (result.ok) {
                        HttpResponsePayload(
                            200,
                            "OK",
                            """{"ok":true,"method":"$methodEscaped","detail":"$detailEscaped","recording":${result.recording},"credits":$credits,"isPro":$pro$uriField}"""
                        )
                    } else if (result.method == "no_credits") {
                        HttpResponsePayload(
                            403,
                            "Forbidden",
                            """{"ok":false,"error":"no_credits","method":"no_credits","detail":"$detailEscaped","credits":$credits,"isPro":$pro}"""
                        )
                    } else {
                        HttpResponsePayload(
                            500,
                            "Internal Server Error",
                            """{"ok":false,"error":"shutter_failed","method":"$methodEscaped","detail":"$detailEscaped","credits":$credits,"isPro":$pro}"""
                        )
                    }
                }
            }

            method == "POST" && path == "/switch-lens" -> {
                val lens = escapeJson(onSwitchLensRequest())
                HttpResponsePayload(
                    200,
                    "OK",
                    """{"ok":true,"lens":"$lens"}"""
                )
            }

            else -> HttpResponsePayload(
                404,
                "Not Found",
                """{"ok":false,"error":"not_found"}"""
            )
        }
    }

    private fun readLine(input: BufferedInputStream): String? {
        val sb = StringBuilder()
        var sawAny = false
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (sawAny) sb.toString() else null
            }
            sawAny = true
            if (b == '\n'.code) break
            if (b != '\r'.code) {
                sb.append(b.toChar())
            }
        }
        return sb.toString()
    }

    private fun writeResponse(sock: Socket, payload: HttpResponsePayload) {
        val bodyBytes = payload.jsonBody.toByteArray(StandardCharsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 ${payload.statusCode} ${payload.statusText}\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }.toByteArray(StandardCharsets.US_ASCII)

        val out = sock.getOutputStream()
        out.write(headers)
        out.write(bodyBytes)
        out.flush()
    }

    private fun escapeJson(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
}
