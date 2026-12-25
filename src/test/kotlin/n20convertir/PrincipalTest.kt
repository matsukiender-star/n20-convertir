package n20convertir

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.time.Instant

class PrincipalTest {
    @TempDir
    lateinit var dir: File

    private val ahora: Instant = Instant.parse("2026-12-25T00:00:00Z")

    private fun fixture(nombre: String): File {
        var dir: File? = File("").absoluteFile
        while (dir != null) {
            val candidato = File(dir, "fixtures/$nombre")
            if (candidato.isFile) return candidato
            dir = dir.parentFile
        }
        error("No se encontró el fixture $nombre")
    }

    private fun correr(archivo: File, tipo: String = "ficha", autor: String = "Autora Sintética"): Int =
        ejecutar(
            arrayOf(archivo.path, "--tipo", tipo, "--autor", autor, "--salida", File(dir, "salida").path),
            ahora,
        )

    @Test
    fun `pdf sintetico produce sobre completo y sin clasificar`() {
        val pdf = fixture("ficha-sintetica.pdf")
        assertEquals(0, correr(pdf))
        val salida = File(dir, "salida/fichas/ficha-sintetica.json").readText()
        assertTrue(salida.contains("\"private\": true"))
        assertTrue(salida.contains("\"redistribuible\": false"))
        assertTrue(salida.contains("\"fuente\": \"Nivel20\""))
        assertTrue(salida.contains("\"autor\": \"Autora Sintética\""))
        assertTrue(salida.contains("\"convertido\": \"2026-12-25T00:00:00Z\""))
        assertTrue(salida.contains("Personaje de prueba"))
        assertTrue(salida.contains("Nivel 3"))
    }

    @Test
    fun `texto sin estructura va todo a sin clasificar`() {
        val txt = File(dir, "campania.txt").apply { writeText("Primera nota\n\nSegunda nota\n") }
        assertEquals(0, correr(txt, tipo = "campania"))
        val salida = File(dir, "salida/campanias/campania.json").readText()
        assertTrue(salida.contains("Primera nota"))
        assertTrue(salida.contains("Segunda nota"))
    }

    @Test
    fun `cada tipo escribe en su carpeta`() {
        val txt = File(dir, "criatura.txt").apply { writeText("Criatura sintética\n") }
        assertEquals(0, correr(txt, tipo = "criatura"))
        assertTrue(File(dir, "salida/criaturas/criatura.json").isFile)
    }

    @Test
    fun `sin tipo o tipo invalido no escribe`() {
        val txt = File(dir, "a.txt").apply { writeText("Hola\n") }
        assertEquals(2, ejecutar(arrayOf(txt.path, "--autor", "Alguien", "--salida", dir.path), ahora))
        assertEquals(2, correr(txt, tipo = "otro"))
        assertFalse(File(dir, "salida").exists())
    }

    @Test
    fun `sin autor no escribe`() {
        val txt = File(dir, "a.txt").apply { writeText("Hola\n") }
        assertEquals(2, ejecutar(arrayOf(txt.path, "--tipo", "ficha", "--salida", dir.path), ahora))
        assertEquals(2, correr(txt, autor = "   "))
        assertFalse(File(dir, "salida").exists())
    }

    @Test
    fun `archivo inexistente y extension no soportada`() {
        assertEquals(2, correr(File(dir, "no-existe.pdf")))
        val otro = File(dir, "a.docx").apply { writeText("Hola\n") }
        assertEquals(2, correr(otro))
    }

    @Test
    fun `campania en pdf es error con mensaje propio`() {
        val pdf = fixture("ficha-sintetica.pdf")
        assertEquals(2, correr(pdf, tipo = "campania"))
        assertFalse(File(dir, "salida").exists())
    }

    @Test
    fun `pdf vacio y texto en blanco no revientan`() {
        assertEquals(0, correr(fixture("pdf-vacio.pdf")))
        val salidaPdf = File(dir, "salida/fichas/pdf-vacio.json").readText()
        assertTrue(salidaPdf.contains("\"sin_clasificar\": []"))

        val txt = File(dir, "vacio.txt").apply { writeText("\n  \n") }
        assertEquals(0, correr(txt, tipo = "campania"))
        val salidaTxt = File(dir, "salida/campanias/vacio.json").readText()
        assertTrue(salidaTxt.contains("\"sin_clasificar\": []"))
    }

    @Test
    fun `salida existente no se sobrescribe`() {
        val txt = File(dir, "ficha.txt").apply { writeText("Uno\n") }
        assertEquals(0, correr(txt))
        val destino = File(dir, "salida/fichas/ficha.json")
        val antes = destino.readText()
        txt.writeText("Dos\n")
        assertEquals(2, correr(txt))
        assertEquals(antes, destino.readText())
    }
}
