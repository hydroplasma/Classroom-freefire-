package com.example

import android.app.Application
import com.example.data.local.ClassRoyaleDatabase
import com.example.data.repository.ClassRoyaleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class ClassRoyaleApplication : Application() {

    // No need for DI frameworks - manual dependency injection is clean and robust
    val databaseJob = SupervisorJob()
    val applicationScope = CoroutineScope(databaseJob)

    val database by lazy { ClassRoyaleDatabase.getDatabase(this, applicationScope) }
    val repository by lazy { ClassRoyaleRepository(database.classRoyaleDao()) }
}
