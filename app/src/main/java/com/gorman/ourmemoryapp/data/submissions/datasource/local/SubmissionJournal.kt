package com.gorman.ourmemoryapp.data.submissions.datasource.local

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import androidx.core.net.toUri
import com.google.gson.Gson
import com.gorman.ourmemoryapp.data.submissions.model.StoredSubmission
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SubmissionJournal @Inject constructor(
    @ApplicationContext context: Context,
    private val compressor: PhotoCompressor
) {
    private val directory = File(context.noBackupFilesDir, "submissions")
    private val gson = Gson()

    private fun draftFile(owner: String, veteranId: String): AtomicFile {
        val key = gson.toJson(listOf(owner, veteranId))
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        return AtomicFile(File(directory, digest.joinToString("") { "%02x".format(it) } + ".json"))
    }

    @Synchronized
    fun load(owner: String, veteranId: String): StoredSubmission =
        try {
            gson.fromJson(draftFile(owner, veteranId).readFully().decodeToString(), StoredSubmission::class.java)
        } catch (_: FileNotFoundException) {
            StoredSubmission()
        }

    @Synchronized
    fun save(owner: String, veteranId: String, draft: StoredSubmission) {
        val file = draftFile(owner, veteranId)
        val output = file.startWrite()
        try {
            output.write(gson.toJson(draft).encodeToByteArray())
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
    }

    fun importPhoto(uri: Uri): String {
        check(directory.isDirectory || directory.mkdirs())
        val photo = AtomicFile(File(directory, UUID.randomUUID().toString() + ".jpg"))
        val bytes = compressor.compress(uri)
        val output = photo.startWrite()
        try {
            output.write(bytes)
            photo.finishWrite(output)
        } catch (error: Exception) {
            photo.failWrite(output)
            throw error
        }
        return Uri.fromFile(photo.baseFile).toString()
    }

    fun deletePhoto(uri: String) {
        val path = uri.toUri().path ?: return
        val file = File(path)
        if (file.parentFile == directory && file.extension == "jpg") AtomicFile(file).delete()
    }

    fun delete(owner: String, veteranId: String) = draftFile(owner, veteranId).delete()
}
