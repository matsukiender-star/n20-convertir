package n20convertir.Leer

import java.text.Normalizer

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

    fun lineas(texto: String): List<String> =
        texto.lines().map { linea(it) }.filter { it.isNotEmpty() }
}
