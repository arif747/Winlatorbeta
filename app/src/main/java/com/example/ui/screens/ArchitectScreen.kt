package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.codegen.ScriptTemplates
import com.example.data.model.ArchitectContent
import com.example.data.model.ArchitectureModule
import com.example.data.model.ComparisonMetric
import com.example.ui.components.CodeSnippetCard
import com.example.ui.components.HonestDisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalStatusColors
import com.example.ui.viewmodel.AppDestination

@Composable
fun ArchitectScreen(
    prefixCount: Int,
    securityProgressText: String,
    onNavigate: (AppDestination) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var scenarioIndex by remember { mutableIntStateOf(0) }
    var expandedModuleId by remember { mutableStateOf<String?>("prefix_mgr") }
    val statusColors = LocalStatusColors.current

    val metrics = if (scenarioIndex == 0) {
        ArchitectContent.lightAppComparisons
    } else {
        ArchitectContent.heavyAppComparisons
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeroBlueprintCard(
                    prefixCount = prefixCount,
                    securityProgressText = securityProgressText,
                    onOpenInspector = { onNavigate(AppDestination.INSPECTOR) },
                    onOpenPrefixes = { onNavigate(AppDestination.PREFIXES) }
                )
            }

            item {
                HonestDisclaimerBanner(
                    text = "Kejujuran teknis: Aplikasi UI (Android/Tauri/Electron) TIDAK bisa menjalankan file .exe secara native tanpa backend emulasi/kompatibilitas. Di Ubuntu x86_64, gunakan Wine Prefix terisolasi (win11) untuk utilitas ringan seperti 7-Zip & Notepad++, atau QEMU/KVM hanya bila butuh kernel Windows asli. Perangkat Android ini berfungsi sebagai inspektor PE nyata, perancang prefix, dan generator skrip."
                )
            }

            item {
                SectionHeader(
                    title = "Wine Prefix vs QEMU/KVM",
                    subtitle = "Perbandingan realistis berdasarkan skenario beban kerja"
                )
                Spacer(modifier = Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val labels = listOf("Ringan (7-Zip / N++)", "Berat / Kernel Win11")
                    labels.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = scenarioIndex == idx,
                            onClick = { scenarioIndex = idx },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = labels.size
                            ),
                            modifier = Modifier.testTag("comparison_tab_$idx")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            items(metrics, key = { it.aspect }) { metric ->
                ComparisonMetricCard(metric = metric)
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "Arsitektur Modular Ubuntu",
                    subtitle = "Ketuk setiap lapisan untuk melihat stack & antarmuka Rust"
                )
            }

            items(ArchitectContent.modularArchitecture, key = { it.id }) { module ->
                ArchitectureModuleCard(
                    module = module,
                    expanded = expandedModuleId == module.id,
                    onToggle = {
                        expandedModuleId = if (expandedModuleId == module.id) null else module.id
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "Struktur Direktori Proyek",
                    subtitle = "Rekomendasi monorepo Rust/Tauri untuk Ubuntu 22.04/24.04 LTS"
                )
                Spacer(modifier = Modifier.height(8.dp))
                CodeSnippetCard(
                    title = "win11-exe-installer/ (tree)",
                    languageTag = "TREE",
                    code = ScriptTemplates.projectDirectoryTree,
                    onCopied = onShowMessage,
                    copyTestTag = "copy_tree_button"
                )
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = statusColors.verifiedContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, statusColors.verified.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = statusColors.verified,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ekspektasi Kompatibilitas Realistis",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Wine tidak menjamin kompatibilitas 100%. Utilitas Win32 standar (7-Zip, Notepad++) berjalan sangat baik; aplikasi dengan anti-cheat/driver ring-0 tetap butuh QEMU/KVM.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroBlueprintCard(
    prefixCount: Int,
    securityProgressText: String,
    onOpenInspector: () -> Unit,
    onOpenPrefixes: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_arch_hero_1797921627964),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(MaterialTheme.shapes.large)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f),
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.45f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "UBUNTU 22.04/24.04",
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = Icons.Outlined.Terminal
                    )
                    StatusPill(
                        text = "WINE WIN11 + KVM",
                        containerColor = statusColors.verifiedContainer.copy(alpha = 0.9f),
                        contentColor = statusColors.verified,
                        icon = Icons.Outlined.Layers
                    )
                }

                Text(
                    text = "Windows 11 App Runner\n& EXE Installer Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Prototipe arsitektur, inspeksi PE header & SHA-256 nyata, manajemen WINEPREFIX terisolasi, serta generator skrip otomatis untuk Linux.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$prefixCount",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Profil Prefix",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column {
                        Text(
                            text = securityProgressText,
                            style = MaterialTheme.typography.titleMedium,
                            color = statusColors.verified
                        )
                        Text(
                            text = "Checklist Aman",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column {
                        Text(
                            text = "PE32/PE32+",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Parser Lokal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenInspector,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_inspect_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("Inspeksi .EXE", maxLines = 1)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenPrefixes,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_prefixes_button"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("Kelola Prefix", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMetricCard(metric: ComparisonMetric) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metric.aspect,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    text = metric.winnerLabel,
                    containerColor = if (metric.wineScore >= metric.qemuScore) {
                        statusColors.verifiedContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = if (metric.wineScore >= metric.qemuScore) {
                        statusColors.verified
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    }
                )
            }

            MetricBarRow(
                label = "Wine Prefix",
                detail = metric.wineValue,
                score = metric.wineScore,
                barColor = MaterialTheme.colorScheme.primary
            )
            MetricBarRow(
                label = "QEMU/KVM",
                detail = metric.qemuValue,
                score = metric.qemuScore,
                barColor = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@Composable
private fun MetricBarRow(
    label: String,
    detail: String,
    score: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = barColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(score.coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun ArchitectureModuleCard(
    module: ArchitectureModule,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("arch_module_${module.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (module.isFutureHook) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (module.isFutureHook) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (module.isFutureHook) Icons.Outlined.Memory else Icons.Outlined.Layers,
                            contentDescription = null,
                            tint = if (module.isFutureHook) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = module.layerTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (module.isFutureHook) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Tutup detail" else "Buka detail",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = "Stack: ${module.stackChoice}",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = module.responsibility,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LocalStatusColors.current.codeBg,
                        border = BorderStroke(1.dp, LocalStatusColors.current.codeBorder)
                    ) {
                        Text(
                            text = module.keyInterface,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
