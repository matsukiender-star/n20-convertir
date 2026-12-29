package n20convertir.Leer

import org.apache.pdfbox.Loader
import org.apache.pdfbox.contentstream.PDContentStream
import org.apache.pdfbox.contentstream.operator.Operator
import org.apache.pdfbox.cos.COSName
import org.apache.pdfbox.pdfparser.PDFStreamParser
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDResources
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition
import java.io.File
import java.io.IOException

class LecturaException(mensaje: String) : IOException(mensaje)

object Pdf {
    fun leer(archivo: File): List<LineaLeida> {
        Limite.verificar(archivo)
        val documento = try {
            Loader.loadPDF(archivo)
        } catch (e: InvalidPasswordException) {
            throw LecturaException(
                "${archivo.name} está protegido con contraseña. Guárdalo sin contraseña y vuelve a intentarlo.",
            )
        }
        documento.use {
            if (it.isEncrypted) {
                throw LecturaException(
                    "${archivo.name} está protegido con contraseña. Guárdalo sin contraseña y vuelve a intentarlo.",
                )
            }
            val lineas = mutableListOf<LineaLeida>()
            for (indice in 0 until it.numberOfPages) {
                val colector = ColectorDeTexto()
                colector.startPage = indice + 1
                colector.endPage = indice + 1
                colector.getText(it)
                lineas += colector.renglones(indice + 1)
            }
            if (lineas.isEmpty() && tieneImagenes(it)) {
                throw LecturaException(
                    "${archivo.name} parece escaneado: trae imagen y nada de texto. " +
                        "Este programa lee texto, no hace OCR.",
                )
            }
            return lineas
        }
    }

    /**
     * Imagen directa, en línea (BI) o dentro de un Form XObject, que es lo
     * que suele salir de Imprimir a Guardar como PDF en el navegador.
     */
    private fun tieneImagenes(documento: PDDocument): Boolean {
        for (pagina in documento.pages) {
            if (hayImagenEnLinea(pagina)) return true
            val recursos = pagina.resources ?: continue
            if (hayImagenEnRecursos(recursos, mutableSetOf())) return true
        }
        return false
    }

    private fun hayImagenEnRecursos(recursos: PDResources, vistos: MutableSet<Int>): Boolean {
        for (nombre in recursos.xObjectNames) {
            val objeto = recursos.getXObject(nombre) ?: continue
            when (objeto.cosObject.getNameAsString(COSName.SUBTYPE)) {
                "Image" -> return true
                "Form" -> {
                    val forma = objeto as? PDFormXObject ?: continue
                    if (!vistos.add(System.identityHashCode(forma.cosObject))) continue
                    if (hayImagenEnLinea(forma)) return true
                    val internos = forma.resources ?: continue
                    if (hayImagenEnRecursos(internos, vistos)) return true
                }
            }
        }
        return false
    }

    private fun hayImagenEnLinea(flujo: PDContentStream): Boolean {
        val parser = PDFStreamParser(flujo)
        return try {
            parser.parse().any { it is Operator && it.name == "BI" }
        } catch (e: IOException) {
            false
        } finally {
            runCatching { parser.close() }
        }
    }
}

/**
 * Recoge el texto con coordenadas y lo agrupa por renglón y por columna:
 * un hueco horizontal grande parte el renglón en fragmentos, para que dos
 * columnas a la misma altura no se mezclen en una sola línea. Nada se
 * pierde: cada fragmento sale con su página y su renglón.
 */
private class ColectorDeTexto : PDFTextStripper() {
    private val posiciones = mutableListOf<TextPosition>()

    init {
        sortByPosition = true
    }

    override fun processTextPosition(texto: TextPosition) {
        posiciones.add(texto)
    }

    fun renglones(pagina: Int): List<LineaLeida> {
        val ordenadas = posiciones
            .filter { it.unicode.isNotBlank() || it.unicode == " " }
            .sortedWith(compareBy({ it.yDirAdj }, { it.xDirAdj }))
        val renglones = mutableListOf<MutableList<TextPosition>>()
        for (posicion in ordenadas) {
            val ultimo = renglones.lastOrNull()
            val tolerancia = maxOf(2f, posicion.heightDir * 0.5f)
            if (ultimo == null || kotlin.math.abs(posicion.yDirAdj - ultimo.first().yDirAdj) > tolerancia) {
                renglones.add(mutableListOf(posicion))
            } else {
                ultimo.add(posicion)
            }
        }
        val salida = mutableListOf<LineaLeida>()
        for ((indice, renglon) in renglones.withIndex()) {
            for (fragmento in fragmentosDe(renglon)) {
                val limpio = Normalizar.linea(fragmento)
                if (limpio.isNotEmpty()) salida.add(LineaLeida(limpio, indice + 1, pagina))
            }
        }
        return salida
    }

    private fun fragmentosDe(renglon: List<TextPosition>): List<String> {
        val ordenado = renglon.sortedBy { it.xDirAdj }
        val fragmentos = mutableListOf<StringBuilder>()
        var finAnterior: Float? = null
        var tamanoAnterior = 12f
        for (posicion in ordenado) {
            val hueco = finAnterior?.let { posicion.xDirAdj - it }
            // Hueco de columna: mucho más ancho que un espacio entre palabras.
            if (hueco != null && hueco > maxOf(24f, tamanoAnterior * 2.2f)) {
                fragmentos.add(StringBuilder())
            } else if (hueco != null && hueco > tamanoAnterior * 0.25f) {
                val actual = fragmentos.last()
                if (actual.isNotEmpty() && !actual.endsWith(" ") && !posicion.unicode.startsWith(" ")) {
                    actual.append(" ")
                }
            }
            if (fragmentos.isEmpty()) fragmentos.add(StringBuilder())
            fragmentos.last().append(posicion.unicode)
            finAnterior = posicion.xDirAdj + posicion.widthDirAdj
            if (posicion.fontSizeInPt > 0) tamanoAnterior = posicion.fontSizeInPt
        }
        return fragmentos.map { it.toString() }
    }
}
