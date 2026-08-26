package com.marcellino.safekid

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ModelManager {

    lateinit var randomForest: RandomForest
        private set

    private var trained = false

    private var initialized = false

    var activeModelId: String? = null
        private set

    var lastDatasetName: String = "Belum dilatih"
        private set

    var lastTrainTime: String = "-"
        private set

    var lastMacroF1: Float = 0f

    var lastAccuracy: Float = 0f

    /**
     * Memuat model permanen dari penyimpanan internal.
     */
    @Synchronized
    fun initialize(
        context: Context
    ): Boolean {


        if (initialized) {

            return trained

        }

        initialized = true

        val persistedModel =
            ModelStorage.load(
                context.applicationContext
            )

        if (persistedModel == null) {


            randomForest =
                RandomForest()


            trained = false

            activeModelId = null


            return false

        }

        return installInMemory(
            persistedModel
        ).isSuccess

    }

    private fun ensureInitialized() {


        if (!::randomForest.isInitialized) {


            randomForest =
                RandomForest()

        }

    }

    /**
     * Training Random Forest
     */
    @Synchronized
    fun train(
        data: List<DataLatih>,
        datasetName: String
    ) {


        require(
            data.isNotEmpty()
        ) {

            "Data pelatihan tidak boleh kosong"

        }

        ensureInitialized()

        randomForest.train(
            data
        )

        trained = true

        activeModelId = null

        lastDatasetName =
            datasetName

        lastTrainTime =
            SimpleDateFormat(
                "dd MMM yyyy, HH:mm",
                Locale.getDefault()
            ).format(
                Date()
            )

    }

    /**
     * Membuat objek model yang siap disimpan.
     */
    @Synchronized
    fun createPersistedModel(
        modelId: String? = activeModelId
    ): PersistedModel {


        check(
            trained &&
                    ::randomForest.isInitialized
        ) {

            "Model belum dilatih"

        }

        return PersistedModel(


            modelId = modelId,


            datasetName = lastDatasetName,


            trainTime = lastTrainTime,


            accuracy = lastAccuracy,


            macroF1 = lastMacroF1,


            forest = randomForest.toSnapshot()

        )

    }

    /**
     * Menyimpan model ke penyimpanan lokal.
     */
    @Synchronized
    fun persist(
        context: Context,
        modelId: String? = activeModelId
    ): Result<Unit> {


        return runCatching {


            val persistedModel =
                createPersistedModel(
                    modelId
                )



            ModelStorage.save(
                context.applicationContext,
                persistedModel
            )



            activeModelId =
                persistedModel.modelId
                    ?.takeIf {
                        it.isNotBlank()
                    }

        }

    }

    /**
     * Memasang model dari Firestore.
     */
    @Synchronized
    fun installPersistedModel(
        context: Context,
        persistedModel: PersistedModel
    ): Result<Unit> {


        return runCatching {


            val restoredForest =
                RandomForest.fromSnapshot(
                    persistedModel.forest
                )



            ModelStorage.save(
                context.applicationContext,
                persistedModel
            )



            randomForest =
                restoredForest



            activeModelId =
                persistedModel.modelId
                    ?.takeIf {
                        it.isNotBlank()
                    }



            lastDatasetName =
                persistedModel.datasetName



            lastTrainTime =
                persistedModel.trainTime



            lastAccuracy =
                persistedModel.accuracy



            lastMacroF1 =
                persistedModel.macroF1



            trained = true

            initialized = true

        }

    }


    private fun installInMemory(
        persistedModel: PersistedModel
    ): Result<Unit> {


        return runCatching {


            randomForest =
                RandomForest.fromSnapshot(
                    persistedModel.forest
                )



            activeModelId =
                persistedModel.modelId
                    ?.takeIf {
                        it.isNotBlank()
                    }

            lastDatasetName =
                persistedModel.datasetName

            lastTrainTime =
                persistedModel.trainTime

            lastAccuracy =
                persistedModel.accuracy

            lastMacroF1 =
                persistedModel.macroF1


            trained = true

            initialized = true


        }.onFailure {


            randomForest =
                RandomForest()

            activeModelId = null


            trained = false

        }

    }
    @Synchronized
    fun deletePersistedModel(
        context: Context
    ): Boolean {


        trained = false

        activeModelId = null


        lastDatasetName =
            "Belum dilatih"


        lastTrainTime =
            "-"

        lastAccuracy = 0f

        lastMacroF1 = 0f

        randomForest =
            RandomForest()


        initialized = true

        return ModelStorage.delete(
            context.applicationContext
        )

    }

    fun predict(
        data: DataLatih
    ): Int {


        if (
            !trained ||
            !::randomForest.isInitialized
        ) {

            return -1

        }

        return randomForest.predict(
            data
        )

    }

    fun predictWithConfidence(
        data: DataLatih
    ): RandomForest.PredictionResult {


        if (
            !trained ||
            !::randomForest.isInitialized
        ) {


            return RandomForest.PredictionResult(
                -1,
                0f
            )

        }

        return randomForest.predictWithConfidence(
            data
        )

    }

    fun isTrained(): Boolean {


        return trained

    }

}