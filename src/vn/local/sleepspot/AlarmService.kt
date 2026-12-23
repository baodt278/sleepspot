package vn.local.sleepspot

import vn.local.sleepspot.alarm.RingService

/** Started by Android when the alarm is due. Everything is in RingService; pending alarms point to this name. */
class AlarmService : RingService()
