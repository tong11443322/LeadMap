package com.leadmap.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(120.dp)) {
            val w = size.width
            val h = size.height
            // Background folded map card
            drawRoundRect(
                color = primaryContainer.copy(alpha = 0.7f),
                topLeft = Offset(w * 0.12f, h * 0.24f),
                size = Size(w * 0.76f, h * 0.56f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            // Grid lines
            drawLine(
                color = outlineVariant,
                start = Offset(w * 0.37f, h * 0.24f),
                end = Offset(w * 0.37f, h * 0.80f),
                strokeWidth = 3f
            )
            drawLine(
                color = outlineVariant,
                start = Offset(w * 0.63f, h * 0.24f),
                end = Offset(w * 0.63f, h * 0.80f),
                strokeWidth = 3f
            )
            // Dashed search path
            val path = Path().apply {
                moveTo(w * 0.22f, h * 0.62f)
                cubicTo(w * 0.38f, h * 0.42f, w * 0.55f, h * 0.74f, w * 0.74f, h * 0.44f)
            }
            drawPath(path = path, color = primary.copy(alpha = 0.55f), style = Stroke(width = 5f))
            // Location pin
            val pinCenter = Offset(w * 0.50f, h * 0.36f)
            drawCircle(color = primary, radius = w * 0.15f, center = pinCenter)
            drawCircle(color = tertiary, radius = w * 0.06f, center = pinCenter)
            // Ground shadow
            drawOval(
                color = primary.copy(alpha = 0.18f),
                topLeft = Offset(w * 0.36f, h * 0.68f),
                size = Size(w * 0.28f, h * 0.07f)
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onAction) {
                Text(text = actionLabel)
            }
        }
    }
}
