package vn.local.sleepspot

import vn.local.sleepspot.data.Journal

/** For the app the user picked: the one report they are sending. */
class ReportProvider : OneFile("SleepSpot-report.txt", "text/plain", Journal::report)
