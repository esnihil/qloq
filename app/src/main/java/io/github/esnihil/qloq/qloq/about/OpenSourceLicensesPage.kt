package io.github.esnihil.qloq.qloq.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.ui.components.nav.BackButton
import io.github.esnihil.qloq.ui.components.ui.CardGroup
import io.github.esnihil.qloq.ui.components.ui.CardGroupIcon
import io.github.esnihil.qloq.ui.theme.QloqWordmarkStyle
import io.github.esnihil.qloq.utils.openUrl
import io.github.esnihil.qloq.utils.plus
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Code
import me.rerere.hugeicons.stroke.ExternalLink
import me.rerere.hugeicons.stroke.GitBranch
import me.rerere.hugeicons.stroke.License
import me.rerere.hugeicons.stroke.Package

private const val QLOQ_REPO_URL = "https://github.com/esnihil/qloq"
private const val RIKKAHUB_REPO_URL = "https://github.com/re-ovo/rikkahub"

private val CardShape = RoundedCornerShape(12.dp)

private data class ThirdPartyLibrary(
    val name: String,
    val detail: String,
    val license: String,
)

private val CoreThirdPartyLibraries = listOf(
    ThirdPartyLibrary(
        name = "Jetpack Compose & Material 3",
        detail = "UI toolkit, Navigation 3, Lifecycle, and Adaptive layouts",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "AndroidX Room & DataStore",
        detail = "Local SQLite persistence, Paging 3, and preferences storage",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "Kotlinx Coroutines, Serialization & Datetime",
        detail = "Structured concurrency, JSON serialization, and time utilities",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "OkHttp & Retrofit",
        detail = "HTTP networking, SSE streaming, and REST client",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "Ktor",
        detail = "HTTP client and embedded CIO server",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "Koin",
        detail = "Dependency injection for Android and Compose",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "Coil",
        detail = "Asynchronous image, GIF, and SVG loading",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "BetterText",
        detail = "Markdown, LaTeX, and syntax-highlighted code rendering",
        license = "MIT",
    ),
    ThirdPartyLibrary(
        name = "HugeIcons Compose",
        detail = "Stroke icon vector library",
        license = "See upstream repository",
    ),
    ThirdPartyLibrary(
        name = "MCP Kotlin SDK",
        detail = "Model Context Protocol client SDK (rikkahub fork)",
        license = "MIT / Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "SQLite Android",
        detail = "Bundled SQLite native bindings (rikkahub fork)",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "Pebble Templates",
        detail = "Prompt and message templating engine",
        license = "BSD-3-Clause",
    ),
    ThirdPartyLibrary(
        name = "jsoup",
        detail = "HTML parsing and extraction",
        license = "MIT",
    ),
    ThirdPartyLibrary(
        name = "Haze",
        detail = "Blur and glass visual effects for Compose",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "JSch & Apache MINA SSHD",
        detail = "SSH and SFTP workspace connectivity",
        license = "BSD / Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "BouncyCastle",
        detail = "Cryptographic provider for SSH key handling",
        license = "MIT",
    ),
    ThirdPartyLibrary(
        name = "Termux Terminal View",
        detail = "Terminal emulator view component",
        license = "Apache-2.0",
    ),
    ThirdPartyLibrary(
        name = "ZXing",
        detail = "QR code generation and decoding",
        license = "Apache-2.0",
    ),
)

@Composable
fun OpenSourceLicensesPage() {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    val cardModifier = Modifier.clip(CardShape)
    val itemColors = ListItemDefaults.colors(
        containerColor = colorScheme.surfaceContainer,
        headlineColor = colorScheme.onSurface,
        supportingColor = colorScheme.onSurfaceVariant,
        leadingIconColor = colorScheme.onSurface,
        trailingIconColor = colorScheme.onSurfaceVariant,
    )
    val iconContainer = colorScheme.surfaceContainerHigh
    val iconContent = colorScheme.onSurface

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.open_source_licenses_title))
                },
                navigationIcon = {
                    BackButton()
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    scrolledContainerColor = colorScheme.background,
                ),
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding + PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "qloq_license") {
                CardGroup(
                    title = {
                        SectionTitle(stringResource(R.string.open_source_licenses_section_qloq))
                    },
                ) {
                    formItem(
                        modifier = cardModifier,
                        leadingContent = {
                            CardGroupIcon(
                                icon = HugeIcons.License,
                                containerColor = iconContainer,
                                contentColor = iconContent,
                            )
                        },
                        headlineContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Qloq",
                                    style = MaterialTheme.typography.titleLarge.merge(QloqWordmarkStyle),
                                )
                                LicenseBadge("GNU AGPL-3.0")
                            }
                        },
                        supportingContent = {
                            Text(stringResource(R.string.open_source_licenses_qloq_copyright))
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.open_source_licenses_qloq_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.open_source_licenses_repo_files_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    item(
                        modifier = cardModifier,
                        onClick = { context.openUrl(QLOQ_REPO_URL) },
                        leadingContent = {
                            CardGroupIcon(
                                icon = HugeIcons.Code,
                                containerColor = iconContainer,
                                contentColor = iconContent,
                            )
                        },
                        headlineContent = {
                            Text(stringResource(R.string.open_source_licenses_source_repo))
                        },
                        supportingContent = {
                            Text(QLOQ_REPO_URL)
                        },
                        trailingContent = {
                            Icon(
                                imageVector = HugeIcons.ExternalLink,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = colorScheme.onSurfaceVariant,
                            )
                        },
                        colors = itemColors,
                    )
                }
            }

            item(key = "upstream_attribution") {
                CardGroup(
                    title = {
                        SectionTitle(stringResource(R.string.open_source_licenses_section_upstream))
                    },
                ) {
                    formItem(
                        modifier = cardModifier,
                        leadingContent = {
                            CardGroupIcon(
                                icon = HugeIcons.GitBranch,
                                containerColor = iconContainer,
                                contentColor = iconContent,
                            )
                        },
                        headlineContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "RikkaHub",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                LicenseBadge("GNU AGPL-3.0")
                            }
                        },
                        supportingContent = {
                            Text(stringResource(R.string.open_source_licenses_upstream_copyright))
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.open_source_licenses_upstream_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    item(
                        modifier = cardModifier,
                        onClick = { context.openUrl(RIKKAHUB_REPO_URL) },
                        leadingContent = {
                            CardGroupIcon(
                                icon = HugeIcons.Code,
                                containerColor = iconContainer,
                                contentColor = iconContent,
                            )
                        },
                        headlineContent = {
                            Text(stringResource(R.string.open_source_licenses_upstream_repo))
                        },
                        supportingContent = {
                            Text(RIKKAHUB_REPO_URL)
                        },
                        trailingContent = {
                            Icon(
                                imageVector = HugeIcons.ExternalLink,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = colorScheme.onSurfaceVariant,
                            )
                        },
                        colors = itemColors,
                    )
                }
            }

            item(key = "third_party_libraries") {
                CardGroup(
                    title = {
                        SectionTitle(stringResource(R.string.open_source_licenses_section_libraries))
                    },
                ) {
                    CoreThirdPartyLibraries.forEach { library ->
                        item(
                            modifier = cardModifier,
                            leadingContent = {
                                CardGroupIcon(
                                    icon = HugeIcons.Package,
                                    containerColor = iconContainer,
                                    contentColor = iconContent,
                                )
                            },
                            headlineContent = {
                                Text(
                                    text = library.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                )
                            },
                            supportingContent = {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(library.detail)
                                    Text(
                                        text = library.license,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            },
                            colors = itemColors,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun LicenseBadge(text: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = colorScheme.surfaceContainerHigh,
        contentColor = colorScheme.onSurface,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
        )
    }
}
