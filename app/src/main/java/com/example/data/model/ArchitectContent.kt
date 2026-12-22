package com.example.data.model

data class ComparisonMetric(
    val aspect: String,
    val wineValue: String,
    val qemuValue: String,
    val wineScore: Float, // 0f..1f for visual bar
    val qemuScore: Float,
    val winnerLabel: String
)

data class ArchitectureModule(
    val id: String,
    val layerTag: String,
    val title: String,
    val stackChoice: String,
    val responsibility: String,
    val keyInterface: String,
    val isFutureHook: Boolean = false
)

object ArchitectContent {
    val lightAppComparisons = listOf(
        ComparisonMetric(
            aspect = "Konsumsi RAM (Idle & Jalan)",
            wineValue = "~80 – 220 MB (tanpa kernel tamu)",
            qemuValue = "4 – 8 GB (wajib OS Windows 11 penuh)",
            wineScore = 0.94f,
            qemuScore = 0.25f,
            winnerLabel = "Wine 20× lebih hemat"
        ),
        ComparisonMetric(
            aspect = "Waktu Startup Aplikasi",
            wineValue = "1 – 2 detik (cold start 7-Zip/N++)",
            qemuValue = "25 – 60 detik (boot UEFI + login)",
            wineScore = 0.92f,
            qemuScore = 0.28f,
            winnerLabel = "Wine instan"
        ),
        ComparisonMetric(
            aspect = "Kapasitas Disk per App",
            wineValue = "~200 – 400 MB (prefix terisolasi)",
            qemuValue = "25 – 64 GB (virtual disk QCOW2)",
            wineScore = 0.90f,
            qemuScore = 0.20f,
            winnerLabel = "Wine ringkas"
        ),
        ComparisonMetric(
            aspect = "Integrasi File & Desktop",
            wineValue = "Native (.desktop, X11/Wayland window)",
            qemuValue = "Terpisah di desktop VM (SPICE/VirtIO)",
            wineScore = 0.88f,
            qemuScore = 0.45f,
            winnerLabel = "Wine menyatu"
        ),
        ComparisonMetric(
            aspect = "Kebutuhan Lisensi Windows",
            wineValue = "Tidak perlu (reimplementasi API Win32)",
            qemuValue = "Wajib ISO & lisensi resmi Windows 11",
            wineScore = 0.96f,
            qemuScore = 0.30f,
            winnerLabel = "Wine bebas lisensi"
        )
    )

    val heavyAppComparisons = listOf(
        ComparisonMetric(
            aspect = "Driver Kernel / Anti-Cheat",
            wineValue = "Tidak didukung (.sys ring-0 terbatas)",
            qemuValue = "Didukung penuh (kernel Windows asli)",
            wineScore = 0.15f,
            qemuScore = 0.95f,
            winnerLabel = "QEMU/KVM wajib"
        ),
        ComparisonMetric(
            aspect = "Kompatibilitas API Windows",
            wineValue = "Tinggi utk Win32/x64, tidak 100%",
            qemuValue = "Mendekati 100% (MS native binaries)",
            wineScore = 0.68f,
            qemuScore = 0.96f,
            winnerLabel = "QEMU/KVM akurat"
        ),
        ComparisonMetric(
            aspect = "Isolasi Keamanan (Blast Radius)",
            wineValue = "Sedang (berbagi kernel Linux host)",
            qemuValue = "Tinggi (batas hardware KVM/VT-x)",
            wineScore = 0.55f,
            qemuScore = 0.94f,
            winnerLabel = "QEMU/KVM terisolasi"
        ),
        ComparisonMetric(
            aspect = "TPM 2.0 & Secure Boot",
            wineValue = "Tidak diperlukan (spoof win11)",
            qemuValue = "Wajib via swtpm + OVMF UEFI",
            wineScore = 0.85f,
            qemuScore = 0.55f,
            winnerLabel = "KVM lebih kompleks"
        )
    )

    val modularArchitecture = listOf(
        ArchitectureModule(
            id = "ui_shell",
            layerTag = "LAYER 01 • FRONTEND",
            title = "UI Shell (Desktop Host)",
            stackChoice = "Tauri v2 + React/TS (atau GTK4/Qt)",
            responsibility = "Menampilkan katalog aplikasi, drag-and-drop installer .exe, indikator progres instalasi, serta pemilih mode Silent vs Interaktif. Tidak pernah mengeksekusi binary secara langsung.",
            keyInterface = "IPC Tauri Command → run_installer(path, prefix_id, mode)"
        ),
        ArchitectureModule(
            id = "prefix_mgr",
            layerTag = "LAYER 02 • ISOLATION",
            title = "Prefix & Sandbox Manager",
            stackChoice = "Rust (std::process, zstd/tar) + WINEPREFIX",
            responsibility = "Membuat direktori WINEPREFIX unik per aplikasi, menyetel winecfg -v win11, memutus symlink Z:\\, serta membuat/memulihkan snapshot .tar.zst sebelum instalasi.",
            keyInterface = "trait RuntimeBackend { fn snapshot(); fn rollback(); fn destroy(); }"
        ),
        ArchitectureModule(
            id = "installer_orch",
            layerTag = "LAYER 03 • ORCHESTRATOR",
            title = "Installer Orchestrator",
            stackChoice = "Rust crate pe_inspector + sha2",
            responsibility = "Memvalidasi magic bytes MZ & signature PE\\0\\0, mendeteksi x86/x64/ARM64, memverifikasi SHA-256, menebak silent flag (/S, /VERYSILENT), lalu mengeksekusi via backend.",
            keyInterface = "inspect_exe(path) -> Result<PeMetadata, InspectError>"
        ),
        ArchitectureModule(
            id = "shortcut_gen",
            layerTag = "LAYER 04 • INTEGRATION",
            title = "Shortcut Generator (.desktop)",
            stackChoice = "Rust template writer + XDG Desktop Spec",
            responsibility = "Menghasilkan berkas ~/.local/share/applications/winrunner-<slug>.desktop yang menyuntikkan WINEPREFIX spesifik dan memanggil update-desktop-database.",
            keyInterface = "generate_desktop_entry(prefix) -> PathBuf"
        ),
        ArchitectureModule(
            id = "log_deps",
            layerTag = "LAYER 05 • RUNTIME & LOGS",
            title = "Log & Dependency Handler",
            stackChoice = "tracing + winetricks wrapper",
            responsibility = "Menangkap stdout/stderr Wine dengan filter WINEDEBUG, menyarankan runtime dasar (corefonts, vcrun2022, dotnet), dan memicu rollback otomatis saat exit code != 0.",
            keyInterface = "ensure_deps(prefix, [\"corefonts\"]) + tail_log()"
        ),
        ArchitectureModule(
            id = "kvm_hook",
            layerTag = "EXTENSIBILITY • FUTURE",
            title = "QEMU/KVM Backend Hook (Opsional)",
            stackChoice = "libvirt + qemu-system-x86 + OVMF + swtpm",
            responsibility = "Implementasi alternatif dari trait RuntimeBackend untuk aplikasi masa depan yang membutuhkan kernel Windows 11 asli, driver .sys, atau isolasi hardware penuh.",
            keyInterface = "impl RuntimeBackend for QemuKvmBackend { ... }",
            isFutureHook = true
        )
    )
}
