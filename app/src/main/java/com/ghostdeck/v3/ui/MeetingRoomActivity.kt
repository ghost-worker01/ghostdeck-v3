package com.ghostdeck.v3.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ghostdeck.v3.databinding.ActivityMeetingRoomBinding
import com.ghostdeck.v3.model.MeetingRole

class MeetingRoomActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMeetingRoomBinding
    private val handler = Handler(Looper.getMainLooper())

    private var isRunning = false
    private var isPaused = false
    private var currentStep = 0
    private val maxSteps = 4

    private val roles = listOf(
        Pair("Akun 1", MeetingRole.EXECUTOR),
        Pair("Akun 2", MeetingRole.ANALYST_INNOVATOR),
        Pair("Akun 3", MeetingRole.REVIEWER),
        Pair("Akun 4", MeetingRole.FINALIZER)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding = ActivityMeetingRoomBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBackMeeting.setOnClickListener {
            stopRelay()
            finish()
        }

        binding.btnSendTopic.setOnClickListener {
            val topic = binding.etTopic.text.toString().trim()
            if (topic.isEmpty()) return@setOnClickListener
            binding.etTopic.setText("")
            appendLog("\n[KAMU]: $topic\n")
            startRelay(topic)
        }

        binding.btnPauseRelay.setOnClickListener {
            if (!isRunning) return@setOnClickListener
            isPaused = !isPaused
            binding.btnPauseRelay.text = if (isPaused) "RESUME" else "PAUSE"
            binding.tvRelayStatus.text = if (isPaused) "Dijeda sementara" else "Melanjutkan relay..."
            if (!isPaused) scheduleNextStep()
        }

        binding.btnStopRelay.setOnClickListener {
            stopRelay()
            appendLog("\n[SISTEM]: Diskusi dihentikan oleh pengguna.\n")
        }
    }

    private fun startRelay(topic: String) {
        handler.removeCallbacksAndMessages(null)
        isRunning = true
        isPaused = false
        currentStep = 0
        binding.btnPauseRelay.text = "PAUSE"
        binding.tvRelayStatus.text = "Relay berjalan..."
        scheduleNextStep()
    }

    private fun scheduleNextStep() {
        if (!isRunning || isPaused) return
        if (currentStep >= maxSteps) {
            isRunning = false
            binding.tvRelayStatus.text = "Selesai (1 Putaran Penuh)"
            appendLog("\n[SISTEM]: Putaran diskusi selesai.\n")
            return
        }

        val (accountName, role) = roles[currentStep]
        binding.tvRelayStatus.text = "$accountName (${role.label}) sedang memproses..."

        handler.postDelayed({
            if (!isRunning || isPaused) return@postDelayed
            appendLog("\n[$accountName • ${role.label}]: Menunggu integrasi WebView bridge untuk balasan otomatis.\n")
            currentStep++
            scheduleNextStep()
        }, 1800)
    }

    private fun stopRelay() {
        isRunning = false
        isPaused = false
        handler.removeCallbacksAndMessages(null)
        binding.btnPauseRelay.text = "PAUSE"
        binding.tvRelayStatus.text = "Dihentikan"
        Toast.makeText(this, "Relay dihentikan", Toast.LENGTH_SHORT).show()
    }

    private fun appendLog(text: String) {
        binding.tvChatLog.append(text)
        binding.scrollChat.post { binding.scrollChat.fullScroll(android.view.View.FOCUS_DOWN) }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
