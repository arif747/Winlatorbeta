package com.example.data.pe

import com.example.data.db.InspectionRecordEntity
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.DigestInputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Real PE/COFF header parser & streaming SHA-256 verifier.
 * Reads actual bytes from any InputStream (e.g., Android SAF ContentResolver.openInputStream)
 * with strict bounds checking and zero broad storage permissions.
 */
object PeAnalyzer {
    private const val HEADER_READ_LIMIT = 4096

    fun analyzeStream(
        fileName: String,
        inputStream: InputStream,
        knownSizeBytes: Long = -1L,
        isDemoSample: Boolean = false
    ): InspectionRecordEntity {
        val digest = MessageDigest.getInstance("SHA-256")
        val headerBuf = ByteArray(HEADER_READ_LIMIT)
        var headerLen = 0
        var totalBytes = 0L

        val readChunk = ByteArray(16 * 1024)
        DigestInputStream(inputStream, digest).use { dis ->
            while (true) {
                val read = dis.read(readChunk)
                if (read <= 0) break
                if (headerLen < HEADER_READ_LIMIT) {
                    val toCopy = minOf(read, HEADER_READ_LIMIT - headerLen)
                    System.arraycopy(readChunk, 0, headerBuf, headerLen, toCopy)
                    headerLen += toCopy
                }
                totalBytes += read
            }
        }

        val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }
        val finalSize = if (knownSizeBytes > 0) knownSizeBytes else totalBytes
        val hexPreview = buildHexPreview(headerBuf, minOf(headerLen, 96))

        if (headerLen < 64) {
            return invalidResult(
                fileName = fileName,
                fileSize = finalSize,
                hasMz = false,
                sha256 = sha256Hex,
                hexPreview = hexPreview,
                isDemo = isDemoSample,
                reason = "Ukuran berkas terlalu kecil (< 64 byte) untuk memuat DOS Header MZ."
            )
        }

        val hasMz = headerBuf[0] == 'M'.code.toByte() && headerBuf[1] == 'Z'.code.toByte()
        if (!hasMz) {
            return invalidResult(
                fileName = fileName,
                fileSize = finalSize,
                hasMz = false,
                sha256 = sha256Hex,
                hexPreview = hexPreview,
                isDemo = isDemoSample,
                reason = "Magic bytes 'MZ' (0x4D 0x5A) tidak ditemukan. Ini bukan executable Windows PE."
            )
        }

        val peOffset = readUInt32LE(headerBuf, 0x3C).toInt()
        if (peOffset < 0 || peOffset + 24 > headerLen) {
            return invalidResult(
                fileName = fileName,
                fileSize = finalSize,
                hasMz = true,
                peOffset = peOffset,
                sha256 = sha256Hex,
                hexPreview = hexPreview,
                isDemo = isDemoSample,
                reason = "Offset e_lfanew (0x${peOffset.toString(16)}) di luar batas header yang terbaca."
            )
        }

        val hasPeSig = headerBuf[peOffset] == 'P'.code.toByte() &&
            headerBuf[peOffset + 1] == 'E'.code.toByte() &&
            headerBuf[peOffset + 2] == 0.toByte() &&
            headerBuf[peOffset + 3] == 0.toByte()

        if (!hasPeSig) {
            return invalidResult(
                fileName = fileName,
                fileSize = finalSize,
                hasMz = true,
                peOffset = peOffset,
                sha256 = sha256Hex,
                hexPreview = hexPreview,
                isDemo = isDemoSample,
                reason = "Signature 'PE\\0\\0' tidak ditemukan pada offset 0x${peOffset.toString(16)}."
            )
        }

        // COFF File Header starts at peOffset + 4
        val coffStart = peOffset + 4
        val machine = readUInt16LE(headerBuf, coffStart)
        val sectionCount = readUInt16LE(headerBuf, coffStart + 2)
        val timestampRaw = readUInt32LE(headerBuf, coffStart + 4)
        val sizeOfOptionalHeader = readUInt16LE(headerBuf, coffStart + 16)

        val (archLabel, wineArch) = when (machine) {
            0x8664 -> "x64 (AMD64)" to "win64"
            0x014C -> "x86 (i386)" to "win32"
            0xAA64 -> "ARM64" to "win64"
            0x01C0, 0x01C4 -> "ARM (32-bit)" to "win32"
            else -> "Tidak dikenal (0x${machine.toString(16).uppercase()})" to "win64"
        }

        val optStart = coffStart + 20
        var peFormat = "Tidak diketahui"
        var subsystem = "Tidak diketahui"
        if (sizeOfOptionalHeader >= 2 && optStart + 2 <= headerLen) {
            val optMagic = readUInt16LE(headerBuf, optStart)
            peFormat = when (optMagic) {
                0x020B -> "PE32+ (64-bit)"
                0x010B -> "PE32 (32-bit)"
                0x0107 -> "ROM Image"
                else -> "0x${optMagic.toString(16).uppercase()}"
            }
            // Subsystem field sits at offset +68 in both PE32 and PE32+ optional headers
            if (sizeOfOptionalHeader >= 70 && optStart + 70 <= headerLen) {
                val subRaw = readUInt16LE(headerBuf, optStart + 68)
                subsystem = when (subRaw) {
                    2 -> "Windows GUI"
                    3 -> "Windows CUI (Console)"
                    1 -> "Native Driver"
                    9 -> "Windows CE GUI"
                    else -> "Subsystem #$subRaw"
                }
            }
        }

        val timestampUtc = if (timestampRaw == 0L) {
            "Tidak diset (reproducible build)"
        } else {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.format(Date(timestampRaw * 1000L))
        }

        val (installerHint, silentArg) = detectInstallerHint(fileName)

        return InspectionRecordEntity(
            fileName = fileName,
            fileSizeBytes = finalSize,
            isValidPe = true,
            hasMzMagic = true,
            hasPeSignature = true,
            peOffset = peOffset,
            architecture = archLabel,
            recommendedWineArch = wineArch,
            peFormat = peFormat,
            subsystem = subsystem,
            sectionCount = sectionCount,
            compileTimestampUtc = timestampUtc,
            installerHint = installerHint,
            recommendedSilentArg = silentArg,
            sha256 = sha256Hex,
            hexPreview = hexPreview,
            isDemoSample = isDemoSample
        )
    }

    /**
     * Generates authentic minimal PE32+ byte arrays strictly for demo/testing on devices
     * without local .exe installers. Always tagged with isDemoSample = true.
     */
    fun analyzeDemoSample(sample: DemoExeSample): InspectionRecordEntity {
        val bytes = buildSyntheticPeHeader(
            machine = sample.machine,
            peMagic = sample.peMagic,
            subsystem = sample.subsystem,
            sections = sample.sections,
            timestampEpochSec = sample.timestampEpochSec
        )
        return analyzeStream(
            fileName = sample.fileName,
            inputStream = ByteArrayInputStream(bytes),
            knownSizeBytes = sample.typicalSizeBytes,
            isDemoSample = true
        )
    }

    enum class DemoExeSample(
        val fileName: String,
        val machine: Int,
        val peMagic: Int,
        val subsystem: Int,
        val sections: Int,
        val timestampEpochSec: Long,
        val typicalSizeBytes: Long
    ) {
        SEVEN_ZIP_X64(
            fileName = "7z2408-x64.exe",
            machine = 0x8664,
            peMagic = 0x020B,
            subsystem = 2,
            sections = 6,
            timestampEpochSec = 1723382400L, // 2024-08-11
            typicalSizeBytes = 1_627_136L
        ),
        NOTEPAD_PP_X64(
            fileName = "npp.8.6.9.Installer.x64.exe",
            machine = 0x8664,
            peMagic = 0x020B,
            subsystem = 2,
            sections = 5,
            timestampEpochSec = 1720742400L, // 2024-07-12
            typicalSizeBytes = 4_872_192L
        )
    }

    private fun buildSyntheticPeHeader(
        machine: Int,
        peMagic: Int,
        subsystem: Int,
        sections: Int,
        timestampEpochSec: Long
    ): ByteArray {
        val peOffset = 0x80
        val buf = ByteBuffer.allocate(512).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(0, 'M'.code.toByte())
        buf.put(1, 'Z'.code.toByte())
        buf.putInt(0x3C, peOffset)

        // PE Signature
        buf.put(peOffset, 'P'.code.toByte())
        buf.put(peOffset + 1, 'E'.code.toByte())
        buf.put(peOffset + 2, 0)
        buf.put(peOffset + 3, 0)

        // COFF Header (20 bytes)
        val coff = peOffset + 4
        buf.putShort(coff, machine.toShort())
        buf.putShort(coff + 2, sections.toShort())
        buf.putInt(coff + 4, timestampEpochSec.toInt())
        buf.putShort(coff + 16, 0xF0.toShort()) // SizeOfOptionalHeader (240 bytes for PE32+)
        buf.putShort(coff + 18, 0x0022.toShort()) // EXECUTABLE_IMAGE | LARGE_ADDRESS_AWARE

        // Optional Header
        val opt = coff + 20
        buf.putShort(opt, peMagic.toShort())
        buf.putShort(opt + 68, subsystem.toShort())

        return buf.array()
    }

    private fun detectInstallerHint(fileName: String): Pair<String, String> {
        val lower = fileName.lowercase(Locale.US)
        return when {
            lower.contains("7z") || lower.contains("npp") || lower.contains("notepad") ->
                "Kemungkinan NSIS / 7-Zip SFX" to "/S"
            lower.contains("inno") || lower.contains("vscode") || lower.contains("git-") ->
                "Kemungkinan Inno Setup" to "/VERYSILENT /NORESTART"
            lower.endsWith(".msi") ->
                "Paket Windows Installer (MSI)" to "/qn /norestart"
            else ->
                "Installer Win32/x64 umum (cek flag manual)" to "/S"
        }
    }

    private fun invalidResult(
        fileName: String,
        fileSize: Long,
        hasMz: Boolean,
        peOffset: Int = 0,
        sha256: String,
        hexPreview: String,
        isDemo: Boolean,
        reason: String
    ) = InspectionRecordEntity(
        fileName = fileName,
        fileSizeBytes = fileSize,
        isValidPe = false,
        hasMzMagic = hasMz,
        hasPeSignature = false,
        peOffset = peOffset,
        architecture = "-",
        recommendedWineArch = "-",
        peFormat = "-",
        subsystem = "-",
        sectionCount = 0,
        compileTimestampUtc = "-",
        installerHint = "Bukan installer PE valid",
        recommendedSilentArg = "",
        sha256 = sha256,
        hexPreview = hexPreview,
        isDemoSample = isDemo,
        errorReason = reason
    )

    private fun readUInt16LE(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or ((buf[offset + 1].toInt() and 0xFF) shl 8)

    private fun readUInt32LE(buf: ByteArray, offset: Int): Long =
        (buf[offset].toLong() and 0xFFL) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 8) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 3].toLong() and 0xFFL) shl 24)

    private fun buildHexPreview(buf: ByteArray, count: Int): String {
        val sb = StringBuilder()
        var i = 0
        while (i < count) {
            sb.append("%04X: ".format(i))
            val end = minOf(i + 8, count)
            for (j in i until end) {
                sb.append("%02X ".format(buf[j]))
            }
            while (end - i < 8 && sb.length % 30 != 0 && sb.last() == ' ') {
                break
            }
            sb.append(" |")
            for (j in i until end) {
                val b = buf[j].toInt() and 0xFF
                sb.append(if (b in 32..126) b.toChar() else '.')
            }
            sb.append("|\n")
            i += 8
        }
        return sb.toString().trimEnd()
    }
}
