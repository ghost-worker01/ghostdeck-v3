package com.ghostdeck.v3.ui

import com.ghostdeck.v3.R
import com.ghostdeck.v3.model.AccountStatus

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghostdeck.v3.databinding.ActivityMainBinding
import com.ghostdeck.v3.databinding.DialogEditAccountBinding
import com.ghostdeck.v3.model.AccountSlot
import com.ghostdeck.v3.util.AccountStorage
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: AccountAdapter
    private val accounts = mutableListOf<AccountSlot>()

    private var pendingAvatarSlotId: Int? = null
    private var pendingDialogPreview: Pair<ImageView, TextView>? = null
    private var pendingAvatarPath: String? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val slotId = pendingAvatarSlotId ?: return@registerForActivityResult
        if (uri != null) {
            val savedPath = saveAvatarLocally(uri, slotId)
            pendingAvatarPath = savedPath
            pendingDialogPreview?.let { (iv, tv) ->
                if (savedPath != null) {
                    iv.setImageBitmap(BitmapFactory.decodeFile(savedPath))
                    iv.visibility = View.VISIBLE
                    tv.visibility = View.GONE
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        accounts.addAll(AccountStorage.load(this))

        adapter = AccountAdapter(
            items = accounts,
            onClick = { slot ->
                val intent = Intent(this, WebViewActivity::class.java).apply {
                    putExtra("SLOT_NAME", slot.name)
                    putExtra("TARGET_URL", slot.targetUrl)
                    putExtra("PROXY_CONFIG", slot.proxyConfig)
                }
                startActivity(intent)
            },
            onEdit = { slot -> showEditDialog(slot) },
            onMore = { view, slot -> showAccountMenu(view, slot) }
        )

        binding.rvAccounts.layoutManager = LinearLayoutManager(this)
        binding.rvAccounts.adapter = adapter
        binding.tvAccountCount.text = "${accounts.size}/10"

        binding.btnAddAccount.setOnClickListener {
            val nextId = (accounts.maxOfOrNull { it.id } ?: 0) + 1
            accounts.add(
                AccountSlot(
                    id = nextId,
                    name = "Akun $nextId",
                    targetUrl = "https://muse.ai",
                    proxyConfig = "",
                    note = "",
                    avatarPath = null,
                    status = AccountStatus.LOGGED_OUT
                )
            )
            AccountStorage.save(this, accounts)
            adapter.notifyItemInserted(accounts.size - 1)
            binding.tvAccountCount.text = "${accounts.size}/10"
            Toast.makeText(this, "Akun $nextId ditambahkan", Toast.LENGTH_SHORT).show()
        }

        // Ketuk kartu Jaringan untuk membuka Meeting Room sementara
        
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_accounts -> true
                R.id.nav_meeting -> {
                    startActivity(Intent(this, MeetingRoomActivity::class.java))
                    false
                }
                R.id.nav_monitor -> {
                    val prefs = getSharedPreferences("ghostdeck_network", MODE_PRIVATE)
                    val country = prefs.getString("selected_country", "United States") ?: "United States"
                    val proxy = prefs.getString("global_proxy", "") ?: ""
                    val loggedIn = accounts.count { it.status != AccountStatus.LOGGED_OUT }
                    androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("GhostDeck Monitor")
                        .setMessage(
                            "Total Slot: ${accounts.size}\n" +
                            "Logged In: $loggedIn\n" +
                            "Negara VPN: $country\n" +
                            "Proxy Global: ${if (proxy.isBlank()) "DIRECT" else proxy}"
                        )
                        .setPositiveButton("Tutup", null)
                        .show()
                    false
                }
                R.id.nav_sessions -> {
                    accounts.clear()
                    accounts.addAll(AccountStorage.load(this))
                    adapter.notifyDataSetChanged()
                    binding.tvAccountCount.text = "${accounts.size}/10"
                    Toast.makeText(this, "Sessions diperbarui (${accounts.size} slot)", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.nav_setting -> {
                    startActivity(Intent(this, NetworkActivity::class.java))
                    false
                }
                else -> false
            }
        }

        binding.cardNetworkStatus.setOnClickListener {
            startActivity(Intent(this, NetworkActivity::class.java))
        }
    }

    private fun showEditDialog(slot: AccountSlot) {
        val dialogBinding = DialogEditAccountBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        pendingAvatarSlotId = slot.id
        pendingAvatarPath = slot.avatarPath
        pendingDialogPreview = Pair(dialogBinding.ivDialogAvatar, dialogBinding.tvDialogAvatarNumber)

        dialogBinding.tvDialogTitle.text = "Edit ${slot.name}"
        dialogBinding.etAccountName.setText(slot.name)
        dialogBinding.etTargetUrl.setText(slot.targetUrl)
        dialogBinding.etProxyConfig.setText(slot.proxyConfig)
        dialogBinding.etNote.setText(slot.note)

        val currentFile = slot.avatarPath?.let { File(it) }
        if (currentFile != null && currentFile.exists()) {
            dialogBinding.ivDialogAvatar.setImageBitmap(BitmapFactory.decodeFile(currentFile.absolutePath))
            dialogBinding.ivDialogAvatar.visibility = View.VISIBLE
            dialogBinding.tvDialogAvatarNumber.visibility = View.GONE
        } else {
            dialogBinding.tvDialogAvatarNumber.text = slot.id.toString()
        }

        dialogBinding.btnPickAvatar.setOnClickListener {
            pickImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        dialogBinding.btnResetAvatar.setOnClickListener {
            pendingAvatarPath = null
            File(filesDir, "avatar_slot_${slot.id}.jpg").delete()
            dialogBinding.ivDialogAvatar.visibility = View.GONE
            dialogBinding.tvDialogAvatarNumber.visibility = View.VISIBLE
            dialogBinding.tvDialogAvatarNumber.text = slot.id.toString()
        }

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnSave.setOnClickListener {
            val index = accounts.indexOfFirst { it.id == slot.id }
            if (index != -1) {
                accounts[index] = slot.copy(
                    name = dialogBinding.etAccountName.text.toString().ifBlank { "Akun ${slot.id}" },
                    targetUrl = dialogBinding.etTargetUrl.text.toString().ifBlank { "https://muse.ai" },
                    proxyConfig = dialogBinding.etProxyConfig.text.toString().trim(),
                    note = dialogBinding.etNote.text.toString().trim(),
                    avatarPath = pendingAvatarPath
                )
                AccountStorage.save(this, accounts)
                adapter.notifyItemChanged(index)
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showAccountMenu(anchor: View, slot: AccountSlot) {
        PopupMenu(this, anchor).apply {
            menu.add("Buka Meeting Room")
            menu.add("Clear Cache Only")
            menu.add("Reset Slot")
            menu.add("Hapus Slot")
            setOnMenuItemClickListener { item ->
                when (item.title) {
                    "Buka Meeting Room" -> startActivity(Intent(this@MainActivity, MeetingRoomActivity::class.java))
                    else -> Toast.makeText(this@MainActivity, "${item.title}: ${slot.name}", Toast.LENGTH_SHORT).show()
                }
                true
            }
            show()
        }
    }

    private fun saveAvatarLocally(uri: Uri, slotId: Int): String? {
        return try {
            val input = contentResolver.openInputStream(uri) ?: return null
            val bitmap = BitmapFactory.decodeStream(input)
            input.close()
            val scaled = Bitmap.createScaledBitmap(bitmap, 256, 256, true)
            val file = File(filesDir, "avatar_slot_$slotId.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
