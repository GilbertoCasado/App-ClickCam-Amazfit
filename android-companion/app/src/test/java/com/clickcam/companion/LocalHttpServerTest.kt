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
    fun respondsToPingShutterAndUnknownRoutes() {
        var accEnabled = true
        val httpServer = LocalHttpServer(
            port = 0,
            isAccessibilityEnabled = { accEnabled },
            getCurrentMode = { TriggerMode.AUTO_THEN_TAP.wireValue },
            onShutterRequest = {
                ShutterResult(ok = true, method = "accessibility_click", detail = "OK")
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
        assertTrue(pingBody.contains(""""accessibilityEnabled":true"""))

        // 2. POST /shutter with accessibility ON
        val shutterConn = (URL("http://127.0.0.1:$port/shutter").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            outputStream.use { it.write("""{"source":"bip6","delay":3}""".toByteArray()) }
        }
        assertEquals(200, shutterConn.responseCode)
        val shutterBody = shutterConn.inputStream.bufferedReader().readText()
        assertTrue(shutterBody.contains(""""ok":true"""))
        assertTrue(shutterBody.contains(""""method":"accessibility_click""""))

        // 3. POST /shutter with accessibility OFF -> 503
        accEnabled = false
        val disabledConn = (URL("http://127.0.0.1:$port/shutter").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            outputStream.use { it.write("{}".toByteArray()) }
        }
        assertEquals(503, disabledConn.responseCode)
        val disabledBody = disabledConn.errorStream.bufferedReader().readText()
        assertTrue(disabledBody.contains(""""error":"accessibility_off""""))

        // 4. GET /unknown -> 404
        val notFoundConn = (URL("http://127.0.0.1:$port/unknown").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
        }
        assertEquals(404, notFoundConn.responseCode)
    }
}
