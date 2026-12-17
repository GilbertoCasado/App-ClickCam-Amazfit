package com.clickcam.companion

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class LocalHttpServerTest {

    private var server: LocalHttpServer? = null

    @After
    fun tearDown() {
        server?.stop()
        server = null
    }

    @Test
    fun respondsToPingShutterSwitchLensAndUnknownRoutes() {
        var cameraReady = true
        var currentLens = CameraLens.BACK
        var mode = CaptureMode.PHOTO
        var recording = false
        var credits = 10
        var isPro = false

        val httpServer = LocalHttpServer(
            port = 0,
            isCameraReady = { cameraReady },
            getLens = { currentLens.wireValue },
            getFlash = { FlashSetting.AUTO.wireValue },
            getMode = { mode.wireValue },
            isRecording = { recording },
            getCredits = { credits },
            isPro = { isPro },
            onShutterRequest = {
                if (!CreditPolicy.canCapture(credits, isPro, isStoppingVideo = recording)) {
                    CaptureResult(
                        ok = false,
                        method = "no_credits",
                        detail = "Sem créditos! Recarregue no celular."
                    )
                } else if (mode == CaptureMode.VIDEO) {
                    recording = !recording
                    CaptureResult(
                        ok = true,
                        method = if (recording) "camerax_video_start" else "camerax_video_stop",
                        detail = if (recording) "Gravando vídeo" else "Gravação finalizada",
                        recording = recording
                    )
                } else {
                    credits -= 1
                    CaptureResult(
                        ok = true,
                        method = "camerax",
                        detail = "Foto salva na Galeria",
                        savedUri = "content://media/external/images/media/42"
                    )
                }
            },
            onSwitchLensRequest = {
                currentLens = currentLens.toggle()
                currentLens.wireValue
            }
        )
        httpServer.start()
        server = httpServer
        val port = httpServer.boundPort
        assertTrue(port > 0)

        // 1. GET /ping
        val pingConn = (URL("http://127.0.0.1:$port/ping").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 2000
            readTimeout = 2000
        }
        assertEquals(200, pingConn.responseCode)
        val pingBody = pingConn.inputStream.bufferedReader().readText()
        assertTrue(pingBody.contains(""""ok":true"""))
        assertTrue(pingBody.contains(""""version":"1.5.0""""))
        assertTrue(pingBody.contains(""""cameraReady":true"""))
        assertTrue(pingBody.contains(""""mode":"photo""""))
        assertTrue(pingBody.contains(""""recording":false"""))
        assertTrue(pingBody.contains(""""credits":10"""))
        assertTrue(pingBody.contains(""""isPro":false"""))

        // 2. POST /shutter in photo mode
        val shutterConn = (URL("http://127.0.0.1:$port/shutter").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            outputStream.use { it.write("""{"source":"bip6","delay":3}""".toByteArray()) }
        }
        assertEquals(200, shutterConn.responseCode)
        val shutterBody = shutterConn.inputStream.bufferedReader().readText()
        assertTrue(shutterBody.contains(""""ok":true"""))
        assertTrue(shutterBody.contains(""""method":"camerax""""))
        assertTrue(shutterBody.contains(""""savedUri":"content://media/external/images/media/42""""))

        // 3. POST /shutter in video mode
        mode = CaptureMode.VIDEO
        val videoConn = (URL("http://127.0.0.1:$port/shutter").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            outputStream.use { it.write("{}".toByteArray()) }
        }
        assertEquals(200, videoConn.responseCode)
        val videoBody = videoConn.inputStream.bufferedReader().readText()
        assertTrue(videoBody.contains(""""method":"camerax_video_start""""))
        assertTrue(videoBody.contains(""""recording":true"""))

        // 4. POST /switch-lens -> 200 and toggles lens
        val switchConn = (URL("http://127.0.0.1:$port/switch-lens").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            outputStream.use { it.write(ByteArray(0)) }
        }
        assertEquals(200, switchConn.responseCode)
        val switchBody = switchConn.inputStream.bufferedReader().readText()
        assertTrue(switchBody.contains(""""lens":"front""""))

        // 5. POST /shutter with 0 credits -> 403
        mode = CaptureMode.PHOTO
        recording = false
        credits = 0
        val noCreditsConn = (URL("http://127.0.0.1:$port/shutter").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            outputStream.use { it.write("{}".toByteArray()) }
        }
        assertEquals(403, noCreditsConn.responseCode)
        val noCreditsBody = noCreditsConn.errorStream.bufferedReader().readText()
        assertTrue(noCreditsBody.contains(""""error":"no_credits""""))

        // 6. POST /shutter when camera is not ready -> 503
        cameraReady = false
        val disabledConn = (URL("http://127.0.0.1:$port/shutter").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            outputStream.use { it.write("{}".toByteArray()) }
        }
        assertEquals(503, disabledConn.responseCode)
        val disabledBody = disabledConn.errorStream.bufferedReader().readText()
        assertTrue(disabledBody.contains(""""error":"camera_not_ready""""))

        // 7. GET /unknown -> 404
        val notFoundConn = (URL("http://127.0.0.1:$port/unknown").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
        }
        assertEquals(404, notFoundConn.responseCode)
    }
}
