package cl.duoc.syncpass.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UsuarioDao {

    @Query("SELECT * FROM usuarios WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun porEmail(email: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE usuarioId = :usuarioId")
    suspend fun porId(usuarioId: Long): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun total(): Int

    @Query("SELECT COALESCE(MAX(usuarioId), 0) FROM usuarios")
    suspend fun maxId(): Long

    @Query("SELECT COUNT(*) FROM usuarios WHERE LOWER(email) = LOWER(:email)")
    suspend fun contarPorEmail(email: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(usuario: UsuarioEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarRol(rol: RolEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun asignarRol(ref: UsuarioRolCrossRef)

    @Query(
        """
        SELECT r.nombreRol FROM roles r
        INNER JOIN usuario_rol ur ON ur.rolId = r.rolId
        WHERE ur.usuarioId = :usuarioId
        ORDER BY r.nombreRol
        """
    )
    suspend fun rolesDe(usuarioId: Long): List<String>

    @Query("SELECT * FROM usuarios WHERE activo = 1 ORDER BY nombre")
    suspend fun activos(): List<UsuarioEntity>
}
