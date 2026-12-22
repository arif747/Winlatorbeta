package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wine_prefixes")
data class WinePrefixEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val slug: String,
    val executableName: String,
    val installDirRelative: String,
    val wineArch: String, // "win64" or "win32"
    val windowsVersion: String, // "win11" or "win10"
    val silentArgs: String, // e.g. "/S" or "/VERYSILENT /NORESTART"
    val winetricksDeps: String, // comma separated e.g. "corefonts,vcrun2022"
    val unlinkZDrive: Boolean = true,
    val blockNetwork: Boolean = false,
    val status: String = "Siap", // "Siap", "Terpasang", "Rollback"
    val expectedSha256: String = "",
    val backendType: String = "Wine Prefix", // "Wine Prefix" or "QEMU/KVM (Rencana)"
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "prefix_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = WinePrefixEntity::class,
            parentColumns = ["id"],
            childColumns = ["prefixId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("prefixId")]
)
data class PrefixSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prefixId: Long,
    val label: String,
    val archiveFileName: String,
    val compression: String = "tar.zst",
    val estimatedSizeMb: Int = 240,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inspection_records")
data class InspectionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val fileSizeBytes: Long,
    val isValidPe: Boolean,
    val hasMzMagic: Boolean,
    val hasPeSignature: Boolean,
    val peOffset: Int,
    val architecture: String, // "x64 (AMD64)", "x86 (i386)", "ARM64", etc.
    val recommendedWineArch: String, // "win64" or "win32"
    val peFormat: String, // "PE32+ (64-bit)" or "PE32 (32-bit)"
    val subsystem: String,
    val sectionCount: Int,
    val compileTimestampUtc: String,
    val installerHint: String,
    val recommendedSilentArg: String,
    val sha256: String,
    val hexPreview: String,
    val isDemoSample: Boolean = false,
    val errorReason: String? = null,
    val inspectedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "security_checks")
data class SecurityCheckEntity(
    @PrimaryKey val id: String,
    val category: String,
    val title: String,
    val description: String,
    val remediationCmd: String,
    val isCritical: Boolean,
    val isChecked: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "test_steps")
data class TestStepEntity(
    @PrimaryKey val id: String,
    val stepNumber: Int,
    val title: String,
    val summary: String,
    val commandBlock: String,
    val expectedOutput: String,
    val isCompleted: Boolean = false
)
