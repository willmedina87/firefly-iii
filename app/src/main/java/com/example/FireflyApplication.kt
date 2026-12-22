package com.example

import android.app.Application
import com.example.data.local.FireflyDatabase
import com.example.data.repository.FireflyRepository

class FireflyApplication : Application() {
    val database: FireflyDatabase by lazy { FireflyDatabase.getInstance(this) }
    val repository: FireflyRepository by lazy { FireflyRepository(this, database) }
}
