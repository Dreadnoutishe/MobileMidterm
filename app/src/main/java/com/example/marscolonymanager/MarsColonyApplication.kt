package com.example.marscolonymanager

import android.app.Application
import com.example.marscolonymanager.background.ArchiveNotifications
import com.example.marscolonymanager.background.ArchiveRefreshScheduler
import com.example.marscolonymanager.data.AccountRepository
import com.example.marscolonymanager.data.AccountSessionStore
import com.example.marscolonymanager.data.ColonyDatabase
import com.example.marscolonymanager.data.MarsArchiveRepository
import com.example.marscolonymanager.data.NotebookRepository
import com.example.marscolonymanager.data.remote.AccountApi
import com.example.marscolonymanager.data.remote.NasaImageApi

class MarsColonyApplication : Application() {
    internal val database by lazy { ColonyDatabase.getInstance(this) }
    internal val account by lazy {
        AccountRepository(
            BuildConfig.ACCOUNT_API_URL.takeIf { it.isNotBlank() }?.let { AccountApi.create(it) },
            AccountSessionStore(this, BuildConfig.ACCOUNT_API_URL)
        )
    }
    internal val archive by lazy { MarsArchiveRepository(database, NasaImageApi.create()) }
    internal val archiveScheduler by lazy { ArchiveRefreshScheduler(this) }
    internal val notebook by lazy { NotebookRepository(database, account) }

    override fun onCreate() {
        super.onCreate()
        ArchiveNotifications.createChannel(this)
    }
}
