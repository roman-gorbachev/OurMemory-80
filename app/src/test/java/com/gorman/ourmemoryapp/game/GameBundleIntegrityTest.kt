package com.gorman.ourmemoryapp.game

import com.google.gson.Gson
import com.gorman.ourmemoryapp.ui.game.bridge.GameBridgeProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class GameBundleIntegrityTest {

    private val gson = Gson()

    @Test
    fun verifiesBundleManifestAndFileHashes() {
        val bundleDir = locateBundleDir()
        assertTrue(bundleDir.isDirectory)
        val manifestFile = File(bundleDir, MANIFEST_FILE)
        assertTrue(manifestFile.isFile)
        val manifest = gson.fromJson(manifestFile.readText(), BundleManifest::class.java)
        assertEquals(GameBridgeProtocol.PROTOCOL_VERSION, manifest.protocolVersion)
        assertTrue(manifest.files.isNotEmpty())
        val sortedEntries = manifest.files.entries.sortedBy { it.key }
        for ((relativePath, expectedHash) in sortedEntries) {
            val file = File(bundleDir, relativePath)
            assertTrue(relativePath, file.isFile)
            assertEquals(relativePath, expectedHash, sha256(file.readBytes()))
        }
        val summary = sortedEntries.joinToString("\n") { "${it.key}:${it.value}" }
        assertEquals(manifest.bundleHash, sha256(summary.toByteArray()))
    }

    private fun locateBundleDir(): File {
        val candidates = listOf(
            File("src/main/assets/${GameBridgeProtocol.ASSET_DIRECTORY}"),
            File("app/src/main/assets/${GameBridgeProtocol.ASSET_DIRECTORY}")
        )
        return candidates.firstOrNull { it.isDirectory } ?: candidates.first()
    }

    private fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance(SHA256_ALGORITHM).digest(bytes)
        return digest.joinToString("") { HEX_FORMAT.format(it) }
    }

    private data class BundleManifest(
        val protocolVersion: Int = 0,
        val bundleVersion: String = "",
        val bundleHash: String = "",
        val files: Map<String, String> = emptyMap()
    )

    companion object {
        private const val MANIFEST_FILE = "manifest.json"
        private const val SHA256_ALGORITHM = "SHA-256"
        private const val HEX_FORMAT = "%02x"
    }
}
