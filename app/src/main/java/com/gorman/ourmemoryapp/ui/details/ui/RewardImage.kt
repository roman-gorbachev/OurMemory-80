package com.gorman.ourmemoryapp.ui.details.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.gorman.ourmemoryapp.ui.details.models.Reward

@Composable
fun RewardImage(reward: Reward, contentDescription: String?, modifier: Modifier = Modifier) {
    val painter = painterResource(reward.iconRes)
    val url = reward.imageUrl
    if (url == null) {
        Image(painter = painter, contentDescription = contentDescription, modifier = modifier)
    } else {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            placeholder = painter,
            error = painter,
            modifier = modifier
        )
    }
}
