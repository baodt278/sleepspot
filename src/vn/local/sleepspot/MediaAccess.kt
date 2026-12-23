package vn.local.sleepspot

import android.service.notification.NotificationListenerService

/** Empty on purpose: holding notification access is what lets us control Spotify's media session. */
class MediaAccess : NotificationListenerService()
