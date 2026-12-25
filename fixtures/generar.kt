// Genera los fixtures PDF sintéticos. Se corre a mano cuando cambia un caso:
//   kotlinc -cp pdfbox.jar:fontbox.jar:pdfbox-io.jar:commons-logging.jar fixtures/generar.kt -include-runtime -d /tmp/generar.jar
//   java -cp /tmp/generar.jar:pdfbox.jar:fontbox.jar:pdfbox-io.jar:commons-logging.jar GenerarKt
// El PDF resultante se commitea. Nada de archivos reales de Nivel 20 aquí.
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.encryption.AccessPermission
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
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

    val cifrado = PDDocument()
    cifrado.addPage(PDPage())
    cifrado.protect(StandardProtectionPolicy("dueno", "usuario", AccessPermission()))
    cifrado.save("$carpeta/pdf-cifrado.pdf")
    cifrado.close()
}
}
