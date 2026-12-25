package n20convertir.Leer

import java.io.File

object Texto {
    fun leer(archivo: File): List<String> =
        archivo.readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}
