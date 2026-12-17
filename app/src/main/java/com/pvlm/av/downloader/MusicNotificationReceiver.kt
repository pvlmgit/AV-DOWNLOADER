package com.pvlm.av.downloader

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pvlm.av.downloader.util.PvlmAudioController

class MusicNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PLAY_PAUSE -> PvlmAudioController.togglePlay(context)
            ACTION_PREV -> PvlmAudioController.playPrev(context)
            ACTION_NEXT -> PvlmAudioController.playNext(context)
            ACTION_CLOSE -> PvlmAudioController.stopAndClose(context)
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.pvlm.av.downloader.MUSIC_PLAY_PAUSE"
        const val ACTION_PREV = "com.pvlm.av.downloader.MUSIC_PREV"
        const val ACTION_NEXT = "com.pvlm.av.downloader.MUSIC_NEXT"
        const val ACTION_CLOSE = "com.pvlm.av.downloader.MUSIC_CLOSE"
    }
}
