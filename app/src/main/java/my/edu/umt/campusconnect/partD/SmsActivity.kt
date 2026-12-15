package my.edu.umt.campusconnect.partD

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telephony.SmsManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import my.edu.umt.campusconnect.databinding.ActivitySmsBinding

class SmsActivity : AppCompatActivity() {

    companion object {
        const val ACTION_SMS_SENT = "my.edu.umt.campusconnect.SMS_SENT"
    }

    private lateinit var binding: ActivitySmsBinding
    private var partsLeft = 0

    // Status comes back as a broadcast (A6) triggered by a PendingIntent
    private val sentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            partsLeft--
            val result = if (resultCode == Activity.RESULT_OK) "Part sent" else "Failed (code $resultCode)"
            binding.tvStatus.text = "$result. Parts left: $partsLeft"
        }
    }

    private val askSms =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) sendDirect()
            else binding.tvStatus.text = "Permission denied. Use the SMS app option instead."
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySmsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Approach 1: the phone's own SMS app. No permission needed. The user presses send.
        binding.btnApp.setOnClickListener {
            val number = binding.etNumber.text.toString().trim()
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply {
                putExtra("sms_body", binding.etMessage.text.toString())
            }
            try {
                startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                binding.tvStatus.text = "No SMS app found"
            }
        }

        binding.btnPreview.setOnClickListener {
            val parts = smsManager().divideMessage(binding.etMessage.text.toString())
            binding.tvStatus.text = "${binding.etMessage.text.length} characters = ${parts.size} SMS part(s)"
        }

        // Approach 2: send directly. Needs the SEND_SMS runtime permission.
        binding.btnDirect.setOnClickListener {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) sendDirect() else askSms.launch(Manifest.permission.SEND_SMS)
        }
    }

    private fun smsManager(): SmsManager =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) getSystemService(SmsManager::class.java)
        else @Suppress("DEPRECATION") SmsManager.getDefault()

    @SuppressLint("MissingPermission")
    private fun sendDirect() {
        val number = binding.etNumber.text.toString().trim()
        val text = binding.etMessage.text.toString()
        if (number.isEmpty() || text.isBlank()) {
            binding.tvStatus.text = "Enter a number and a message"
            return
        }

        val sms = smsManager()
        val parts = sms.divideMessage(text) // split a long text
        val sentIntent = PendingIntent.getBroadcast(
            this, 0, Intent(ACTION_SMS_SENT).setPackage(packageName), PendingIntent.FLAG_IMMUTABLE
        )
        val sentIntents = ArrayList<PendingIntent>(parts.map { sentIntent })
        partsLeft = parts.size
        sms.sendMultipartTextMessage(number, null, parts, sentIntents, null)
        binding.tvStatus.text = "Sending ${parts.size} part(s)..."
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this, sentReceiver, IntentFilter(ACTION_SMS_SENT), ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(sentReceiver)
    }
}
