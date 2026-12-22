package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.codegen.ScriptTemplates
import com.example.data.db.TestStepEntity
import com.example.ui.components.CodeSnippetCard
import com.example.ui.components.HonestDisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class SimulatedLogLine(
    val stream: String, // "system" | "stdout" | "stderr"
    val line: String
)

@Composable
fun TestingGuideScreen(
    steps: List<TestStepEntity>,
    onToggleStep: (String, Boolean) -> Unit,
    onResetSteps: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var modeIdx by remember { mutableIntStateOf(1) } // 0: Langkah Uji, 1: Tauri v2 + Rust, 2: Validator PE
    val completed = steps.count { it.isCompleted }
    val progress = if (steps.isEmpty()) 0f else completed.toFloat() / steps.size.toFloat()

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
                    title = "Panduan Uji & Tauri Studio",
                    subtitle = "Langkah Ubuntu LTS, simulator IPC Tauri v2 + kode sumber siap salin",
                    trailing = {
                        if (modeIdx == 0) {
                            TextButton(
                                onClick = onResetSteps,
                                modifier = Modifier.testTag("reset_steps_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Uji (${completed}/${steps.size})", "Tauri + Rust", "Validator PE").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = modeIdx == idx,
                            onClick = { modeIdx = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3),
                            modifier = Modifier.testTag("testing_mode_$idx")
                        ) { Text(label, maxLines = 1) }
                    }
                }
            }

            when (modeIdx) {
                0 -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = if (completed == steps.size && steps.isNotEmpty()) {
                                    "Seluruh langkah pengujian di Ubuntu selesai ditandai!"
                                } else {
                                    "Progres: $completed dari ${steps.size} langkah selesai. Ketuk nomor langkah setelah berhasil."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(steps, key = { it.id }) { step ->
                        TestStepCard(
                            step = step,
                            onToggle = { onToggleStep(step.id, !step.isCompleted) },
                            onShowMessage = onShowMessage
                        )
                    }
                }

                1 -> {
                    item {
                        HonestDisclaimerBanner(
                            text = "Preview Interaktif IPC Tauri v2: Di bawah adalah simulasi alur UI React + streaming event install-log / install-done dari backend Rust (runner.rs). Perangkat Android ini tidak mengeksekusi Wine—salin 6 file sumber Tauri di bawah ke proyek Ubuntu Anda untuk dijalankan nyata."
                        )
                    }
                    item {
                        TauriIpcPreviewCard(onShowMessage = onShowMessage)
                    }
                    item {
                        TauriSourceBrowserCard(onShowMessage = onShowMessage)
                    }
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Catatan Menjalankan di Ubuntu",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "1. Pastikan wine & winecfg tersedia: sudo apt update && sudo apt install -y wine64 winetricks\n" +
                                        "2. 7-Zip & Notepad++ umumnya memakai flag /S; beberapa installer memakai /VERYSILENT atau /qn.\n" +
                                        "3. Jangan jalankan Tauri dev/build dengan sudo agar izin ~/.local/share tetap bersih.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                else -> {
                    item {
                        CodeSnippetCard(
                            title = "crates/pe_inspector/src/lib.rs",
                            languageTag = "RUST",
                            code = ScriptTemplates.rustValidatorCode,
                            onCopied = onShowMessage,
                            copyTestTag = "copy_rust_ref"
                        )
                    }
                    item {
                        CodeSnippetCard(
                            title = "scripts/pe_validator.py",
                            languageTag = "PYTHON",
                            code = ScriptTemplates.pythonValidatorCode,
                            onCopied = onShowMessage,
                            copyTestTag = "copy_python_ref"
                        )
                    }
                    item {
                        CodeSnippetCard(
                            title = "win11-exe-installer/ (tree)",
                            languageTag = "TREE",
                            code = ScriptTemplates.projectDirectoryTree,
                            onCopied = onShowMessage,
                            copyTestTag = "copy_tree_ref"
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TauriIpcPreviewCard(onShowMessage: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val statusColors = LocalStatusColors.current

    var exeName by remember { mutableStateOf("npp.8.6.9.Installer.x64.exe") }
    var rawPrefix by remember { mutableStateOf("notepadpp-win11") }
    var silentMode by remember { mutableStateOf(true) }
    var silentArgs by remember { mutableStateOf("/S") }
    var isRunning by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Siap") }
    val logs = remember { mutableStateListOf<SimulatedLogLine>() }

    val cleanPrefix = remember(rawPrefix) { ScriptTemplates.sanitizePrefixName(rawPrefix) }
    val prefixPath = "~/.local/share/win11-runner/prefixes/${cleanPrefix.ifEmpty { "..." }}"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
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
                Text(
                    text = "Simulasi IPC Tauri (Demo UI)",
                    style = MaterialTheme.typography.titleMedium
                )
                StatusPill(
                    text = "PREVIEW ONLY",
                    containerColor = statusColors.warningContainer,
                    contentColor = statusColors.warning
                )
            }

            OutlinedTextField(
                value = exeName,
                onValueChange = { exeName = it },
                enabled = !isRunning,
                label = { Text("File Installer (.exe)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sim_exe_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = rawPrefix,
                    onValueChange = { rawPrefix = it },
                    enabled = !isRunning,
                    label = { Text("Nama Prefix Terisolasi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sim_prefix_input")
                )
                Text(
                    text = "Direktori hasil sanitasi: $prefixPath",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = !isRunning) { silentMode = !silentMode }
                ) {
                    Checkbox(
                        checked = silentMode,
                        onCheckedChange = { if (!isRunning) silentMode = it },
                        enabled = !isRunning
                    )
                    Text("Mode Silent", style = MaterialTheme.typography.bodyMedium)
                }
                if (silentMode) {
                    OutlinedTextField(
                        value = silentArgs,
                        onValueChange = { silentArgs = it },
                        enabled = !isRunning,
                        label = { Text("Args") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("npp.8.6.9.Installer.x64.exe" to "/S", "7z2408-x64.exe" to "/S", "app-inno.exe" to "/VERYSILENT", "setup.msi" to "/qn").forEach { (preset, arg) ->
                    FilterChip(
                        selected = exeName == preset,
                        onClick = {
                            if (!isRunning) {
                                exeName = preset
                                silentArgs = arg
                                rawPrefix = preset.substringBefore(".").lowercase() + "-win11"
                            }
                        },
                        label = { Text(preset.substringBefore("."), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (isRunning || cleanPrefix.isEmpty()) return@Button
                        isRunning = true
                        logs.clear()
                        statusText = "Menyiapkan prefix Windows 11..."
                        scope.launch {
                            val argsDesc = if (silentMode && silentArgs.isNotBlank()) " ${silentArgs.trim()}" else ""
                            val script = listOf(
                                SimulatedLogLine("system", "[SIM] invoke(\"start_exe_install\", { prefixName: \"$cleanPrefix\", silentMode: $silentMode })"),
                                SimulatedLogLine("system", "[SIM] Mengatur WINEPREFIX ke win11: $prefixPath"),
                                SimulatedLogLine("stdout", "winecfg -v win11 -> WINEDEBUG=-all"),
                                SimulatedLogLine("stderr", "wine: created the configuration directory '$prefixPath'"),
                                SimulatedLogLine("system", "[SIM] Menjalankan installer: $exeName$argsDesc"),
                                SimulatedLogLine("stdout", "Extracting installer payload... (simulasi)"),
                                SimulatedLogLine("stdout", "Writing registry entries to user.reg (isolated)"),
                                SimulatedLogLine("system", "[SIM] emit(\"install-done\", { success: true, code: 0 })")
                            )
                            for (line in script) {
                                delay(260)
                                logs.add(line)
                            }
                            statusText = "Simulasi selesai (exit 0) • $cleanPrefix"
                            isRunning = false
                            onShowMessage("Simulasi IPC Tauri selesai")
                        }
                    },
                    enabled = !isRunning && cleanPrefix.isNotEmpty() && exeName.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_tauri_sim_button")
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "Streaming..." else "Simulasi Log IPC", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        logs.clear()
                        statusText = "Siap"
                    },
                    enabled = !isRunning
                ) {
                    Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bersihkan")
                }
            }

            // Live log console
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = statusColors.codeBg,
                border = BorderStroke(1.dp, statusColors.codeBorder)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(statusColors.codeBorder.copy(alpha = 0.4f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Log Instalasi (Demo IPC)",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColors.codeText
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (logs.isEmpty()) {
                            Text(
                                text = "Belum ada log simulasi. Tekan \"Simulasi Log IPC\" untuk melihat alur event install-log & install-done.",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            logs.forEach { entry ->
                                val tint = when (entry.stream) {
                                    "stderr" -> MaterialTheme.colorScheme.error
                                    "system" -> statusColors.verified
                                    else -> statusColors.codeText
                                }
                                Text(
                                    text = "[${entry.stream}] ${entry.line}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TauriSourceBrowserCard(onShowMessage: (String) -> Unit) {
    val files = ScriptTemplates.tauriBlueprintFiles
    var selectedFileId by remember { mutableStateOf(files.first().id) }
    val activeFile = files.firstOrNull { it.id == selectedFileId } ?: files.first()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Kode Sumber Tauri v2 + React + Rust",
            subtitle = "Pilih file proyek lalu salin atau bagikan ke Ubuntu host Anda"
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            files.forEach { file ->
                FilterChip(
                    selected = file.id == selectedFileId,
                    onClick = { selectedFileId = file.id },
                    label = { Text(file.label) },
                    modifier = Modifier.testTag("tauri_file_${file.id}")
                )
            }
        }
        CodeSnippetCard(
            title = activeFile.path,
            languageTag = activeFile.langTag,
            code = activeFile.content,
            onCopied = onShowMessage,
            copyTestTag = "copy_tauri_file_${activeFile.id}"
        )
    }
}

@Composable
private fun TestStepCard(
    step: TestStepEntity,
    onToggle: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("test_step_${step.stepNumber}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (step.isCompleted) statusColors.verified.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (step.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (step.isCompleted) "Selesai" else "Belum selesai",
                    tint = if (step.isCompleted) statusColors.verified else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LANGKAH 0${step.stepNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (step.isCompleted) statusColors.verified else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = step.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CodeSnippetCard(
                title = "Terminal Ubuntu (langkah ${step.stepNumber})",
                languageTag = "BASH",
                code = step.commandBlock,
                onCopied = onShowMessage,
                copyTestTag = "copy_step_cmd_${step.stepNumber}"
            )

            Surface(
                shape = MaterialTheme.shapes.small,
                color = statusColors.verifiedContainer.copy(alpha = 0.35f)
            ) {
                Text(
                    text = "Ekspektasi: ${step.expectedOutput}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                )
            }
        }
    }
}
