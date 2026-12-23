package vn.local.sleepspot.data

import android.content.Context

/** One of Android's managers: `context.service<AlarmManager>()`. */
inline fun <reified T : Any> Context.service(): T = getSystemService(T::class.java)
