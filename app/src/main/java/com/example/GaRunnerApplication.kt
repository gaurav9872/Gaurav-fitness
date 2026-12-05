package com.example

import android.app.Application
import com.example.data.local.GaRunnerDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.FitnessCoachRepository
import com.example.data.repository.NutritionRepository
import com.example.data.repository.RunRepository
import com.example.media.ExerciseVideoRepository
import org.osmdroid.config.Configuration
import java.io.File

class GaRunnerApplication : Application() {

    lateinit var database: GaRunnerDatabase
        private set
    lateinit var runRepository: RunRepository
        private set
    lateinit var nutritionRepository: NutritionRepository
        private set
    lateinit var fitnessCoachRepository: FitnessCoachRepository
        private set
    lateinit var userPreferencesRepository: UserPreferencesRepository
        private set
    lateinit var exerciseVideoRepository: ExerciseVideoRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = GaRunnerDatabase.getInstance(this)
        runRepository = RunRepository(database.runSessionDao(), database.wellnessDao())
        nutritionRepository = NutritionRepository(database.nutritionDao())
        fitnessCoachRepository = FitnessCoachRepository(database.coachDao())
        userPreferencesRepository = UserPreferencesRepository(this)
        exerciseVideoRepository = ExerciseVideoRepository(this)

        // Configure OpenStreetMap tile cache inside private app cacheDir (zero storage permissions, offline-friendly)
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = packageName
        val basePath = File(cacheDir, "osmdroid").apply { mkdirs() }
        val tileCache = File(basePath, "tiles").apply { mkdirs() }
        osmConfig.osmdroidBasePath = basePath
        osmConfig.osmdroidTileCache = tileCache
    }
}
