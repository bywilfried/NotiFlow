package co.adityarajput.notifilter.views.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight

@Composable
fun Tile(
    title: String,
    content: String,
    leading: String,
    trailing: String? = null,
    preContent: String? = null,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    buttons: @Composable RowScope.() -> Unit = {},
    expanded: Boolean = false,
    dividerBetweenTitleAndContent: Boolean = false,
    prominentStatus: String? = null,
    onProminentStatusClick: (() -> Unit)? = null,
    prominentStatusColor: Color? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    headerAction: (@Composable () -> Unit)? = null,
    status: String? = null,
    statusEnabled: Boolean = true,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
            .animateContentSize(tween(300, easing = LinearOutSlowInEasing))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick ?: onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (leadingIcon != null) leadingIcon()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(leading, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (trailing != null) Text(trailing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (headerAction != null) headerAction()
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (dividerBetweenTitleAndContent) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (status != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (statusEnabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = if (statusEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Text(status, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(content, style = MaterialTheme.typography.bodyMedium)
            if (!preContent.isNullOrEmpty()) Text(preContent, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (prominentStatus != null) {
                val statusColor = prominentStatusColor ?: MaterialTheme.colorScheme.primary
                Surface(shape = MaterialTheme.shapes.small, color = statusColor.copy(alpha = 0.10f)) {
                    Text(
                        prominentStatus,
                        Modifier.then(if (onProminentStatusClick != null) Modifier.clickable(onClick = onProminentStatusClick).heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically) else Modifier)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor,
                    )
                }
            }
            if (expanded) Row(Modifier.fillMaxWidth(), Arrangement.End, Alignment.CenterVertically) { buttons() }
        }
    }
}
