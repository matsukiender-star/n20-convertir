package n20convertir.Leer

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

object Texto {
    fun leer(archivo: File): List<String> {
        val bytes = archivo.readBytes()
        val texto = try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (e: Exception) {
            String(bytes, StandardCharsets.ISO_8859_1)
        }
        return texto.removePrefix("\uFEFF")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
}
