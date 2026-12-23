package com.gorman.ourmemoryapp.ui.game.route.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gorman.ourmemoryapp.R
import com.gorman.ourmemoryapp.domain.game.model.QuestStop
import com.gorman.ourmemoryapp.ui.common.ui.CircleIconButton
import com.gorman.ourmemoryapp.ui.game.route.models.MemoryRouteUiState
import com.gorman.ourmemoryapp.ui.game.route.models.QuestCheckMode
import com.gorman.ourmemoryapp.ui.game.route.viewmodels.MemoryRouteViewModel
import kotlinx.collections.immutable.toPersistentList

@Composable
fun MemoryRouteScreen(
    onBackClick: () -> Unit,
    onVeteranOpen: (String) -> Unit,
    viewModel: MemoryRouteViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.start() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val useBe = LocalConfiguration.current.locales[0]?.language?.lowercase() == LOCALE_BE
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        val route = state.currentRoute
        if (state.loading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else if (route != null) {
            MemoryRouteMap(
                stops = route.stops.toPersistentList(),
                stopScores = state.stopScores,
                selectedStopIndex = state.selectedStopIndex,
                onStopClick = viewModel::selectStop,
                modifier = Modifier.fillMaxSize()
            )
            RouteTopOverlay(
                state = state,
                useBe = useBe,
                onBackClick = onBackClick,
                onSelectRoute = viewModel::selectRoute,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            state.currentStop?.let { stop ->
                StopActionCard(
                    stop = stop,
                    stopNumber = state.selectedStopIndex + 1,
                    totalStops = route.stops.size,
                    earnedPoints = state.stopScores[stop.id] ?: 0,
                    qrMismatch = state.qrMismatch,
                    useBe = useBe,
                    actions = StopCardActions(
                        onScanQr = viewModel::openQrScanner,
                        onRemoteComplete = viewModel::openRemoteCheckpoint,
                        onDirections = { openWalkingDirections(context, stop, useBe) },
                        onOpenVeteran = { onVeteranOpen(stop.veteranId) }
                    ),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
        val checkpoint = state.activeCheckpoint
        val mode = state.checkpointMode
        if (checkpoint != null && mode != null) {
            QuestCheckpointSheet(
                stop = checkpoint,
                mode = mode,
                useBelarusian = useBe,
                wrongOptionIndex = state.wrongOptionIndex,
                onAnswer = viewModel::answerCheckpoint,
                onDismiss = viewModel::dismissCheckpoint
            )
        }
        if (state.showQrScanner) {
            val stopName = state.currentStop?.let { if (useBe) it.nameBe else it.nameRu }.orEmpty()
            QuestQrScannerOverlay(
                stopName = stopName,
                onClose = viewModel::closeQrScanner,
                onQrScanned = viewModel::onQrScanned
            )
        }
    }
}

@Composable
private fun RouteTopOverlay(
    state: MemoryRouteUiState,
    useBe: Boolean,
    onBackClick: () -> Unit,
    onSelectRoute: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircleIconButton(
                painter = painterResource(R.drawable.chevron_left),
                contentDescription = stringResource(R.string.back),
                onClick = onBackClick
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = stringResource(R.string.game_route_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.routes.forEachIndexed { index, route ->
                FilterChip(
                    selected = index == state.selectedRouteIndex,
                    onClick = { onSelectRoute(index) },
                    label = { Text(text = if (useBe) route.titleBe else route.titleRu) }
                )
            }
        }
    }
}

@Composable
private fun StopActionCard(
    stop: QuestStop,
    stopNumber: Int,
    totalStops: Int,
    earnedPoints: Int,
    qrMismatch: Boolean,
    useBe: Boolean,
    actions: StopCardActions,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.game_route_stop_counter, stopNumber, totalStops),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (earnedPoints > 0) {
                    Text(
                        text = stringResource(R.string.game_route_stop_earned, earnedPoints),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = if (useBe) stop.nameBe else stop.nameRu,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stop.years,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (qrMismatch) {
                Text(
                    text = stringResource(R.string.game_route_qr_mismatch),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = actions.onScanQr,
                    enabled = earnedPoints < QuestCheckMode.QR_POINTS,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.game_route_scan_qr))
                }
                OutlinedButton(
                    onClick = actions.onRemoteComplete,
                    enabled = earnedPoints == 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.game_route_remote))
                }
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = actions.onDirections) {
                    Text(text = stringResource(R.string.game_route_directions))
                }
                TextButton(onClick = actions.onOpenVeteran) {
                    Text(text = stringResource(R.string.game_route_open_veteran))
                }
            }
        }
    }
}

private fun openWalkingDirections(context: Context, stop: QuestStop, useBe: Boolean) {
    val label = Uri.encode(if (useBe) stop.nameBe else stop.nameRu)
    val uri = Uri.parse("geo:${stop.latitude},${stop.longitude}?q=${stop.latitude},${stop.longitude}($label)")
    val intent = Intent(Intent.ACTION_VIEW, uri)
    runCatching { context.startActivity(intent) }
}

private data class StopCardActions(
    val onScanQr: () -> Unit,
    val onRemoteComplete: () -> Unit,
    val onDirections: () -> Unit,
    val onOpenVeteran: () -> Unit
)

private const val LOCALE_BE = "be"
