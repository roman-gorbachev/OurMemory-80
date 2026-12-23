package com.gorman.ourmemoryapp.ui.game.route.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gorman.ourmemoryapp.R
import com.gorman.ourmemoryapp.domain.game.model.QuestStop
import com.gorman.ourmemoryapp.ui.game.route.models.QuestCheckMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestCheckpointSheet(
    stop: QuestStop,
    mode: QuestCheckMode,
    useBelarusian: Boolean,
    wrongOptionIndex: Int?,
    onAnswer: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val name = if (useBelarusian) stop.titleBe else stop.titleRu
    val story = if (useBelarusian) stop.storyBe else stop.storyRu
    val question = if (useBelarusian) stop.questionBe else stop.questionRu
    val options = if (useBelarusian) stop.optionsBe else stop.optionsRu

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.game_route_checkpoint_reward, mode.points),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = story,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = question,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            options.forEachIndexed { index, option ->
                val isWrong = wrongOptionIndex == index
                OutlinedButton(
                    onClick = { onAnswer(index) },
                    shape = RoundedCornerShape(14.dp),
                    border = if (isWrong) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.error)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = option,
                        color = if (isWrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }
            if (wrongOptionIndex != null) {
                Text(
                    text = stringResource(R.string.game_route_wrong_answer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
