package ir.nexvor.screensaver

import android.service.dreams.DreamService

class NexvorDreamService : DreamService() {
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false
        setContentView(NexvorAmbientView(this))
    }
}