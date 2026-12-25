package n20convertir.Leer

import org.apache.pdfbox.Loader
import org.apache.pdfbox.cos.COSName
import org.apache.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.IOException

class LecturaException(mensaje: String) : IOException(mensaje)

object Pdf {
    fun leer(archivo: File): List<String> {
        Loader.loadPDF(archivo).use { documento ->
            if (documento.isEncrypted) {
                throw LecturaException("${archivo.name} está protegido con contraseña. Guárdalo sin contraseña y vuelve a intentarlo.")
            }
            val extractor = PDFTextStripper().apply { sortByPosition = true }
            val lineas = Normalizar.lineas(extractor.getText(documento))
            if (lineas.isEmpty() && tieneImagenes(documento)) {
                throw LecturaException("${archivo.name} parece escaneado: trae imagen y nada de texto. Este programa lee texto, no hace OCR.")
            }
            return lineas
        }
    }

    private fun tieneImagenes(documento: org.apache.pdfbox.pdmodel.PDDocument): Boolean {
        for (pagina in documento.pages) {
            val recursos = pagina.resources ?: continue
            for (nombre in recursos.xObjectNames) {
                val objeto = recursos.getXObject(nombre)
                if (objeto.cosObject.getNameAsString(COSName.SUBTYPE) == "Image") return true
            }
        }
        return false
    }
}
