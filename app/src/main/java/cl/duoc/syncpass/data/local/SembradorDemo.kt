package cl.duoc.syncpass.data.local

import androidx.room.withTransaction

/**
 * Datos de demostracion 100% ficticios (restriccion del caso CITT: prohibido usar
 * datos personales reales). Los correos son de dominio academico y los
 * identificadores son sinteticos.
 *
 * Accesos demo:
 *   coordinador@syncpass.demo / demo1234  -> Coordinador
 *   monitor@syncpass.demo     / demo1234  -> Monitor
 *   vecino@syncpass.demo      / demo1234  -> Asistente
 */
object SembradorDemo {

    const val CLAVE_DEMO = "demo1234"

    suspend fun sembrarSiCorresponde(db: SyncPassDatabase) {
        if (db.usuarioDao().total() > 0) return
        db.withTransaction {
            sembrar(db.usuarioDao(), db.catalogoDao(), db.registroDao())
        }
    }

    private suspend fun sembrar(
        usuarios: UsuarioDao,
        catalogo: CatalogoDao,
        registros: RegistroDao
    ) {
        usuarios.insertarRol(RolEntity(rolId = 1, nombreRol = ROL_COORDINADOR))
        usuarios.insertarRol(RolEntity(rolId = 2, nombreRol = ROL_MONITOR))
        usuarios.insertarRol(RolEntity(rolId = 3, nombreRol = ROL_ASISTENTE))

        usuarios.insertar(
            UsuarioEntity(
                usuarioId = 1,
                nombre = "Camila Rojas (ficticio)",
                email = "coordinador@syncpass.demo",
                claveDemo = CLAVE_DEMO,
                tipoParticipante = "Docente",
                identificadorSintetico = "SP-0001"
            )
        )
        usuarios.asignarRol(UsuarioRolCrossRef(usuarioId = 1, rolId = 1))

        usuarios.insertar(
            UsuarioEntity(
                usuarioId = 2,
                nombre = "Matias Fuentes (ficticio)",
                email = "monitor@syncpass.demo",
                claveDemo = CLAVE_DEMO,
                tipoParticipante = "Estudiante",
                identificadorSintetico = "SP-0002"
            )
        )
        usuarios.asignarRol(UsuarioRolCrossRef(usuarioId = 2, rolId = 2))
        usuarios.asignarRol(UsuarioRolCrossRef(usuarioId = 2, rolId = 3))

        usuarios.insertar(
            UsuarioEntity(
                usuarioId = 3,
                nombre = "Vecina Demo (ficticio)",
                email = "vecino@syncpass.demo",
                claveDemo = CLAVE_DEMO,
                tipoParticipante = "Vecino",
                identificadorSintetico = "SP-0003"
            )
        )
        usuarios.asignarRol(UsuarioRolCrossRef(usuarioId = 3, rolId = 3))

        usuarios.insertar(
            UsuarioEntity(
                usuarioId = 4,
                nombre = "Participante Cuatro (ficticio)",
                email = "participante4@syncpass.demo",
                claveDemo = CLAVE_DEMO,
                tipoParticipante = "Vecino",
                identificadorSintetico = "SP-0004"
            )
        )
        usuarios.asignarRol(UsuarioRolCrossRef(usuarioId = 4, rolId = 3))

        val dia = 86_400_000L
        val base = 1_767_240_000_000L // 2026-01-01 aprox., solo referencia interna

        catalogo.insertarProyecto(
            ProyectoEntity(
                proyectoId = 1,
                titulo = "Alfabetizacion digital para vecinos",
                descripcion = "Talleres semanales de uso basico de smartphone y tramites en linea.",
                areaTematica = "Tecnologia",
                unidadVecinal = "UV 21 - Los Aromos",
                fechaInicio = base,
                fechaTermino = base + 120 * dia,
                estado = "En ejecucion"
            )
        )
        catalogo.insertarProyecto(
            ProyectoEntity(
                proyectoId = 2,
                titulo = "Huerto comunitario saludable",
                descripcion = "Capacitacion en cultivo urbano y alimentacion saludable.",
                areaTematica = "Salud",
                unidadVecinal = "UV 8 - Villa Esperanza",
                fechaInicio = base + 10 * dia,
                fechaTermino = base + 90 * dia,
                estado = "Planificado"
            )
        )

        catalogo.insertarEvento(
            EventoEntity(
                eventoId = 1,
                proyectoId = 1,
                nombre = "Taller 1: Primeros pasos con el celular",
                fechaHora = base + 7 * dia,
                cuposMax = 30,
                recinto = "Sede vecinal Los Aromos, pasaje 4",
                latitud = -33.5220,
                longitud = -70.5980,
                radioMetros = 150
            )
        )
        catalogo.insertarEvento(
            EventoEntity(
                eventoId = 2,
                proyectoId = 1,
                nombre = "Taller 2: Tramites en linea sin miedo",
                fechaHora = base + 14 * dia,
                cuposMax = 30,
                recinto = "Sede vecinal Los Aromos, pasaje 4",
                latitud = -33.5220,
                longitud = -70.5980,
                radioMetros = 150
            )
        )
        catalogo.insertarEvento(
            EventoEntity(
                eventoId = 3,
                proyectoId = 2,
                nombre = "Jornada de siembra",
                fechaHora = base + 21 * dia,
                cuposMax = 40,
                recinto = "Plaza Villa Esperanza",
                latitud = -33.5311,
                longitud = -70.6113,
                radioMetros = 200
            )
        )

        // Una acreditacion previa con encuesta respondida, para que el flujo se vea poblado.
        registros.guardarAsistencia(
            AsistenciaEntity(
                eventoId = 1,
                usuarioId = 3,
                timestamp = base + 7 * dia + 3_600_000L,
                validado = true,
                sincronizado = true,
                latitud = -33.5220,
                longitud = -70.5980
            )
        )
        registros.guardarEncuesta(
            EncuestaEntity(
                eventoId = 1,
                usuarioId = 3,
                satisfaccion = 5,
                utilidad = 4,
                comentario = "Muy claro, aprendi a usar la camara del telefono.",
                fecha = base + 7 * dia + 4_000_000L,
                sincronizada = true
            )
        )

        // Una inscripcion previa sin acreditar: muestra el paso intermedio del flujo.
        registros.guardarAsistencia(
            AsistenciaEntity(
                eventoId = 2,
                usuarioId = 4,
                timestamp = base + 8 * dia,
                validado = false,
                sincronizado = false,
                latitud = null,
                longitud = null,
                estado = EstadoAsistencia.INSCRITO
            )
        )
    }

    const val ROL_COORDINADOR = "Coordinador"
    const val ROL_MONITOR = "Monitor"
    const val ROL_ASISTENTE = "Asistente"
}
