package com.empa.facturasrapidas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManagerTest {
    @Test
    fun comparesVersionsNumerically() {
        assertTrue(UpdateManager.isNewer("1.10.0", "1.9.9"))
        assertTrue(UpdateManager.isNewer("2.0.0", "1.99.99"))
        assertFalse(UpdateManager.isNewer("1.0.0", "1.0.0"))
        assertFalse(UpdateManager.isNewer("1.2.0", "1.10.0"))
    }

    @Test
    fun acceptsOnlyOfficialHttpsDownloadHosts() {
        assertTrue(UpdateManager.isAllowedDownloadUrl("https://github.com/owner/repo/releases/download/v1/app.apk"))
        assertTrue(UpdateManager.isAllowedDownloadUrl("https://release-assets.githubusercontent.com/file.apk"))
        assertTrue(UpdateManager.isAllowedDownloadUrl("https://objects.githubusercontent.com/file.apk"))
        assertFalse(UpdateManager.isAllowedDownloadUrl("http://github.com/file.apk"))
        assertFalse(UpdateManager.isAllowedDownloadUrl("https://example.com/file.apk"))
        assertFalse(UpdateManager.isAllowedDownloadUrl("https://github.com.example.com/file.apk"))
        assertFalse(UpdateManager.isAllowedDownloadUrl("https://user@github.com/file.apk"))
    }

    @Test
    fun parsesOnlyTheChecksumForTheExactAssetName() {
        val checksum = "a".repeat(64)
        val file = "Facturas-Rapidas-v1.2.3.apk"
        val manifest = "$checksum  $file\n" + "b".repeat(64) + "  SHA256SUMS.txt"
        assertEquals(checksum, UpdateManager.parseChecksum(manifest, file))
        assertEquals(null, UpdateManager.parseChecksum(manifest, "another.apk"))
    }

    @Test
    fun validatesSha256Format() {
        assertTrue(UpdateManager.isValidSha256("a".repeat(64)))
        assertFalse(UpdateManager.isValidSha256("a".repeat(63)))
        assertFalse(UpdateManager.isValidSha256("g".repeat(64)))
    }
}
