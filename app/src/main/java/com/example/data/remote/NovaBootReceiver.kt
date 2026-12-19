package com.example.data.remote

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.NovaPreferences
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NovaBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context?, intent: Intent?) {
    if (context == null || intent == null) return
    val action = intent.action ?: return
    if (
      action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_MY_PACKAGE_REPLACED ||
      action == "android.intent.action.QUICKBOOT_POWERON"
    ) {
      NovaBackgroundSyncWorker.schedulePeriodic(context)
      NovaBackgroundSyncWorker.enqueueImmediate(context)
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          val appCtx = context.applicationContext
          val fbUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull().orEmpty()
          val localUid = runCatching { NovaPreferences(appCtx).activeLocalUidFlow.first() }.getOrNull().orEmpty()
          if (fbUid.isNotBlank()) {
            ScheduledMessageWorker.rescheduleAllPending(appCtx, fbUid)
          }
          if (localUid.isNotBlank() && localUid != fbUid) {
            ScheduledMessageWorker.rescheduleAllPending(appCtx, localUid)
          }
        } finally {
          pendingResult.finish()
        }
      }
    }
  }
}
