package io.github.esnihil.qloq.ui.pages.quickstart

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.esnihil.qloq.ai.provider.ModelType
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowDown01
import me.rerere.hugeicons.stroke.ArrowRight01
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.Screen
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.findModelById
import io.github.esnihil.qloq.data.datastore.getSelectedTTSProvider
import io.github.esnihil.qloq.ui.components.ai.ModelListSheet
import io.github.esnihil.qloq.ui.components.ai.rememberModelListState
import io.github.esnihil.qloq.ui.components.ui.AutoAIIcon
import io.github.esnihil.qloq.ui.context.LocalNavController
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.tts.provider.TTSProviderSetting
import kotlin.uuid.Uuid

// 必要步骤只有提供商和默认模型，搜索和语音都有不用配置就能用的默认服务
private const val REQUIRED_STEPS = 2

@Composable
internal fun QuickStartGeneralTab(vm: QuickStartVM) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val navController = LocalNavController.current
    val haptic = LocalHapticFeedback.current

    val readyProviders = settings.providers.filter { it.enabled && it.models.isNotEmpty() }
    val providerReady = readyProviders.isNotEmpty()
    val modelReady = settings.findModelById(settings.chatModelId) != null
    val doneSteps = listOf(providerReady, modelReady).count { it }
    val progress by animateFloatAsState(
        targetValue = (doneSteps / REQUIRED_STEPS.toFloat()).coerceIn(0f, 1f),
        label = "quickstart_progress",
    )

    val chatModelState = rememberModelListState(
        modelId = settings.chatModelId,
        providers = settings.providers,
        type = ModelType.CHAT,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuickStartHeroCard(
            wordmark = "Qloq",
            title = stringResource(
                if (doneSteps == REQUIRED_STEPS) R.string.quick_start_page_ready_title else R.string.quick_start_page_setup_title
            ),
            description = stringResource(
                if (doneSteps == REQUIRED_STEPS) R.string.quick_start_page_ready_desc else R.string.quick_start_page_setup_desc
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Text(
                    text = "$doneSteps / $REQUIRED_STEPS",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (doneSteps == REQUIRED_STEPS) {
                QuickStartPrimaryButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        navController.clearAndNavigate(Screen.Chat(Uuid.random().toString()))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.quick_start_page_start_chat),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = GeistSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = HugeIcons.ArrowRight01,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        QuickStartSectionHeader(text = stringResource(R.string.quick_start_page_required_steps))

        QuickStartStepCard(
            index = 1,
            title = R.string.quick_start_page_provider_title,
            description = R.string.quick_start_page_provider_desc,
            state = if (providerReady) StepState.DONE else StepState.TODO,
        ) {
            if (providerReady) {
                Text(
                    text = stringResource(
                        R.string.quick_start_page_provider_summary,
                        readyProviders.size,
                        readyProviders.sumOf { it.models.size },
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            StepActionButton(
                text = stringResource(if (providerReady) R.string.quick_start_page_provider_manage else R.string.quick_start_page_provider_go),
                primary = !providerReady,
                onClick = { navController.navigate(Screen.SettingProvider) },
            )
        }

        QuickStartStepCard(
            index = 2,
            title = R.string.quick_start_page_model_title,
            description = R.string.quick_start_page_model_desc,
            state = if (modelReady) StepState.DONE else StepState.TODO,
        ) {
            if (providerReady) {
                QuickStartModelSelectorField(
                    modelName = chatModelState.currentModel?.displayName,
                    modelId = chatModelState.currentModel?.modelId,
                    placeholder = stringResource(R.string.model_list_select_model),
                    onClick = { chatModelState.open() },
                )
                TextButton(
                    onClick = { navController.navigate(Screen.SettingModels) },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = stringResource(R.string.quick_start_page_model_more),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = GeistSansFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.quick_start_page_model_locked),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = GeistSansFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        QuickStartSectionHeader(text = stringResource(R.string.quick_start_page_optional_features))

        QuickStartStepCard(
            index = 3,
            title = R.string.quick_start_page_search_title,
            description = R.string.quick_start_page_search_desc,
            state = StepState.OPTIONAL,
        ) {
            CurrentServiceRow(
                current = currentSearchServiceName(settings),
                onClick = { navController.navigate(Screen.SettingSearch) },
            )
        }

        QuickStartStepCard(
            index = 4,
            title = R.string.quick_start_page_tts_title,
            description = R.string.quick_start_page_tts_desc,
            state = StepState.OPTIONAL,
        ) {
            CurrentServiceRow(
                current = currentTTSName(settings),
                onClick = { navController.navigate(Screen.SettingSpeech) },
            )
        }
    }

    ModelListSheet(state = chatModelState) {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        vm.setDefaultChatModel(it)
    }
}

@Composable
private fun QuickStartModelSelectorField(
    modelName: String?,
    modelId: String?,
    placeholder: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (modelId != null) {
                AutoAIIcon(
                    name = modelId,
                    modifier = Modifier.size(22.dp),
                    color = Color.Transparent,
                )
            }
            Text(
                text = modelName ?: placeholder,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = GeistSansFontFamily,
                    fontWeight = if (modelName != null) FontWeight.Medium else FontWeight.Normal,
                ),
                color = if (modelName != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = HugeIcons.ArrowDown01,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StepActionButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val content: @Composable () -> Unit = {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = GeistSansFontFamily,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = HugeIcons.ArrowRight01,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
    }
    if (primary) {
        QuickStartPrimaryButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { content() }
    } else {
        QuickStartSecondaryButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun CurrentServiceRow(current: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.quick_start_page_current_service, current),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = GeistSansFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        QuickStartSecondaryButton(onClick = onClick) {
            Text(
                text = stringResource(R.string.quick_start_page_service_settings),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = GeistSansFontFamily,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

@Composable
private fun currentSearchServiceName(settings: Settings): String =
    settings.searchServices.getOrNull(settings.searchServiceSelected)?.displayName
        ?: stringResource(R.string.quick_start_page_not_selected)

@Composable
private fun currentTTSName(settings: Settings): String = when (val provider = settings.getSelectedTTSProvider()) {
    null -> stringResource(R.string.quick_start_page_not_selected)
    is TTSProviderSetting.SystemTTS -> stringResource(R.string.setting_tts_page_provider_system)
    else -> provider.name.ifBlank { stringResource(R.string.quick_start_page_unnamed) }
}
