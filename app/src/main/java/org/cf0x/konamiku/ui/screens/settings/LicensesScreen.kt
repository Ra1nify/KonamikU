package org.cf0x.konamiku.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import org.cf0x.konamiku.R
import org.cf0x.konamiku.data.DesignSystem
import org.cf0x.konamiku.ui.components.DsDivider
import org.cf0x.konamiku.ui.components.DsGroup
import org.cf0x.konamiku.ui.components.DsItem
import org.cf0x.konamiku.ui.components.DsScaffold
import org.cf0x.konamiku.ui.components.DsTopAppBar
import org.cf0x.konamiku.ui.components.LocalOuterBottomPadding
import org.cf0x.konamiku.ui.components.dsVerticalScroll
import org.cf0x.konamiku.ui.theme.DsIcons
import org.cf0x.konamiku.ui.theme.KonamikuSpacing
import org.cf0x.konamiku.ui.theme.LocalDesignSystem

private data class LicenseEntry(
    val key: String,
    val name: String,
    val license: String,
    val assets: List<String>
)

private val LICENSE_ENTRIES = listOf(
    LicenseEntry(
        key = "konamiku",
        name = "KonamikU",
        license = "GNU GPL v3.0",
        assets = listOf("GPL-3.0.txt")
    ),
    LicenseEntry(
        key = "androidx",
        name = "AndroidX / Jetpack Compose / Material Components",
        license = "Apache License 2.0",
        assets = listOf("Apache-2.0.txt")
    ),
    LicenseEntry(
        key = "kotlin",
        name = "Kotlin / kotlinx.coroutines / kotlinx.serialization",
        license = "Apache License 2.0",
        assets = listOf("Apache-2.0.txt")
    ),
    LicenseEntry(
        key = "materialicons",
        name = "Material Icons",
        license = "Apache License 2.0",
        assets = listOf("Apache-2.0.txt")
    ),
    LicenseEntry(
        key = "materialkolor",
        name = "MaterialKolor",
        license = "MIT License / Apache License 2.0",
        assets = listOf("MaterialKolor-MIT.txt", "Apache-2.0.txt")
    ),
    LicenseEntry(
        key = "coui",
        name = "COUI-Kit (COUI / COUI Material3 / COUI Icons)",
        license = "Mozilla Public License 2.0",
        assets = listOf("COUI-MPL-2.0.txt")
    ),
    LicenseEntry(
        key = "lucide",
        name = "Lucide Icons (icons-lucide-android)",
        license = "ISC License (icons) / MIT License (library)",
        assets = listOf("Lucide-ISC.txt", "ComposeIcons-MIT.txt")
    ),
    LicenseEntry(
        key = "libxposed",
        name = "libxposed (API / Service)",
        license = "Apache License 2.0",
        assets = listOf("Apache-2.0.txt")
    ),
    LicenseEntry(
        key = "hiddenapibypass",
        name = "HiddenApiBypass",
        license = "Apache License 2.0",
        assets = listOf("Apache-2.0.txt")
    ),
    LicenseEntry(
        key = "dexkit",
        name = "DexKit",
        license = "LGPL-3.0 / Apache License 2.0",
        assets = listOf("LGPL-3.0.txt", "Apache-2.0.txt")
    ),
    LicenseEntry(
        key = "shadowhook",
        name = "ShadowHook",
        license = "MIT License",
        assets = listOf("ShadowHook-MIT.txt")
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val isCoui = LocalDesignSystem.current == DesignSystem.COUI
    val outerBottomPadding = LocalOuterBottomPadding.current
    var expandedKey by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    DsScaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            DsTopAppBar(
                title = stringResource(R.string.setting_licenses),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = DsIcons.back(),
                            contentDescription = stringResource(R.string.card_add_cancel)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val bottomInset = maxOf(innerPadding.calculateBottomPadding(), outerBottomPadding)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .dsVerticalScroll(rememberScrollState())
                .padding(
                    start = if (isCoui) 0.dp else KonamikuSpacing.lg,
                    end = if (isCoui) 0.dp else KonamikuSpacing.lg,
                    top = innerPadding.calculateTopPadding() + if (isCoui) 4.dp else KonamikuSpacing.md,
                    bottom = bottomInset + KonamikuSpacing.md
                ),
            verticalArrangement = Arrangement.spacedBy(if (isCoui) 0.dp else KonamikuSpacing.sectionGap)
        ) {
            Text(
                text = stringResource(R.string.licenses_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = if (isCoui) CouiPageDefaults.horizontalMargin else 0.dp,
                    vertical = KonamikuSpacing.sm
                )
            )
            DsGroup {
                LICENSE_ENTRIES.forEachIndexed { index, entry ->
                    if (index > 0) DsDivider()
                    val expanded = expandedKey == entry.key
                    DsItem(
                        title = entry.name,
                        summary = entry.license,
                        trailing = {
                            Icon(
                                imageVector = DsIcons.chevronDown(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = if (expanded) 180f else 0f }
                            )
                        },
                        onClick = {
                            expandedKey = if (expanded) null else entry.key
                        }
                    )
                    if (expanded) {
                        val licenseText = remember(entry.key) {
                            entry.assets.joinToString("\n\n") { asset ->
                                runCatching {
                                    context.assets.open("licenses/$asset").bufferedReader().use {
                                        it.readText()
                                    }
                                }.getOrDefault(asset)
                            }
                        }
                        Text(
                            text = licenseText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = KonamikuSpacing.lg,
                                    end = KonamikuSpacing.lg,
                                    bottom = KonamikuSpacing.md
                                )
                        )
                    }
                }
            }
        }
    }
}
