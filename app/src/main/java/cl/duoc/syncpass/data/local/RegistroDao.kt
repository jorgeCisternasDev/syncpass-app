package cl.duoc.syncpass.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RegistroDao {

    @Query("SELECT * FROM asistencias WHERE eventoId = :eventoId AND usuarioId = :usuarioId")
    suspend fun asistencia(eventoId: Long, usuarioId: Long): AsistenciaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarAsistencia(asistencia: AsistenciaEntity)

    @Query(
        """
        SELECT u.usuarioId AS usuarioId,
               u.nombre AS nombre,
               u.identificadorSintetico AS identificadorSintetico,
               u.tipoParticipante AS tipoParticipante,
               a.timestamp AS timestamp,
               a.validado AS validado,
               a.sincronizado AS sincronizado,
               a.estado AS estado
        FROM asistencias a
        INNER JOIN usuarios u ON u.usuarioId = a.usuarioId
        WHERE a.eventoId = :eventoId
        ORDER BY a.timestamp ASC
        """
    )
    fun asistenciasDeEvento(eventoId: Long): Flow<List<AsistenciaConNombre>>

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM asistencias
                 WHERE eventoId = :eventoId AND estado = 'PRESENTE') AS acreditados,
               (SELECT COUNT(*) FROM asistencias WHERE eventoId = :eventoId) AS inscritos,
               (SELECT COUNT(*) FROM asistencias WHERE eventoId = :eventoId AND sincronizado = 1) AS sincronizados,
               (SELECT COUNT(*) FROM asistencias WHERE eventoId = :eventoId AND sincronizado = 0) AS pendientes,
               (SELECT COUNT(*) FROM encuestas WHERE eventoId = :eventoId) AS respuestas,
               (SELECT AVG(satisfaccion) FROM encuestas WHERE eventoId = :eventoId) AS promedioSatisfaccion
        """
    )
    fun metricas(eventoId: Long): Flow<MetricasEvento>

    @Query("SELECT * FROM encuestas WHERE eventoId = :eventoId AND usuarioId = :usuarioId")
    suspend fun encuesta(eventoId: Long, usuarioId: Long): EncuestaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarEncuesta(encuesta: EncuestaEntity): Long

    @Query(
        """
        SELECT en.encuestaId AS encuestaId,
               en.usuarioId AS usuarioId,
               u.nombre AS nombre,
               en.satisfaccion AS satisfaccion,
               en.utilidad AS utilidad,
               en.comentario AS comentario,
               en.fecha AS fecha,
               en.sincronizada AS sincronizada
        FROM encuestas en
        INNER JOIN usuarios u ON u.usuarioId = en.usuarioId
        WHERE en.eventoId = :eventoId
        ORDER BY en.fecha DESC
        """
    )
    fun encuestasDeEvento(eventoId: Long): Flow<List<EncuestaConNombre>>

    /** Cupo: cuenta inscritos y presentes, porque ambos ocupan una vacante. */
    @Query("SELECT COUNT(*) FROM asistencias WHERE eventoId = :eventoId")
    suspend fun contarRegistrados(eventoId: Long): Int

    @Query("SELECT * FROM asistencias WHERE sincronizado = 0")
    suspend fun asistenciasPendientes(): List<AsistenciaEntity>

    @Query("SELECT * FROM encuestas WHERE sincronizada = 0")
    suspend fun encuestasPendientes(): List<EncuestaEntity>

    @Query("UPDATE asistencias SET sincronizado = 1 WHERE eventoId = :eventoId AND usuarioId = :usuarioId")
    suspend fun marcarAsistenciaSincronizada(eventoId: Long, usuarioId: Long)

    @Query("UPDATE encuestas SET sincronizada = 1 WHERE encuestaId = :encuestaId")
    suspend fun marcarEncuestaSincronizada(encuestaId: Long)

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM asistencias WHERE sincronizado = 0) AS asistenciasPendientes,
               (SELECT COUNT(*) FROM encuestas WHERE sincronizada = 0) AS encuestasPendientes
        """
    )
    fun colaOffline(): Flow<EstadoCola>
}
