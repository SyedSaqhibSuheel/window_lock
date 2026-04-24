package com.company.securelogin.phonekey

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class BackendClient {
    fun fetchPendingChallenges(baseUrl: String, phoneDeviceId: String): List<ChallengeItem> {
        val state = getJson("$baseUrl/api/admin/state")
        val employees = state.getJSONArray("employees")
        val devices = state.getJSONArray("devices")
        val challenges = state.getJSONArray("challenges")

        val employeeNames = mutableMapOf<String, String>()
        val deviceNames = mutableMapOf<String, String>()

        for (i in 0 until employees.length()) {
            val employee = employees.getJSONObject(i)
            employeeNames[employee.getString("id")] = employee.getString("displayName")
        }

        for (i in 0 until devices.length()) {
            val device = devices.getJSONObject(i)
            deviceNames[device.getString("id")] = device.getString("name")
        }

        val results = mutableListOf<ChallengeItem>()
        for (i in 0 until challenges.length()) {
            val challenge = challenges.getJSONObject(i)
            if (challenge.getString("phoneDeviceId") != phoneDeviceId) {
                continue
            }
            results += ChallengeItem(
                id = challenge.getString("id"),
                employeeName = employeeNames[challenge.getString("employeeId")] ?: challenge.getString("employeeId"),
                laptopName = deviceNames[challenge.getString("laptopDeviceId")] ?: challenge.getString("laptopDeviceId"),
                phoneName = deviceNames[challenge.getString("phoneDeviceId")] ?: challenge.getString("phoneDeviceId"),
                status = challenge.getString("status"),
                phoneDeviceId = challenge.getString("phoneDeviceId")
            )
        }

        return results
    }

    fun decide(baseUrl: String, challengeId: String, phoneDeviceId: String, approved: Boolean) {
        val payload = JSONObject()
            .put("phoneDeviceId", phoneDeviceId)
            .put("approved", approved)
            .put("signedNonce", "android-demo-signature")

        postJson("$baseUrl/api/mobile/challenges/$challengeId/decision", payload)
    }

    private fun getJson(endpoint: String): JSONObject {
        val connection = openConnection(endpoint, "GET")
        val body = connection.inputStream.use { stream ->
            BufferedReader(InputStreamReader(stream)).readText()
        }
        connection.disconnect()
        return JSONObject(body)
    }

    private fun postJson(endpoint: String, body: JSONObject): JSONObject {
        val connection = openConnection(endpoint, "POST")
        OutputStreamWriter(connection.outputStream).use { writer ->
            writer.write(body.toString())
        }

        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val text = stream.use { input ->
            BufferedReader(InputStreamReader(input)).readText()
        }
        connection.disconnect()

        if (text.startsWith("{")) {
            return JSONObject(text)
        }
        if (text.startsWith("[")) {
            return JSONObject().put("items", JSONArray(text))
        }
        if (text.isBlank()) {
            return JSONObject()
        }
        throw IllegalStateException(text)
    }

    private fun openConnection(endpoint: String, method: String): HttpURLConnection {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.setRequestProperty("Content-Type", "application/json")
        connection.doInput = true
        connection.doOutput = method != "GET"
        return connection
    }
}
