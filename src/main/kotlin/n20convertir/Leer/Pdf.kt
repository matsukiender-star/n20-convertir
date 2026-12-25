package n20convertir.Leer

import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import java.io.File

object Pdf {
    fun leer(archivo: File): List<String> {
        Loader.loadPDF(archivo).use { documento ->
            return PDFTextStripper().getText(documento)
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
    }
}
