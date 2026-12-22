package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.InspectionRecordEntity
import com.example.data.db.PrefixSnapshotEntity
import com.example.data.db.SecurityCheckEntity
import com.example.data.db.TestStepEntity
import com.example.data.db.WinRunnerDatabase
import com.example.data.db.WinePrefixEntity
import com.example.data.pe.PeAnalyzer
import com.example.data.repository.WinRunnerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class AppDestination(val label: String) {
    ARCHITECT("Arsitek"),
    INSPECTOR("Inspektor"),
    PREFIXES("Prefix"),
    SECURITY("Keamanan"),
    TESTING("Uji")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: WinRunnerRepository

    init {
        val db = WinRunnerDatabase.getInstance(application)
        repository = WinRunnerRepository(db.dao())
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
        }
    }

    val prefixes: StateFlow<List<WinePrefixEntity>> = repository.prefixes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val snapshots: StateFlow<List<PrefixSnapshotEntity>> = repository.allSnapshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inspections: StateFlow<List<InspectionRecordEntity>> = repository.inspections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val securityChecks: StateFlow<List<SecurityCheckEntity>> = repository.securityChecks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val testSteps: StateFlow<List<TestStepEntity>> = repository.testSteps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedDestination = MutableStateFlow(AppDestination.ARCHITECT)
    val selectedDestination: StateFlow<AppDestination> = _selectedDestination.asStateFlow()

    private val _darkTheme = MutableStateFlow(true)
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _activeInspection = MutableStateFlow<InspectionRecordEntity?>(null)
    val activeInspection: StateFlow<InspectionRecordEntity?> = _activeInspection.asStateFlow()

    private val _prefillPrefixFromInspection = MutableStateFlow<InspectionRecordEntity?>(null)
    val prefillPrefixFromInspection: StateFlow<InspectionRecordEntity?> =
        _prefillPrefixFromInspection.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    fun navigateTo(destination: AppDestination) {
        _selectedDestination.value = destination
    }

    fun toggleTheme() {
        _darkTheme.value = !_darkTheme.value
    }

    fun showMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    fun inspectUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                val record = withContext(Dispatchers.IO) {
                    val (displayName, size) = queryFileMeta(context, uri)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        PeAnalyzer.analyzeStream(
                            fileName = displayName,
                            inputStream = stream,
                            knownSizeBytes = size,
                            isDemoSample = false
                        )
                    } ?: throw IllegalStateException("Tidak dapat membuka aliran berkas.")
                }
                val newId = withContext(Dispatchers.IO) {
                    repository.addInspection(record)
                }
                _activeInspection.value = record.copy(id = newId)
                val statusMsg = if (record.isValidPe) {
                    "PE Valid terdeteksi: ${record.architecture} (${record.peFormat})"
                } else {
                    "Berkas bukan PE Windows valid"
                }
                showMessage(statusMsg)
            } catch (e: Exception) {
                showMessage("Gagal membaca berkas: ${e.message ?: "kesalahan I/O"}")
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun inspectDemoSample(sample: PeAnalyzer.DemoExeSample) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            val record = withContext(Dispatchers.IO) {
                val parsed = PeAnalyzer.analyzeDemoSample(sample)
                val id = repository.addInspection(parsed)
                parsed.copy(id = id)
            }
            _activeInspection.value = record
            _isAnalyzing.value = false
            showMessage("Memuat sampel header sintetis: ${sample.fileName}")
        }
    }

    fun selectInspection(record: InspectionRecordEntity) {
        _activeInspection.value = record
    }

    fun deleteInspection(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteInspection(id)
            if (_activeInspection.value?.id == id) {
                _activeInspection.value = null
            }
        }
        showMessage("Riwayat inspeksi dihapus")
    }

    fun sendInspectionToNewPrefix(record: InspectionRecordEntity) {
        _prefillPrefixFromInspection.value = record
        _selectedDestination.value = AppDestination.PREFIXES
    }

    fun clearPrefillInspection() {
        _prefillPrefixFromInspection.value = null
    }

    fun createPrefix(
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
    ) {
        val cleanName = name.trim().ifEmpty { "Aplikasi Windows Baru" }
        val slug = cleanName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "app-${System.currentTimeMillis() % 1000}" }
        val cleanExe = executableName.trim().ifEmpty { "$slug-setup.exe" }
        val cleanInstall = installDirRelative.trim()
            .ifEmpty { "drive_c/Program Files/$cleanName/app.exe" }

        viewModelScope.launch(Dispatchers.IO) {
            val id = repository.addPrefix(
                WinePrefixEntity(
                    name = cleanName,
                    slug = slug,
                    executableName = cleanExe,
                    installDirRelative = cleanInstall,
                    wineArch = wineArch,
                    windowsVersion = windowsVersion,
                    silentArgs = silentArgs.trim().ifEmpty { "/S" },
                    winetricksDeps = winetricksDeps.trim(),
                    unlinkZDrive = unlinkZDrive,
                    blockNetwork = blockNetwork,
                    status = "Siap",
                    expectedSha256 = expectedSha256.trim().lowercase(Locale.US),
                    notes = notes.trim()
                )
            )
            repository.addSnapshot(
                PrefixSnapshotEntity(
                    prefixId = id,
                    label = "init-clean-$windowsVersion",
                    archiveFileName = "$slug-init-clean-$windowsVersion.tar.zst",
                    compression = "tar.zst",
                    estimatedSizeMb = if (wineArch == "win64") 220 else 165
                )
            )
        }
        showMessage("Profil WINEPREFIX '$cleanName' dibuat")
    }

    fun deletePrefix(prefix: WinePrefixEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePrefix(prefix.id)
        }
        showMessage("Profil '${prefix.name}' dihapus")
    }

    fun createSnapshot(prefix: WinePrefixEntity, label: String) {
        val cleanLabel = label.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]+"), "-")
            .trim('-')
            .ifEmpty { "snap-${System.currentTimeMillis() / 1000}" }
        viewModelScope.launch(Dispatchers.IO) {
            repository.addSnapshot(
                PrefixSnapshotEntity(
                    prefixId = prefix.id,
                    label = cleanLabel,
                    archiveFileName = "${prefix.slug}-$cleanLabel.tar.zst",
                    compression = "tar.zst",
                    estimatedSizeMb = if (prefix.winetricksDeps.isNotBlank()) 285 else 210
                )
            )
            repository.updatePrefix(prefix.copy(updatedAt = System.currentTimeMillis()))
        }
        showMessage("Snapshot '$cleanLabel' dicatat untuk ${prefix.name}")
    }

    fun rollbackToSnapshot(prefix: WinePrefixEntity, snapshot: PrefixSnapshotEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePrefix(
                prefix.copy(
                    status = "Rollback",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        showMessage("Target rollback diset ke '${snapshot.label}' — salin skrip Bash untuk eksekusi di Ubuntu")
    }

    fun deleteSnapshot(snapshotId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSnapshot(snapshotId)
        }
        showMessage("Snapshot dihapus")
    }

    fun toggleSecurityCheck(id: String, checked: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleSecurityCheck(id, checked)
        }
    }

    fun resetSecurityChecks() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetSecurityChecks()
        }
        showMessage("Checklist keamanan direset")
    }

    fun toggleTestStep(id: String, completed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleTestStep(id, completed)
        }
    }

    fun resetTestSteps() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetTestSteps()
        }
        showMessage("Progres uji coba Ubuntu direset")
    }

    private fun queryFileMeta(context: Context, uri: Uri): Pair<String, Long> {
        var name = "berkas.exe"
        var size = -1L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }
}
