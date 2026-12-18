package com.ghostdeck.v3.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.widget.EditText
import com.ghostdeck.v3.R
import com.ghostdeck.v3.databinding.ActivityNetworkBinding
import com.google.android.material.button.MaterialButton
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class NetworkActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNetworkBinding
    private var selectedCountry = "United States"
    private var selectedFlag = "🇺🇸"

    private val countries = listOf(
        "🇸🇬" to "Singapore",
        "🇯🇵" to "Japan",
        "🇺🇸" to "United States",
        "🇩🇪" to "Germany",
        "🇬🇧" to "United Kingdom",
        "🇳🇱" to "Netherlands",
        "🇰🇷" to "South Korea",
        "🇦🇺" to "Australia",
        "🇨🇦" to "Canada",
        "🇫🇷" to "France",
        "🇭🇰" to "Hong Kong",
        "🇮🇩" to "Indonesia"
    )

    private val importConfLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                File(filesDir, "wireguard_active.conf").writeText(text)
                binding.tvVpnStatus.text = "● Config imported (.conf siap)"
                Toast.makeText(this, "File .conf berhasil diimpor!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal membaca file .conf", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNetworkBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("ghostdeck_network", Context.MODE_PRIVATE)
        selectedCountry = prefs.getString("selected_country", "United States") ?: "United States"
        selectedFlag = countries.find { it.second == selectedCountry }?.first ?: "🇺🇸"
        val savedProxy = prefs.getString("global_proxy", "") ?: ""

        binding.etGlobalProxy.setText(savedProxy)
        updateProxyStatus(savedProxy)
        updateAutoConnectLabel()
        buildCountryGrid()

        binding.btnBack.setOnClickListener { finish() }

        binding.btnImportConf.setOnClickListener {
            importConfLauncher.launch("*/*")
        }

        binding.btnAndroidVpnSettings.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
            } catch (e: Exception) {
                Toast.makeText(this, "Tidak dapat membuka Setelan VPN", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnAutoConnect.setOnClickListener {
            val confFile = File(filesDir, "wireguard_active.conf")
            if (!confFile.exists()) {
                Toast.makeText(this, "Import file .conf dulu untuk $selectedCountry", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Config $selectedCountry siap. Aktifkan lewat VPN Android / WireGuard.", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
            }
        }

        binding.btnCheckIp.setOnClickListener {
            binding.tvCurrentIp.text = "IP: Mengecek..."
            thread {
                try {
                    val conn = URL("https://api.ipify.org").openConnection() as HttpURLConnection
                    conn.connectTimeout = 5000
                    conn.readTimeout = 5000
                    val ip = conn.inputStream.bufferedReader().readText().trim()
                    runOnUiThread { binding.tvCurrentIp.text = "IP: $ip" }
                } catch (e: Exception) {
                    runOnUiThread { binding.tvCurrentIp.text = "IP: Gagal mengecek" }
                }
            }
        }

        binding.btnEditConf.setOnClickListener {
            val confFile = File(filesDir, "wireguard_active.conf")
            val editor = EditText(this).apply {
                setText(if (confFile.exists()) confFile.readText() else "[Interface]\n\n[Peer]\n")
                minLines = 8
            }
            AlertDialog.Builder(this)
                .setTitle("Setup / Edit .conf")
                .setView(editor)
                .setPositiveButton("Simpan") { _, _ ->
                    confFile.writeText(editor.text.toString())
                    binding.tvVpnStatus.text = "● Config tersimpan"
                    Toast.makeText(this, "Konfigurasi .conf disimpan", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        binding.btnSaveProxy.setOnClickListener {
            val proxy = binding.etGlobalProxy.text.toString().trim()
            prefs.edit().putString("global_proxy", proxy).apply()
            updateProxyStatus(proxy)
            Toast.makeText(this, "Proxy global disimpan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildCountryGrid() {
        binding.containerCountries.removeAllViews()
        val prefs = getSharedPreferences("ghostdeck_network", Context.MODE_PRIVATE)

        for (i in countries.indices step 2) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 12 }
            }

            for (j in i until minOf(i + 2, countries.size)) {
                val (flag, name) = countries[j]
                val isSelected = name == selectedCountry
                val btn = MaterialButton(this).apply {
                    text = "$flag  $name"
                    isAllCaps = false
                    textSize = 12f
                    setTextColor(getColor(if (isSelected) R.color.gold_primary else R.color.text_primary))
                    setBackgroundColor(getColor(if (isSelected) R.color.obsidian_surface_elevated else R.color.obsidian_surface))
                    cornerRadius = 40
                    strokeWidth = if (isSelected) 3 else 2
                    strokeColor = getColorStateList(if (isSelected) R.color.gold_primary else R.color.obsidian_stroke)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (j == i) rightMargin = 8 else leftMargin = 8
                    }
                    setOnClickListener {
                        selectedCountry = name
                        selectedFlag = flag
                        prefs.edit().putString("selected_country", name).apply()
                        updateAutoConnectLabel()
                        buildCountryGrid()
                    }
                }
                row.addView(btn)
            }
            binding.containerCountries.addView(row)
        }
    }

    private fun updateAutoConnectLabel() {
        binding.btnAutoConnect.text = "$selectedFlag Auto-Connect VPN • $selectedCountry"
    }

    private fun updateProxyStatus(proxy: String) {
        binding.tvProxyStatus.text = if (proxy.isBlank()) {
            "○ Proxy inactive (DIRECT)"
        } else {
            "● Proxy aktif: $proxy"
        }
    }
}
