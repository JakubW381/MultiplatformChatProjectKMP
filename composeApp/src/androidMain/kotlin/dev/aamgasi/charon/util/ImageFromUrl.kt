package dev.aamgasi.charon.util

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun ImageFromUrl(
    modifier: Modifier = Modifier,
    url: String,
    height: Int? = null,
    width: Int? = null
) {
    var appliedModifier = modifier
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)

    if (width != null) appliedModifier = appliedModifier.width(width.dp)
    if (height != null) appliedModifier = appliedModifier.height(height.dp)

    AsyncImage(
        model = url,
        contentDescription = "Image",
        modifier = appliedModifier,
        contentScale = ContentScale.Crop
    )
}
