package my.edu.umt.campusconnect.partE

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar
import my.edu.umt.campusconnect.databinding.ActivityNotificationBinding

class NotificationActivity : AppCompatActivity() {

    companion object {
        const val CH_UPDATES = "updates"
        const val CH_URGENT = "urgent"
    }

    private lateinit var binding: ActivityNotificationBinding
    private var pendingChannel = CH_UPDATES
    private var nextId = 1

    private val askPost =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) send(pendingChannel)
            else Snackbar.make(binding.root, "Notifications are off for this app.", Snackbar.LENGTH_LONG)
                .setAction("Settings") { openNotificationSettings() }
                .show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        createChannels() // safe to call every time
        binding.btnDefault.setOnClickListener { notifyOn(CH_UPDATES) }
        binding.btnUrgent.setOnClickListener { notifyOn(CH_URGENT) }
    }

    // Part 1: channels, created once, with a name, description and importance
    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_UPDATES, "Course updates", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Lab and class announcements" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_URGENT, "Urgent alerts", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Exam and deadline changes" }
        )
    }

    // Part 2: the Android 13 permission
    private fun notifyOn(channelId: String) {
        pendingChannel = channelId
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) askPost.launch(Manifest.permission.POST_NOTIFICATIONS)
        else send(channelId)
    }

    // Part 3: builder + PendingIntent
    @SuppressLint("MissingPermission")
    private fun send(channelId: String) {
        val open = Intent(this, NotificationTargetActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(NotificationTargetActivity.EXTRA_MSG, "Opened from channel: $channelId")
        }
        val pending = PendingIntent.getActivity(
            this, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_chat) // replace with your own icon later
            .setContentTitle("CampusConnect")
            .setContentText("Lab 5 is open. Tap to continue.")
            .setContentIntent(pending) // what happens on tap
            .setAutoCancel(true) // dismiss after tap
            .build()
        NotificationManagerCompat.from(this).notify(nextId++, notification)
    }

    private fun openNotificationSettings() {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        )
    }
}
