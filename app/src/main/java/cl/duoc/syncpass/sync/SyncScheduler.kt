package cl.duoc.syncpass.sync

import android.content.Context

/**
 * Punto unico para encolar la sincronizacion de la cola offline.
 * Se inyecta para poder reemplazarlo por un doble en las pruebas.
 */
interface SyncScheduler {
    fun programar()
}

class WorkManagerSyncScheduler(private val context: Context) : SyncScheduler {
    override fun programar() = SyncWorker.programar(context)
}
