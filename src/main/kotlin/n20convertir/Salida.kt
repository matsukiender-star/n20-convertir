package n20convertir

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

@Serializable
data class Datos(
    val sin_clasificar: List<String>,
)

@Serializable
data class Sobre(
    val private: Boolean = true,
    val redistribuible: Boolean = false,
    val fuente: String = "Nivel20",
    val licencia: String = "user-content",
    val autor: String,
    val tipo: String,
    val convertido: String,
    val datos: Datos,
) {
    init {
        require(private) { "Lo importado siempre es privado." }
        require(!redistribuible) { "Lo importado nunca es redistribuible." }
        require(fuente.isNotBlank()) { "La fuente no puede ir vacía." }
        require(licencia in setOf("user-content", "proprietary")) { "Licencia no válida: $licencia" }
        require(autor.isNotBlank()) { "El autor no puede ir vacío." }
    }
}

object Salida {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    val carpetas = mapOf(
        "ficha" to "fichas",
        "campania" to "campanias",
        "criatura" to "criaturas",
    )

    fun nombreBase(archivo: File): String {
        val limpio = archivo.nameWithoutExtension
            .lowercase()
            .replace(Regex("[^a-z0-9áéíóúñü]+"), "-")
            .trim('-')
        return limpio.ifEmpty { "convertido" }
    }

    fun destino(archivo: File, tipo: String, salida: File): File =
        File(File(salida, carpetas.getValue(tipo)), nombreBase(archivo) + ".json")

    fun escribir(destino: File, autor: String, tipo: String, lineas: List<String>, ahora: Instant) {
        val sobre = Sobre(
            autor = autor,
            tipo = tipo,
            convertido = ahora.toString(),
            datos = Datos(sin_clasificar = lineas),
        )
        destino.parentFile.mkdirs()
        destino.writeText(json.encodeToString(sobre) + "\n", Charsets.UTF_8)
    }
}
