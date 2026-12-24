package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.IconPackStyle
import com.example.data.InstalledAppInfo
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.ObsidianSurfaceHigh

@Composable
fun LauncherIconTile(
    label: String,
    iconPack: IconPackStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    vectorIcon: ImageVector? = null,
    appInfo: InstalledAppInfo? = null,
    showLabel: Boolean = true,
    tintAccent: Color = MaterialTheme.colorScheme.primary
) {
    val shape = when (iconPack) {
        IconPackStyle.MINIMAL -> RoundedCornerShape(18.dp)
        IconPackStyle.MONO -> CircleShape
        IconPackStyle.NEON -> RoundedCornerShape(16.dp)
        IconPackStyle.GLASS -> RoundedCornerShape(20.dp)
    }

    val bgModifier = when (iconPack) {
        IconPackStyle.MINIMAL -> Modifier.background(ObsidianSurfaceHigh.copy(alpha = 0.85f), shape)
        IconPackStyle.MONO -> Modifier
            .background(Color(0xFF141A26), shape)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
        IconPackStyle.NEON -> Modifier
            .background(Color(0xFF0A0F18), shape)
            .border(1.5.dp, Brush.linearGradient(listOf(tintAccent, tintAccent.copy(alpha = 0.35f))), shape)
        IconPackStyle.GLASS -> Modifier
            .background(Color.White.copy(alpha = 0.09f), shape)
            .border(1.dp, GlassStroke, shape)
    }

    val colorFilter = if (iconPack == IconPackStyle.MONO) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    } else null

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .padding(vertical = 6.dp, horizontal = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .then(bgModifier)
        ) {
            when {
                appInfo?.icon != null -> {
                    val bmp = androidx.compose.runtime.remember(appInfo.packageName) {
                        try {
                            appInfo.icon.toBitmap(width = 96, height = 96).asImageBitmap()
                        } catch (_: Exception) {
                            null
                        }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            colorFilter = colorFilter,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Text(
                            text = label.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = tintAccent
                        )
                    }
                }
                vectorIcon != null -> {
                    Icon(
                        imageVector = vectorIcon,
                        contentDescription = null,
                        tint = if (iconPack == IconPackStyle.MONO) InkPrimary else tintAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                else -> {
                    Text(
                        text = label.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = tintAccent
                    )
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = InkPrimary.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
