package cl.duoc.syncpass

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Punto de entrada de la aplicacion.
 *
 * Se inicializa Hilt y se le entrega a WorkManager una [HiltWorkerFactory] para que el
 * [cl.duoc.syncpass.sync.SyncWorker] pueda recibir dependencias por inyeccion.
 */
@HiltAndroidApp
class SyncPassApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
