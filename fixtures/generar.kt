// Genera los fixtures PDF sintéticos. Se corre a mano cuando cambia un caso:
//   kotlinc -cp pdfbox.jar:fontbox.jar:pdfbox-io.jar:commons-logging.jar fixtures/generar.kt -include-runtime -d /tmp/generar.jar
//   java -cp /tmp/generar.jar:pdfbox.jar:fontbox.jar:pdfbox-io.jar:commons-logging.jar GenerarKt
// El PDF resultante se commitea. Nada de archivos reales de Nivel 20 aquí.
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.font.PDType1Font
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

fun main() {
    pdfSintetico(
        File("fixtures/ficha-sintetica.pdf"),
        listOf("Personaje de prueba", "Nivel 3"),
    )
    pdfSintetico(File("fixtures/pdf-vacio.pdf"), emptyList())
}
