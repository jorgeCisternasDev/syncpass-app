package cl.duoc.syncpass.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RolEntity::class,
        UsuarioEntity::class,
        UsuarioRolCrossRef::class,
        ProyectoEntity::class,
        EventoEntity::class,
        AsistenciaEntity::class,
        EncuestaEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class SyncPassDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao

    abstract fun catalogoDao(): CatalogoDao

    abstract fun registroDao(): RegistroDao

    companion object {

        /**
         * v1 -> v2: el flujo de negocio separa la inscripcion previa de la acreditacion
         * en puerta. Las filas existentes eran acreditaciones, asi que nacen PRESENTE.
         */
        val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE asistencias ADD COLUMN estado TEXT NOT NULL DEFAULT 'PRESENTE'"
                )
            }
        }
    }
}
