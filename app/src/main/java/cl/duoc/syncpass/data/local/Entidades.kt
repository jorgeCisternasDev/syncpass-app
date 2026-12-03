package cl.duoc.syncpass.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

/*
 * Modelo de datos local (Room / SQLite).
 *
 * Relaciones esenciales conservadas del caso SyncPass:
 *   usuarios N:M roles            -> usuario_rol
 *   proyectos 1:N eventos         -> eventos.proyectoId
 *   usuarios N:M eventos          -> asistencias (PK compuesta)
 *   usuarios 1:N encuestas        -> encuestas (unica por evento y usuario)
 */

@Entity(tableName = "roles", indices = [Index(value = ["nombreRol"], unique = true)])
data class RolEntity(
    @PrimaryKey(autoGenerate = true) val rolId: Long = 0L,
    val nombreRol: String
)

@Entity(tableName = "usuarios", indices = [Index(value = ["email"], unique = true)])
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val usuarioId: Long = 0L,
    val nombre: String,
    val email: String,
    /** Solo para entorno demo/academico: el backend real valida contra la API. */
    val claveDemo: String,
    /** Estudiante | Vecino | Docente (dato ficticio). */
    val tipoParticipante: String,
    /** Identificador sintetico que viaja en el QR. Nunca un RUT. */
    val identificadorSintetico: String,
    val activo: Boolean = true
)

@Entity(
    tableName = "usuario_rol",
    primaryKeys = ["usuarioId", "rolId"],
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["usuarioId"],
            childColumns = ["usuarioId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RolEntity::class,
            parentColumns = ["rolId"],
            childColumns = ["rolId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("rolId")]
)
data class UsuarioRolCrossRef(
    val usuarioId: Long,
    val rolId: Long
)

@Entity(tableName = "proyectos")
data class ProyectoEntity(
    @PrimaryKey(autoGenerate = true) val proyectoId: Long = 0L,
    val titulo: String,
    val descripcion: String,
    val areaTematica: String,
    val unidadVecinal: String,
    val fechaInicio: Long,
    val fechaTermino: Long,
    /** Planificado | En ejecucion | Cerrado */
    val estado: String
)

@Entity(
    tableName = "eventos",
    foreignKeys = [
        ForeignKey(
            entity = ProyectoEntity::class,
            parentColumns = ["proyectoId"],
            childColumns = ["proyectoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("proyectoId")]
)
data class EventoEntity(
    @PrimaryKey(autoGenerate = true) val eventoId: Long = 0L,
    val proyectoId: Long,
    val nombre: String,
    val fechaHora: Long,
    val cuposMax: Int,
    val recinto: String,
    val latitud: Double?,
    val longitud: Double?,
    val radioMetros: Int = 150
)

/** Estados del flujo de asistencia: primero se inscribe, despues se acredita en puerta. */
object EstadoAsistencia {
    const val INSCRITO = "INSCRITO"
    const val PRESENTE = "PRESENTE"
}

@Entity(
    tableName = "asistencias",
    primaryKeys = ["eventoId", "usuarioId"],
    foreignKeys = [
        ForeignKey(
            entity = EventoEntity::class,
            parentColumns = ["eventoId"],
            childColumns = ["eventoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["usuarioId"],
            childColumns = ["usuarioId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("usuarioId")]
)
data class AsistenciaEntity(
    val eventoId: Long,
    val usuarioId: Long,
    /** Marca temporal exacta de la acreditacion (epoch millis). */
    val timestamp: Long,
    /** true si la marcacion ocurrio dentro del radio del recinto o fue validada por el monitor. */
    val validado: Boolean,
    /** false = pendiente de subir al backend (cola offline). */
    val sincronizado: Boolean,
    val latitud: Double?,
    val longitud: Double?,
    /** INSCRITO = registro previo desde la app; PRESENTE = acreditado en la puerta. */
    @ColumnInfo(defaultValue = "PRESENTE")
    val estado: String = EstadoAsistencia.PRESENTE
)

@Entity(
    tableName = "encuestas",
    foreignKeys = [
        ForeignKey(
            entity = EventoEntity::class,
            parentColumns = ["eventoId"],
            childColumns = ["eventoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["usuarioId"],
            childColumns = ["usuarioId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["eventoId", "usuarioId"], unique = true), Index("usuarioId")]
)
data class EncuestaEntity(
    @PrimaryKey(autoGenerate = true) val encuestaId: Long = 0L,
    val eventoId: Long,
    val usuarioId: Long,
    /** 1 a 5 estrellas. */
    val satisfaccion: Int,
    /** 1 a 5 (utilidad percibida del taller). */
    val utilidad: Int,
    val comentario: String?,
    val fecha: Long,
    val sincronizada: Boolean
)
