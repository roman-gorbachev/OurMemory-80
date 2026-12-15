package com.gorman.ourmemoryapp.ui.admin.moderation.viewmodels

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gorman.ourmemoryapp.domain.models.ModerationDeniedException
import com.gorman.ourmemoryapp.domain.models.Screen
import com.gorman.ourmemoryapp.domain.models.Submission
import com.gorman.ourmemoryapp.domain.models.SubmissionAnalysis
import com.gorman.ourmemoryapp.domain.models.SubmissionAnalysisInput
import com.gorman.ourmemoryapp.domain.models.SubmissionApproval
import com.gorman.ourmemoryapp.domain.models.SubmissionClosedException
import com.gorman.ourmemoryapp.domain.models.Veteran
import com.gorman.ourmemoryapp.domain.models.VeteranInfoFormat
import com.gorman.ourmemoryapp.domain.repository.ModerationRepository
import com.gorman.ourmemoryapp.domain.repository.SubmissionAnalysisRepository
import com.gorman.ourmemoryapp.domain.repository.VeteransRepository
import com.gorman.ourmemoryapp.ui.admin.moderation.models.ReviewFailure
import com.gorman.ourmemoryapp.ui.admin.moderation.models.ReviewPhotoUi
import com.gorman.ourmemoryapp.ui.admin.moderation.models.SubmissionReviewUiIntent
import com.gorman.ourmemoryapp.ui.admin.moderation.models.SubmissionReviewUiState
import com.gorman.ourmemoryapp.ui.common.models.toDisplayDate
import com.gorman.ourmemoryapp.ui.details.models.parseRewards
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SubmissionReviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val moderationRepository: ModerationRepository,
    private val veteransRepository: VeteransRepository,
    private val analysisRepository: SubmissionAnalysisRepository
) : ViewModel() {

    private val reviewerUid = moderationRepository.reviewerUid
    private val submissionId = savedStateHandle.get<String>(Screen.AdminSubmissionScreen.SUBMISSION_ID_ARG).orEmpty()
    private val form = MutableStateFlow(ReviewForm())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val loadedSubmission = flow { emitAll(moderationRepository.observeSubmission(submissionId)) }
        .mapLatest { Result.success(loadSubmission(it)) }
        .catch { emit(Result.failure(it)) }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), replay = 1)

    val uiState = observeSubmissionReviewUiState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SubmissionReviewUiState.Loading
    )

    fun onUiIntent(intent: SubmissionReviewUiIntent) {
        when (intent) {
            is SubmissionReviewUiIntent.OnTextChange -> form.update { it.copy(editedText = intent.text) }
            is SubmissionReviewUiIntent.OnReplyChange -> form.update { it.copy(reply = intent.reply) }
            is SubmissionReviewUiIntent.OnPhotoToggle -> form.update { state ->
                val deselected = state.deselectedIndices
                state.copy(
                    deselectedIndices = if (intent.index in deselected) {
                        deselected - intent.index
                    } else {
                        deselected + intent.index
                    }
                )
            }
            is SubmissionReviewUiIntent.OnApproveClick -> approve(intent.photoCaption)
            SubmissionReviewUiIntent.OnRejectClick -> reject()
            is SubmissionReviewUiIntent.OnAnalyzeClick -> analyze(intent.rewardNames)
            SubmissionReviewUiIntent.OnUseSuggestedTextClick -> form.update { state ->
                state.copy(editedText = state.analysis?.suggestedText ?: state.editedText)
            }
            SubmissionReviewUiIntent.OnUseSuggestedReplyClick -> form.update { state ->
                state.copy(reply = state.analysis?.suggestedReply ?: state.reply)
            }
        }
    }

    private suspend fun loadSubmission(submission: Submission): LoadedSubmission {
        val veteranName = runCatching {
            veteransRepository.getAllVeterans().firstOrNull { it.id == submission.veteranId }?.name
        }.getOrNull()
        return LoadedSubmission(
            submission = submission,
            veteranName = veteranName ?: submission.veteranId,
            photoUrls = moderationRepository.resolvePhotoUrls(submission.photoPaths)
        )
    }

    private fun observeSubmissionReviewUiState() = combine(loadedSubmission, form) { result, form ->
        val loaded = result.getOrThrow()
        SubmissionReviewUiState.Success(
            veteranName = loaded.veteranName,
            contact = loaded.submission.contact,
            date = loaded.submission.createdAt.toDisplayDate(),
            text = form.editedText ?: loaded.submission.text,
            reply = form.reply ?: loaded.submission.reply,
            photos = loaded.photoUrls
                .mapIndexed { index, url ->
                    ReviewPhotoUi(url = url, isSelected = url.isNotBlank() && index !in form.deselectedIndices)
                }
                .toPersistentList(),
            status = loaded.submission.status,
            isProcessing = form.isProcessing,
            failure = form.failure,
            isFinished = form.isFinished,
            analysis = form.analysis,
            isAnalyzing = form.isAnalyzing,
            analysisFailed = form.analysisFailed
        )
    }.catch<SubmissionReviewUiState> { error ->
        Log.e(LOG_TAG, "Failed to load submission " + error.javaClass.simpleName)
        emit(SubmissionReviewUiState.Error)
    }

    private fun approve(photoCaption: String) {
        val loaded = loadedSubmission.replayCache.firstOrNull()?.getOrNull() ?: return
        val state = form.value
        runDecision {
            moderationRepository.approve(
                SubmissionApproval(
                    submission = loaded.submission,
                    editedText = state.editedText ?: loaded.submission.text,
                    approvedPhotoUrls = loaded.selected(state),
                    photoCaption = photoCaption,
                    reply = state.reply ?: loaded.submission.reply
                )
            )
        }
    }

    private fun analyze(rewardNames: Map<Int, String>) {
        val loaded = loadedSubmission.replayCache.firstOrNull()?.getOrNull() ?: return
        if (form.value.isAnalyzing) return
        form.update { it.copy(isAnalyzing = true, analysisFailed = false) }
        val state = form.value
        viewModelScope.launch {
            runCatching {
                val veteran = veteransRepository.getOriginalVeterans()
                    .firstOrNull { it.id == loaded.submission.veteranId } ?: Veteran()
                analysisRepository.analyze(
                    analysisInput(
                        veteran = veteran,
                        loaded = loaded,
                        text = state.editedText ?: loaded.submission.text,
                        photoUrls = loaded.selected(state),
                        rewardNames = rewardNames
                    )
                )
            }.onSuccess { analysis ->
                val current = loadedSubmission.replayCache.lastOrNull()?.getOrNull()
                form.update {
                    val fresh = current == loaded && it.editedText == state.editedText &&
                        it.deselectedIndices == state.deselectedIndices && !it.isFinished
                    it.copy(isAnalyzing = false, analysis = analysis.takeIf { fresh })
                }
            }.onFailure { error ->
                Log.e(LOG_TAG, "Failed to analyze submission " + error.javaClass.simpleName)
                form.update { it.copy(isAnalyzing = false, analysisFailed = true) }
            }
        }
    }

    private fun analysisInput(
        veteran: Veteran,
        loaded: LoadedSubmission,
        text: String,
        photoUrls: List<String>,
        rewardNames: Map<Int, String>
    ) = SubmissionAnalysisInput(
        veteranName = veteran.name.ifBlank { loaded.veteranName },
        years = veteran.years,
        birthDate = veteran.birthDate,
        deathDate = veteran.deathDate,
        biography = veteran.allInfo.ifBlank { veteran.baseInfo },
        rewards = parseRewards(veteran.rewards).mapNotNull { rewardNames[it.reward.id] },
        cardMaterials = veteran.veteransInfo.filter { !VeteranInfoFormat.isMedia(it) },
        submissionText = text,
        photoUrls = photoUrls
    )

    private fun reject() {
        val reply = form.value.reply ?: loadedSubmission.replayCache.firstOrNull()?.getOrNull()?.submission?.reply
        runDecision { moderationRepository.reject(submissionId, reply.orEmpty()) }
    }

    private fun runDecision(decision: suspend () -> Unit) {
        if (form.value.isProcessing || form.value.isFinished) return
        val submission = loadedSubmission.replayCache.lastOrNull()?.getOrNull()?.submission
        if (submission?.status != com.gorman.ourmemoryapp.domain.models.ModerationStatus.PENDING) {
            form.update { it.copy(failure = ReviewFailure.CLOSED) }
            return
        }
        form.update { it.copy(isProcessing = true, failure = null) }
        viewModelScope.launch {
            runCatching {
                if (moderationRepository.reviewerUid != reviewerUid) throw ModerationDeniedException()
                decision()
            }
                .onSuccess { form.update { it.copy(isProcessing = false, isFinished = true) } }
                .onFailure { error ->
                    Log.e(LOG_TAG, "Failed to moderate submission " + error.javaClass.simpleName)
                    val failure = if (error is SubmissionClosedException) {
                        ReviewFailure.CLOSED
                    } else if (error is ModerationDeniedException) {
                        ReviewFailure.NO_PERMISSION
                    } else {
                        ReviewFailure.NETWORK
                    }
                    form.update { it.copy(isProcessing = false, failure = failure) }
                }
        }
    }

    private data class LoadedSubmission(
        val submission: Submission,
        val veteranName: String,
        val photoUrls: List<String>
    ) {
        fun selected(form: ReviewForm) = photoUrls.filterIndexed { index, url ->
            url.isNotBlank() && index !in form.deselectedIndices
        }
    }

    private data class ReviewForm(
        val editedText: String? = null,
        val reply: String? = null,
        val deselectedIndices: Set<Int> = emptySet(),
        val isProcessing: Boolean = false,
        val failure: ReviewFailure? = null,
        val isFinished: Boolean = false,
        val analysis: SubmissionAnalysis? = null,
        val isAnalyzing: Boolean = false,
        val analysisFailed: Boolean = false
    )

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L
        private const val LOG_TAG = "SubmissionReviewViewModel"
    }
}
