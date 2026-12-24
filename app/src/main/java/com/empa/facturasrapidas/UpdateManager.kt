package com.empa.facturasrapidas

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

internal object UpdateManager {
    private const val RELEASE_API = "https://api.github.com/repos/DenovanHS09/Facturas-Rapidas/releases/latest"
    private const val MAX_APK_BYTES = 150L * 1024L * 1024L
    private const val MAX_CHECKSUM_BYTES = 256L * 1024L
    private const val MAX_REDIRECTS = 5

    data class ReleaseInfo(
        val version: String,
        val apkUrl: String,
        val notes: String,
        val sha256: String,
        val apkName: String
    )

    fun checkLatestRelease(): ReleaseInfo {
        val json = readJson(RELEASE_API)
        val tag = json.optString("tag_name")
        val version = tag.removePrefix("v")
        require(version.matches(Regex("\\d+\\.\\d+\\.\\d+([-.][A-Za-z0-9.-]+)?"))) {
            "La publicación tiene una versión no válida."
        }

        val assets = json.optJSONArray("assets")
            ?: throw IllegalStateException("La publicación no contiene archivos descargables.")
        var apkUrl: String? = null
        var apkName: String? = null
        var expectedDigest: String? = null
        var checksumUrl: String? = null

        for (index in 0 until assets.length()) {
            val asset = assets.getJSONObject(index)
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (name.equals("SHA256SUMS.txt", ignoreCase = true)) {
                checksumUrl = url.takeIf { isAllowedDownloadUrl(it) }
            }
            if (name.endsWith(".apk", ignoreCase = true) && apkUrl == null) {
                apkUrl = url.takeIf { isAllowedDownloadUrl(it) }
                apkName = name
                val digest = asset.optString("digest")
                expectedDigest = digest.takeIf { it.startsWith("sha256:", true) }
                    ?.substringAfter(':')?.lowercase(Locale.ROOT)
            }
        }

        val finalApkUrl = apkUrl
            ?: throw IllegalStateException("La publicación no contiene un APK descargable desde GitHub.")
        val finalApkName = apkName ?: throw IllegalStateException("No se pudo identificar el APK.")
        val checksum = expectedDigest?.takeIf { isValidSha256(it) }
            ?: checksumUrl?.let { parseChecksum(readText(it, MAX_CHECKSUM_BYTES), finalApkName) }
            ?: throw IllegalStateException("No se encontró una suma SHA-256 válida para el APK.")

        return ReleaseInfo(
            version = version,
            apkUrl = finalApkUrl,
            notes = json.optString("body"),
            sha256 = checksum,
            apkName = finalApkName
        )
    }

    fun isNewer(remote: String, local: String): Boolean {
        fun parts(value: String) = Regex("\\d+").findAll(value)
            .map { it.value.toIntOrNull() ?: 0 }.toList()
        val a = parts(remote)
        val b = parts(local)
        for (index in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    fun isAllowedDownloadUrl(value: String): Boolean = runCatching {
        val url = URL(value)
        url.protocol.equals("https", true) &&
            url.userInfo == null &&
            url.port.let { it == -1 || it == 443 } &&
            url.host.lowercase(Locale.ROOT) in setOf(
                "github.com",
                "release-assets.githubusercontent.com",
                "objects.githubusercontent.com"
            )
    }.getOrDefault(false)

    internal fun isValidSha256(value: String): Boolean =
        value.matches(Regex("(?i)[a-f0-9]{64}"))

    internal fun parseChecksum(contents: String, expectedName: String): String? {
        for (line in contents.lineSequence()) {
            val match = Regex("^\\s*([a-fA-F0-9]{64})\\s+\\*?(.+?)\\s*$").matchEntire(line)
                ?: continue
            if (match.groupValues[2] == expectedName) return match.groupValues[1].lowercase(Locale.ROOT)
        }
        return null
    }

    fun downloadApk(
        url: String,
        destination: File,
        expectedSha256: String,
        onProgress: (Long, Long) -> Unit
    ): File {
        require(isAllowedDownloadUrl(url)) { "La dirección de descarga no pertenece a un servidor oficial permitido." }
        require(isValidSha256(expectedSha256)) { "La suma SHA-256 esperada no es válida." }
        destination.parentFile?.mkdirs()
        val temporary = File(destination.parentFile ?: File("."), destination.name + ".part")
        if (temporary.exists()) temporary.delete()

        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var received = 0L
            val connection = openDownloadConnection(url)
            try {
                val total = connection.contentLength.toLong()
                if (total > MAX_APK_BYTES) throw IllegalStateException("El APK supera el tamaño máximo permitido.")
                connection.inputStream.use { input ->
                    temporary.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            received += count
                            if (received > MAX_APK_BYTES) {
                                throw IllegalStateException("El APK supera el tamaño máximo permitido.")
                            }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            onProgress(received, total)
                        }
                    }
                }
                if (total > 0L && received != total) {
                    throw IllegalStateException("La descarga quedó incompleta.")
                }
            } finally {
                connection.disconnect()
            }

            if (!temporary.isFile || received < 4L) {
                throw IllegalStateException("El archivo descargado está vacío o incompleto.")
            }
            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualSha256.equals(expectedSha256, ignoreCase = true)) {
                throw SecurityException("La suma SHA-256 no coincide. Se canceló la instalación por seguridad.")
            }
            temporary.inputStream().use { input ->
                if (input.read() != 0x50 || input.read() != 0x4b) {
                    throw SecurityException("El archivo recibido no parece ser un paquete APK válido.")
                }
            }
            if (destination.exists() && !destination.delete()) {
                throw IllegalStateException("No se pudo reemplazar la descarga anterior.")
            }
            if (!temporary.renameTo(destination)) {
                throw IllegalStateException("No se pudo finalizar de forma segura el archivo descargado.")
            }
            return destination
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        }
    }


    fun validateDownloadedApk(context: Context, apkFile: File, expectedVersionName: String) {
        val packageManager = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
            else PackageManager.GET_SIGNATURES
        val downloaded = packageManager.getPackageArchiveInfo(apkFile.absolutePath, flags)
            ?: throw SecurityException("Android no reconoce el archivo descargado como un APK instalable.")
        if (downloaded.packageName != context.packageName) {
            throw SecurityException("El APK pertenece a otra aplicación. Se canceló la instalación.")
        }
        if (downloaded.versionName != expectedVersionName) {\n            throw SecurityException("La versión del APK no coincide con la publicación consultada.")\n        }\n        val downloadedVersion = if (Build.VERSION.SDK_INT >= 28) downloaded.longVersionCode
            else downloaded.versionCode.toLong()
        if (downloadedVersion <= BuildConfig.VERSION_CODE.toLong()) {
            throw SecurityException("El APK no contiene una versión superior a la instalada.")
        }
        val installed = packageManager.getPackageInfo(context.packageName, flags)
        val downloadedSigners = if (Build.VERSION.SDK_INT >= 28) downloaded.signingInfo?.apkContentsSigners
            else downloaded.signatures
        val installedSigners = if (Build.VERSION.SDK_INT >= 28) installed.signingInfo?.apkContentsSigners
            else installed.signatures
        if (downloadedSigners.isNullOrEmpty() || installedSigners.isNullOrEmpty()) {
            throw SecurityException("No se pudo verificar el certificado de firma del APK.")
        }
        val sameSigner = if (Build.VERSION.SDK_INT >= 28) {
            downloadedSigners.size == installedSigners.size &&
                downloadedSigners.all { signer ->
                    packageManager.hasSigningCertificate(
                        context.packageName,
                        signer.toByteArray(),
                        PackageManager.CERT_INPUT_RAW_X509
                    )
                }
        } else {
            downloadedSigners.map { sha256(it.toByteArray()) }.toSet() ==
                installedSigners.map { sha256(it.toByteArray()) }.toSet()
        }
        if (!sameSigner) {
            throw SecurityException("La firma digital del APK no coincide con la aplicación instalada. No se instalará.")
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun readJson(url: String): JSONObject =
        JSONObject(readText(url, 2L * 1024L * 1024L, apiRequest = true))

    private fun readText(url: String, maxBytes: Long, apiRequest: Boolean = false): String {
        val connection = openDownloadConnection(url, apiRequest)
        try {
            val length = connection.contentLength.toLong()
            if (length > maxBytes) throw IllegalStateException("La respuesta del servidor es demasiado grande.")
            val output = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                var received = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    received += count
                    if (received > maxBytes) throw IllegalStateException("La respuesta del servidor es demasiado grande.")
                    output.write(buffer, 0, count)
                }
            }
            return output.toString(Charsets.UTF_8.name())
        } finally {
            connection.disconnect()
        }
    }

    private fun openDownloadConnection(initialUrl: String, apiRequest: Boolean = false): HttpURLConnection {
        var current = URL(initialUrl)
        repeat(MAX_REDIRECTS + 1) { redirect ->
            val allowed = if (apiRequest && redirect == 0) {
                current.protocol == "https" && current.host.equals("api.github.com", true)
            } else {
                isAllowedDownloadUrl(current.toString())
            }
            if (!allowed) throw SecurityException("Se bloqueó una conexión o redirección a un servidor no permitido.")

            val connection = (current.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Facturas-Rapidas-Android")
                setRequestProperty("Accept", if (apiRequest) "application/vnd.github+json" else "*/*")
            }
            val code = connection.responseCode
            if (code in 200..299) return connection
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank() || redirect == MAX_REDIRECTS) {
                    throw IllegalStateException("La descarga contiene demasiadas redirecciones o una ubicación inválida.")
                }
                current = URL(current, location)
            } else {
                connection.disconnect()
                throw IllegalStateException("GitHub respondió $code al solicitar el archivo.")
            }
        }
        throw IllegalStateException("No se pudo establecer una conexión segura con GitHub.")
    }
}
