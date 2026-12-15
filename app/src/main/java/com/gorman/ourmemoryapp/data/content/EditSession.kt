package com.gorman.ourmemoryapp.data.content

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.gorman.ourmemoryapp.data.firebase.EditVersion
import com.gorman.ourmemoryapp.data.firebase.VeteranEditorialDataSource
import com.gorman.ourmemoryapp.domain.models.VeteranEditorial
import com.gorman.ourmemoryapp.ui.details.models.Reward
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await

private val stopLanguages = setOf("be", "en", "zh")

private fun validate(path: String) {
    require(path.substringBefore('/') in setOf("Veterans", "Burials", "Tours"))
    com.gorman.ourmemoryapp.data.firebase.validKey(path.substringAfter('/', ""))
    if (path.startsWith("Veterans/")) require(path.substringAfter("Veterans/veteran", "").isNotBlank())
}

class EditSession(private val root: DatabaseReference, private val auth: FirebaseAuth) {
    private val owner = auth.currentUser?.uid

    private fun verifyOwner() {
        check(owner != null && auth.currentUser?.uid == owner)
    }

    private val gson = Gson()
    private var original = emptyMap<String, JsonElement>()
    private var initial = emptyMap<String, JsonElement>()
    private var opened: String? = null
    private var revision = 0L
    private var choice: CompletableDeferred<Boolean?>? = null
    val conflict = MutableStateFlow<List<String>?>(null)

    fun choose(local: Boolean?) {
        choice?.complete(local)
    }

    private fun fields(model: Any, metadata: VeteranEditorial?): Map<String, JsonElement> {
        val record = gson.toJsonTree(model).asJsonObject
        if (metadata != null) {
            if (metadata.comment.isNotBlank()) record.addProperty("comment", metadata.comment)
            record.add("links", gson.toJsonTree(metadata.links.filterKeys { it in LANGUAGES }))
        }
        val result = mutableMapOf<String, JsonElement>()
        fun walk(prefix: String, value: JsonElement) {
            if (value.isJsonObject) {
                value.asJsonObject.entrySet().forEach { (key, child) ->
                    walk(if (prefix.isEmpty()) key else "$prefix/$key", child)
                }
            } else if (!value.isJsonNull && !(value.isJsonArray && value.asJsonArray.size() == 0)) {
                result[prefix] = value
            }
        }
        walk("", record)
        return result
    }

    private suspend fun version(path: String) =
        EditVersion.parse(root.child("EditVersions/$path").get().await().value)

    private suspend fun read(path: String, editorialId: String?): Triple<Long, DataSnapshot, VeteranEditorial?> {
        repeat(MAX_ATTEMPTS) {
            val before = version(path)
            val snapshot = root.child(path).get().await()
            check(snapshot.exists())
            val metadata = editorialId?.let { VeteranEditorialDataSource(root).load(it) }
            if (version(path) == before) return Triple(before, snapshot, metadata)
        }
        error("Concurrent edits")
    }

    suspend fun <T : Any> open(path: String, type: Class<T>, editorialId: String? = null): Pair<T, VeteranEditorial?> {
        validate(path)
        verifyOwner()
        val (before, snapshot, metadata) = read(path, editorialId)
        val model = requireNotNull(snapshot.getValue(type))
        check(snapshot.child("id").value == (editorialId ?: path.substringAfter('/')))
        original = fields(requireNotNull(snapshot.value), metadata)
        opened = path
        revision = before
        return model to metadata
    }

    fun baseline(model: Any, metadata: VeteranEditorial? = null) {
        initial = fields(model, metadata)
    }

    private suspend fun select(
        keys: Set<String>,
        own: Map<String, JsonElement>,
        latest: Map<String, JsonElement>
    ): Boolean {
        val request = CompletableDeferred<Boolean?>()
        choice = request
        conflict.value = listOf(original, own, latest).map { values ->
            keys.joinToString("\n") { "$it: ${values[it] ?: "-"}" }
        }
        return try {
            checkNotNull(request.await())
        } finally {
            choice = null
            conflict.value = null
        }
    }

    private fun localValues(
        draft: Map<String, JsonElement>,
        latest: Map<String, JsonElement>,
        dirty: List<String>
    ): Map<String, JsonElement> {
        val own = original.toMutableMap()
        dirty.forEach { key -> draft[key]?.let { own[key] = it } ?: own.remove(key) }
        if ("rewards" in dirty) {
            val known = Reward.entries.map { it.id.toString() }.toSet()
            val unknown = latest["rewards"]?.asString.orEmpty().split(",")
                .filter { it.isNotBlank() && it.trim() !in known }
            val combined = listOfNotNull(draft["rewards"]?.asString?.takeIf { it.isNotEmpty() }) + unknown
            own["rewards"] = gson.toJsonTree(combined.joinToString(","))
        }
        return own
    }

    private suspend fun merge(draft: Map<String, JsonElement>, latest: Map<String, JsonElement>): Map<String, Any?> {
        val dirty = (initial.keys + draft.keys).filter { initial[it] != draft[it] }
        val own = localValues(draft, latest, dirty)
        val changes = mutableMapOf<String, Any?>()
        val groups = (original.keys + own.keys + latest.keys).groupBy(::editGroup)
        for (name in dirty.map(::editGroup).distinct()) {
            val keys = groups[name].orEmpty().toSet()
            val changed = keys.filter { latest[it] != own[it] }
            val conflict = changed.isNotEmpty() && keys.any { original[it] != latest[it] }
            if (conflict && !select(keys, own, latest)) continue
            changed.forEach { key ->
                changes[key] = own[key]?.let { gson.fromJson(it, Any::class.java) }
            }
        }
        return changes
    }

    suspend fun save(
        path: String,
        model: Any,
        metadata: VeteranEditorial? = null,
        stopIndices: List<Int?> = emptyList()
    ) {
        validate(path)
        verifyOwner()
        check(path.substringAfter('/').isNotBlank() && (opened == null || opened == path))
        val id = path.substringAfter('/').removePrefix("veteran")
        val versionPath = "EditVersions/$path"
        if (opened == null) {
            check(!root.child(path).get().await().exists() && version(path) == 0L)
            val creation = mutableMapOf<String, Any?>(path to model, versionPath to 1L)
            if (metadata != null) {
                val comment = metadata.comment.takeIf { it.isNotBlank() }
                creation["${VeteranEditorialDataSource.notePath(id)}/comment"] = comment
                creation[VeteranEditorialDataSource.linksPath(id)] = metadata.links.takeIf { it.isNotEmpty() }
            }
            verifyOwner()
            root.updateChildren(creation).await()
            return
        }
        val source = fields(model, metadata)
        val draft = source.toMutableMap()
        if (draft["stops"] != initial["stops"] && stopIndices.isNotEmpty()) {
            draft["stops"] = source.getValue("stops").deepCopy()
            preserveStops(draft, stopIndices, original["stops"])
        }
        repeat(MAX_ATTEMPTS) {
            val (before, snapshot, editorial) = read(path, id.takeIf { metadata != null })
            check(before >= revision && snapshot.child("id").value == original["id"]?.asString)
            val latest = fields(requireNotNull(snapshot.value), editorial)
            val merged = merge(draft, latest).toMutableMap()
            rebaseStops(merged, source, latest, stopIndices)
            val changes = merged.mapKeys { (key, _) ->
                when {
                    key == "comment" -> "${VeteranEditorialDataSource.notePath(id)}/comment"
                    key.startsWith("links/") -> VeteranEditorialDataSource.linksPath(id) + key.removePrefix("links")
                    else -> "$path/$key"
                }
            }
            verifyOwner()
            if (changes.isEmpty() || commit(path, changes, before)) return
        }
        error("Concurrent edits")
    }

    private fun rebaseStops(
        merged: MutableMap<String, Any?>,
        source: Map<String, JsonElement>,
        latest: Map<String, JsonElement>,
        stopIndices: List<Int?>
    ) {
        if ("stops" in merged && latest["stops"] != original["stops"]) {
            val rebased = source.toMutableMap()
            rebased["stops"] = source.getValue("stops").deepCopy()
            val indices = StopSources.rebase(stopIds(original), stopIds(latest), stopIndices)
            preserveStops(rebased, indices, latest["stops"])
            val stops = rebased.getValue("stops")
            if (stops == latest["stops"]) {
                merged.remove("stops")
            } else {
                merged["stops"] = gson.fromJson(stops, Any::class.java)
            }
        }
    }

    private suspend fun commit(path: String, changes: Map<String, Any?>, before: Long): Boolean =
        try {
            root.updateChildren(changes + ("EditVersions/$path" to (before + 1L))).await()
            true
        } catch (error: com.google.firebase.database.DatabaseException) {
            if (version(path) == before) throw error
            false
        }

    suspend fun delete(path: String, veteranId: String? = null) {
        validate(path)
        verifyOwner()
        check(opened == path && version(path) == revision)
        val updates = mutableMapOf<String, Any?>(path to null, "EditVersions/$path" to (revision + 1L))
        if (veteranId != null) {
            updates[VeteranEditorialDataSource.notePath(veteranId)] = null
            updates[VeteranEditorialDataSource.linksPath(veteranId)] = null
        }
        verifyOwner()
        root.updateChildren(updates).await()
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
        val LANGUAGES = setOf("ru", "be", "en", "zh")
    }
}

private fun editGroup(key: String): String = when (key.substringAfterLast('/')) {
    "latitude", "longitude" -> "coordinates"
    "category", "secondaryCategory" -> "categories"
    "baseInfo", "allInfo", "veteransInfo" -> "links/" + key.substringAfter('/', "ru").substringBefore('/')
    else -> key
}

private fun stopIds(values: Map<String, JsonElement>) =
    values.getValue("stops").asJsonArray.map { it.asJsonObject.get("burialId").asString }

private fun preserveStops(
    local: MutableMap<String, JsonElement>,
    indices: List<Int?>,
    sourceStops: JsonElement?
) {
    val raw = sourceStops?.asJsonArray ?: return
    val stops = local["stops"]?.asJsonArray ?: return
    indices.forEachIndexed { index, source ->
        if (source != null) {
            val prior = raw[source].asJsonObject.deepCopy()
            val edited = stops[index].asJsonObject
            val texts = prior.getAsJsonObject("translations") ?: com.google.gson.JsonObject()
            stopLanguages.forEach { language ->
                val translation = texts.getAsJsonObject(language) ?: com.google.gson.JsonObject()
                translation.remove("text")
                translation.remove("audioUrl")
                edited.getAsJsonObject("translations")?.getAsJsonObject(language)?.entrySet()?.forEach {
                    translation.add(it.key, it.value)
                }
                if (translation.size() > 0) texts.add(language, translation) else texts.remove(language)
            }
            prior.add("translations", texts)
            edited.entrySet().filterNot { it.key == "translations" }.forEach { prior.add(it.key, it.value) }
            stops.set(index, prior)
        }
    }
}
