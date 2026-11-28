package com.example

import android.app.Application
import android.content.Context
import com.example.data.curriculum.AssetCurriculumDataSource
import com.example.data.curriculum.CurriculumRepository
import com.example.data.curriculum.DefaultCurriculumRepository
import com.example.data.local.DataStoreGradePreferencesRepository
import com.example.data.local.GradePreferencesRepository
import com.example.data.local.db.AppDatabase

interface AppContainer {
    val gradePreferencesRepository: GradePreferencesRepository
    val curriculumRepository: CurriculumRepository
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    override val gradePreferencesRepository: GradePreferencesRepository by lazy {
        DataStoreGradePreferencesRepository(appContext)
    }

    override val curriculumRepository: CurriculumRepository by lazy {
        DefaultCurriculumRepository(
            dataSource = AssetCurriculumDataSource(appContext),
            readingProgressDao = database.readingProgressDao(),
            offlinePackageDao = database.offlinePackageDao()
        )
    }
}

class YemenCurriculumApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
