package zed.rainxch.tweaks.presentation.components.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import zed.rainxch.core.domain.model.ai.AiSummaryProvider
import zed.rainxch.core.presentation.components.buttons.KomiButton
import zed.rainxch.core.presentation.components.buttons.KomiButtonSize
import zed.rainxch.core.presentation.components.buttons.KomiButtonVariant
import zed.rainxch.core.presentation.components.inputs.KomiTextField
import zed.rainxch.core.presentation.components.overlays.KomiDropdown
import zed.rainxch.core.presentation.components.overlays.KomiMenuEntry
import zed.rainxch.core.presentation.components.overlays.KomiMenuItem
import zed.rainxch.core.presentation.components.text.KomiText
import zed.rainxch.core.presentation.components.text.KomiTextRole
import zed.rainxch.githubstore.core.presentation.res.Res
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_api_key
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_base_url
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_base_url_placeholder
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_language
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_language_hint
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_language_placeholder
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_model
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_model_placeholder
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_provider
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_provider_custom
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_provider_free
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_provider_google_translate
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_provider_ollama
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_provider_pollinations
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_save
import zed.rainxch.githubstore.core.presentation.res.tweaks_ai_summary_section
import zed.rainxch.tweaks.presentation.TweaksAction
import zed.rainxch.tweaks.presentation.TweaksState
import zed.rainxch.tweaks.presentation.components.shell.SettingsGroup
import zed.rainxch.tweaks.presentation.components.shell.SettingsRow
import zed.rainxch.tweaks.presentation.components.shell.SettingsValuePill

@Composable
private fun aiSummaryProviderLabel(provider: AiSummaryProvider): String =
    when (provider) {
        AiSummaryProvider.GOOGLE_TRANSLATE -> stringResource(Res.string.tweaks_ai_summary_provider_google_translate)
        AiSummaryProvider.POLLINATIONS -> stringResource(Res.string.tweaks_ai_summary_provider_pollinations)
        AiSummaryProvider.FREE_AI -> stringResource(Res.string.tweaks_ai_summary_provider_free)
        AiSummaryProvider.OLLAMA -> stringResource(Res.string.tweaks_ai_summary_provider_ollama)
        AiSummaryProvider.CUSTOM -> stringResource(Res.string.tweaks_ai_summary_provider_custom)
    }

@Composable
fun AiSummarySectionContent(
    state: TweaksState,
    onAction: (TweaksAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val providerLabel = aiSummaryProviderLabel(state.aiSummaryProvider)
    val providerEntries =
        persistentListOf<KomiMenuEntry>(
            KomiMenuItem(
                id = AiSummaryProvider.POLLINATIONS.name,
                label = stringResource(Res.string.tweaks_ai_summary_provider_pollinations),
            ),
            KomiMenuItem(
                id = AiSummaryProvider.FREE_AI.name,
                label = stringResource(Res.string.tweaks_ai_summary_provider_free),
            ),
            KomiMenuItem(
                id = AiSummaryProvider.GOOGLE_TRANSLATE.name,
                label = stringResource(Res.string.tweaks_ai_summary_provider_google_translate),
            ),
            KomiMenuItem(
                id = AiSummaryProvider.OLLAMA.name,
                label = stringResource(Res.string.tweaks_ai_summary_provider_ollama),
            ),
            KomiMenuItem(
                id = AiSummaryProvider.CUSTOM.name,
                label = stringResource(Res.string.tweaks_ai_summary_provider_custom),
            ),
        )

    SettingsGroup(modifier = modifier) {
        SettingsRow(
            title = stringResource(Res.string.tweaks_ai_summary_section),
            last = false,
        )
        KomiDropdown(
            entries = providerEntries,
            onSelect = { item ->
                onAction(TweaksAction.OnAiSummaryProviderSelected(AiSummaryProvider.fromName(item.id)))
            },
            value = state.aiSummaryProvider.name,
            trigger = { onClick ->
                SettingsRow(
                    title = stringResource(Res.string.tweaks_ai_summary_provider),
                    subtitle = providerLabel,
                    last = false,
                    onClick = onClick,
                    trailing = { SettingsValuePill(value = providerLabel, onClick = onClick) },
                )
            },
        )
        Column(
            modifier = Modifier.padding(start = 15.dp, end = 15.dp, bottom = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.aiSummaryProvider) {
                AiSummaryProvider.CUSTOM -> {
                    KomiTextField(
                        value = state.aiSummaryBaseUrl,
                        onValueChange = { onAction(TweaksAction.OnAiSummaryBaseUrlChanged(it)) },
                        label = stringResource(Res.string.tweaks_ai_summary_base_url),
                        placeholder = stringResource(Res.string.tweaks_ai_summary_base_url_placeholder),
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
                        placeholder = stringResource(Res.string.tweaks_ai_summary_model_placeholder),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AiSummaryProvider.OLLAMA -> {
                    KomiTextField(
                        value = state.aiSummaryModel,
                        onValueChange = { onAction(TweaksAction.OnAiSummaryModelChanged(it)) },
                        label = stringResource(Res.string.tweaks_ai_summary_model),
                        placeholder = stringResource(Res.string.tweaks_ai_summary_model_placeholder),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AiSummaryProvider.POLLINATIONS,
                AiSummaryProvider.FREE_AI,
                AiSummaryProvider.GOOGLE_TRANSLATE,
                -> {
                    // Built-in channels do not need credentials.
                }
            }
            KomiTextField(
                value = state.aiSummaryLanguage,
                onValueChange = { onAction(TweaksAction.OnAiSummaryLanguageChanged(it)) },
                label = stringResource(Res.string.tweaks_ai_summary_language),
                placeholder = stringResource(Res.string.tweaks_ai_summary_language_placeholder),
                modifier = Modifier.fillMaxWidth(),
            )
            KomiText(
                text = stringResource(Res.string.tweaks_ai_summary_language_hint),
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
