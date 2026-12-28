package com.kptyagi.bulkwhatsapp.campaign

import com.kptyagi.bulkwhatsapp.model.ContactItem
import com.kptyagi.bulkwhatsapp.model.MessageStatus
import kotlin.random.Random

object CampaignManager {

    enum class State {
        IDLE,
        RUNNING,
        PAUSED
    }

    interface Listener {
        fun onStateChanged(state: State)
        fun onContactsUpdated()
        fun onLaunchNext(contact: ContactItem, message: String, targetPackage: String)
        fun onCampaignFinished(sentCount: Int, failedCount: Int)
    }

    var state: State = State.IDLE
        private set

    var awaitingSend: Boolean = false
        private set

    var targetPackage: String = "com.whatsapp"
    var messageTemplate: String = ""
    var minDelaySec: Int = 8
    var maxDelaySec: Int = 15

    val contacts: MutableList<ContactItem> = mutableListOf()
    private var currentIndex: Int = -1
    private var listener: Listener? = null

    fun setListener(listener: Listener?) {
        this.listener = listener
    }

    fun start() {
        if (contacts.isEmpty()) return
        state = State.RUNNING
        listener?.onStateChanged(state)
        moveToNextPending()
    }

    fun pause() {
        state = State.PAUSED
        awaitingSend = false
        listener?.onStateChanged(state)
    }

    fun stop() {
        state = State.IDLE
        awaitingSend = false
        currentIndex = -1
        listener?.onStateChanged(state)
    }

    fun resetStatuses() {
        contacts.forEach {
            it.status = MessageStatus.PENDING
            it.errorMessage = null
        }
        currentIndex = -1
        listener?.onContactsUpdated()
    }

    fun markCurrentSent() {
        val contact = contacts.getOrNull(currentIndex) ?: return
        contact.status = MessageStatus.SENT
        awaitingSend = false
        listener?.onContactsUpdated()
    }

    fun markCurrentFailed(reason: String) {
        val contact = contacts.getOrNull(currentIndex) ?: return
        contact.status = MessageStatus.FAILED
        contact.errorMessage = reason
        awaitingSend = false
        listener?.onContactsUpdated()
    }

    fun nextDelayMs(): Long {
        val min = minDelaySec.coerceAtLeast(3)
        val max = maxDelaySec.coerceAtLeast(min)
        val seconds = if (min == max) min else Random.nextInt(min, max + 1)
        return seconds * 1000L
    }

    fun moveToNextPending() {
        if (state != State.RUNNING) return
        val nextIdx = contacts.indexOfFirst { it.status == MessageStatus.PENDING }
        if (nextIdx == -1) {
            state = State.IDLE
            awaitingSend = false
            val sent = contacts.count { it.status == MessageStatus.SENT }
            val failed = contacts.count { it.status == MessageStatus.FAILED }
            listener?.onStateChanged(state)
            listener?.onCampaignFinished(sent, failed)
            return
        }
        currentIndex = nextIdx
        val contact = contacts[nextIdx]
        contact.status = MessageStatus.SENDING
        awaitingSend = true
        listener?.onContactsUpdated()
        val msg = contact.formatMessage(messageTemplate)
        listener?.onLaunchNext(contact, msg, targetPackage)
    }

    fun getCurrentContact(): ContactItem? = contacts.getOrNull(currentIndex)

    fun sentCount(): Int = contacts.count { it.status == MessageStatus.SENT }
    fun failedCount(): Int = contacts.count { it.status == MessageStatus.FAILED }
}
