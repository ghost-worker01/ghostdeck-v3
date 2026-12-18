package com.ghostdeck.v3.model

enum class AccountStatus {
    LOGGED_OUT,
    WARM_STANDBY,
    WORKING
}

enum class MeetingRole(val label: String) {
    EXECUTOR("Pembuat / Eksekutor"),
    ANALYST_INNOVATOR("Analis & Inovator"),
    REVIEWER("Reviewer / Pengkritik"),
    FINALIZER("Penyempurna / Finalizer")
}

data class AccountSlot(
    val id: Int,
    val name: String = "Akun $id",
    val targetUrl: String = "https://muse.ai",
    val proxyConfig: String = "",
    val regionPreset: String = "FOLLOW_SYSTEM",
    val note: String = "",
    val avatarPath: String? = null,
    val status: AccountStatus = AccountStatus.LOGGED_OUT,
    val meetingRole: MeetingRole = MeetingRole.EXECUTOR,
    val customInstruction: String = "",
    val isDesktopMode: Boolean = false
)
