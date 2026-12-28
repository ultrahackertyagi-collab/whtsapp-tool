package com.kptyagi.bulkwhatsapp.model

enum class MessageStatus {
    PENDING,
    SENDING,
    SENT,
    FAILED
}

data class ContactItem(
    val id: Long,
    val phone: String,
    val name: String = "",
    var status: MessageStatus = MessageStatus.PENDING,
    var errorMessage: String? = null
) {
    fun formatMessage(template: String): String {
        val displayName = name.trim()
        return template
            .replace("{name}", displayName, ignoreCase = true)
            .replace("{{name}}", displayName, ignoreCase = true)
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
