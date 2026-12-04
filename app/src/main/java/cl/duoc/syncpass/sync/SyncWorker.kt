package cl.duoc.syncpass.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cl.duoc.syncpass.data.repository.ResultadoSincronizacion
import cl.duoc.syncpass.data.repository.SincronizacionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Sincronizacion en segundo plano: se dispara cuando el dispositivo recupera red.
 * Si falla, WorkManager reintenta con backoff; los datos siguen intactos en Room.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val sincronizacion: SincronizacionRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = when (sincronizacion.sincronizar()) {
        is ResultadoSincronizacion.Error -> Result.retry()
        else -> Result.success()
    }

    companion object {

        private const val NOMBRE_TRABAJO = "syncpass_sincronizacion"

        /** Encola la subida de la cola offline cuando haya conexion. */
        fun programar(context: Context) {
            val solicitud = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(NOMBRE_TRABAJO, ExistingWorkPolicy.APPEND_OR_REPLACE, solicitud)
        }
    }
}
