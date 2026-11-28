package zed.rainxch.core.presentation.components.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zed.rainxch.core.presentation.components.buttons.KomiButtonVariant
import zed.rainxch.core.presentation.components.buttons.KomiIconButton
import zed.rainxch.core.presentation.components.buttons.KomiIconButtonSize
import zed.rainxch.core.presentation.components.progress.KomiCircularProgress
import zed.rainxch.core.presentation.components.text.KomiText
import zed.rainxch.core.presentation.components.text.KomiTextRole
import zed.rainxch.core.presentation.locals.LocalPersonality
import zed.rainxch.githubstore.core.presentation.res.Res
import zed.rainxch.githubstore.core.presentation.res.feed_ai_summary_loading
import zed.rainxch.githubstore.core.presentation.res.feed_ai_summary_not_configured
import zed.rainxch.githubstore.core.presentation.res.feed_ai_summary_retry
import zed.rainxch.githubstore.core.presentation.res.feed_ai_summary_title

@Composable
internal fun AiSummaryPanel(
    summary: String?,
    loading: Boolean,
    error: String?,
    onGenerate: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPersonality.current.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            KomiText(
                text = stringResource(Res.string.feed_ai_summary_title),
                role = KomiTextRole.Caption,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (onGenerate != null) {
                KomiIconButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.feed_ai_summary_retry),
                    onClick = onGenerate,
                    variant = KomiButtonVariant.Text,
                    size = KomiIconButtonSize.Sm,
                    enabled = !loading,
                )
            }
        }
        when {
            loading -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KomiCircularProgress(modifier = Modifier.size(16.dp))
                    KomiText(
                        text = stringResource(Res.string.feed_ai_summary_loading),
                        role = KomiTextRole.Caption,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            !summary.isNullOrBlank() -> {
                KomiText(
                    text = summary,
                    role = KomiTextRole.Body,
                    color = colors.onSurface,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            error != null -> {
                KomiText(
                    text = error,
                    role = KomiTextRole.Caption,
                    color = colors.error,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier.clickable(enabled = onGenerate != null) {
                            onGenerate?.invoke()
                        },
                )
            }

            else -> {
                KomiText(
                    text = stringResource(Res.string.feed_ai_summary_not_configured),
                    role = KomiTextRole.Caption,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
