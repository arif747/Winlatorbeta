package com.example.data.repository

import com.example.data.db.InspectionRecordEntity
import com.example.data.db.PrefixSnapshotEntity
import com.example.data.db.SecurityCheckEntity
import com.example.data.db.TestStepEntity
import com.example.data.db.WinRunnerDao
import com.example.data.db.WinePrefixEntity
import kotlinx.coroutines.flow.Flow

class WinRunnerRepository(private val dao: WinRunnerDao) {
    val prefixes: Flow<List<WinePrefixEntity>> = dao.observePrefixes()
    val allSnapshots: Flow<List<PrefixSnapshotEntity>> = dao.observeAllSnapshots()
    val inspections: Flow<List<InspectionRecordEntity>> = dao.observeInspections()
    val securityChecks: Flow<List<SecurityCheckEntity>> = dao.observeSecurityChecks()
    val testSteps: Flow<List<TestStepEntity>> = dao.observeTestSteps()

    suspend fun ensureSeeded() {
        if (dao.countPrefixes() == 0) {
            val now = System.currentTimeMillis()
            val sevenZipId = dao.insertPrefix(
                WinePrefixEntity(
                    name = "7-Zip (x64)",
                    slug = "7zip",
                    executableName = "7z2408-x64.exe",
                    installDirRelative = "drive_c/Program Files/7-Zip/7zFM.exe",
                    wineArch = "win64",
                    windowsVersion = "win11",
                    silentArgs = "/S",
                    winetricksDeps = "",
                    unlinkZDrive = true,
                    blockNetwork = true,
                    status = "Siap",
                    notes = "Utilitas arsip ringan. Sangat stabil di Wine dengan konfigurasi win11 tanpa dependensi VC++ tambahan.",
                    createdAt = now - 86_400_000L * 2,
                    updatedAt = now - 3_600_000L * 5
                )
            )
            dao.insertSnapshot(
                PrefixSnapshotEntity(
                    prefixId = sevenZipId,
                    label = "pre-install-clean-win11",
                    archiveFileName = "7zip-pre-install-clean-win11.tar.zst",
                    compression = "tar.zst",
                    estimatedSizeMb = 215,
                    createdAt = now - 86_400_000L
                )
            )

            val nppId = dao.insertPrefix(
                WinePrefixEntity(
                    name = "Notepad++ (x64)",
                    slug = "notepadpp",
                    executableName = "npp.8.6.9.Installer.x64.exe",
                    installDirRelative = "drive_c/Program Files/Notepad++/notepad++.exe",
                    wineArch = "win64",
                    windowsVersion = "win11",
                    silentArgs = "/S",
                    winetricksDeps = "corefonts",
                    unlinkZDrive = true,
                    blockNetwork = false,
                    status = "Terpasang",
                    notes = "Editor teks Win32 ringan. Font corefonts meningkatkan keterbacaan UI & dialog plugin.",
                    createdAt = now - 86_400_000L * 3,
                    updatedAt = now - 3_600_000L * 2
                )
            )
            dao.insertSnapshot(
                PrefixSnapshotEntity(
                    prefixId = nppId,
                    label = "base-win11-corefonts",
                    archiveFileName = "notepadpp-base-win11-corefonts.tar.zst",
                    compression = "tar.zst",
                    estimatedSizeMb = 268,
                    createdAt = now - 3_600_000L * 10
                )
            )
        }

        if (dao.countSecurityChecks() == 0) {
            dao.insertSecurityChecks(defaultSecurityChecks())
        }
        if (dao.countTestSteps() == 0) {
            dao.insertTestSteps(defaultTestSteps())
        }
    }

    suspend fun addPrefix(prefix: WinePrefixEntity): Long = dao.insertPrefix(prefix)
    suspend fun updatePrefix(prefix: WinePrefixEntity) = dao.updatePrefix(prefix)
    suspend fun deletePrefix(id: Long) = dao.deletePrefixById(id)

    suspend fun addSnapshot(snapshot: PrefixSnapshotEntity): Long = dao.insertSnapshot(snapshot)
    suspend fun deleteSnapshot(id: Long) = dao.deleteSnapshotById(id)

    suspend fun addInspection(record: InspectionRecordEntity): Long = dao.insertInspection(record)
    suspend fun deleteInspection(id: Long) = dao.deleteInspectionById(id)

    suspend fun toggleSecurityCheck(id: String, checked: Boolean) =
        dao.setSecurityCheck(id, checked)

    suspend fun resetSecurityChecks() = dao.resetAllSecurityChecks()

    suspend fun toggleTestStep(id: String, completed: Boolean) =
        dao.setTestStepCompleted(id, completed)

    suspend fun resetTestSteps() = dao.resetAllTestSteps()

    private fun defaultSecurityChecks(): List<SecurityCheckEntity> = listOf(
        SecurityCheckEntity(
            id = "sec_no_root",
            category = "Hak Akses Linux",
            title = "Jangan pernah menjalankan Wine dengan sudo / root",
            description = "Proses .exe yang dijalankan sebagai root dapat merusak seluruh sistem Ubuntu, menimpa /etc, atau mengeksekusi malware dengan privilese penuh.",
            remediationCmd = "id -u  # Pastikan bukan 0 sebelum menjalankan wine",
            isCritical = true,
            sortOrder = 1
        ),
        SecurityCheckEntity(
            id = "sec_unlink_z",
            category = "Isolasi Host & Sandbox",
            title = "Putus symlink default Z:\\ ke root filesystem (/)",
            description = "Secara default Wine memetakan Z:\\ ke /. Menghapus dosdevices/z: mencegah installer mengakses /etc, /home lain, atau berkas sensitif host secara langsung.",
            remediationCmd = "rm -f \"\$WINEPREFIX/dosdevices/z:\"",
            isCritical = true,
            sortOrder = 2
        ),
        SecurityCheckEntity(
            id = "sec_isolated_prefix",
            category = "Isolasi Host & Sandbox",
            title = "Satu aplikasi, satu direktori WINEPREFIX terpisah",
            description = "Isolasi registry, DLL override, dan drive_c per aplikasi mencegah konflik antar installer dan memungkinkan rollback bersih tanpa merusak aplikasi lain.",
            remediationCmd = "chmod 700 ~/.local/share/winrunner/prefixes/*",
            isCritical = true,
            sortOrder = 3
        ),
        SecurityCheckEntity(
            id = "sec_restrict_home",
            category = "Isolasi Host & Sandbox",
            title = "Batasi integrasi folder /home (Documents, Downloads, Desktop)",
            description = "Putus symlink user folders Wine yang mengarah ke /home/\$USER dan ganti dengan direktori sandbox lokal di dalam prefix.",
            remediationCmd = "winetricks -q sandbox",
            isCritical = false,
            sortOrder = 4
        ),
        SecurityCheckEntity(
            id = "sec_sha256",
            category = "Integritas & Validasi Binary",
            title = "Verifikasi SHA-256 checksum resmi sebelum eksekusi",
            description = "Cocokkan hash SHA-256 installer dengan halaman rilis resmi (7-zip.org / notepad-plus-plus.org) untuk mencegah binary korup atau termodifikasi.",
            remediationCmd = "sha256sum installer.exe",
            isCritical = true,
            sortOrder = 5
        ),
        SecurityCheckEntity(
            id = "sec_pe_header",
            category = "Integritas & Validasi Binary",
            title = "Validasi magic bytes PE header (MZ & PE\\0\\0)",
            description = "Pastikan berkas benar-benar executable Windows PE32/PE32+ yang sesuai arsitektur (x64/x86), bukan skrip tersamar atau ekstensi ganda.",
            remediationCmd = "file installer.exe && python3 pe_validator.py installer.exe",
            isCritical = false,
            sortOrder = 6
        ),
        SecurityCheckEntity(
            id = "sec_clamav",
            category = "Integritas & Validasi Binary",
            title = "Pindai malware dengan ClamAV (opsional sebelum install)",
            description = "Untuk installer dari sumber pihak ketiga, lakukan pemindaian lokal terlebih dahulu sebelum memicu Wine.",
            remediationCmd = "clamscan --infected --no-summary installer.exe",
            isCritical = false,
            sortOrder = 7
        ),
        SecurityCheckEntity(
            id = "sec_net_isolation",
            category = "Isolasi Host & Sandbox",
            title = "Isolasi jaringan untuk utilitas offline (unshare / firejail)",
            description = "Installer offline seperti 7-Zip tidak memerlukan akses internet. Bungkus dengan firejail --net=none saat menguji binary yang belum dipercaya.",
            remediationCmd = "firejail --net=none --private env WINEPREFIX=... wine setup.exe",
            isCritical = false,
            sortOrder = 8
        ),
        SecurityCheckEntity(
            id = "sec_win11_license",
            category = "Lisensi & Batasan VM",
            title = "Patuhi lisensi resmi Windows 11 jika memakai QEMU/KVM",
            description = "Wine tidak memerlukan lisensi Windows karena mengimplementasi ulang API Win32. Namun VM penuh (QEMU/KVM) wajib menggunakan ISO & lisensi Windows 11 yang sah.",
            remediationCmd = "# Gunakan Wine untuk utilitas ringan; VM KVM hanya dengan lisensi legal",
            isCritical = true,
            sortOrder = 9
        ),
        SecurityCheckEntity(
            id = "sec_tpm_boot",
            category = "Lisensi & Batasan VM",
            title = "Pahami syarat TPM 2.0 (swtpm) & Secure Boot (OVMF) di KVM",
            description = "Untuk mode VM masa depan, Windows 11 mewajibkan emulasi TPM 2.0 dan UEFI Secure Boot. Jangan mengklaim dukungan kernel penuh di layer Wine.",
            remediationCmd = "sudo apt install -y qemu-system-x86 ovmf swtpm",
            isCritical = false,
            sortOrder = 10
        )
    )

    private fun defaultTestSteps(): List<TestStepEntity> = listOf(
        TestStepEntity(
            id = "step_1",
            stepNumber = 1,
            title = "Instal Dependensi Ubuntu 22.04/24.04 LTS",
            summary = "Aktifkan arsitektur 32-bit (multiarch) lalu pasang Wine, Winetricks, cabextract, zstd, dan utilitas validasi.",
            commandBlock = """sudo dpkg --add-architecture i386
sudo apt update
sudo apt install -y wine wine64 wine32:i386 winetricks cabextract zstd jq python3""",
            expectedOutput = "wine --version menampilkan versi Wine (mis. wine-9.0 atau wine-8.x)."
        ),
        TestStepEntity(
            id = "step_2",
            stepNumber = 2,
            title = "Siapkan Direktori Prefix & Unduh Installer Resmi",
            summary = "Buat folder kerja terisolasi di ~/.local/share/winrunner agar tidak mengotori ~/.wine bawaan sistem.",
            commandBlock = """mkdir -p ~/.local/share/winrunner/{prefixes,snapshots,downloads}
chmod 700 ~/.local/share/winrunner
cd ~/.local/share/winrunner/downloads
# Unduh installer resmi 7-Zip / Notepad++ dari situs resminya
sha256sum 7z2408-x64.exe""",
            expectedOutput = "Muncul hash SHA-256 sepanjang 64 karakter heksadesimal untuk dicocokkan."
        ),
        TestStepEntity(
            id = "step_3",
            stepNumber = 3,
            title = "Validasi Header PE (.exe) Sebelum Eksekusi",
            summary = "Gunakan skrip Python/Rust untuk memverifikasi magic bytes MZ, signature PE\\0\\0, dan arsitektur x64.",
            commandBlock = """python3 pe_validator.py ~/.local/share/winrunner/downloads/7z2408-x64.exe""",
            expectedOutput = "VALID_PE=true | ARCH=x64 (AMD64) | FORMAT=PE32+ | RECOMMENDED_WINEARCH=win64"
        ),
        TestStepEntity(
            id = "step_4",
            stepNumber = 4,
            title = "Inisialisasi WINEPREFIX & Set Windows 11",
            summary = "Buat prefix baru 64-bit, jalankan wineboot, atur versi Windows ke win11, lalu putus symlink Z:\\ demi sandbox ringan.",
            commandBlock = """export WINEPREFIX="${'$'}HOME/.local/share/winrunner/prefixes/7zip"
export WINEARCH=win64
export WINEDEBUG=-all
wineboot -u
wine winecfg -v win11
rm -f "${'$'}WINEPREFIX/dosdevices/z:"
winetricks -q sandbox""",
            expectedOutput = "Prefix win11 siap, dosdevices/z: sudah terhapus, tidak ada symlink ke /home."
        ),
        TestStepEntity(
            id = "step_5",
            stepNumber = 5,
            title = "Buat Snapshot Pre-Install (zstd)",
            summary = "Simpan kondisi prefix bersih sebelum menjalankan installer .exe agar rollback berlangsung hitungan detik.",
            commandBlock = """tar --zstd -cf "${'$'}HOME/.local/share/winrunner/snapshots/7zip-clean.tar.zst" \
  -C "${'$'}HOME/.local/share/winrunner/prefixes" 7zip
ls -lh "${'$'}HOME/.local/share/winrunner/snapshots/" """,
            expectedOutput = "File arsip 7zip-clean.tar.zst terbuat (~120–250 MB)."
        ),
        TestStepEntity(
            id = "step_6",
            stepNumber = 6,
            title = "Instal Silent 7-Zip & Notepad++",
            summary = "Eksekusi installer NSIS dengan flag silent /S dan tunggu wineserver menyelesaikan seluruh proses latar.",
            commandBlock = """# Instalasi silent 7-Zip
WINEPREFIX="${'$'}HOME/.local/share/winrunner/prefixes/7zip" \
  wine "${'$'}HOME/.local/share/winrunner/downloads/7z2408-x64.exe" /S
WINEPREFIX="${'$'}HOME/.local/share/winrunner/prefixes/7zip" wineserver -w

# Verifikasi binary hasil instalasi
ls -la "${'$'}HOME/.local/share/winrunner/prefixes/7zip/drive_c/Program Files/7-Zip/7zFM.exe" """,
            expectedOutput = "7zFM.exe tersedia di drive_c/Program Files/7-Zip/ tanpa error popup."
        ),
        TestStepEntity(
            id = "step_7",
            stepNumber = 7,
            title = "Pasang Shortcut .desktop di Application Menu Ubuntu",
            summary = "Salin file .desktop hasil generator ke ~/.local/share/applications/ dan segarkan database desktop.",
            commandBlock = """chmod +x ~/.local/share/applications/winrunner-7zip.desktop
update-desktop-database ~/.local/share/applications/
# Uji jalankan langsung dari terminal
WINEPREFIX="${'$'}HOME/.local/share/winrunner/prefixes/7zip" \
  wine "C:\\Program Files\\7-Zip\\7zFM.exe" """,
            expectedOutput = "Jendela 7-Zip File Manager terbuka cepat (~1-2 detik) dan muncul di Launcher."
        ),
        TestStepEntity(
            id = "step_8",
            stepNumber = 8,
            title = "Rollback Snapshot atau Hapus Bersih Prefix Gagal",
            summary = "Jika instalasi gagal/corrupt, kembalikan dari arsip .tar.zst atau hapus seluruh folder prefix tanpa meninggalkan residu.",
            commandBlock = """# Rollback cepat dari snapshot bersih
rm -rf "${'$'}HOME/.local/share/winrunner/prefixes/7zip"
tar --zstd -xf "${'$'}HOME/.local/share/winrunner/snapshots/7zip-clean.tar.zst" \
  -C "${'$'}HOME/.local/share/winrunner/prefixes"

# Atau hapus bersih total jika tidak dipakai lagi
rm -rf "${'$'}HOME/.local/share/winrunner/prefixes/7zip" \
       "${'$'}HOME/.local/share/applications/winrunner-7zip.desktop" """,
            expectedOutput = "Sistem Ubuntu host tetap bersih 100%, tidak ada residu DLL/registry."
        )
    )
}
