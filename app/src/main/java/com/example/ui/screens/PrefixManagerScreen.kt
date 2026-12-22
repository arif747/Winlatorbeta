package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.codegen.ScriptTemplates
import com.example.data.db.InspectionRecordEntity
import com.example.data.db.PrefixSnapshotEntity
import com.example.data.db.WinePrefixEntity
import com.example.ui.components.CodeSnippetCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrefixManagerScreen(
    prefixes: List<WinePrefixEntity>,
    snapshots: List<PrefixSnapshotEntity>,
    prefillInspection: InspectionRecordEntity?,
    onConsumePrefill: () -> Unit,
    onCreatePrefix: (
        name: String,
        executableName: String,
        installDirRelative: String,
        wineArch: String,
        windowsVersion: String,
        silentArgs: String,
        winetricksDeps: String,
        unlinkZDrive: Boolean,
        blockNetwork: Boolean,
        expectedSha256: String,
        notes: String
    ) -> Unit,
    onDeletePrefix: (WinePrefixEntity) -> Unit,
    onCreateSnapshot: (WinePrefixEntity, String) -> Unit,
    onRollbackSnapshot: (WinePrefixEntity, PrefixSnapshotEntity) -> Unit,
    onDeleteSnapshot: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateSheet by remember { mutableStateOf(false) }
    var activeScriptPrefix by remember { mutableStateOf<WinePrefixEntity?>(null) }
    var activeSnapshotPrefix by remember { mutableStateOf<WinePrefixEntity?>(null) }
    var pendingPrefill by remember { mutableStateOf<InspectionRecordEntity?>(null) }

    LaunchedEffect(prefillInspection) {
        if (prefillInspection != null) {
            pendingPrefill = prefillInspection
            showCreateSheet = true
            onConsumePrefill()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    SectionHeader(
                        title = "Manajer WINEPREFIX & Skrip",
                        subtitle = "Profil isolasi per aplikasi dengan snapshot .tar.zst & generator Bash/.desktop Ubuntu"
                    )
                }

                if (prefixes.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Belum ada profil WINEPREFIX",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Tekan tombol + untuk membuat blueprint prefix terisolasi pertama Anda.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(prefixes, key = { it.id }) { prefix ->
                        val prefixSnaps = snapshots.filter { it.prefixId == prefix.id }
                        PrefixCard(
                            prefix = prefix,
                            snapshotCount = prefixSnaps.size,
                            onOpenScripts = { activeScriptPrefix = prefix },
                            onOpenSnapshots = { activeSnapshotPrefix = prefix },
                            onDelete = { onDeletePrefix(prefix) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                pendingPrefill = null
                showCreateSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_prefix_fab")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.cd_add_prefix)
            )
        }
    }

    if (showCreateSheet) {
        CreatePrefixBottomSheet(
            prefill = pendingPrefill,
            onDismiss = {
                showCreateSheet = false
                pendingPrefill = null
            },
            onSave = { name, exe, dir, arch, winVer, silent, deps, unlinkZ, blockNet, sha, notes ->
                onCreatePrefix(name, exe, dir, arch, winVer, silent, deps, unlinkZ, blockNet, sha, notes)
                showCreateSheet = false
                pendingPrefill = null
            }
        )
    }

    activeScriptPrefix?.let { prefix ->
        ScriptViewerBottomSheet(
            prefix = prefix,
            onDismiss = { activeScriptPrefix = null },
            onShowMessage = onShowMessage
        )
    }

    activeSnapshotPrefix?.let { prefix ->
        val prefixSnaps = snapshots.filter { it.prefixId == prefix.id }
        SnapshotBottomSheet(
            prefix = prefix,
            snapshots = prefixSnaps,
            onDismiss = { activeSnapshotPrefix = null },
            onCreateSnapshot = { label -> onCreateSnapshot(prefix, label) },
            onRollback = { snap -> onRollbackSnapshot(prefix, snap) },
            onDeleteSnapshot = onDeleteSnapshot
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrefixCard(
    prefix: WinePrefixEntity,
    snapshotCount: Int,
    onOpenScripts: () -> Unit,
    onOpenSnapshots: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prefix_card_${prefix.slug}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = prefix.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "~/.local/share/winrunner/prefixes/${prefix.slug}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_prefix_${prefix.slug}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = "${prefix.windowsVersion.uppercase()} • ${prefix.wineArch}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                StatusPill(
                    text = "Arg: ${prefix.silentArgs}",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    text = prefix.status,
                    containerColor = when (prefix.status) {
                        "Terpasang" -> statusColors.verifiedContainer
                        "Rollback" -> statusColors.warningContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = when (prefix.status) {
                        "Terpasang" -> statusColors.verified
                        "Rollback" -> statusColors.warning
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
                if (prefix.unlinkZDrive) {
                    StatusPill(
                        text = "Z:\\ Terputus",
                        containerColor = statusColors.verifiedContainer,
                        contentColor = statusColors.verified,
                        icon = Icons.Outlined.Shield
                    )
                }
                if (prefix.blockNetwork) {
                    StatusPill(
                        text = "Offline Firejail",
                        containerColor = statusColors.warningContainer,
                        contentColor = statusColors.warning,
                        icon = Icons.Outlined.WifiOff
                    )
                }
            }

            Text(
                text = "Installer: ${prefix.executableName}" +
                    if (prefix.winetricksDeps.isNotBlank()) "  •  winetricks: ${prefix.winetricksDeps}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (prefix.notes.isNotBlank()) {
                Text(
                    text = prefix.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenScripts,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_scripts_${prefix.slug}"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Skrip & .desktop", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenSnapshots,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_snapshots_${prefix.slug}"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Snapshot ($snapshotCount)", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreatePrefixBottomSheet(
    prefill: InspectionRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        executableName: String,
        installDirRelative: String,
        wineArch: String,
        windowsVersion: String,
        silentArgs: String,
        winetricksDeps: String,
        unlinkZDrive: Boolean,
        blockNetwork: Boolean,
        expectedSha256: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember {
        mutableStateOf(
            prefill?.fileName?.substringBeforeLast(".")?.replace("-", " ") ?: ""
        )
    }
    var exeName by remember { mutableStateOf(prefill?.fileName ?: "") }
    var installPath by remember { mutableStateOf("") }
    var wineArch by remember {
        mutableStateOf(if (prefill?.recommendedWineArch == "win32") "win32" else "win64")
    }
    var winVer by remember { mutableStateOf("win11") }
    var silentArgs by remember { mutableStateOf(prefill?.recommendedSilentArg?.ifBlank { "/S" } ?: "/S") }
    var selectedDeps by remember { mutableStateOf(setOf<String>()) }
    var unlinkZ by remember { mutableStateOf(true) }
    var blockNet by remember { mutableStateOf(false) }
    var expectedSha by remember { mutableStateOf(prefill?.sha256 ?: "") }
    var notes by remember { mutableStateOf("") }

    val availableDeps = listOf("corefonts", "vcrun2022", "dotnet48", "gdiplus")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Buat Profil WINEPREFIX Baru",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Semua konfigurasi diisolasi di ~/.local/share/winrunner/prefixes/<slug>.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama Aplikasi") },
                placeholder = { Text("Contoh: 7-Zip (x64)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prefix_name_input")
            )
            OutlinedTextField(
                value = exeName,
                onValueChange = { exeName = it },
                label = { Text("Nama File Installer (.exe)") },
                placeholder = { Text("Contoh: 7z2408-x64.exe") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = installPath,
                onValueChange = { installPath = it },
                label = { Text("Path Relatif Binary Terpasang (opsional)") },
                placeholder = { Text("drive_c/Program Files/App/app.exe") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Arsitektur & Versi Windows", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    listOf("win64", "win32").forEachIndexed { idx, opt ->
                        SegmentedButton(
                            selected = wineArch == opt,
                            onClick = { wineArch = opt },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) { Text(opt) }
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    listOf("win11", "win10").forEachIndexed { idx, opt ->
                        SegmentedButton(
                            selected = winVer == opt,
                            onClick = { winVer = opt },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) { Text(opt) }
                    }
                }
            }

            OutlinedTextField(
                value = silentArgs,
                onValueChange = { silentArgs = it },
                label = { Text("Argumen Silent Install") },
                placeholder = { Text("/S atau /VERYSILENT /NORESTART") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Dependensi Winetricks (opsional)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableDeps.forEach { dep ->
                    FilterChip(
                        selected = dep in selectedDeps,
                        onClick = {
                            selectedDeps = if (dep in selectedDeps) selectedDeps - dep else selectedDeps + dep
                        },
                        label = { Text(dep) }
                    )
                }
            }

            OutlinedTextField(
                value = expectedSha,
                onValueChange = { expectedSha = it },
                label = { Text("Expected SHA-256 (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Putus symlink Z:\\ (Sandbox)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Batasi akses installer ke root filesystem / Ubuntu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = unlinkZ, onCheckedChange = { unlinkZ = it })
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Blokir Jaringan (firejail --net=none)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Direkomendasikan untuk utilitas offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = blockNet, onCheckedChange = { blockNet = it })
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan (opsional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(
                        name,
                        exeName,
                        installPath,
                        wineArch,
                        winVer,
                        silentArgs,
                        selectedDeps.joinToString(","),
                        unlinkZ,
                        blockNet,
                        expectedSha,
                        notes
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_prefix_button")
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simpan Profil & Snapshot Awal")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScriptViewerBottomSheet(
    prefix: WinePrefixEntity,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf("Bash .sh", ".desktop", "runner.rs", "App.tsx")

    val (title, langTag, code) = when (tabIdx) {
        0 -> Triple(
            "scripts/${prefix.slug}-install.sh",
            "BASH",
            ScriptTemplates.generateBashAutomation(prefix)
        )
        1 -> Triple(
            "~/.local/share/applications/winrunner-${prefix.slug}.desktop",
            "XDG",
            ScriptTemplates.generateDesktopEntry(prefix)
        )
        2 -> Triple(
            "src-tauri/src/runner.rs",
            "RUST",
            ScriptTemplates.tauriRunnerRs
        )
        else -> Triple(
            "src/App.tsx",
            "TSX",
            ScriptTemplates.tauriAppTsx
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Generator Skrip — ${prefix.name}",
                style = MaterialTheme.typography.headlineSmall
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tabIdx == idx,
                        onClick = { tabIdx = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                        modifier = Modifier.testTag("script_tab_$idx")
                    ) {
                        Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            CodeSnippetCard(
                title = title,
                languageTag = langTag,
                code = code,
                onCopied = onShowMessage,
                copyTestTag = "copy_generated_script_button"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SnapshotBottomSheet(
    prefix: WinePrefixEntity,
    snapshots: List<PrefixSnapshotEntity>,
    onDismiss: () -> Unit,
    onCreateSnapshot: (String) -> Unit,
    onRollback: (PrefixSnapshotEntity) -> Unit,
    onDeleteSnapshot: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newLabel by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Snapshot & Rollback — ${prefix.name}",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Catatan titik rollback arsip .tar.zst sebelum instalasi atau pembaruan aplikasi di Ubuntu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newLabel,
                    onValueChange = { newLabel = it },
                    label = { Text("Label Snapshot") },
                    placeholder = { Text("pre-update-v2") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("snapshot_label_input")
                )
                Button(
                    onClick = {
                        onCreateSnapshot(newLabel)
                        newLabel = ""
                    },
                    modifier = Modifier.testTag("create_snapshot_button")
                ) {
                    Text("Simpan")
                }
            }

            if (snapshots.isEmpty()) {
                Text(
                    text = "Belum ada snapshot untuk profil ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                snapshots.forEach { snap ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = snap.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSnapshot(snap.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${snap.archiveFileName} • ~${snap.estimatedSizeMb} MB (${snap.compression})",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = dateFmt.format(Date(snap.createdAt)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onRollback(snap) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rollback_snap_${snap.id}")
                            ) {
                                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tandai Target Rollback")
                            }
                        }
                    }
                }
            }
        }
    }
}
