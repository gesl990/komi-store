package zed.rainxch.tweaks.presentation.components.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zed.rainxch.core.presentation.components.buttons.KomiButton
import zed.rainxch.core.presentation.components.buttons.KomiButtonSize
import zed.rainxch.core.presentation.components.buttons.KomiButtonVariant
import zed.rainxch.core.presentation.components.inputs.KomiTextField
import zed.rainxch.core.presentation.components.text.KomiText
import zed.rainxch.core.presentation.components.text.KomiTextRole
import zed.rainxch.githubstore.core.presentation.res.Res
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_api_key
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_base_url
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_language
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_model
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_save
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_section
import zed.rainxch.tweaks.presentation.TweaksAction
import zed.rainxch.tweaks.presentation.TweaksState
import zed.rainxch.tweaks.presentation.components.shell.SettingsGroup
import zed.rainxch.tweaks.presentation.components.shell.SettingsRow

@Composable
fun aiSummarySectionContent(
    state: TweaksState,
    onAction: (TweaksAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsGroup(modifier = modifier) {
        SettingsRow(
            title = stringResource(Res.string.tweaks_ai_summary_section),
            last = false,
        )
        Column(
            modifier = Modifier.padding(start = 15.dp, end = 15.dp, bottom = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KomiTextField(
                value = state.aiSummaryBaseUrl,
                onValueChange = { onAction(TweaksAction.OnAiSummaryBaseUrlChanged(it)) },
                label = stringResource(Res.string.tweaks_ai_summary_base_url),
                placeholder = "https://api.openai.com/v1",
                modifier = Modifier.fillMaxWidth(),
            )
            KomiTextField(
                value = state.aiSummaryApiKey,
                onValueChange = { onAction(TweaksAction.OnAiSummaryApiKeyChanged(it)) },
                label = stringResource(Res.string.tweaks_ai_summary_api_key),
                password = !state.isAiSummaryApiKeyVisible,
                keyboardType = KeyboardType.Password,
                modifier = Modifier.fillMaxWidth(),
            )
            KomiTextField(
                value = state.aiSummaryModel,
                onValueChange = { onAction(TweaksAction.OnAiSummaryModelChanged(it)) },
                label = stringResource(Res.string.tweaks_ai_summary_model),
                placeholder = "gpt-4o-mini",
                modifier = Modifier.fillMaxWidth(),
            )
            KomiTextField(
                value = state.aiSummaryLanguage,
                onValueChange = { onAction(TweaksAction.OnAiSummaryLanguageChanged(it)) },
                label = stringResource(Res.string.tweaks_ai_summary_language),
                placeholder = "zh-CN",
                modifier = Modifier.fillMaxWidth(),
            )
            KomiText(
                text = "Default: Simplified Chinese (zh-CN)",
                role = KomiTextRole.Caption,
            )
            KomiButton(
                onClick = { onAction(TweaksAction.OnAiSummarySave) },
                label = stringResource(Res.string.tweaks_ai_summary_save),
                variant = KomiButtonVariant.Tonal,
                size = KomiButtonSize.Sm,
            )
        }
    }
}
