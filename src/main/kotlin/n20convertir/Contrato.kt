package n20convertir

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import java.io.File
import java.security.MessageDigest
import java.text.Normalizer
import java.time.Instant

/** Contrato JSON v1. Los parsers de las etapas siguientes escriben contra esto. */
object Contrato {
    const val VERSION_ESQUEMA = "1.0.0"
    const val VERSION_ADAPTADOR = "1"
    val TIPOS = setOf("ficha", "campania", "criatura")

    // Rellenos que no son categoría Cf pero tampoco se ven.
    private val rellenos = setOf(0x3164, 0x115F, 0x1160, 0xFFA0, 0x2800, 0x180E)

    /**
     * Autor limpio o null si no hay autor de verdad: fuera invisibles de
     * categoría Cf y rellenos, y tiene que quedar una letra o un número.
     */
    fun limpiarAutor(autor: String?): String? {
        if (autor == null) return null
        val limpio = buildString {
            autor.codePoints().forEach { cp ->
                if (Character.getType(cp) != Character.FORMAT.toInt() && cp !in rellenos) {
                    appendCodePoint(cp)
                }
            }
        }.let { Normalizer.normalize(it, Normalizer.Form.NFC) }.trim()
        val tieneLetraONumero = limpio.codePoints().anyMatch { Character.isLetterOrDigit(it) }
        return limpio.takeIf { tieneLetraONumero }
    }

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

    /**
     * Identidad estable para reimportar sin duplicar: autor, tipo y huella
     * del archivo. Renombrar el archivo no cambia la identidad y dos
     * archivos distintos con el mismo nombre no se pisan.
     */
    fun idEstable(autor: String, tipo: String, huella: String): String {
        val autorNormalizado = Normalizer.normalize(autor.lowercase().trim(), Normalizer.Form.NFC)
        val clave = "$autorNormalizado|$tipo|$huella"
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
) {
    init {
        require(adaptador.isNotBlank()) { "El adaptador no puede ir vacío." }
        require(version_adaptador.isNotBlank()) { "La versión de adaptador no puede ir vacía." }
        require(nombre_archivo.isNotBlank()) { "El nombre de archivo no puede ir vacío." }
        require(hash_sha256.matches(Regex("[0-9a-f]{64}"))) { "La huella no es un SHA-256: $hash_sha256" }
    }
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class Fragmento(
    val texto: String,
    val linea: Int,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val pagina: Int? = null,
    val motivo: String,
) {
    init {
        require(linea >= 1) { "La línea empieza en 1." }
        require(pagina == null || pagina >= 1) { "La página empieza en 1." }
        require(motivo.isNotBlank()) { "El motivo no puede ir vacío." }
    }
}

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
        require(schema_version == Contrato.VERSION_ESQUEMA) {
            "Versión de esquema no válida: $schema_version"
        }
        require(id.matches(Regex("[0-9a-f]{16}"))) { "Identidad no válida: $id" }
        require(private) { "Lo importado siempre es privado." }
        require(!redistribuible) { "Lo importado nunca es redistribuible." }
        require(fuente.isNotBlank()) { "La fuente no puede ir vacía." }
        require(licencia in setOf("user-content", "proprietary")) { "Licencia no válida: $licencia" }
        require(Contrato.limpiarAutor(autor) != null) { "El autor no puede ir vacío ni invisible." }
        require(tipo in Contrato.TIPOS) { "Tipo no válido: $tipo" }
        require(sistema.matches(Regex("[a-z0-9][a-z0-9-]*"))) { "Sistema no válido: $sistema" }
        require(runCatching { Instant.parse(convertido) }.isSuccess) {
            "Fecha de conversión no válida: $convertido"
        }
    }
}
