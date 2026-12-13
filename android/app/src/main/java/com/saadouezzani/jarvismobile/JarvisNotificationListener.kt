package com.saadouezzani.jarvismobile

import android.service.notification.NotificationListenerService

class JarvisNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        current = this
    }

    override fun onDestroy() {
        if (current === this) current = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var current: JarvisNotificationListener? = null
            private set
    }
}
