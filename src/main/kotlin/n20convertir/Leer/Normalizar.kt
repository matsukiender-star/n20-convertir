package n20convertir.Leer

import java.io.File
import java.text.Normalizer

/** Una línea leída con su número real: en texto, el del archivo; en PDF, el renglón dentro de su página. */
data class LineaLeida(val texto: String, val linea: Int, val pagina: Int? = null)

/** Límite de tamaño, el mismo para la CLI y para quien use el núcleo como librería. */
object Limite {
    const val BYTES_MAXIMOS: Long = 50L * 1024 * 1024

    fun verificar(archivo: File) {
        if (archivo.length() > BYTES_MAXIMOS) {
            throw LecturaException(
                "${archivo.name} pesa más de 50 MB. Guarda solo las páginas que necesitas.",
            )
        }
    }
}

/** Limpieza previa a cualquier parser: Unicode, ligaduras e invisibles. */
object Normalizar {
    private val ligaduras = mapOf(
        "ﬀ" to "ff", "ﬁ" to "fi", "ﬂ" to "fl", "ﬃ" to "ffi", "ﬄ" to "ffl",
    )

    fun linea(texto: String): String {
        var limpio = Normalizer.normalize(texto, Normalizer.Form.NFC)
        for ((ligadura, reemplazo) in ligaduras) limpio = limpio.replace(ligadura, reemplazo)
        return limpio
            .replace("\u00AD", "")
            .replace("\u00A0", " ")
            .replace(Regex("[\u200B\u200C\u200D\uFEFF]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /** Líneas con su número real en el archivo, contando también las vacías. */
    fun lineas(texto: String): List<LineaLeida> =
        texto.lines().mapIndexedNotNull { indice, cruda ->
            linea(cruda).takeIf { it.isNotEmpty() }?.let { LineaLeida(it, indice + 1) }
        }
}
