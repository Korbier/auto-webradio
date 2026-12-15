package fr.korbier.autowebradio

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContentView(
            TextView(this).apply {
                text = "AutoWebradio\n\nOuvre Android Auto et choisis cette appli dans les médias."
                textSize = 18f
                setPadding(48, 96, 48, 48)
            }
        )
    }
}
