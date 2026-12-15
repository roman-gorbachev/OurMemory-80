package com.gorman.ourmemoryapp.data.firebase

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.gorman.ourmemoryapp.di.annotation.MemoryRoot
import com.gorman.ourmemoryapp.domain.models.BiographyLink
import com.gorman.ourmemoryapp.domain.models.VeteranEditorial
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class VeteranEditorialDataSource @Inject constructor(@param:MemoryRoot private val root: DatabaseReference) {
    suspend fun aliases(): Map<String, String> = root.child(ALIASES).get().await().children
        .mapNotNull { child -> child.key?.let { key -> child.getValue(String::class.java)?.let { key to it } } }
        .toMap()

    suspend fun resolvedIds(ids: Set<String>): Set<String> {
        if (ids.all { it.toLongOrNull() != null }) return ids
        val mapping = aliases()
        return ids.map { mapping[it] ?: it }.toSet()
    }

    suspend fun links(id: String): Map<String, List<BiographyLink>> =
        root.child(linksPath(id)).get().await().children.mapNotNull { language ->
            language.key?.let { key -> key to language.children.mapNotNull { it.toBiographyLink() } }
        }.toMap()

    suspend fun load(id: String) = VeteranEditorial(
        comment = root.child(notePath(id)).child("comment").get().await().getValue(String::class.java).orEmpty(),
        links = links(id)
    )

    suspend fun colors(): Map<String, String> = root.child(NOTES).get().await().children
        .mapNotNull { child ->
            val key = child.key ?: return@mapNotNull null
            child.child("color").getValue(String::class.java)?.let { key.removePrefix("veteran") to it }
        }.toMap()

    suspend fun setColor(id: String, color: String?) {
        root.child(notePath(id)).child("color").setValue(color).await()
    }

    suspend fun allocateId(): String {
        val reference = root.child(SEQUENCE)
        val seed = checkNotNull(reference.get().await().getValue(Long::class.java))
        return suspendCancellableCoroutine { continuation ->
            reference.runTransaction(
                object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val current = currentData.getValue(Long::class.java) ?: seed
                    if (current !in 0 until MAX_ID) return Transaction.abort()
                    currentData.value = current + 1
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                    val id = currentData?.getValue(Long::class.java)
                    if (committed && id != null) {
                        continuation.resume(id.toString())
                    } else {
                        continuation.resumeWithException(
                            error?.toException() ?: IllegalStateException("Veteran ID allocation failed")
                        )
                    }
                }
            },
                false
            )
        }
    }

    private fun DataSnapshot.toBiographyLink(): BiographyLink? {
        val start = child("start").getValue(Int::class.java) ?: return null
        val end = child("end").getValue(Int::class.java) ?: return null
        return BiographyLink(
            field = child("field").getValue(String::class.java).orEmpty(),
            text = child("text").getValue(String::class.java).orEmpty(),
            start = start,
            end = end,
            targetId = child("targetId").getValue(String::class.java).orEmpty()
        )
    }

    companion object {
        private const val NOTES = "VeteranAdminNotes"
        private const val LINKS = "VeteranBiographyLinks"
        private const val ALIASES = "VeteranIdAliases"
        private const val SEQUENCE = "VeteranIdSequence"
        private const val MAX_ID = 9007199254740991L

        fun notePath(id: String) = "$NOTES/${VeteranKeys.forId(id)}"
        fun linksPath(id: String) = "$LINKS/${VeteranKeys.forId(id)}"
    }
}
