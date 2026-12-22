package com.example.data.codegen

import com.example.data.db.WinePrefixEntity

data class BlueprintFile(
    val id: String,
    val path: String,
    val label: String,
    val langTag: String,
    val content: String
)

object ScriptTemplates {

    val projectDirectoryTree: String = """
win11-exe-installer/
├── package.json                # React 19 + Vite 6 + Tauri v2 API/Dialog
├── src/
│   ├── App.tsx                 # UI shell, sanitasi prefix & live log listener
│   └── styles.css              # Styling gelap responsif
├── src-tauri/
│   ├── Cargo.toml              # tauri 2, tauri-plugin-dialog, tokio, serde
│   ├── src/
│   │   ├── main.rs             # Register plugin dialog & IPC handler
│   │   └── runner.rs           # winecfg -v win11 + streaming stdout/stderr
│   └── tauri.conf.json
└── scripts/
    ├── init_prefix.sh          # Inisialisasi winecfg win11 + sandbox Z:\
    └── pe_validator.py         # Validasi header MZ/PE & SHA-256
    """.trimIndent()

    val tauriPackageJson: String = """{
  "name": "win11-exe-installer",
  "private": true,
  "version": "0.1.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "tsc && vite build",
    "tauri": "tauri"
  },
  "dependencies": {
    "@tauri-apps/api": "^2.0.0",
    "@tauri-apps/plugin-dialog": "^2.0.0",
    "react": "^19.0.0",
    "react-dom": "^19.0.0"
  },
  "devDependencies": {
    "@tauri-apps/cli": "^2.0.0",
    "@types/react": "^19.0.0",
    "@types/react-dom": "^19.0.0",
    "typescript": "^5.7.0",
    "vite": "^6.0.0"
  }
}"""

    val tauriCargoToml: String = """[package]
name = "win11-exe-installer"
version = "0.1.0"
edition = "2021"

[build-dependencies]
tauri-build = { version = "2", features = [] }

[dependencies]
serde = { version = "1", features = ["derive"] }
serde_json = "1"
tauri = { version = "2", features = [] }
tauri-plugin-dialog = "2"
tokio = { version = "1", features = ["process", "sync", "io-util", "rt-multi-thread"] }"""

    val tauriAppTsx: String = """import { useEffect, useMemo, useState } from "react";
import { invoke } from "@tauri-apps/api/core";
import { listen } from "@tauri-apps/api/event";
import { open } from "@tauri-apps/plugin-dialog";
import "./styles.css";

interface LogPayload {
  stream: "stdout" | "stderr" | "system";
  line: string;
}

interface DonePayload {
  success: boolean;
  code: number | null;
  prefix_path: string;
}

function sanitizePrefixName(raw: string): string {
  return raw
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9-_]/g, "-")
    .replace(/-+/g, "-");
}

export default function App() {
  const [exePath, setExePath] = useState<string>("");
  const [prefixName, setPrefixName] = useState<string>("notepadpp-win11");
  const [silentMode, setSilentMode] = useState<boolean>(true);
  const [silentArgs, setSilentArgs] = useState<string>("/S");
  const [logs, setLogs] = useState<LogPayload[]>([]);
  const [isRunning, setIsRunning] = useState<boolean>(false);
  const [statusText, setStatusText] = useState<string>("Siap");

  const cleanPrefix = useMemo(() => sanitizePrefixName(prefixName), [prefixName]);

  useEffect(() => {
    let unlistenLog: (() => void) | undefined;
    let unlistenDone: (() => void) | undefined;

    (async () => {
      unlistenLog = await listen<LogPayload>("install-log", (event) => {
        setLogs((prev) => [...prev, event.payload]);
      });

      unlistenDone = await listen<DonePayload>("install-done", (event) => {
        setIsRunning(false);
        const { success, code, prefix_path } = event.payload;
        setStatusText(
          success
            ? `Selesai (exit ${'$'}{code ?? 0}) • ${'$'}{prefix_path}`
            : `Gagal (exit ${'$'}{code ?? -1})`
        );
      });
    })();

    return () => {
      unlistenLog?.();
      unlistenDone?.();
    };
  }, []);

  async function handlePickExe() {
    const selected = await open({
      multiple: false,
      filters: [{ name: "Windows Executable", extensions: ["exe"] }],
    });
    if (typeof selected === "string") {
      setExePath(selected);
    }
  }

  async function handleInstall() {
    if (!exePath || !cleanPrefix || isRunning) return;

    setLogs([]);
    setIsRunning(true);
    setStatusText("Menyiapkan prefix Windows 11...");

    try {
      await invoke("start_exe_install", {
        req: {
          exePath,
          prefixName: cleanPrefix,
          silentMode,
          silentArgs: silentMode ? silentArgs.trim() : "",
        },
      });
    } catch (err) {
      setIsRunning(false);
      setStatusText("Error memanggil backend");
      setLogs((prev) => [
        ...prev,
        { stream: "system", line: `IPC Error: ${'$'}{String(err)}` },
      ]);
    }
  }

  return (
    <main className="container">
      <header>
        <h1>Windows 11 EXE Installer</h1>
        <p className="subtitle">Ubuntu Runner • Isolated Wine Prefix</p>
      </header>

      <section className="card">
        <div className="field">
          <label htmlFor="exe-path">File Installer (.exe)</label>
          <div className="row">
            <input
              id="exe-path"
              type="text"
              readOnly
              value={exePath}
              placeholder="Pilih file seperti npp.Installer.exe atau 7z-x64.exe"
            />
            <button type="button" onClick={handlePickExe} disabled={isRunning}>
              Pilih .exe
            </button>
          </div>
        </div>

        <div className="field">
          <label htmlFor="prefix-name">Nama Prefix Terisolasi</label>
          <input
            id="prefix-name"
            type="text"
            value={prefixName}
            onChange={(e) => setPrefixName(e.target.value)}
            disabled={isRunning}
            placeholder="contoh: 7zip-win11"
          />
          <small className="hint">
            Direktori: <code>~/.local/share/win11-runner/prefixes/{cleanPrefix || "..."}</code>
          </small>
        </div>

        <div className="row options">
          <label className="checkbox">
            <input
              type="checkbox"
              checked={silentMode}
              onChange={(e) => setSilentMode(e.target.checked)}
              disabled={isRunning}
            />
            Mode Silent
          </label>

          {silentMode && (
            <input
              type="text"
              className="args-input"
              value={silentArgs}
              onChange={(e) => setSilentArgs(e.target.value)}
              disabled={isRunning}
              placeholder="Argumen (misal: /S)"
            />
          )}
        </div>

        <div className="actions">
          <button
            type="button"
            className="primary"
            onClick={handleInstall}
            disabled={!exePath || !cleanPrefix || isRunning}
          >
            {isRunning ? "Menginstal..." : "Jalankan Instalasi"}
          </button>
          <button
            type="button"
            onClick={() => setLogs([])}
            disabled={isRunning}
          >
            Bersihkan Log
          </button>
        </div>
      </section>

      <section className="log-panel">
        <div className="log-header">
          <span>Log Instalasi</span>
          <span className="status">{statusText}</span>
        </div>
        <pre className="log-body">
          {logs.length === 0
            ? "Belum ada log. Pilih file .exe lalu klik Jalankan Instalasi."
            : logs.map((entry, idx) => (
                <div key={idx} className={`line ${'$'}{entry.stream}`}>
                  [{entry.stream}] {entry.line}
                </div>
              ))}
        </pre>
      </section>
    </main>
  );
}"""

    val tauriRunnerRs: String = """use serde::{Deserialize, Serialize};
use std::path::PathBuf;
use std::process::Stdio;
use tauri::{AppHandle, Emitter};
use tokio::io::{AsyncBufReadExt, BufReader};
use tokio::process::Command;

#[derive(Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct InstallRequest {
    pub exe_path: String,
    pub prefix_name: String,
    pub silent_mode: bool,
    pub silent_args: String,
}

#[derive(Serialize, Clone)]
struct LogEvent {
    stream: String,
    line: String,
}

#[derive(Serialize, Clone)]
struct DoneEvent {
    success: bool,
    code: Option<i32>,
    prefix_path: String,
}

fn sanitize_prefix(name: &str) -> Result<String, String> {
    let cleaned: String = name
        .trim()
        .to_lowercase()
        .chars()
        .map(|c| if c.is_ascii_alphanumeric() || c == '-' || c == '_' { c } else { '-' })
        .collect();

    if cleaned.is_empty() || cleaned.contains("..") {
        return Err("Nama prefix tidak valid.".into());
    }
    Ok(cleaned)
}

fn emit_log(app: &AppHandle, stream: &str, line: impl Into<String>) {
    let _ = app.emit(
        "install-log",
        LogEvent {
            stream: stream.to_string(),
            line: line.into(),
        },
    );
}

async fn run_and_stream(
    app: &AppHandle,
    program: &str,
    args: &[&str],
    prefix_dir: &PathBuf,
) -> Result<i32, String> {
    let mut cmd = Command::new(program);
    cmd.args(args)
        .env("WINEPREFIX", prefix_dir)
        .env("WINEDEBUG", "-all")
        .stdout(Stdio::piped())
        .stderr(Stdio::piped());

    let mut child = cmd.spawn().map_err(|e| format!("Gagal menjalankan {program}: {e}"))?;

    let stdout = child.stdout.take().ok_or("Gagal membuka stdout")?;
    let stderr = child.stderr.take().ok_or("Gagal membuka stderr")?;

    let app_out = app.clone();
    let out_task = tokio::spawn(async move {
        let mut reader = BufReader::new(stdout).lines();
        while let Ok(Some(line)) = reader.next_line().await {
            emit_log(&app_out, "stdout", line);
        }
    });

    let app_err = app.clone();
    let err_task = tokio::spawn(async move {
        let mut reader = BufReader::new(stderr).lines();
        while let Ok(Some(line)) = reader.next_line().await {
            emit_log(&app_err, "stderr", line);
        }
    });

    let status = child
        .wait()
        .await
        .map_err(|e| format!("Gagal menunggu proses {program}: {e}"))?;

    let _ = out_task.await;
    let _ = err_task.await;

    Ok(status.code().unwrap_or(-1))
}

#[tauri::command]
pub async fn start_exe_install(app: AppHandle, req: InstallRequest) -> Result<(), String> {
    let exe_path = PathBuf::from(&req.exe_path);
    if !exe_path.exists() {
        return Err("File .exe tidak ditemukan.".into());
    }
    let is_exe = exe_path
        .extension()
        .and_then(|e| e.to_str())
        .map(|e| e.eq_ignore_ascii_case("exe"))
        .unwrap_or(false);
    if !is_exe {
        return Err("Hanya file berekstensi .exe yang didukung.".into());
    }

    let prefix_name = sanitize_prefix(&req.prefix_name)?;
    let home = std::env::var("HOME").map_err(|_| "HOME tidak ditemukan".to_string())?;
    let prefix_dir = PathBuf::from(home)
        .join(".local/share/win11-runner/prefixes")
        .join(&prefix_name);

    tokio::fs::create_dir_all(&prefix_dir)
        .await
        .map_err(|e| format!("Gagal membuat folder prefix: {e}"))?;

    emit_log(
        &app,
        "system",
        format!("Mengatur WINEPREFIX ke win11: {}", prefix_dir.display()),
    );

    let cfg_code = run_and_stream(&app, "winecfg", &["-v", "win11"], &prefix_dir).await?;
    if cfg_code != 0 {
        let _ = app.emit(
            "install-done",
            DoneEvent {
                success: false,
                code: Some(cfg_code),
                prefix_path: prefix_dir.display().to_string(),
            },
        );
        return Ok(());
    }

    let exe_str = exe_path.to_string_lossy().to_string();
    let mut args: Vec<&str> = vec![&exe_str];
    let extra_args: Vec<String> = if req.silent_mode && !req.silent_args.trim().is_empty() {
        req.silent_args.split_whitespace().map(String::from).collect()
    } else {
        Vec::new()
    };
    for a in &extra_args {
        args.push(a.as_str());
    }

    emit_log(&app, "system", format!("Menjalankan installer: {exe_str}"));
    let install_code = run_and_stream(&app, "wine", &args, &prefix_dir).await?;
    let success = install_code == 0;

    let _ = app.emit(
        "install-done",
        DoneEvent {
            success,
            code: Some(install_code),
            prefix_path: prefix_dir.display().to_string(),
        },
    );

    Ok(())
}"""

    val tauriMainRs: String = """mod runner;

fn main() {
    tauri::Builder::default()
        .plugin(tauri_plugin_dialog::init())
        .invoke_handler(tauri::generate_handler![runner::start_exe_install])
        .run(tauri::generate_context!())
        .expect("error while running tauri application");
}"""

    val tauriStylesCss: String = """* { box-sizing: border-box; }
body {
  margin: 0;
  font-family: system-ui, -apple-system, sans-serif;
  background: #0f172a;
  color: #e2e8f0;
}
.container { max-width: 820px; margin: 24px auto; padding: 0 16px; display: grid; gap: 16px; }
h1 { margin: 0; font-size: 1.4rem; }
.subtitle { margin: 4px 0 0; color: #94a3b8; font-size: 0.9rem; }
.card, .log-panel {
  background: #1e293b;
  border: 1px solid #334155;
  border-radius: 10px;
  padding: 16px;
}
.field { display: grid; gap: 6px; margin-bottom: 14px; }
label { font-size: 0.88rem; color: #cbd5e1; }
input[type="text"] {
  width: 100%; padding: 9px 11px; border-radius: 7px;
  border: 1px solid #475569; background: #0f172a; color: #f8fafc;
}
.row { display: flex; gap: 8px; align-items: center; }
.options { margin-bottom: 14px; flex-wrap: wrap; }
.checkbox { display: flex; gap: 6px; align-items: center; cursor: pointer; }
.args-input { max-width: 200px; }
.hint { color: #94a3b8; }
.actions { display: flex; gap: 8px; }
button {
  padding: 9px 14px; border-radius: 7px; border: 1px solid #475569;
  background: #334155; color: #f8fafc; cursor: pointer;
}
button.primary { background: #2563eb; border-color: #3b82f6; }
button:disabled { opacity: 0.5; cursor: not-allowed; }
.log-header { display: flex; justify-content: space-between; margin-bottom: 8px; font-size: 0.9rem; }
.status { color: #93c5fd; }
.log-body {
  margin: 0; height: 280px; overflow: auto; background: #090d16;
  padding: 10px; border-radius: 7px; font-size: 0.8rem; line-height: 1.45;
}
.line.stderr { color: #fca5a5; }
.line.system { color: #6ee7b7; }"""

    val tauriBlueprintFiles: List<BlueprintFile> = listOf(
        BlueprintFile("runner_rs", "src-tauri/src/runner.rs", "runner.rs", "RUST", tauriRunnerRs),
        BlueprintFile("app_tsx", "src/App.tsx", "App.tsx", "TSX", tauriAppTsx),
        BlueprintFile("main_rs", "src-tauri/src/main.rs", "main.rs", "RUST", tauriMainRs),
        BlueprintFile("cargo_toml", "src-tauri/Cargo.toml", "Cargo.toml", "TOML", tauriCargoToml),
        BlueprintFile("package_json", "package.json", "package.json", "JSON", tauriPackageJson),
        BlueprintFile("styles_css", "src/styles.css", "styles.css", "CSS", tauriStylesCss)
    )

    fun generateBashAutomation(prefix: WinePrefixEntity): String {
        val safeSlug = prefix.slug.replace(Regex("[^a-zA-Z0-9_-]"), "-").lowercase()
        val expectedHash = prefix.expectedSha256.ifBlank { "<ISI_SHA256_RESMI_DI_SINI>" }
        val deps = prefix.winetricksDeps.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val winetricksLine = if (deps.isNotEmpty()) {
            "winetricks -q ${deps.joinToString(" ")}"
        } else {
            "# Tidak ada dependensi winetricks tambahan untuk profil ini"
        }
        val unlinkZLine = if (prefix.unlinkZDrive) {
            """rm -f "${'$'}WINEPREFIX/dosdevices/z:"
echo "[SANDBOX] Symlink Z:\\ menuju / telah diputus." """.trimIndent()
        } else {
            "# Peringatan: Z:\\ tetap aktif (disarankan diputus untuk keamanan)"
        }
        val runPrefixCmd = if (prefix.blockNetwork) {
            """firejail --net=none --noprofile env WINEPREFIX="${'$'}WINEPREFIX" wine "${'$'}INSTALLER" ${prefix.silentArgs}"""
        } else {
            """wine "${'$'}INSTALLER" ${prefix.silentArgs}"""
        }
        val winExePath = prefix.installDirRelative
            .removePrefix("drive_c/")
            .replace("/", "\\")

        return """#!/usr/bin/env bash
set -euo pipefail

# WinRunner Lab — Otomasi WINEPREFIX (${prefix.name})
# Target OS: Ubuntu 22.04/24.04 LTS (x86_64)

if [[ "${'$'}(id -u)" -eq 0 ]]; then
  echo "[BLOCKED] Jangan menjalankan Wine sebagai root/sudo!" >&2
  exit 1
fi

APP_SLUG="$safeSlug"
BASE_DIR="${'$'}HOME/.local/share/win11-runner"
export WINEPREFIX="${'$'}BASE_DIR/prefixes/${'$'}APP_SLUG"
export WINEARCH="${prefix.wineArch}"
export WINEDEBUG="-all"

SNAP_DIR="${'$'}BASE_DIR/snapshots"
SNAP_FILE="${'$'}SNAP_DIR/${'$'}APP_SLUG-pre-install.tar.zst"
INSTALLER="${'$'}{1:-${'$'}BASE_DIR/downloads/${prefix.executableName}}"
EXPECTED_SHA256="$expectedHash"

mkdir -p "${'$'}BASE_DIR/prefixes" "${'$'}SNAP_DIR" "${'$'}BASE_DIR/downloads"
chmod 700 "${'$'}BASE_DIR"

verify_sha256() {
  local actual
  actual="${'$'}(sha256sum "${'$'}INSTALLER" | awk '{print ${'$'}1}')"
  echo "[INFO] SHA-256: ${'$'}actual"
  if [[ "${'$'}EXPECTED_SHA256" != "<ISI_SHA256_RESMI_DI_SINI>" && "${'$'}actual" != "${'$'}EXPECTED_SHA256" ]]; then
    echo "[ERROR] Checksum tidak cocok! Instalasi dibatalkan." >&2
    exit 2
  fi
}

init_prefix() {
  echo "[STEP] Inisialisasi prefix ${prefix.windowsVersion} (${prefix.wineArch})..."
  wineboot -u
  wine winecfg -v ${prefix.windowsVersion}
  $unlinkZLine
  winetricks -q sandbox
  $winetricksLine
  wineserver -w
}

backup_snapshot() {
  echo "[STEP] Membuat snapshot zstd -> ${'$'}SNAP_FILE"
  tar --zstd -cf "${'$'}SNAP_FILE" -C "${'$'}BASE_DIR/prefixes" "${'$'}APP_SLUG"
}

rollback_snapshot() {
  echo "[WARN] Rollback prefix dari snapshot..."
  rm -rf "${'$'}WINEPREFIX"
  tar --zstd -xf "${'$'}SNAP_FILE" -C "${'$'}BASE_DIR/prefixes"
  echo "[OK] Rollback selesai."
}

case "${'$'}{2:-install}" in
  install)
    [[ -f "${'$'}INSTALLER" ]] || { echo "[ERROR] Installer tidak ditemukan: ${'$'}INSTALLER" >&2; exit 1; }
    verify_sha256
    [[ -d "${'$'}WINEPREFIX" ]] || init_prefix
    backup_snapshot
    echo "[STEP] Menjalankan instalasi silent (${prefix.silentArgs})..."
    $runPrefixCmd || { rollback_snapshot; exit 3; }
    wineserver -w
    echo "[OK] Selesai. Cek: ${'$'}WINEPREFIX/${prefix.installDirRelative}"
    ;;
  rollback)
    rollback_snapshot
    ;;
  run)
    wine "C:\\$winExePath"
    ;;
  destroy)
    rm -rf "${'$'}WINEPREFIX"
    echo "[OK] Prefix ${'$'}APP_SLUG dihapus bersih."
    ;;
  *)
    echo "Pemakaian: ${'$'}0 <path-installer.exe> [install|rollback|run|destroy]"
    ;;
esac"""
    }

    fun generateDesktopEntry(prefix: WinePrefixEntity): String {
        val safeSlug = prefix.slug.replace(Regex("[^a-zA-Z0-9_-]"), "-").lowercase()
        val winExePath = prefix.installDirRelative
            .removePrefix("drive_c/")
            .replace("/", "\\\\")
        return """# Simpan ke: ~/.local/share/applications/winrunner-$safeSlug.desktop
# Lalu jalankan: update-desktop-database ~/.local/share/applications/

[Desktop Entry]
Type=Application
Name=${prefix.name} (WinRunner)
Comment=Dijalankan di WINEPREFIX terisolasi (${prefix.windowsVersion}/${prefix.wineArch})
Exec=env WINEPREFIX=%h/.local/share/win11-runner/prefixes/$safeSlug WINEDEBUG=-all wine "C:\\$winExePath" %F
Icon=applications-system
Terminal=false
Categories=Utility;
StartupNotify=true
Keywords=wine;windows;$safeSlug;winrunner;"""
    }

    fun sanitizePrefixName(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9-_]"), "-")
            .replace(Regex("-+"), "-")
    }

    val rustValidatorCode: String = """// crates/pe_inspector/src/lib.rs
// Dependencies di Cargo.toml: sha2 = "0.10"
use sha2::{Digest, Sha256};
use std::fs::File;
use std::io::{self, Read};
use std::path::Path;

#[derive(Debug)]
pub struct PeMetadata {
    pub file_size: u64,
    pub sha256: String,
    pub pe_offset: usize,
    pub arch: &'static str,
    pub recommended_wine_arch: &'static str,
    pub format: &'static str,
}

pub fn inspect_exe(path: &Path) -> io::Result<PeMetadata> {
    let mut file = File::open(path)?;
    let file_size = file.metadata()?.len();

    let mut header = [0u8; 4096];
    let n = file.read(&mut header)?;
    if n < 64 || &header[0..2] != b"MZ" {
        return Err(io::Error::new(io::ErrorKind::InvalidData, "Magic MZ tidak ditemukan"));
    }

    let pe_offset = u32::from_le_bytes(header[0x3C..0x40].try_into().unwrap()) as usize;
    if pe_offset + 26 > n || &header[pe_offset..pe_offset + 4] != b"PE\0\0" {
        return Err(io::Error::new(io::ErrorKind::InvalidData, "Signature PE\\0\\0 tidak valid"));
    }

    let machine = u16::from_le_bytes(header[pe_offset + 4..pe_offset + 6].try_into().unwrap());
    let (arch, recommended_wine_arch) = match machine {
        0x8664 => ("x64 (AMD64)", "win64"),
        0x014C => ("x86 (i386)", "win32"),
        0xAA64 => ("ARM64", "win64"),
        _ => ("Unknown", "win64"),
    };

    let opt_magic = u16::from_le_bytes(header[pe_offset + 24..pe_offset + 26].try_into().unwrap());
    let format = match opt_magic {
        0x020B => "PE32+ (64-bit)",
        0x010B => "PE32 (32-bit)",
        _ => "Unknown",
    };

    let mut hasher = Sha256::new();
    hasher.update(&header[..n]);
    let mut buf = [0u8; 16 * 1024];
    loop {
        let read = file.read(&mut buf)?;
        if read == 0 { break; }
        hasher.update(&buf[..read]);
    }
    let sha256 = format!("{:x}", hasher.finalize());

    Ok(PeMetadata {
        file_size,
        sha256,
        pe_offset,
        arch,
        recommended_wine_arch,
        format,
    })
}"""

    val pythonValidatorCode: String = """#!/usr/bin/env python3
\"\"\"Validasi header PE (.exe), deteksi arsitektur & hitung SHA-256.\"\"\"
import hashlib
import struct
import sys
from pathlib import Path

MACHINE_MAP = {
    0x8664: ("x64 (AMD64)", "win64"),
    0x014C: ("x86 (i386)", "win32"),
    0xAA64: ("ARM64", "win64"),
}

def inspect_exe(path: Path) -> dict:
    if not path.is_file():
        raise FileNotFoundError(f"Berkas tidak ditemukan: {path}")

    with path.open("rb") as f:
        header = f.read(4096)

    if len(header) < 64 or header[:2] != b"MZ":
        return {"valid": False, "reason": "Magic bytes MZ tidak ditemukan"}

    pe_offset = struct.unpack_from("<I", header, 0x3C)[0]
    if pe_offset + 26 > len(header) or header[pe_offset:pe_offset + 4] != b"PE\\x00\\x00":
        return {"valid": False, "reason": f"Signature PE\\0\\0 invalid di 0x{pe_offset:x}"}

    machine = struct.unpack_from("<H", header, pe_offset + 4)[0]
    opt_magic = struct.unpack_from("<H", header, pe_offset + 24)[0]
    arch, wine_arch = MACHINE_MAP.get(machine, (f"0x{machine:04X}", "win64"))
    pe_format = "PE32+ (64-bit)" if opt_magic == 0x020B else "PE32 (32-bit)"

    sha256 = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            sha256.update(chunk)

    return {
        "valid": True,
        "file": path.name,
        "size_bytes": path.stat().st_size,
        "pe_offset": hex(pe_offset),
        "arch": arch,
        "format": pe_format,
        "recommended_winearch": wine_arch,
        "sha256": sha256.hexdigest(),
    }

if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("Pemakaian: python3 pe_validator.py <installer.exe>")
        sys.exit(1)
    result = inspect_exe(Path(sys.argv[1]))
    for k, v in result.items():
        print(f"{k.upper()}={v}")"""
}
