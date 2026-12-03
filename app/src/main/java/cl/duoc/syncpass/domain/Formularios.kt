package cl.duoc.syncpass.domain

/**
 * Datos que viajan entre los formularios y el repositorio.
 *
 * Los numeros se reciben como texto porque es lo que escribe el usuario:
 * la validacion y la conversion viven en un solo lugar, no en la pantalla.
 */

data class DatosProyecto(
    val titulo: String = "",
    val descripcion: String = "",
    val areaTematica: String = "",
    val unidadVecinal: String = "",
    val fechaInicio: Long = 0L,
    val fechaTermino: Long = 0L,
    val estado: String = ESTADO_PLANIFICADO
) {
    companion object {
        const val ESTADO_PLANIFICADO = "Planificado"
        const val ESTADO_EN_EJECUCION = "En ejecucion"
        const val ESTADO_CERRADO = "Cerrado"
        val ESTADOS = listOf(ESTADO_PLANIFICADO, ESTADO_EN_EJECUCION, ESTADO_CERRADO)
    }
}

data class DatosEvento(
    val proyectoId: Long = 0L,
    val nombre: String = "",
    val fechaHora: Long = 0L,
    val cuposMax: String = "30",
    val recinto: String = "",
    val latitud: String = "",
    val longitud: String = "",
    val radioMetros: String = "150"
)

object ValidadorProyecto {

    fun validar(datos: DatosProyecto): List<String> {
        val errores = mutableListOf<String>()

        val titulo = datos.titulo.trim()
        if (titulo.length !in 5..80) {
            errores += "El titulo debe tener entre 5 y 80 caracteres."
        }
        val descripcion = datos.descripcion.trim()
        if (descripcion.length !in 10..300) {
            errores += "La descripcion debe tener entre 10 y 300 caracteres."
        }
        if (datos.areaTematica.isBlank()) {
            errores += "Indica el area tematica (por ejemplo, Tecnologia o Salud)."
        }
        if (datos.unidadVecinal.isBlank()) {
            errores += "Indica la unidad vecinal responsable."
        }
        if (datos.fechaInicio <= 0L) {
            errores += "Selecciona la fecha de inicio."
        }
        if (datos.fechaTermino <= datos.fechaInicio) {
            errores += "La fecha de termino debe ser posterior a la de inicio."
        }
        if (datos.estado !in DatosProyecto.ESTADOS) {
            errores += "El estado debe ser Planificado, En ejecucion o Cerrado."
        }
        return errores
    }
}

object ValidadorEvento {

    fun validar(datos: DatosEvento, ahora: Long = System.currentTimeMillis()): List<String> {
        val errores = mutableListOf<String>()

        if (datos.proyectoId <= 0L) {
            errores += "Selecciona el proyecto del taller."
        }
        val nombre = datos.nombre.trim()
        if (nombre.length !in 5..80) {
            errores += "El nombre del taller debe tener entre 5 y 80 caracteres."
        }
        if (datos.fechaHora <= ahora) {
            errores += "La fecha y hora del taller debe ser futura."
        }
        val cupos = datos.cuposMax.trim().toIntOrNull()
        if (cupos == null || cupos !in 1..500) {
            errores += "Los cupos deben ser un numero entre 1 y 500."
        }
        if (datos.recinto.isBlank()) {
            errores += "Indica el recinto o direccion del taller."
        }
        val radio = datos.radioMetros.trim().toIntOrNull()
        if (radio == null || radio !in 50..1000) {
            errores += "El radio de validacion debe estar entre 50 y 1000 metros."
        }

        val latTexto = datos.latitud.trim()
        val lonTexto = datos.longitud.trim()
        if (latTexto.isEmpty() != lonTexto.isEmpty()) {
            errores += "Latitud y longitud deben completarse juntas o dejarse ambas vacias."
        } else if (latTexto.isNotEmpty()) {
            val lat = latTexto.toDoubleOrNull()
            val lon = lonTexto.toDoubleOrNull()
            if (lat == null || lat !in -90.0..90.0) {
                errores += "La latitud debe ser un numero entre -90 y 90."
            }
            if (lon == null || lon !in -180.0..180.0) {
                errores += "La longitud debe ser un numero entre -180 y 180."
            }
        }
        return errores
    }
}
