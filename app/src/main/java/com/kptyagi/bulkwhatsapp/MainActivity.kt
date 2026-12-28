package com.kptyagi.bulkwhatsapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.kptyagi.bulkwhatsapp.campaign.CampaignManager
import com.kptyagi.bulkwhatsapp.data.CsvImporter
import com.kptyagi.bulkwhatsapp.data.PrefsManager
import com.kptyagi.bulkwhatsapp.databinding.ActivityMainBinding
import com.kptyagi.bulkwhatsapp.model.ContactItem
import com.kptyagi.bulkwhatsapp.service.WhatsAppAccessibilityService
import com.kptyagi.bulkwhatsapp.ui.ContactAdapter
import java.net.URLEncoder

class MainActivity : AppCompatActivity(), CampaignManager.Listener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrefsManager
    private lateinit var adapter: ContactAdapter

    private val csvPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val cc = binding.etCountryCode.text?.toString().orEmpty().ifBlank { "91" }
        val imported = CsvImporter.parseFromUri(this, uri, cc)
        if (imported.isEmpty()) {
            Toast.makeText(this, "No valid phone numbers found in CSV", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        val existingPhones = CampaignManager.contacts.map { it.phone }.toSet()
        val added = imported.filter { it.phone !in existingPhones }
        CampaignManager.contacts.addAll(added)
        refreshContactList()
        Toast.makeText(this, "Imported ${added.size} contacts", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PrefsManager(this)
        loadPreferences()
        setupRecyclerView()
        setupListeners()
        CampaignManager.setListener(this)
        refreshContactList()
        updateStateUi(CampaignManager.state)
    }

    override fun onResume() {
        super.onResume()
        updateAccessibilityCard()
    }

    override fun onDestroy() {
        savePreferences()
        super.onDestroy()
    }

    private fun loadPreferences() {
        binding.etMessage.setText(prefs.messageDraft)
        binding.etCountryCode.setText(prefs.defaultCountryCode)
        binding.etMinDelay.setText(prefs.minDelaySec.toString())
        binding.etMaxDelay.setText(prefs.maxDelaySec.toString())
        if (prefs.targetPackage == "com.whatsapp.w4b") {
            binding.rbWhatsAppBusiness.isChecked = true
        } else {
            binding.rbWhatsApp.isChecked = true
        }
    }

    private fun savePreferences() {
        prefs.messageDraft = binding.etMessage.text?.toString().orEmpty()
        prefs.defaultCountryCode = binding.etCountryCode.text?.toString().orEmpty().ifBlank { "91" }
        prefs.minDelaySec = binding.etMinDelay.text?.toString()?.toIntOrNull()?.coerceAtLeast(3) ?: 8
        prefs.maxDelaySec = binding.etMaxDelay.text?.toString()?.toIntOrNull()?.coerceAtLeast(prefs.minDelaySec) ?: 15
        prefs.targetPackage = if (binding.rbWhatsAppBusiness.isChecked) "com.whatsapp.w4b" else "com.whatsapp"
    }

    private fun setupRecyclerView() {
        adapter = ContactAdapter(CampaignManager.contacts) { position ->
            if (CampaignManager.state == CampaignManager.State.RUNNING) {
                Toast.makeText(this, "Pause campaign before removing contacts", Toast.LENGTH_SHORT).show()
                return@ContactAdapter
            }
            CampaignManager.contacts.removeAt(position)
            refreshContactList()
        }
        binding.rvContacts.layoutManager = LinearLayoutManager(this)
        binding.rvContacts.adapter = adapter
        binding.rvContacts.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL))
    }

    private fun setupListeners() {
        binding.btnEnableAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.chipInsertName.setOnClickListener {
            val edit = binding.etMessage
            val pos = edit.selectionStart.coerceAtLeast(0)
            edit.text?.insert(pos, "{name}")
        }

        binding.btnImportCsv.setOnClickListener {
            csvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
        }

        binding.btnAddManual.setOnClickListener {
            showManualPasteDialog()
        }

        binding.btnClearContacts.setOnClickListener {
            if (CampaignManager.state == CampaignManager.State.RUNNING) {
                Toast.makeText(this, "Stop campaign first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            CampaignManager.contacts.clear()
            refreshContactList()
        }

        binding.btnStartPause.setOnClickListener {
            when (CampaignManager.state) {
                CampaignManager.State.IDLE -> startCampaign()
                CampaignManager.State.RUNNING -> CampaignManager.pause()
                CampaignManager.State.PAUSED -> CampaignManager.start()
            }
        }

        binding.btnStop.setOnClickListener {
            CampaignManager.stop()
        }
    }

    private fun showManualPasteDialog() {
        val input = EditText(this).apply {
            hint = "9876543210,Rahul\n919811223344,Priya"
            minLines = 5
            setPadding(40, 32, 40, 32)
        }
        AlertDialog.Builder(this)
            .setTitle("Paste Numbers (one per line)")
            .setMessage("Format: phone or phone,name")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                val cc = binding.etCountryCode.text?.toString().orEmpty().ifBlank { "91" }
                val parsed = CsvImporter.parseFromText(input.text.toString(), cc)
                val existingPhones = CampaignManager.contacts.map { it.phone }.toSet()
                val added = parsed.filter { it.phone !in existingPhones }
                CampaignManager.contacts.addAll(added)
                refreshContactList()
                Toast.makeText(this, "Added ${added.size} contacts", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startCampaign() {
        savePreferences()

        if (!isAccessibilityServiceEnabled()) {
            Toast.makeText(this, "Please enable Accessibility Service first", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }

        if (CampaignManager.contacts.isEmpty()) {
            Toast.makeText(this, "Add at least one contact first", Toast.LENGTH_SHORT).show()
            return
        }

        val message = prefs.messageDraft.trim()
        if (message.isEmpty()) {
            Toast.makeText(this, "Please draft a message first", Toast.LENGTH_SHORT).show()
            return
        }

        // Reset statuses if all were already processed
        if (CampaignManager.contacts.none { it.status == com.kptyagi.bulkwhatsapp.model.MessageStatus.PENDING }) {
            CampaignManager.resetStatuses()
        }

        CampaignManager.messageTemplate = message
        CampaignManager.minDelaySec = prefs.minDelaySec
        CampaignManager.maxDelaySec = prefs.maxDelaySec
        CampaignManager.targetPackage = prefs.targetPackage
        CampaignManager.start()
    }

    private fun updateAccessibilityCard() {
        val enabled = isAccessibilityServiceEnabled()
        if (enabled) {
            binding.tvAccessibilityTitle.text = "Accessibility Service: ON"
            binding.cardAccessibility.setCardBackgroundColor(ContextCompat.getColor(this, R.color.success_bg))
            binding.btnEnableAccessibility.text = "Settings"
        } else {
            binding.tvAccessibilityTitle.text = "Accessibility Service: OFF"
            binding.cardAccessibility.setCardBackgroundColor(ContextCompat.getColor(this, R.color.danger_bg))
            binding.btnEnableAccessibility.text = "Enable"
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = "${packageName}/${WhatsAppAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun refreshContactList() {
        adapter.notifyDataSetChanged()
        val total = CampaignManager.contacts.size
        val sent = CampaignManager.sentCount()
        val failed = CampaignManager.failedCount()
        binding.tvContactCount.text = "Contacts ($total)"
        binding.tvProgress.text = "Sent: $sent  •  Failed: $failed  •  Total: $total"
        val pct = if (total == 0) 0 else ((sent + failed) * 100) / total
        binding.progressBar.progress = pct
    }

    private fun updateStateUi(state: CampaignManager.State) {
        when (state) {
            CampaignManager.State.IDLE -> {
                binding.btnStartPause.text = "Start Campaign"
                binding.btnStop.isEnabled = false
            }
            CampaignManager.State.RUNNING -> {
                binding.btnStartPause.text = "Pause"
                binding.btnStop.isEnabled = true
            }
            CampaignManager.State.PAUSED -> {
                binding.btnStartPause.text = "Resume"
                binding.btnStop.isEnabled = true
            }
        }
    }

    override fun onStateChanged(state: CampaignManager.State) {
        runOnUiThread { updateStateUi(state) }
    }

    override fun onContactsUpdated() {
        runOnUiThread { refreshContactList() }
    }

    override fun onLaunchNext(contact: ContactItem, message: String, targetPackage: String) {
        runOnUiThread {
            try {
                val encodedMsg = URLEncoder.encode(message, "UTF-8")
                val url = "https://api.whatsapp.com/send?phone=${contact.phone}&text=$encodedMsg"
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    setPackage(targetPackage)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } catch (e: Exception) {
                CampaignManager.markCurrentFailed("WhatsApp not installed or failed to open")
                CampaignManager.moveToNextPending()
            }
        }
    }

    override fun onCampaignFinished(sentCount: Int, failedCount: Int) {
        runOnUiThread {
            AlertDialog.Builder(this)
                .setTitle("Campaign Complete")
                .setMessage("Sent: $sentCount\nFailed: $failedCount")
                .setPositiveButton("OK", null)
                .show()
        }
    }
}
