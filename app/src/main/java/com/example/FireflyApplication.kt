package com.example

import android.app.Application
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.AppPreferences
import com.example.data.local.FireflyDatabase
import com.example.data.repository.FireflyRepository

class FireflyApplication : Application() {
    val appPreferences: AppPreferences by lazy { AppPreferences(this) }
    val database: FireflyDatabase by lazy { FireflyDatabase.getInstance(this) }
    val cloudSync: CloudSyncRepository by lazy { CloudSyncRepository(this, database) }
    val repository: FireflyRepository by lazy { FireflyRepository(this, database, cloudSync) }
}
