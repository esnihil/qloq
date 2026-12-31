package io.github.esnihil.qloq.di

import io.github.esnihil.qloq.qloq.onboarding.QloqOnboardingVM
import io.github.esnihil.qloq.ui.pages.assistant.AssistantVM
import io.github.esnihil.qloq.ui.pages.assistant.detail.AssistantDetailVM
import io.github.esnihil.qloq.ui.pages.backup.BackupVM
import io.github.esnihil.qloq.ui.pages.chat.ChatDrawerVM
import io.github.esnihil.qloq.ui.pages.chat.ChatVM
import io.github.esnihil.qloq.ui.pages.debug.DebugVM
import io.github.esnihil.qloq.ui.pages.extensions.PromptVM
import io.github.esnihil.qloq.ui.pages.extensions.QuickMessagesVM
import io.github.esnihil.qloq.ui.pages.extensions.skills.SkillDetailVM
import io.github.esnihil.qloq.ui.pages.extensions.skills.SkillsVM
import io.github.esnihil.qloq.ui.pages.extensions.workspace.WorkspaceDetailVM
import io.github.esnihil.qloq.ui.pages.extensions.workspace.WorkspaceSshEditorVM
import io.github.esnihil.qloq.ui.pages.extensions.workspace.WorkspaceVM
import io.github.esnihil.qloq.ui.pages.favorite.FavoriteVM
import io.github.esnihil.qloq.ui.pages.history.HistoryVM
import io.github.esnihil.qloq.ui.pages.mediacreation.MediaCreationSessionsVM
import io.github.esnihil.qloq.ui.pages.mediacreation.MediaCreationVM
import io.github.esnihil.qloq.ui.pages.memory.MemoryFileVM
import io.github.esnihil.qloq.ui.pages.quickstart.QuickStartVM
import io.github.esnihil.qloq.ui.pages.search.SearchVM
import io.github.esnihil.qloq.ui.pages.setting.SettingVM
import io.github.esnihil.qloq.ui.pages.share.handler.ShareHandlerVM
import io.github.esnihil.qloq.ui.pages.stats.StatsVM
import io.github.esnihil.qloq.ui.pages.translator.TranslatorVM
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModel<ChatVM> { params ->
        ChatVM(
            id = params.get(),
            context = get(),
            settingsStore = get(),
            chatService = get(),
            updateChecker = get(),
            filesManager = get(),
            favoriteRepository = get(),
            backgroundShellManager = get(),
            draftStore = get(),
            appScope = get(),
            providerManager = get(),
            usageRecorder = get(),
        )
    }
    viewModelOf(::ChatDrawerVM)
    viewModelOf(::SettingVM)
    viewModelOf(::DebugVM)
    viewModelOf(::HistoryVM)
    viewModelOf(::AssistantVM)
    viewModel<AssistantDetailVM> {
        AssistantDetailVM(
            id = it.get(),
            settingsStore = get(),
            memoryRepository = get(),
            memoryConsolidationScheduler = get(),
            filesManager = get(),
            skillManager = get(),
            workspaceRepository = get(),
        )
    }
    viewModel<MemoryFileVM> {
        MemoryFileVM(
            memoryId = it[0],
            path = it[1],
            memoryRepository = get(),
        )
    }
    viewModelOf(::TranslatorVM)
    viewModel<ShareHandlerVM> {
        ShareHandlerVM(
            text = it.get(),
            settingsStore = get(),
        )
    }
    viewModelOf(::BackupVM)
    viewModelOf(::QuickStartVM)
    viewModelOf(::QloqOnboardingVM)
    viewModelOf(::MediaCreationSessionsVM)
    viewModel<MediaCreationVM> {
        MediaCreationVM(
            id = it.get(),
            context = get(),
            settingsStore = get(),
            repository = get(),
            service = get(),
            remoteFileStore = get(),
            appScope = get(),
        )
    }
    viewModelOf(::PromptVM)
    viewModelOf(::QuickMessagesVM)
    viewModelOf(::SkillsVM)
    viewModelOf(::SkillDetailVM)
    viewModelOf(::WorkspaceVM)
    viewModel<WorkspaceDetailVM> {
        WorkspaceDetailVM(
            id = it.get(),
            repository = get(),
            terminalSessionManager = get(),
            backgroundShellManager = get(),
        )
    }
    viewModel<WorkspaceSshEditorVM> {
        WorkspaceSshEditorVM(
            id = it.getOrNull(),
            repository = get(),
        )
    }
    viewModelOf(::FavoriteVM)
    viewModelOf(::SearchVM)
    viewModelOf(::StatsVM)
}
