package com.anthwil.sift

import android.app.Application
import com.anthwil.sift.billing.BillingManager
import com.anthwil.sift.data.Store
import com.anthwil.sift.work.MonitorWorker
import com.anthwil.sift.work.Notifications
import java.io.File

class SiftApp : Application() {
    lateinit var store: Store
        private set
    lateinit var billing: BillingManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        store = Store(File(filesDir, "state.json"))
        billing = BillingManager(this, store)
        billing.connect()
        Notifications.createChannel(this)
        MonitorWorker.schedule(this)
    }

    companion object {
        lateinit var instance: SiftApp
            private set
    }
}
