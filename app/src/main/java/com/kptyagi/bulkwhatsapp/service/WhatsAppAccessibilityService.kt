package com.kptyagi.bulkwhatsapp.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.kptyagi.bulkwhatsapp.MainActivity
import com.kptyagi.bulkwhatsapp.campaign.CampaignManager

class WhatsAppAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var clickScheduled = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (CampaignManager.state != CampaignManager.State.RUNNING || !CampaignManager.awaitingSend) {
            return
        }

        val pkg = event.packageName?.toString() ?: return
        if (pkg != "com.whatsapp" && pkg != "com.whatsapp.w4b") {
            return
        }

        if (clickScheduled) return
        val root = rootInActiveWindow ?: return

        val sendNode = findSendButton(root, pkg)
        if (sendNode != null) {
            clickScheduled = true
            handler.postDelayed({
                try {
                    val freshRoot = rootInActiveWindow
                    val target = freshRoot?.let { findSendButton(it, pkg) } ?: sendNode
                    val clicked = target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    if (clicked) {
                        CampaignManager.markCurrentSent()
                    } else {
                        CampaignManager.markCurrentFailed("Could not tap Send button")
                    }
                } catch (e: Exception) {
                    CampaignManager.markCurrentFailed(e.message ?: "Send failed")
                } finally {
                    handler.postDelayed({
                        bringAppToFront()
                        val delay = CampaignManager.nextDelayMs()
                        handler.postDelayed({
                            clickScheduled = false
                            CampaignManager.moveToNextPending()
                        }, delay)
                    }, 1200L)
                }
            }, 900L)
        }
    }

    private fun findSendButton(root: AccessibilityNodeInfo, pkg: String): AccessibilityNodeInfo? {
        // Strategy 1: Known WhatsApp Send button view IDs
        val idCandidates = listOf("$pkg:id/send", "com.whatsapp:id/send", "com.whatsapp.w4b:id/send")
        for (id in idCandidates) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            if (!nodes.isNullOrEmpty()) {
                val clickable = nodes.firstOrNull { it.isClickable && it.isEnabled }
                if (clickable != null) return clickable
                return nodes.first()
            }
        }

        // Strategy 2: Content description match ("Send")
        return findByContentDescription(root, "send")
    }

    private fun findByContentDescription(
        node: AccessibilityNodeInfo,
        target: String
    ): AccessibilityNodeInfo? {
        val desc = node.contentDescription?.toString()?.trim()?.lowercase()
        if (desc == target && node.isClickable && node.isEnabled) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findByContentDescription(child, target)
            if (found != null) return found
        }
        return null
    }

    private fun bringAppToFront() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        clickScheduled = false
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        clickScheduled = false
        super.onDestroy()
    }
}
