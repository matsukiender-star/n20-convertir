package n20convertir

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import java.io.File
import java.security.MessageDigest
import java.text.Normalizer

/** Contrato JSON v1. Los parsers de las etapas siguientes escriben contra esto. */
object Contrato {
    const val VERSION_ESQUEMA = "1.0.0"
    const val VERSION_ADAPTADOR = "1"

    fun huella(archivo: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        archivo.inputStream().use { entrada ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val leidos = entrada.read(buffer)
                if (leidos < 0) break
                digest.update(buffer, 0, leidos)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Identidad estable para reimportar sin duplicar: autor, tipo y nombre. */
    fun idEstable(autor: String, tipo: String, nombre: String): String {
        val normalizado = Normalizer.normalize(nombre.lowercase().trim(), Normalizer.Form.NFC)
        val clave = "${autor.lowercase().trim()}|$tipo|$normalizado"
        val digest = MessageDigest.getInstance("SHA-256").digest(clave.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }
}

@Serializable
data class Origen(
    val adaptador: String,
    val version_adaptador: String = Contrato.VERSION_ADAPTADOR,
    val nombre_archivo: String,
    val hash_sha256: String,
)

@Serializable
data class Fragmento(
    val texto: String,
    val linea: Int,
    val motivo: String,
)

@Serializable
data class Datos(
    val extras: Map<String, JsonElement> = emptyMap(),
    val sin_clasificar: List<Fragmento>,
)

@Serializable
data class Sobre(
    val schema_version: String = Contrato.VERSION_ESQUEMA,
    val id: String,
    val private: Boolean = true,
    val redistribuible: Boolean = false,
    val fuente: String = "Nivel20",
    val licencia: String = "user-content",
    val autor: String,
    val tipo: String,
    val sistema: String = "generico",
    val convertido: String,
    val origen: Origen,
    val datos: Datos,
) {
    init {
        require(schema_version.isNotBlank()) { "La versión de esquema no puede ir vacía." }
        require(id.isNotBlank()) { "La identidad no puede ir vacía." }
        require(private) { "Lo importado siempre es privado." }
        require(!redistribuible) { "Lo importado nunca es redistribuible." }
        require(fuente.isNotBlank()) { "La fuente no puede ir vacía." }
        require(licencia in setOf("user-content", "proprietary")) { "Licencia no válida: $licencia" }
        require(autor.isNotBlank()) { "El autor no puede ir vacío." }
        require(sistema.matches(Regex("[a-z0-9][a-z0-9-]*"))) { "Sistema no válido: $sistema" }
    }
}
