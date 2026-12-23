package com.gorman.ourmemoryapp.ui.game.leaderboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gorman.ourmemoryapp.R
import com.gorman.ourmemoryapp.domain.game.model.LeaderboardEntry
import com.gorman.ourmemoryapp.domain.game.model.LeaderboardNicknameError
import com.gorman.ourmemoryapp.ui.common.ui.CircleIconButton
import com.gorman.ourmemoryapp.ui.game.leaderboard.models.GameLeaderboardUiState
import com.gorman.ourmemoryapp.ui.game.leaderboard.viewmodels.GameLeaderboardViewModel

@Composable
fun GameLeaderboardScreen(
    onBackClick: () -> Unit,
    viewModel: GameLeaderboardViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.start() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LeaderboardHeader(onBackClick = onBackClick)
        if (state.loading) {
            Box(modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "player_panel") {
                    PlayerPublishCard(
                        state = state,
                        onNicknameChange = viewModel::onNicknameChange,
                        onPublish = viewModel::publishCurrentScore
                    )
                }
                if (state.reportSent) {
                    item(key = "report_sent") {
                        Text(
                            text = stringResource(R.string.game_leaderboard_report_sent),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (state.entries.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.game_leaderboard_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                } else {
                    itemsIndexed(state.entries, key = { _, item -> item.uid }) { index, entry ->
                        LeaderboardRow(
                            rank = index + 1,
                            entry = entry,
                            isCurrentUser = entry.uid == state.currentUid,
                            canReport = state.currentUid != null && entry.uid != state.currentUid,
                            onReport = { viewModel.requestReport(entry) }
                        )
                    }
                }
            }
        }
    }

    state.reportingEntry?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::dismissReport,
            title = { Text(text = stringResource(R.string.game_leaderboard_report_title)) },
            text = { Text(text = stringResource(R.string.game_leaderboard_report_msg, target.displayName)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmReport) {
                    Text(text = stringResource(R.string.game_leaderboard_report_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissReport) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun LeaderboardHeader(onBackClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        CircleIconButton(
            painter = painterResource(R.drawable.chevron_left),
            contentDescription = stringResource(R.string.back),
            onClick = onBackClick
        )
        Text(
            text = stringResource(R.string.game_leaderboard_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PlayerPublishCard(
    state: GameLeaderboardUiState,
    onNicknameChange: (String) -> Unit,
    onPublish: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.game_leaderboard_your_score,
                    state.currentScore,
                    state.currentLevel
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            when {
                state.currentUid == null -> Text(
                    text = stringResource(R.string.game_leaderboard_sign_in_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                state.isBanned -> Text(
                    text = stringResource(R.string.game_leaderboard_banned),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                else -> NicknamePublishForm(state, onNicknameChange, onPublish)
            }
        }
    }
}

@Composable
private fun NicknamePublishForm(
    state: GameLeaderboardUiState,
    onNicknameChange: (String) -> Unit,
    onPublish: () -> Unit
) {
    val errorText = when (state.nicknameError) {
        LeaderboardNicknameError.TOO_SHORT_OR_LONG ->
            stringResource(R.string.game_leaderboard_nickname_length_error)
        LeaderboardNicknameError.INVALID_CHARACTERS ->
            stringResource(R.string.game_leaderboard_nickname_chars_error)
        LeaderboardNicknameError.OFFENSIVE ->
            stringResource(R.string.game_leaderboard_nickname_offensive_error)
        null -> null
    }
    OutlinedTextField(
        value = state.nicknameInput,
        onValueChange = onNicknameChange,
        singleLine = true,
        label = { Text(text = stringResource(R.string.game_leaderboard_nickname_label)) },
        isError = errorText != null,
        supportingText = errorText?.let { msg -> { Text(text = msg) } },
        modifier = Modifier.fillMaxWidth()
    )
    Button(
        onClick = onPublish,
        enabled = !state.isPublishing,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = stringResource(R.string.game_leaderboard_publish))
    }
    if (state.publishSuccess) {
        Text(
            text = stringResource(R.string.game_leaderboard_published),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
    if (state.publishFailed) {
        Text(
            text = stringResource(R.string.game_leaderboard_publish_error),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean,
    canReport: Boolean,
    onReport: () -> Unit
) {
    val bgColor = if (isCurrentUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.game_leaderboard_level_badge, entry.level),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = entry.score.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (canReport) {
                TextButton(onClick = onReport) {
                    Text(text = stringResource(R.string.game_leaderboard_report_action))
                }
            }
        }
    }
}
