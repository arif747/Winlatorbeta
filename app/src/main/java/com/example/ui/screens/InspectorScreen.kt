package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.InspectionRecordEntity
import com.example.data.pe.PeAnalyzer
import com.example.ui.components.CodeSnippetCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatBytes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors

@Composable
fun InspectorScreen(
    isAnalyzing: Boolean,
    activeInspection: InspectionRecordEntity?,
    history: List<InspectionRecordEntity>,
    onPickExeUri: (android.net.Uri) -> Unit,
    onLoadDemoSample: (PeAnalyzer.DemoExeSample) -> Unit,
    onSelectHistory: (InspectionRecordEntity) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onCreatePrefixFromInspection: (InspectionRecordEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expectedHashInput by remember(activeInspection?.id) { mutableStateOf("") }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickExeUri(uri)
        }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Inspektor Header PE & SHA-256",
                    subtitle = "Analisis byte asli (MZ, PE\\0\\0, arsitektur & hash) via Storage Access Framework tanpa izin penyimpanan luas"
                )
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                            enabled = !isAnalyzing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_exe_button")
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Menganalisis byte PE & SHA-256...")
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pilih File .EXE dari Perangkat")
                            }
                        }

                        Text(
                            text = "Atau uji cepat parser dengan sampel header sintetis (Demo):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onLoadDemoSample(PeAnalyzer.DemoExeSample.SEVEN_ZIP_X64)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_7zip_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text("7-Zip x64 (Demo)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    onLoadDemoSample(PeAnalyzer.DemoExeSample.NOTEPAD_PP_X64)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_npp_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text("Notepad++ (Demo)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (activeInspection != null) {
                item {
                    ActiveInspectionResultCard(
                        record = activeInspection,
                        expectedHash = expectedHashInput,
                        onExpectedHashChange = { expectedHashInput = it },
                        onCopyHash = {
                            copyToClipboard(context, "SHA-256 ${activeInspection.fileName}", activeInspection.sha256)
                            onShowMessage("SHA-256 disalin ke clipboard")
                        },
                        onCreatePrefix = { onCreatePrefixFromInspection(activeInspection) },
                        onShowMessage = onShowMessage
                    )
                }
            } else {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Belum ada binary yang dianalisis",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pilih file .exe/.dll lokal atau tekan salah satu tombol Demo di atas untuk melihat validasi magic MZ, signature PE\\0\\0, arsitektur COFF, hexdump, dan SHA-256.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeader(
                        title = "Riwayat Inspeksi (${history.size})",
                        subtitle = "Tersimpan lokal di perangkat (Room SQLite)"
                    )
                }
                items(history, key = { it.id }) { item ->
                    InspectionHistoryRow(
                        record = item,
                        selected = activeInspection?.id == item.id,
                        onClick = { onSelectHistory(item) },
                        onDelete = { onDeleteHistory(item.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ActiveInspectionResultCard(
    record: InspectionRecordEntity,
    expectedHash: String,
    onExpectedHashChange: (String) -> Unit,
    onCopyHash: () -> Unit,
    onCreatePrefix: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val statusColors = LocalStatusColors.current
    val trimmedExpected = expectedHash.trim().lowercase()
    val hashCheckState = when {
        trimmedExpected.isEmpty() -> null
        trimmedExpected == record.sha256.lowercase() -> true
        else -> false
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (record.isValidPe) statusColors.verified.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (record.isValidPe) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = if (record.isValidPe) statusColors.verified else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = record.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                StatusPill(
                    text = if (record.isValidPe) "PE VALID" else "INVALID",
                    containerColor = if (record.isValidPe) statusColors.verifiedContainer else MaterialTheme.colorScheme.errorContainer,
                    contentColor = if (record.isValidPe) statusColors.verified else MaterialTheme.colorScheme.error
                )
            }

            if (record.isDemoSample) {
                StatusPill(
                    text = "Sampel Header Sintetis (Demo)",
                    containerColor = statusColors.warningContainer,
                    contentColor = statusColors.warning
                )
            }

            if (!record.errorReason.isNullOrBlank()) {
                Text(
                    text = record.errorReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Metadata grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MetaPairRow("Magic MZ / PE\\0\\0", "${if (record.hasMzMagic) "MZ OK" else "MZ X"} • ${if (record.hasPeSignature) "PE OK (0x${record.peOffset.toString(16).uppercase()})" else "PE X"}")
                MetaPairRow("Arsitektur COFF", record.architecture)
                MetaPairRow("Format Header", record.peFormat)
                MetaPairRow("Subsystem", record.subsystem)
                MetaPairRow("Ukuran & Seksi", "${formatBytes(record.fileSizeBytes)} • ${record.sectionCount} sections")
                MetaPairRow("Rekomendasi WINEARCH", record.recommendedWineArch)
                MetaPairRow("Deteksi Installer", "${record.installerHint} (${record.recommendedSilentArg.ifBlank { "-" }})")
                MetaPairRow("Timestamp Kompilasi", record.compileTimestampUtc)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // SHA-256 block
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SHA-256 Checksum",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onCopyHash,
                        modifier = Modifier.testTag("copy_sha256_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Salin SHA-256",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = statusColors.codeBg,
                    border = BorderStroke(1.dp, statusColors.codeBorder)
                ) {
                    Text(
                        text = record.sha256,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = expectedHash,
                    onValueChange = onExpectedHashChange,
                    label = { Text("Cocokkan SHA-256 resmi (opsional)") },
                    placeholder = { Text("Tempel 64 hex karakter...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expected_sha256_input")
                )

                if (hashCheckState != null) {
                    StatusPill(
                        text = if (hashCheckState) "Checksum COCOK (terverifikasi)" else "Checksum TIDAK COCOK! Jangan jalankan.",
                        containerColor = if (hashCheckState) statusColors.verifiedContainer else MaterialTheme.colorScheme.errorContainer,
                        contentColor = if (hashCheckState) statusColors.verified else MaterialTheme.colorScheme.error,
                        icon = if (hashCheckState) Icons.Outlined.VerifiedUser else Icons.Outlined.ErrorOutline
                    )
                }
            }

            CodeSnippetCard(
                title = "Hex Header Dump (96 byte pertama)",
                languageTag = "HEX",
                code = record.hexPreview,
                onCopied = onShowMessage,
                allowShare = false,
                copyTestTag = "copy_hex_button"
            )

            if (record.isValidPe) {
                Button(
                    onClick = onCreatePrefix,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_prefix_from_pe_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddBox,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buat Profil WINEPREFIX dari Hasil Ini")
                }
            }
        }
    }
}

@Composable
private fun MetaPairRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f)
        )
    }
}

@Composable
private fun InspectionHistoryRow(
    record: InspectionRecordEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("inspection_history_${record.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = if (record.isValidPe) statusColors.verified else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(if (record.isValidPe) "${record.architecture} • ${record.recommendedWineArch}" else "PE Tidak Valid")
                        append(" • ${formatBytes(record.fileSizeBytes)}")
                        if (record.isDemoSample) append(" • Demo")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_inspection_${record.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
