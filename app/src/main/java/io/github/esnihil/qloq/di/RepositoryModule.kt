package io.github.esnihil.qloq.di

import android.content.Context
import io.github.esnihil.qloq.data.files.ChatDraftStore
import io.github.esnihil.qloq.data.files.FileFolders
import io.github.esnihil.qloq.data.files.FilesManager
import io.github.esnihil.qloq.data.repository.ConversationRepository
import io.github.esnihil.qloq.data.repository.FavoriteRepository
import io.github.esnihil.qloq.data.repository.FilesRepository
import io.github.esnihil.qloq.data.repository.FolderRepository
import io.github.esnihil.qloq.data.repository.GenMediaRepository
import io.github.esnihil.qloq.data.repository.MediaCreationRepository
import io.github.esnihil.qloq.data.repository.MemoryRepository
import io.github.esnihil.qloq.data.repository.TranslationHistoryRepository
import io.github.esnihil.qloq.data.repository.WorkspaceRepository
import io.github.esnihil.qloq.data.skills.SkillManager
import io.github.esnihil.qloq.data.sync.importer.DeepSeekMigrator
import io.github.esnihil.qloq.workspace.ProotShellRunner
import io.github.esnihil.qloq.workspace.RootfsInstaller
import io.github.esnihil.qloq.workspace.WorkspaceBindMount
import io.github.esnihil.qloq.workspace.WorkspaceManager
import io.github.esnihil.qloq.workspace.ssh.SshConnectionPool
import org.koin.dsl.module
import org.koin.dsl.onClose
import java.io.File

val repositoryModule = module {
    single {
        ConversationRepository(get(), get(), get(), get(), get(), get())
    }

    single {
        FolderRepository(get(), get())
    }

    single {
        MemoryRepository(get())
    }

    single {
        TranslationHistoryRepository(get())
    }

    single {
        GenMediaRepository(get())
    }

    single {
        MediaCreationRepository(context = get(), database = get(), dao = get(), json = get())
    }

    single {
        FilesRepository(get())
    }

    single {
        FavoriteRepository(get())
    }

    single {
        val context: Context = get()
        WorkspaceManager(
            baseDir = File(context.filesDir, "workspaces"),
            shellRunner = ProotShellRunner(
                nativeLibraryDir = File(context.applicationInfo.nativeLibraryDir),
            ),
            // 同一份挂载表同时用于 PRoot 的 -b 参数 (命令执行与终端)、文件工具的路径解析和写入审批, 避免多处漂移
            bindMounts = listOf(
                WorkspaceBindMount(
                    source = File(context.filesDir, FileFolders.SKILLS).apply { mkdirs() },
                    target = "/skills",
                    writable = true,
                ),
                WorkspaceBindMount(
                    source = File(context.filesDir, FileFolders.BUILTIN_SKILLS).apply { mkdirs() },
                    target = "/builtin_skills",
                ),
                WorkspaceBindMount(
                    source = File(context.filesDir, FileFolders.TOOL_OUTPUTS).apply { mkdirs() },
                    target = "/tool_outputs",
                ),
                WorkspaceBindMount(
                    source = File(context.filesDir, FileFolders.UPLOAD).apply { mkdirs() },
                    target = "/upload",
                ),
            ),
        )
    }

    single {
        RootfsInstaller(get())
    }

    single {
        SshConnectionPool()
    } onClose { it?.close() }

    single {
        WorkspaceRepository(get(), get(), get(), get(), get())
    }

    single {
        FilesManager(get(), get(), get())
    }

    single {
        ChatDraftStore(get(), get())
    }

    single {
        SkillManager(get(), get())
    }

    single {
        DeepSeekMigrator(get(), get(), get(), get())
    }
}
