package com.gorman.ourmemoryapp.ui.admin.veterans.viewmodels

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.domain.models.BiographyLink
import com.gorman.ourmemoryapp.domain.models.Screen
import com.gorman.ourmemoryapp.domain.models.Veteran
import com.gorman.ourmemoryapp.domain.repository.BurialsRepository
import com.gorman.ourmemoryapp.domain.repository.ContentEditorRepository
import com.gorman.ourmemoryapp.domain.repository.MediaRepository
import com.gorman.ourmemoryapp.domain.repository.VeteransRepository
import com.gorman.ourmemoryapp.ui.admin.common.models.moved
import com.gorman.ourmemoryapp.ui.admin.veterans.models.InfoBlock
import com.gorman.ourmemoryapp.ui.admin.veterans.models.VeteranEditorUiIntent
import com.gorman.ourmemoryapp.ui.admin.veterans.models.VeteranEditorUiState
import com.gorman.ourmemoryapp.ui.admin.veterans.models.VeteranForm
import com.gorman.ourmemoryapp.ui.admin.veterans.models.toForm
import com.gorman.ourmemoryapp.ui.admin.veterans.models.toVeteran
import com.gorman.ourmemoryapp.ui.admin.veterans.models.withText
import com.gorman.ourmemoryapp.ui.common.models.BurialUi
import com.gorman.ourmemoryapp.ui.common.models.toExternalModel
import com.gorman.ourmemoryapp.ui.details.models.Reward
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@HiltViewModel
class VeteranEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val veteransRepository: VeteransRepository,
    private val burialsRepository: BurialsRepository,
    private val contentEditorRepository: ContentEditorRepository,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    val edits = contentEditorRepository.editSession()
    private val veteranId =
        savedStateHandle.get<String>(Screen.AdminVeteranEditorScreen.VETERAN_ID_ARG).orEmpty()
    private val isNew = veteranId.isEmpty()
    private val allocation = Mutex()
    private val editedForm = MutableStateFlow<VeteranForm?>(null)
    private val status = MutableStateFlow(EditorStatus())

    private val loadedEditor = flow { emit(runCatching { loadEditor() }) }
        .shareIn(viewModelScope, SharingStarted.Lazily, replay = 1)

    val uiState = observeVeteranEditorUiState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = VeteranEditorUiState.Loading
    )

    fun onUiIntent(intent: VeteranEditorUiIntent) {
        when (intent) {
            is VeteranEditorUiIntent.OnPortraitPicked,
            is VeteranEditorUiIntent.OnAudioPicked,
            VeteranEditorUiIntent.OnAudioRemove,
            is VeteranEditorUiIntent.OnMediaPicked -> onMediaIntent(intent)
            VeteranEditorUiIntent.OnAddParagraph,
            VeteranEditorUiIntent.OnCopyBlocksFromOriginal,
            is VeteranEditorUiIntent.OnBlockChange,
            is VeteranEditorUiIntent.OnBlockMove,
            is VeteranEditorUiIntent.OnBlockRemove -> onBlockIntent(intent)
            VeteranEditorUiIntent.OnSaveClick -> save()
            VeteranEditorUiIntent.OnDeleteConfirm -> delete()
            else -> onFieldIntent(intent)
        }
    }

    private fun onFieldIntent(intent: VeteranEditorUiIntent) {
        when (intent) {
            is VeteranEditorUiIntent.OnCommentChange -> updateForm {
                it.copy(
                editorial = it.editorial.copy(comment = intent.comment)
            )
            }
            is VeteranEditorUiIntent.OnBiographyLinkChange -> changeLink(intent)
            is VeteranEditorUiIntent.OnLanguageChange -> updateForm { it.copy(language = intent.language) }
            is VeteranEditorUiIntent.OnNameChange -> updateForm { form ->
                form.withText { it.copy(name = intent.name) }
            }
            is VeteranEditorUiIntent.OnYearsChange -> updateForm { it.copy(years = intent.years) }
            is VeteranEditorUiIntent.OnCategoryChange -> updateForm { it.copy(category = intent.category.value) }
            is VeteranEditorUiIntent.OnBaseInfoChange -> updateForm { form ->
                form.moveLinks("baseInfo", form.text.baseInfo, intent.text).withText { it.copy(baseInfo = intent.text) }
            }
            is VeteranEditorUiIntent.OnAllInfoChange -> updateForm { form ->
                form.moveLinks("allInfo", form.text.allInfo, intent.text).withText { it.copy(allInfo = intent.text) }
            }
            is VeteranEditorUiIntent.OnRewardCountChange -> changeRewardCount(intent.reward, intent.delta)
            is VeteranEditorUiIntent.OnBirthDateChange -> updateForm { it.copy(birthDate = intent.date) }
            is VeteranEditorUiIntent.OnDeathDateChange -> updateForm { it.copy(deathDate = intent.date) }
            is VeteranEditorUiIntent.OnBurialChange -> updateForm { it.copy(burialId = intent.burialId) }
            else -> Unit
        }
    }

    private fun onMediaIntent(intent: VeteranEditorUiIntent) {
        when (intent) {
            is VeteranEditorUiIntent.OnPortraitPicked -> upload({ uploadPhoto(intent.uri, it) }) { form, url ->
                form.copy(portrait = url)
            }
            is VeteranEditorUiIntent.OnAudioPicked -> upload({ uploadAudio(intent.uri, it) }) { form, url ->
                form.copy(audioUrl = url)
            }
            VeteranEditorUiIntent.OnAudioRemove -> updateForm { it.copy(audioUrl = "") }
            is VeteranEditorUiIntent.OnMediaPicked -> upload({ uploadPhoto(intent.uri, it) }) { form, url ->
                form.withText { text ->
                    text.copy(blocks = (text.blocks + InfoBlock.Media(url = url, caption = "")).toPersistentList())
                }
            }
            else -> Unit
        }
    }

    private fun onBlockIntent(intent: VeteranEditorUiIntent) {
        when (intent) {
            VeteranEditorUiIntent.OnAddParagraph -> updateBlocks { it + InfoBlock.Paragraph("") }
            VeteranEditorUiIntent.OnCopyBlocksFromOriginal -> updateForm { form ->
                form.withText { it.copy(blocks = form.blocks) }
            }
            is VeteranEditorUiIntent.OnBlockChange -> updateForm { form ->
                val before = form.text.blocks[intent.index]
                val after = intent.block
                val updated = if (before is InfoBlock.Paragraph && after is InfoBlock.Paragraph) {
                    form.moveLinks("paragraph", before.text, after.text)
                } else {
                    form
                }
                updated.withText { text ->
                    text.copy(
                        blocks = text.blocks.mapIndexed { index, block ->
                        if (index == intent.index) after else block
                    }.toPersistentList()
                    )
                }
            }
            is VeteranEditorUiIntent.OnBlockMove -> updateBlocks { it.moved(intent.index, intent.offset) }
            is VeteranEditorUiIntent.OnBlockRemove -> updateBlocks { blocks ->
                blocks.filterIndexed { index, _ -> index != intent.index }
            }
            else -> Unit
        }
    }

    private suspend fun loadEditor(): LoadedEditor {
        val burials = runCatching { burialsRepository.getAllBurials() }
            .onFailure { Log.e(LOG_TAG, "Failed to load burials", it) }
            .getOrDefault(emptyList())
        val id = if (isNew) "" else contentEditorRepository.resolveVeteranId(veteranId)
        var veterans = veteransRepository.getOriginalVeterans()
        if (id != veteranId && veterans.none { it.id == id }) {
            veteransRepository.invalidate()
            veterans = veteransRepository.getOriginalVeterans()
        }
        val form = if (isNew) {
            VeteranForm()
        } else {
            edits?.let { session ->
                val (model, metadata) = session.open("Veterans/veteran$id", Veteran::class.java, id)
                model.toForm().copy(editorial = requireNotNull(metadata)).also {
                    session.baseline(it.toVeteran(), metadata)
                }
            } ?: veterans.first { it.id == id }.toForm().copy(editorial = contentEditorRepository.loadVeteranEditorial(id))
        }
        return LoadedEditor(
            form = form,
            burials = burials.map { it.toExternalModel() }.toPersistentList(),
            veterans = veterans
        )
    }

    private fun observeVeteranEditorUiState() = combine(loadedEditor, editedForm, status) { result, form, status ->
        val loaded = result.getOrThrow()
        VeteranEditorUiState.Editing(
            form = form ?: loaded.form,
            burials = loaded.burials,
            isNew = isNew,
            isUploading = status.uploads > 0,
            isSaving = status.isSaving,
            hasFailed = status.hasFailed,
            isClosed = status.isClosed,
            veterans = loaded.veterans
        )
    }.catch<VeteranEditorUiState> { error ->
        Log.e(LOG_TAG, "Failed to open veteran $veteranId", error)
        emit(VeteranEditorUiState.Error)
    }

    private fun currentForm() = editedForm.value ?: loadedEditor.replayCache.firstOrNull()?.getOrNull()?.form

    private fun updateForm(transform: (VeteranForm) -> VeteranForm) {
        val form = currentForm() ?: return
        editedForm.value = transform(form)
    }

    private fun updateBlocks(transform: (List<InfoBlock>) -> List<InfoBlock>) {
        updateForm { form -> form.withText { it.copy(blocks = transform(it.blocks).toPersistentList()) } }
    }

    private fun changeRewardCount(reward: Reward, delta: Int) {
        updateForm { form ->
            val count = ((form.rewards[reward] ?: 0) + delta).coerceAtLeast(0)
            val rewards = if (count == 0) form.rewards - reward else form.rewards + (reward to count)
            form.copy(rewards = rewards.toImmutableMap())
        }
    }

    private fun upload(
        request: suspend MediaRepository.(String) -> String,
        apply: (VeteranForm, String) -> VeteranForm
    ) {
        val form = currentForm() ?: return
        status.update { it.copy(uploads = it.uploads + 1, hasFailed = false) }
        viewModelScope.launch {
            runCatching { mediaRepository.request("$MEDIA_FOLDER/${ensureId()}") }
                .onSuccess { url -> updateForm { apply(it, url) } }
                .onFailure { error ->
                    Log.e(LOG_TAG, "Failed to upload media for ${form.id}", error)
                    status.update { it.copy(hasFailed = true) }
                }
            status.update { it.copy(uploads = it.uploads - 1) }
        }
    }

    private fun save() {
        val form = currentForm() ?: return
        if (!form.isValid) return
        runWrite {
            val veteran = form.copy(id = ensureId()).toVeteran()
            val metadata = form.editorial.copy(
                links = form.editorial.links.mapValues { (language, links) ->
                val translation = veteran.translations[language]
                links.mapNotNull { link ->
                    val sources = when (link.field) {
                        "baseInfo" -> listOf(translation?.baseInfo ?: veteran.baseInfo)
                        "allInfo" -> listOf(translation?.allInfo ?: veteran.allInfo)
                        else -> translation?.veteransInfo ?: veteran.veteransInfo
                    }
                    val source = sources.firstOrNull { it == link.text || it == link.text.trim() }
                    source?.let(link::afterEdit)
                }
            }.filterValues { it.isNotEmpty() }
            )
            if (edits == null) {
                contentEditorRepository.saveVeteran(veteran, metadata)
            } else {
                edits.save("Veterans/veteran${veteran.id}", veteran, metadata)
                veteransRepository.invalidate()
            }
        }
    }

    private suspend fun ensureId(): String = allocation.withLock {
        currentForm()?.id?.takeIf { it.isNotEmpty() } ?: contentEditorRepository.newVeteranId().also { id ->
            updateForm { it.copy(id = id) }
        }
    }

    private fun changeLink(intent: VeteranEditorUiIntent.OnBiographyLinkChange) = updateForm { form ->
        val language = form.language?.key ?: "ru"
        val links = form.editorial.links[language].orEmpty().filterNot {
            it.field == intent.field && it.text == intent.text && it.start < intent.end && intent.start < it.end
        }
        val link = intent.targetId?.let { BiographyLink(intent.field, intent.text, intent.start, intent.end, it) }
        form.copy(
            editorial = form.editorial.copy(links = form.editorial.links + (language to (links + listOfNotNull(link))))
        )
    }

    private fun VeteranForm.moveLinks(field: String, before: String, next: String): VeteranForm {
        val key = language?.key ?: "ru"
        val current = editorial.links[key] ?: return this
        val updated = current.mapNotNull { if (it.field == field && it.text == before) it.afterEdit(next) else it }
        return copy(editorial = editorial.copy(links = editorial.links + (key to updated)))
    }

    private fun delete() {
        if (isNew) return
        val id = currentForm()?.id ?: return
        runWrite {
            if (edits == null) {
                contentEditorRepository.deleteVeteran(id)
            } else {
                edits.delete("Veterans/veteran$id", id)
                veteransRepository.invalidate()
            }
        }
    }

    private fun runWrite(write: suspend () -> Unit) {
        if (status.value.isSaving || status.value.uploads > 0) return
        status.update { it.copy(isSaving = true, hasFailed = false) }
        viewModelScope.launch {
            runCatching { write() }
                .onSuccess { status.update { it.copy(isSaving = false, isClosed = true) } }
                .onFailure { error ->
                    Log.e(LOG_TAG, "Failed to save veteran $veteranId", error)
                    status.update { it.copy(isSaving = false, hasFailed = true) }
                }
        }
    }

    private data class LoadedEditor(
        val form: VeteranForm,
        val burials: ImmutableList<BurialUi>,
        val veterans: List<Veteran>
    )

    private data class EditorStatus(
        val uploads: Int = 0,
        val isSaving: Boolean = false,
        val hasFailed: Boolean = false,
        val isClosed: Boolean = false
    )

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L
        private const val LOG_TAG = "VeteranEditorViewModel"
        private const val MEDIA_FOLDER = "veterans"
    }
}
