package io.github.esnihil.qloq.di

import kotlinx.serialization.json.Json
import io.github.esnihil.qloq.AppScope
import io.github.esnihil.qloq.data.ai.ChatRequestFactory
import io.github.esnihil.qloq.data.ai.tools.ChatToolFactory
import io.github.esnihil.qloq.data.ai.tools.local.LocalTools
import io.github.esnihil.qloq.data.event.AppEventBus
import io.github.esnihil.qloq.phoneuse.PhoneUseManager
import io.github.esnihil.qloq.service.BackgroundShellManager
import io.github.esnihil.qloq.service.ChatFloatingTracker
import io.github.esnihil.qloq.service.ChatNotificationManager
import io.github.esnihil.qloq.service.ChatService
import io.github.esnihil.qloq.service.MediaCreationService
import io.github.esnihil.qloq.ui.floating.ChatFloatingWindows
import io.github.esnihil.qloq.ui.pages.extensions.workspace.WorkspaceTerminalSessionManager
import io.github.esnihil.qloq.utils.EmojiData
import io.github.esnihil.qloq.utils.EmojiUtils
import io.github.esnihil.qloq.utils.JsonInstant
import io.github.esnihil.qloq.utils.SoundEffectPlayer
import io.github.esnihil.qloq.utils.UpdateChecker
import io.github.esnihil.qloq.web.WebServerManager
import io.github.esnihil.qloq.tts.provider.TTSManager
import org.koin.dsl.module

val appModule = module {
    single<Json> { JsonInstant }

    single {
        AppEventBus()
    }

    single {
        PhoneUseManager()
    }

    single {
        LocalTools(get(), get(), get(), get(), get(), get())
    }

    single {
        UpdateChecker(
            client = get(),
            appScope = get(),
        )
    }

    single {
        AppScope()
    }

    single<EmojiData> {
        EmojiUtils.loadEmoji(get())
    }

    single {
        TTSManager(get())
    }

    single {
        SoundEffectPlayer(get())
    }

    single {
        WorkspaceTerminalSessionManager(get(), get(), get(), get())
    }

    // 生成通知与业务解耦：ChatService 只发事件，通知由这里消费；
    // createdAtStart 保证进程启动即订阅，否则后台生成的事件会因无订阅者而丢失
    single(createdAtStart = true) {
        ChatNotificationManager(
            context = get(),
            appScope = get(),
            eventBus = get(),
            settingsStore = get(),
        )
    }

    // ChatService 只在后台才用到，延迟创建
    single {
        ChatFloatingTracker(
            appScope = get(),
            lazyChatService = lazy { get() },
            settingsStore = get(),
        )
    }

    // 同上，进程启动即开始监听前后台切换
    single(createdAtStart = true) {
        ChatFloatingWindows(
            context = get(),
            appScope = get(),
            tracker = get(),
            phoneUseManager = get(),
            lazyChatService = lazy { get() },
        )
    }

    single {
        ChatToolFactory(
            context = get(),
            memoryRepository = get(),
            conversationRepository = get(),
            localTools = get(),
            mcpManager = get(),
            skillManager = get(),
            workspaceRepository = get(),
            backgroundShellManager = get(),
        )
    }

    single {
        BackgroundShellManager(
            context = get(),
            workspaceRepository = get(),
        )
    }

    single {
        ChatRequestFactory(
            context = get(),
            providerManager = get(),
            usageRecorder = get(),
            chatToolFactory = get(),
            memoryRepository = get(),
            templateTransformer = get(),
            workspaceRepository = get(),
        )
    }

    single {
        ChatService(
            context = get(),
            appScope = get(),
            appEventBus = get(),
            settingsStore = get(),
            conversationRepo = get(),
            requestFactory = get(),
            memoryConsolidationScheduler = get(),
            translationHandler = get(),
            metaGenerator = get(),
            mcpManager = get(),
            filesManager = get(),
            folderRepository = get(),
            backgroundShellManager = get(),
            draftStore = get(),
        )
    }

    single {
        MediaCreationService(
            context = get(),
            appScope = get(),
            settingsStore = get(),
            repository = get(),
            manager = get(),
            remoteFileStore = get(),
            okHttpClient = get(),
        )
    }

    single {
        WebServerManager(
            context = get(),
            appScope = get(),
            chatService = get(),
            conversationRepo = get(),
            folderRepo = get(),
            settingsStore = get(),
            filesManager = get()
        )
    }
}
