package cl.duoc.syncpass.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogoDao {

    @Query(
        """
        SELECT p.proyectoId AS proyectoId,
               p.titulo AS titulo,
               p.descripcion AS descripcion,
               p.areaTematica AS areaTematica,
               p.unidadVecinal AS unidadVecinal,
               p.fechaInicio AS fechaInicio,
               p.fechaTermino AS fechaTermino,
               p.estado AS estado,
               (SELECT COUNT(*) FROM eventos e WHERE e.proyectoId = p.proyectoId) AS totalEventos
        FROM proyectos p
        ORDER BY p.fechaInicio DESC
        """
    )
    fun proyectos(): Flow<List<ProyectoResumen>>

    @Query("SELECT * FROM proyectos WHERE proyectoId = :proyectoId")
    fun proyecto(proyectoId: Long): Flow<ProyectoEntity?>

    @Query("SELECT * FROM proyectos WHERE proyectoId = :proyectoId")
    suspend fun proyectoDirecto(proyectoId: Long): ProyectoEntity?

    @Query(
        """
        SELECT e.eventoId AS eventoId,
               e.proyectoId AS proyectoId,
               e.nombre AS nombre,
               e.fechaHora AS fechaHora,
               e.recinto AS recinto,
               e.cuposMax AS cuposMax,
               (SELECT COUNT(*) FROM asistencias a
                 WHERE a.eventoId = e.eventoId AND a.estado = 'PRESENTE') AS acreditados,
               (SELECT COUNT(*) FROM asistencias a
                 WHERE a.eventoId = e.eventoId) AS inscritos
        FROM eventos e
        WHERE e.proyectoId = :proyectoId
        ORDER BY e.fechaHora ASC
        """
    )
    fun eventosDeProyecto(proyectoId: Long): Flow<List<EventoResumen>>

    @Query("SELECT * FROM eventos WHERE eventoId = :eventoId")
    fun evento(eventoId: Long): Flow<EventoEntity?>

    @Query("SELECT * FROM eventos WHERE eventoId = :eventoId")
    suspend fun eventoDirecto(eventoId: Long): EventoEntity?

    @Query("SELECT * FROM eventos ORDER BY fechaHora ASC")
    suspend fun todosLosEventos(): List<EventoEntity>

    @Query(
        """
        SELECT e.eventoId AS eventoId,
               e.nombre AS nombre,
               e.fechaHora AS fechaHora,
               e.recinto AS recinto,
               p.titulo AS proyectoTitulo,
               EXISTS(SELECT 1 FROM asistencias a
                       WHERE a.eventoId = e.eventoId AND a.usuarioId = :usuarioId) AS inscrito,
               EXISTS(SELECT 1 FROM asistencias a
                       WHERE a.eventoId = e.eventoId AND a.usuarioId = :usuarioId
                         AND a.estado = 'PRESENTE') AS presente,
               EXISTS(SELECT 1 FROM encuestas en
                       WHERE en.eventoId = e.eventoId AND en.usuarioId = :usuarioId) AS encuestaRespondida
        FROM eventos e
        INNER JOIN proyectos p ON p.proyectoId = e.proyectoId
        ORDER BY e.fechaHora DESC
        """
    )
    fun eventosParaAsistente(usuarioId: Long): Flow<List<EventoParaAsistente>>

    // --- Mantenedores (crear / editar / eliminar) ---

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarProyecto(proyecto: ProyectoEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarEvento(evento: EventoEntity): Long

    @Insert
    suspend fun crearProyecto(proyecto: ProyectoEntity): Long

    @Update
    suspend fun actualizarProyecto(proyecto: ProyectoEntity)

    @Delete
    suspend fun borrarProyecto(proyecto: ProyectoEntity)

    @Insert
    suspend fun crearEvento(evento: EventoEntity): Long

    @Update
    suspend fun actualizarEvento(evento: EventoEntity)

    @Delete
    suspend fun borrarEvento(evento: EventoEntity)
}
