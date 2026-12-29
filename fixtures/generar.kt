// Genera los fixtures PDF sintéticos. Se corre a mano cuando cambia un caso:
//   kotlinc -cp pdfbox.jar:fontbox.jar:pdfbox-io.jar:commons-logging.jar fixtures/generar.kt -include-runtime -d /tmp/generar.jar
//   java -cp /tmp/generar.jar:pdfbox.jar:fontbox.jar:pdfbox-io.jar:commons-logging.jar GenerarFixtures
// El PDF resultante se commitea. Nada de archivos reales de Nivel 20 aquí.
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDFormContentStream
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.encryption.AccessPermission
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.PDResources
import org.apache.pdfbox.pdmodel.common.PDStream
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import java.io.File

fun pdfSintetico(destino: File, lineas: List<String>) {
    PDDocument().use { documento ->
        val pagina = PDPage()
        documento.addPage(pagina)
        PDPageContentStream(documento, pagina).use { contenido ->
            contenido.beginText()
            contenido.setFont(PDType1Font(Standard14Fonts.FontName.HELVETICA), 12f)
            contenido.newLineAtOffset(72f, 720f)
            lineas.forEach { linea ->
                contenido.showText(linea)
                contenido.newLineAtOffset(0f, -16f)
            }
            contenido.endText()
        }
        documento.save(destino)
    }
}

object GenerarFixtures {
    @JvmStatic
    fun main(args: Array<String>) {
    val carpeta = args.firstOrNull() ?: "fixtures"
    pdfSintetico(
        File("$carpeta/ficha-sintetica.pdf"),
        listOf("Personaje de prueba", "Nivel 3"),
    )
    pdfSintetico(File("$carpeta/pdf-vacio.pdf"), emptyList())

    val escaneado = PDDocument()
    val paginaEscaneada = PDPage()
    escaneado.addPage(paginaEscaneada)
    val imagen = BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB)
    imagen.createGraphics().apply { color = Color.WHITE; fillRect(0, 0, 200, 100); dispose() }
    val bytes = ByteArrayOutputStream()
    ImageIO.write(imagen, "png", bytes)
    val xobject = PDImageXObject.createFromByteArray(escaneado, bytes.toByteArray(), "escaneo")
    PDPageContentStream(escaneado, paginaEscaneada).use { it.drawImage(xobject, 50f, 600f) }
    escaneado.save("$carpeta/pdf-escaneado.pdf")
    escaneado.close()

    // Dos columnas a la misma altura: no deben mezclarse en una línea.
    val columnas = PDDocument()
    val paginaColumnas = PDPage()
    columnas.addPage(paginaColumnas)
    PDPageContentStream(columnas, paginaColumnas).use { contenido ->
        contenido.setFont(PDType1Font(Standard14Fonts.FontName.HELVETICA), 12f)
        val izquierda = listOf("Fuerza 10", "Destreza 14", "Constitucion 12")
        val derecha = listOf("Conjuros: Bola de fuego", "Rayo de escarcha", "Escudo")
        for ((indice, texto) in izquierda.withIndex()) {
            contenido.beginText()
            contenido.newLineAtOffset(72f, 720f - indice * 16f)
            contenido.showText(texto)
            contenido.endText()
            contenido.beginText()
            contenido.newLineAtOffset(340f, 720f - indice * 16f)
            contenido.showText(derecha[indice])
            contenido.endText()
        }
    }
    columnas.save("$carpeta/pdf-dos-columnas.pdf")
    columnas.close()

    // Escaneado con la imagen dentro de un Form XObject, sin texto.
    val enFormulario = PDDocument()
    val paginaFormulario = PDPage()
    enFormulario.addPage(paginaFormulario)
    val forma = PDFormXObject(enFormulario)
    forma.bBox = PDRectangle(0f, 0f, 200f, 100f)
    val recursosForma = PDResources()
    val imagenForma = PDImageXObject.createFromByteArray(enFormulario, bytes.toByteArray(), "escaneo")
    recursosForma.put(org.apache.pdfbox.cos.COSName.getPDFName("Im1"), imagenForma)
    forma.resources = recursosForma
    PDFormContentStream(forma).use { it.drawImage(imagenForma, 0f, 0f) }
    PDPageContentStream(enFormulario, paginaFormulario).use { it.drawForm(forma) }
    enFormulario.save("$carpeta/pdf-escaneado-formulario.pdf")
    enFormulario.close()

    // Escaneado con imagen en línea (BI), sin texto.
    val enLinea = PDDocument()
    val paginaEnLinea = PDPage()
    enLinea.addPage(paginaEnLinea)
    val flujo = PDStream(enLinea)
    flujo.createOutputStream().use { salida ->
        salida.write("q 200 0 0 100 50 600 cm BI /W 1 /H 1 /CS /RGB /BPC 8 ID ".toByteArray())
        salida.write(byteArrayOf(-1, -1, -1))
        salida.write(" EI Q".toByteArray())
    }
    paginaEnLinea.setContents(flujo)
    enLinea.save("$carpeta/pdf-escaneado-en-linea.pdf")
    enLinea.close()

    val cifrado = PDDocument()
    cifrado.addPage(PDPage())
    cifrado.protect(StandardProtectionPolicy("dueno", "usuario", AccessPermission()))
    cifrado.save("$carpeta/pdf-cifrado.pdf")
    cifrado.close()
}
}
