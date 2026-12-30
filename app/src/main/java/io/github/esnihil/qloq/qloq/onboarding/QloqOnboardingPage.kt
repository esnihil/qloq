package io.github.esnihil.qloq.qloq.onboarding

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.Screen
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.provider.ProviderSetting
import io.github.esnihil.qloq.data.ai.account.AccountLoginStatus
import io.github.esnihil.qloq.data.ai.tools.local.LocalToolOption
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.getCurrentAssistant
import io.github.esnihil.qloq.phoneuse.PhoneUseManager
import io.github.esnihil.qloq.phoneuse.isFloatingChatWindowOn
import io.github.esnihil.qloq.phoneuse.isPhoneUseCheckedInSystem
import io.github.esnihil.qloq.qloq.design.QloqTheme
import io.github.esnihil.qloq.ui.components.ui.permission.PermissionInfo
import io.github.esnihil.qloq.ui.components.ui.permission.PermissionManager
import io.github.esnihil.qloq.ui.components.ui.permission.rememberPermissionState
import io.github.esnihil.qloq.ui.context.LocalNavController
import io.github.esnihil.qloq.ui.context.LocalToaster
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.ui.toast.ToastType
import io.github.esnihil.qloq.utils.hasUsageStatsPermission
import io.github.esnihil.qloq.utils.openAccessibilitySettings
import io.github.esnihil.qloq.utils.openUsageAccessSettings
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AlertCircle
import me.rerere.hugeicons.stroke.ArrowLeft01
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.Calendar03
import me.rerere.hugeicons.stroke.ChartLineData01
import me.rerere.hugeicons.stroke.CheckmarkCircle02
import me.rerere.hugeicons.stroke.ClipboardPaste
import me.rerere.hugeicons.stroke.Clock01
import me.rerere.hugeicons.stroke.Copy01
import me.rerere.hugeicons.stroke.ExternalLink
import me.rerere.hugeicons.stroke.Key01
import me.rerere.hugeicons.stroke.ServerStack01
import me.rerere.hugeicons.stroke.SmartPhone01
import me.rerere.hugeicons.stroke.Tick02
import me.rerere.hugeicons.stroke.UserCircle
import me.rerere.hugeicons.stroke.View
import me.rerere.hugeicons.stroke.ViewOff
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

private const val TOTAL_STEPS = 3

private enum class ConnectMethodTab {
    API_KEY,
    SIGN_IN,
    OLLAMA,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QloqOnboardingPage(
    vm: QloqOnboardingVM = koinViewModel(),
) {
    val navController = LocalNavController.current
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val tokens = QloqTheme.tokens

    val settings by vm.settings.collectAsStateWithLifecycle()
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val loginStatus by vm.loginStatus.collectAsStateWithLifecycle()
    val deviceCodeCopiedText = stringResource(R.string.onboarding_device_code_copied)

    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var showModelPicker by remember { mutableStateOf(false) }

    val finishToChat = {
        vm.completeOnboarding {
            navController.clearAndNavigate(Screen.Chat(id = Uuid.random().toString()))
        }
    }

    val skipToChat = {
        vm.skipOnboarding {
            navController.clearAndNavigate(Screen.Chat(id = Uuid.random().toString()))
        }
    }

    BackHandler(enabled = currentStep > 0) {
        currentStep -= 1
    }

    // Keep the solid canvas painted from frame 0 and reveal only the foreground subtly.
    val contentAlpha = remember { Animatable(0.92f) }
    LaunchedEffect(Unit) {
        contentAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 180),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .statusBarsPadding()
            .imePadding(),
    ) {
        // Quiet top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = contentAlpha.value }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (currentStep > 0) {
                    IconButton(
                        onClick = { currentStep -= 1 },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = HugeIcons.ArrowLeft01,
                            contentDescription = stringResource(R.string.onboarding_back),
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.onboarding_step_progress, currentStep + 1, TOTAL_STEPS),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tokens.textSecondary,
                    modifier = Modifier.padding(start = if (currentStep == 0) 8.dp else 0.dp),
                )
            }

            // Subtle progress dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(TOTAL_STEPS) { index ->
                    val dotColor by animateColorAsState(
                        targetValue = if (index <= currentStep) tokens.textPrimary else tokens.surfaceLayer3,
                        label = "OnboardingStepDot",
                    )
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (index == currentStep) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }

            TextButton(onClick = skipToChat) {
                Text(
                    text = stringResource(R.string.onboarding_skip),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tokens.textSecondary,
                )
            }
        }

        // Animated 3-step content
        AnimatedContent(
            targetState = currentStep,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer { alpha = contentAlpha.value },
            transitionSpec = {
                val forward = targetState > initialState
                val enter = slideInHorizontally { width -> if (forward) width / 4 else -width / 4 } + fadeIn()
                val exit = slideOutHorizontally { width -> if (forward) -width / 4 else width / 4 } + fadeOut()
                enter togetherWith exit
            },
            label = "OnboardingStepTransition",
        ) { step ->
            when (step) {
                0 -> StepConnectAi(
                    settings = settings,
                    uiState = uiState,
                    loginStatus = loginStatus,
                    onConnectApiKey = { providerId, apiKey, baseUrl ->
                        vm.connectApiKeyProvider(providerId, apiKey, baseUrl)
                    },
                    onStartSignIn = { type -> vm.startAccountSignIn(type, context) },
                    onCancelSignIn = vm::cancelAccountSignIn,
                    onFetchAccountModels = vm::fetchAccountModels,
                    onOpenModelPicker = { showModelPicker = true },
                    onClearError = vm::clearError,
                    onOpenAdvancedProviders = { navController.navigate(Screen.SettingProvider) },
                    onCopyCode = { code ->
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Verification code", code))
                        toaster.show(
                            message = deviceCodeCopiedText,
                            type = ToastType.Success,
                        )
                    },
                    onOpenUrl = { url ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                )

                1 -> StepOnDeviceTools(
                    settings = settings,
                    onToggleTool = vm::toggleLocalTool,
                )

                else -> StepHomeStyle(
                    showHomeActionCards = settings.displaySetting.showHomeActionCards,
                    onSelectShowActionCards = vm::setShowHomeActionCards,
                )
            }
        }

        // Bottom floating navigation row directly on canvas (no slab/divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = contentAlpha.value }
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (currentStep > 0) {
                TextButton(onClick = { currentStep -= 1 }) {
                    Text(
                        text = stringResource(R.string.onboarding_back),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = GeistSansFontFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = tokens.textSecondary,
                    )
                }
            } else {
                TextButton(onClick = skipToChat) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = GeistSansFontFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = tokens.textMuted,
                    )
                }
            }

            val isLastStep = currentStep == TOTAL_STEPS - 1
            Surface(
                onClick = {
                    if (isLastStep) finishToChat() else currentStep += 1
                },
                shape = CircleShape,
                color = tokens.activeAccent,
                contentColor = tokens.onActiveAccent,
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (isLastStep) R.string.onboarding_start_chatting else R.string.onboarding_continue
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = GeistSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Icon(
                        imageVector = HugeIcons.ArrowRight01,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }

    if (showModelPicker && uiState.fetchedModels.isNotEmpty()) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showModelPicker = false },
            sheetState = sheetState,
            containerColor = tokens.surfaceLayer1,
            contentColor = tokens.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_choose_model_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = tokens.textPrimary,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(uiState.fetchedModels, key = { it.id }) { model ->
                        val isSelected = model.id == uiState.selectedModel?.id
                        Surface(
                            onClick = {
                                vm.selectDefaultModel(model)
                                showModelPicker = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) tokens.surfaceLayer3 else tokens.surfaceLayer2,
                            tonalElevation = 0.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = model.displayName.ifBlank { model.modelId },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = GeistSansFontFamily,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (model.displayName.isNotBlank() && model.displayName != model.modelId) {
                                        Text(
                                            text = model.modelId,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = GeistSansFontFamily,
                                            ),
                                            color = tokens.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = HugeIcons.Tick02,
                                        contentDescription = null,
                                        tint = tokens.textPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepConnectAi(
    settings: Settings,
    uiState: OnboardingUiState,
    loginStatus: Map<Uuid, AccountLoginStatus>,
    onConnectApiKey: (providerId: Uuid, apiKey: String, customBaseUrl: String?) -> Unit,
    onStartSignIn: (AccountProviderType) -> Unit,
    onCancelSignIn: (Uuid) -> Unit,
    onFetchAccountModels: (Uuid) -> Unit,
    onOpenModelPicker: () -> Unit,
    onClearError: () -> Unit,
    onOpenAdvancedProviders: () -> Unit,
    onCopyCode: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val tokens = QloqTheme.tokens
    var activeTab by rememberSaveable { mutableStateOf(ConnectMethodTab.API_KEY) }

    val apiKeyProviders = remember(settings.providers) {
        settings.providers.filterIsInstance<ProviderSetting.ApiKey>().filter { provider ->
            !provider.name.equals("Ollama", ignoreCase = true)
        }
    }
    val ollamaProvider = remember(settings.providers) {
        settings.providers.filterIsInstance<ProviderSetting.OpenAI>().firstOrNull { provider ->
            provider.name.equals("Ollama", ignoreCase = true)
        }
    }
    val chatGptProvider = remember(settings.providers) {
        settings.providers.filterIsInstance<ProviderSetting.ChatGPT>().firstOrNull()
    }
    val grokProvider = remember(settings.providers) {
        settings.providers.filterIsInstance<ProviderSetting.Grok>().firstOrNull()
    }

    var selectedProviderId by rememberSaveable {
        mutableStateOf(apiKeyProviders.firstOrNull()?.id?.toString())
    }
    val selectedProvider = apiKeyProviders.firstOrNull { it.id.toString() == selectedProviderId }
        ?: apiKeyProviders.firstOrNull()

    var apiKeyInput by rememberSaveable(selectedProvider?.id?.toString()) {
        mutableStateOf(selectedProvider?.apiKey.orEmpty())
    }
    var showApiKey by rememberSaveable { mutableStateOf(false) }

    var ollamaUrl by rememberSaveable {
        mutableStateOf(ollamaProvider?.baseUrl?.takeIf { it.isNotBlank() } ?: "http://localhost:11434/v1")
    }

    // Automatically fetch models right after an account provider completes OAuth sign-in
    var prevChatGptCred by remember { mutableStateOf(chatGptProvider?.credential != null) }
    var prevGrokCred by remember { mutableStateOf(grokProvider?.credential != null) }
    LaunchedEffect(chatGptProvider?.credential) {
        val nowSignedIn = chatGptProvider?.credential != null
        if (!prevChatGptCred && nowSignedIn && chatGptProvider != null) {
            onFetchAccountModels(chatGptProvider.id)
        }
        prevChatGptCred = nowSignedIn
    }
    LaunchedEffect(grokProvider?.credential) {
        val nowSignedIn = grokProvider?.credential != null
        if (!prevGrokCred && nowSignedIn && grokProvider != null) {
            onFetchAccountModels(grokProvider.id)
        }
        prevGrokCred = nowSignedIn
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.onboarding_step1_title),
                style = tokens.editorialTitle,
                color = tokens.textPrimary,
            )
            Text(
                text = stringResource(R.string.onboarding_step1_subtitle),
                style = tokens.body,
                color = tokens.textSecondary,
            )
        }

        // Borderless segmented tab selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.surfaceLayer2)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val tabs = listOf(
                ConnectMethodTab.API_KEY to R.string.onboarding_tab_api_key,
                ConnectMethodTab.SIGN_IN to R.string.onboarding_tab_sign_in,
                ConnectMethodTab.OLLAMA to R.string.onboarding_tab_ollama,
            )
            tabs.forEach { (tab, labelRes) ->
                val isSelected = activeTab == tab
                val bg by animateColorAsState(
                    targetValue = if (isSelected) tokens.surfaceLayer3 else tokens.surfaceLayer2,
                    label = "OnboardingTabBg",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clickable {
                            activeTab = tab
                            onClearError()
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = GeistSansFontFamily,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) tokens.textPrimary else tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Tab content
        when (activeTab) {
            ConnectMethodTab.API_KEY -> {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        apiKeyProviders.forEach { provider ->
                            val isSelected = provider.id == selectedProvider?.id
                            val shortName = provider.name
                                .replace("Anthropic ", "")
                                .replace("Google ", "")
                            Surface(
                                onClick = {
                                    selectedProviderId = provider.id.toString()
                                    onClearError()
                                },
                                shape = CircleShape,
                                color = if (isSelected) tokens.surfaceLayer3 else tokens.surfaceLayer2,
                                tonalElevation = 0.dp,
                            ) {
                                Text(
                                    text = shortName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = GeistSansFontFamily,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (isSelected) tokens.textPrimary else tokens.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (selectedProvider != null) {
                        val displayName = selectedProvider.name
                            .replace("Anthropic ", "")
                            .replace("Google ", "")
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = {
                                apiKeyInput = it
                                onClearError()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(stringResource(R.string.onboarding_api_key_label)) },
                            placeholder = {
                                Text(stringResource(R.string.onboarding_api_key_placeholder, displayName))
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = HugeIcons.Key01,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) HugeIcons.ViewOff else HugeIcons.View,
                                        contentDescription = stringResource(
                                            if (showApiKey) R.string.onboarding_api_key_hide
                                            else R.string.onboarding_api_key_show
                                        ),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(16.dp),
                        )

                        val isThisConnecting = uiState.isConnecting && uiState.connectingProviderId == selectedProvider.id
                        Button(
                            onClick = {
                                if (apiKeyInput.isNotBlank()) {
                                    onConnectApiKey(selectedProvider.id, apiKeyInput, null)
                                }
                            },
                            enabled = apiKeyInput.isNotBlank() && !uiState.isConnecting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.surfaceLayer3,
                                contentColor = tokens.textPrimary,
                                disabledContainerColor = tokens.surfaceLayer2,
                                disabledContentColor = tokens.textMuted,
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        ) {
                            if (isThisConnecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = tokens.textPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.onboarding_connecting))
                            } else {
                                Text(
                                    text = stringResource(R.string.onboarding_connect_fetch_models),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = GeistSansFontFamily,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                )
                            }
                        }

                        if (uiState.errorMessage != null && uiState.connectingProviderId == null) {
                            OnboardingErrorRow(uiState.errorMessage)
                        }

                        if (uiState.connectedProviderId == selectedProvider.id && uiState.selectedModel != null) {
                            ConnectedModelPill(
                                model = uiState.selectedModel,
                                modelCount = uiState.fetchedModels.size,
                                onClick = onOpenModelPicker,
                            )
                        }
                    }
                }
            }

            ConnectMethodTab.SIGN_IN -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccountSignInCard(
                        title = stringResource(R.string.onboarding_sign_in_chatgpt_title),
                        description = stringResource(R.string.onboarding_sign_in_chatgpt_desc),
                        provider = chatGptProvider,
                        status = chatGptProvider?.let { loginStatus[it.id] },
                        isFetchingModels = uiState.isConnecting && uiState.connectingProviderId == chatGptProvider?.id,
                        connectedModel = if (uiState.connectedProviderId == chatGptProvider?.id) uiState.selectedModel else null,
                        modelCount = if (uiState.connectedProviderId == chatGptProvider?.id) uiState.fetchedModels.size else 0,
                        onSignIn = { onStartSignIn(AccountProviderType.CHATGPT) },
                        onCancel = { chatGptProvider?.let { onCancelSignIn(it.id) } },
                        onFetchModels = { chatGptProvider?.let { onFetchAccountModels(it.id) } },
                        onOpenModelPicker = onOpenModelPicker,
                        onCopyCode = onCopyCode,
                        onOpenUrl = onOpenUrl,
                    )

                    AccountSignInCard(
                        title = stringResource(R.string.onboarding_sign_in_grok_title),
                        description = stringResource(R.string.onboarding_sign_in_grok_desc),
                        provider = grokProvider,
                        status = grokProvider?.let { loginStatus[it.id] },
                        isFetchingModels = uiState.isConnecting && uiState.connectingProviderId == grokProvider?.id,
                        connectedModel = if (uiState.connectedProviderId == grokProvider?.id) uiState.selectedModel else null,
                        modelCount = if (uiState.connectedProviderId == grokProvider?.id) uiState.fetchedModels.size else 0,
                        onSignIn = { onStartSignIn(AccountProviderType.GROK) },
                        onCancel = { grokProvider?.let { onCancelSignIn(it.id) } },
                        onFetchModels = { grokProvider?.let { onFetchAccountModels(it.id) } },
                        onOpenModelPicker = onOpenModelPicker,
                        onCopyCode = onCopyCode,
                        onOpenUrl = onOpenUrl,
                    )

                    if (uiState.errorMessage != null && !uiState.isConnecting) {
                        OnboardingErrorRow(uiState.errorMessage)
                    }
                }
            }

            ConnectMethodTab.OLLAMA -> {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = ollamaUrl,
                        onValueChange = {
                            ollamaUrl = it
                            onClearError()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.onboarding_ollama_url_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = HugeIcons.ServerStack01,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.onboarding_ollama_hint),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = GeistSansFontFamily,
                        ),
                        color = tokens.textMuted,
                    )

                    val ollamaId = ollamaProvider?.id
                    val isOllamaConnecting = uiState.isConnecting && uiState.connectingProviderId == ollamaId
                    Button(
                        onClick = {
                            if (ollamaId != null && ollamaUrl.isNotBlank()) {
                                onConnectApiKey(ollamaId, "", ollamaUrl)
                            }
                        },
                        enabled = ollamaId != null && ollamaUrl.isNotBlank() && !uiState.isConnecting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.surfaceLayer3,
                            contentColor = tokens.textPrimary,
                            disabledContainerColor = tokens.surfaceLayer2,
                            disabledContentColor = tokens.textMuted,
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    ) {
                        if (isOllamaConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = tokens.textPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.onboarding_connecting))
                        } else {
                            Text(
                                text = stringResource(R.string.onboarding_connect_fetch_models),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = GeistSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        }
                    }

                    if (uiState.errorMessage != null && !uiState.isConnecting) {
                        OnboardingErrorRow(
                            message = stringResource(R.string.onboarding_ollama_unreachable) +
                                "\n" + uiState.errorMessage,
                        )
                    }

                    if (ollamaId != null && uiState.connectedProviderId == ollamaId && uiState.selectedModel != null) {
                        ConnectedModelPill(
                            model = uiState.selectedModel,
                            modelCount = uiState.fetchedModels.size,
                            onClick = onOpenModelPicker,
                        )
                    }
                }
            }
        }

        // Quiet secondary link
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            TextButton(onClick = onOpenAdvancedProviders) {
                Text(
                    text = stringResource(R.string.onboarding_advanced_providers),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tokens.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun AccountSignInCard(
    title: String,
    description: String,
    provider: ProviderSetting.Account?,
    status: AccountLoginStatus?,
    isFetchingModels: Boolean,
    connectedModel: Model?,
    modelCount: Int,
    onSignIn: () -> Unit,
    onCancel: () -> Unit,
    onFetchModels: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onCopyCode: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val tokens = QloqTheme.tokens
    val isSignedIn = provider?.credential != null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = tokens.surfaceLayer2,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tokens.surfaceLayer3),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HugeIcons.UserCircle,
                        contentDescription = null,
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = GeistSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = if (isSignedIn) {
                            provider.credential?.email?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.onboarding_sign_in_connected)
                        } else {
                            description
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = GeistSansFontFamily,
                        ),
                        color = tokens.textSecondary,
                    )
                }
            }

            when (status) {
                is AccountLoginStatus.Authorizing -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = tokens.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_sign_in_authorizing),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = GeistSansFontFamily,
                                ),
                                color = tokens.textSecondary,
                            )
                        }
                        TextButton(onClick = onCancel) {
                            Text(
                                text = stringResource(R.string.onboarding_sign_in_cancel),
                                color = tokens.textSecondary,
                            )
                        }
                    }
                }

                is AccountLoginStatus.DeviceCode -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.surfaceLayer3)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_device_code_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = GeistSansFontFamily,
                            ),
                            color = tokens.textSecondary,
                        )
                        Text(
                            text = status.userCode,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.sp,
                            ),
                            color = tokens.textPrimary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                onClick = { onCopyCode(status.userCode) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(HugeIcons.Copy01, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.onboarding_device_code_copy))
                            }
                            TextButton(
                                onClick = { onOpenUrl(status.verificationUrl) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(HugeIcons.ExternalLink, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.onboarding_device_code_open))
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = onCancel) {
                                Text(
                                    text = stringResource(R.string.onboarding_sign_in_cancel),
                                    color = tokens.textMuted,
                                )
                            }
                        }
                    }
                }

                is AccountLoginStatus.Failed -> {
                    OnboardingErrorRow(status.message)
                    SignInActionButton(
                        label = stringResource(R.string.onboarding_sign_in_action),
                        onClick = onSignIn,
                    )
                }

                null -> {
                    if (isSignedIn) {
                        if (connectedModel != null) {
                            ConnectedModelPill(
                                model = connectedModel,
                                modelCount = modelCount,
                                onClick = onOpenModelPicker,
                            )
                        } else {
                            SignInActionButton(
                                label = stringResource(
                                    if (isFetchingModels) R.string.onboarding_connecting
                                    else R.string.onboarding_sign_in_fetch_models
                                ),
                                loading = isFetchingModels,
                                onClick = onFetchModels,
                            )
                        }
                    } else {
                        SignInActionButton(
                            label = stringResource(R.string.onboarding_sign_in_action),
                            onClick = onSignIn,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignInActionButton(
    label: String,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    Surface(
        onClick = { if (!loading) onClick() },
        shape = RoundedCornerShape(12.dp),
        color = tokens.surfaceLayer3,
        contentColor = tokens.textPrimary,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = tokens.textPrimary,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = GeistSansFontFamily,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

@Composable
private fun ConnectedModelPill(
    model: Model,
    modelCount: Int,
    onClick: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = tokens.surfaceLayer3,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = HugeIcons.CheckmarkCircle02,
                contentDescription = null,
                tint = tokens.textPrimary,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.onboarding_connected_model,
                        model.displayName.ifBlank { model.modelId },
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.onboarding_models_found, modelCount) +
                        " · " + stringResource(R.string.onboarding_choose_model_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = GeistSansFontFamily,
                    ),
                    color = tokens.textSecondary,
                )
            }
            Icon(
                imageVector = HugeIcons.ArrowRight01,
                contentDescription = null,
                tint = tokens.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun OnboardingErrorRow(message: String) {
    val tokens = QloqTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surfaceLayer2)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = HugeIcons.AlertCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = GeistSansFontFamily,
            ),
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun StepOnDeviceTools(
    settings: Settings,
    onToggleTool: (LocalToolOption, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val toaster = LocalToaster.current
    val tokens = QloqTheme.tokens
    val assistant = settings.getCurrentAssistant()

    val phoneUseSupported = PhoneUseManager.isSupported
    val phoneUseManager: PhoneUseManager = koinInject()
    val phoneUseServiceOn = phoneUseManager.controller.collectAsStateWithLifecycle().value != null
    var phoneUseCheckedInSystem by remember {
        mutableStateOf(if (phoneUseSupported) isPhoneUseCheckedInSystem(context) else false)
    }
    if (phoneUseSupported) {
        LifecycleResumeEffect(Unit) {
            phoneUseCheckedInSystem = isPhoneUseCheckedInSystem(context)
            onPauseOrDispose {}
        }
    }
    val phoneUseServiceStopped = phoneUseSupported && !phoneUseServiceOn && phoneUseCheckedInSystem

    val screenTimePermissionText =
        stringResource(R.string.assistant_page_local_tools_screen_time_permission_required)
    val floatingWindowRequiredText =
        stringResource(R.string.assistant_page_local_tools_phone_use_floating_window_required)
    val enableServiceText =
        stringResource(R.string.assistant_page_local_tools_phone_use_enable_service)
    val restartServiceText =
        stringResource(R.string.assistant_page_local_tools_phone_use_restart_service)

    var pendingCalendarEnable by remember { mutableStateOf(false) }
    val calendarPermissionState = rememberPermissionState(
        permissions = setOf(
            PermissionInfo(
                permission = Manifest.permission.READ_CALENDAR,
                displayName = { Text(stringResource(R.string.permission_calendar_read)) },
                usage = { Text(stringResource(R.string.permission_calendar_read_desc)) },
                required = true,
            ),
            PermissionInfo(
                permission = Manifest.permission.WRITE_CALENDAR,
                displayName = { Text(stringResource(R.string.permission_calendar_write)) },
                usage = { Text(stringResource(R.string.permission_calendar_write_desc)) },
                required = true,
            ),
        )
    )
    PermissionManager(permissionState = calendarPermissionState)

    LaunchedEffect(calendarPermissionState.allPermissionsGranted, pendingCalendarEnable) {
        if (pendingCalendarEnable && calendarPermissionState.allPermissionsGranted) {
            pendingCalendarEnable = false
            onToggleTool(LocalToolOption.Calendar, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.onboarding_step2_title),
                style = tokens.editorialTitle,
                color = tokens.textPrimary,
            )
            Text(
                text = stringResource(R.string.onboarding_step2_subtitle),
                style = tokens.body,
                color = tokens.textSecondary,
            )
        }

        // Plain-English privacy note
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.surfaceLayer1)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_step2_privacy_note),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = GeistSansFontFamily,
                ),
                color = tokens.textSecondary,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OnboardingToolRow(
                icon = HugeIcons.Calendar03,
                title = stringResource(R.string.onboarding_tool_calendar_title),
                description = stringResource(R.string.onboarding_tool_calendar_desc),
                checked = LocalToolOption.Calendar in assistant.localTools,
                onCheckedChange = { enabled ->
                    if (enabled && !calendarPermissionState.allPermissionsGranted) {
                        pendingCalendarEnable = true
                        calendarPermissionState.requestPermissions()
                    } else {
                        onToggleTool(LocalToolOption.Calendar, enabled)
                    }
                },
            )

            OnboardingToolRow(
                icon = HugeIcons.Clock01,
                title = stringResource(R.string.onboarding_tool_screen_time_title),
                description = stringResource(R.string.onboarding_tool_screen_time_desc),
                checked = LocalToolOption.ScreenTime in assistant.localTools,
                onCheckedChange = { enabled ->
                    if (enabled && !context.hasUsageStatsPermission()) {
                        toaster.show(message = screenTimePermissionText, type = ToastType.Warning)
                        context.openUsageAccessSettings()
                    }
                    onToggleTool(LocalToolOption.ScreenTime, enabled)
                },
            )

            OnboardingToolRow(
                icon = HugeIcons.ClipboardPaste,
                title = stringResource(R.string.onboarding_tool_clipboard_title),
                description = stringResource(R.string.onboarding_tool_clipboard_desc),
                checked = LocalToolOption.Clipboard in assistant.localTools,
                onCheckedChange = { enabled ->
                    onToggleTool(LocalToolOption.Clipboard, enabled)
                },
            )

            val jsAndChartsEnabled = LocalToolOption.JavascriptEngine in assistant.localTools ||
                LocalToolOption.ChartDisplay in assistant.localTools
            OnboardingToolRow(
                icon = HugeIcons.ChartLineData01,
                title = stringResource(R.string.onboarding_tool_js_charts_title),
                description = stringResource(R.string.onboarding_tool_js_charts_desc),
                checked = jsAndChartsEnabled,
                onCheckedChange = { enabled ->
                    onToggleTool(LocalToolOption.JavascriptEngine, enabled)
                    onToggleTool(LocalToolOption.ChartDisplay, enabled)
                },
            )

            if (PhoneUseManager.isSupported) {
                OnboardingToolRow(
                    icon = HugeIcons.SmartPhone01,
                    title = stringResource(R.string.onboarding_tool_phone_use_title),
                    description = stringResource(R.string.onboarding_tool_phone_use_desc),
                    checked = LocalToolOption.PhoneUse in assistant.localTools,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (!isFloatingChatWindowOn(context, settings)) {
                                toaster.show(message = floatingWindowRequiredText, type = ToastType.Warning)
                                navController.navigate(Screen.SettingPreferencesNotification)
                                return@OnboardingToolRow
                            }
                            if (!phoneUseServiceOn) {
                                toaster.show(
                                    message = if (phoneUseServiceStopped) restartServiceText else enableServiceText,
                                    type = ToastType.Warning,
                                )
                                context.openAccessibilitySettings()
                            }
                        }
                        onToggleTool(LocalToolOption.PhoneUse, enabled)
                    },
                )
            }
        }
    }
}

@Composable
private fun OnboardingToolRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = QloqTheme.tokens
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = tokens.surfaceLayer2,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tokens.surfaceLayer3),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tokens.textPrimary,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = GeistSansFontFamily,
                    ),
                    color = tokens.textSecondary,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
private fun StepHomeStyle(
    showHomeActionCards: Boolean,
    onSelectShowActionCards: (Boolean) -> Unit,
) {
    val tokens = QloqTheme.tokens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.onboarding_step3_title),
                style = tokens.editorialTitle,
                color = tokens.textPrimary,
            )
            Text(
                text = stringResource(R.string.onboarding_step3_subtitle),
                style = tokens.body,
                color = tokens.textSecondary,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            HomeStylePreviewCard(
                title = stringResource(R.string.onboarding_home_action_cards_title),
                description = stringResource(R.string.onboarding_home_action_cards_desc),
                showActionCardsPreview = true,
                selected = showHomeActionCards,
                onClick = { onSelectShowActionCards(true) },
            )

            HomeStylePreviewCard(
                title = stringResource(R.string.onboarding_home_minimalist_title),
                description = stringResource(R.string.onboarding_home_minimalist_desc),
                showActionCardsPreview = false,
                selected = !showHomeActionCards,
                onClick = { onSelectShowActionCards(false) },
            )
        }
    }
}

@Composable
private fun HomeStylePreviewCard(
    title: String,
    description: String,
    showActionCardsPreview: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    val containerColor by animateColorAsState(
        targetValue = if (selected) tokens.surfaceLayer3 else tokens.surfaceLayer2,
        label = "HomeStyleCardBg",
    )

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Mini monochrome chat canvas preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.canvas)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Wordmark & greeting
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Qloq",
                        style = tokens.wordmark.copy(fontSize = 16.sp, lineHeight = 18.sp),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.onboarding_preview_greeting),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = GeistSansFontFamily,
                        ),
                        color = tokens.textMuted,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showActionCardsPreview) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                R.string.onboarding_preview_chip_screen_time,
                                R.string.onboarding_preview_chip_calendar,
                                R.string.onboarding_preview_chip_charts,
                            ).forEach { chipRes ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.surfaceLayer2)
                                        .padding(horizontal = 6.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(chipRes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = GeistSansFontFamily,
                                            fontSize = 9.sp,
                                        ),
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Mini composer bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(tokens.surfaceLayer2)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(tokens.surfaceLayer3),
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(tokens.textSecondary),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = GeistSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = GeistSansFontFamily,
                        ),
                        color = tokens.textSecondary,
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = HugeIcons.CheckmarkCircle02,
                        contentDescription = null,
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(tokens.surfaceLayer1),
                    )
                }
            }
        }
    }
}
