package com.empa.facturasrapidas

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

internal object UpdateManager {
    data class ReleaseInfo(val version: String, val apkUrl: String, val notes: String)

    fun checkLatestRelease(): ReleaseInfo {
        val connection = (URL("https://api.github.com/repos/DenovanHS09/Facturas-Rapidas/releases/latest")
            .openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Facturas-Rapidas-Android")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("GitHub respondió ${connection.responseCode}")
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val assets = json.getJSONArray("assets")
            var apkUrl: String? = null
            for (index in 0 until assets.length()) {
                val asset = assets.getJSONObject(index)
                if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url").takeIf { it.startsWith("https://") }
                    if (apkUrl != null) break
                }
            }
            return ReleaseInfo(
                version = json.optString("tag_name").removePrefix("v"),
                apkUrl = apkUrl ?: throw IllegalStateException("La publicación no contiene un APK descargable."),
                notes = json.optString("body")
            )
        } finally {
            connection.disconnect()
        }
    }

    fun isNewer(remote: String, local: String): Boolean {
        fun parts(value: String) = Regex("\\d+").findAll(value).map { it.value.toIntOrNull() ?: 0 }.toList()
        val a = parts(remote)
        val b = parts(local)
        for (index in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    fun downloadApk(url: String, destination: File, onProgress: (Long, Long) -> Unit): File {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Facturas-Rapidas-Android")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("No se pudo descargar el APK (${connection.responseCode}).")
            }
            val total = connection.contentLength.toLong()
            destination.outputStream().use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var received = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        received += count
                        onProgress(received, total)
                    }
                }
            }
            if (!destination.isFile || destination.length() == 0L) {
                throw IllegalStateException("El archivo descargado está vacío.")
            }
            return destination
        } finally {
            connection.disconnect()
        }
    }
}
