package my.edu.umt.campusconnect.partA

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import my.edu.umt.campusconnect.databinding.ActivityShareReceiverBinding

class ShareReceiverActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShareReceiverBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShareReceiverBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.take(500) // cap the length
        binding.tvShared.text =
            if (intent.action == Intent.ACTION_SEND && !text.isNullOrBlank()) text
            else "Nothing valid to show"

        binding.btnDone.setOnClickListener { finish() }
    }
}
