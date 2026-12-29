package n20convertir.Leer

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

object Texto {
    fun leer(archivo: File): List<LineaLeida> {
        Limite.verificar(archivo)
        val bytes = archivo.readBytes()
        val texto = try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (e: Exception) {
            // Un .txt guardado en ANSI en Windows trae comillas tipográficas,
            // rayas y el signo de euro en Windows-1252, no en ISO-8859-1.
            String(bytes, Charset.forName("windows-1252"))
        }
        return Normalizar.lineas(texto.removePrefix("\uFEFF"))
    }
}
