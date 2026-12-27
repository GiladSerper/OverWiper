package com.overwiper.android.model

enum class WipeStandard(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val passes: Int
) {
    NIST_800_88(
        id = "nist_800_88",
        title = "NIST SP 800-88 Rev. 1 (Recommended)",
        subtitle = "1 Pass Cryptographic Pseudo-Random + SHA-256 Read-Back Sampling",
        description = "Writes high-entropy cryptographic random bytes across unallocated space to prevent inline deduplication, followed by SHA-256 read-back integrity sampling on written blocks.",
        passes = 1
    ),
    DOD_5220_22_M(
        id = "dod_5220_22",
        title = "DoD 5220.22-M (3-Pass)",
        subtitle = "3-Pass (0x00 Zeros → 0xFF Ones → Pseudo-Random)",
        description = "Legacy three-pass pattern across unallocated storage. Produces significantly higher flash wear than single-pass methods; intended only when multi-pass policy compliance is required.",
        passes = 3
    ),
    ZERO_FILL(
        id = "zero_fill",
        title = "Fast Zero-Fill",
        subtitle = "1 Pass Fixed Zero Bytes (0x00)",
        description = "Rapidly fills free space with zero bytes. Fastest write throughput, though some modern flash controllers with inline compression or deduplication may optimize repeated zeros.",
        passes = 1
    )
}
