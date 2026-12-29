package n20convertir

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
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

    private fun capturarError(bloque: () -> Pair<Int, String>): Pair<Int, String> {
        val salida = ByteArrayOutputStream()
        val original = System.err
        System.setErr(PrintStream(salida, true, "UTF-8"))
        try {
            val codigo = bloque().first
            return codigo to salida.toString("UTF-8")
        } finally {
            System.setErr(original)
        }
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
        assertEquals(2, ejecutar(arrayOf(txt.path, "--autor", "Alguien", "--salida", File(dir, "salida").path), ahora))
        assertEquals(2, correr(txt, tipo = "otro"))
        assertFalse(File(dir, "salida").exists())
    }

    @Test
    fun `sin autor no escribe`() {
        val txt = File(dir, "a.txt").apply { writeText("Hola\n") }
        assertEquals(2, ejecutar(arrayOf(txt.path, "--tipo", "ficha", "--salida", File(dir, "salida").path), ahora))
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
        val (codigo, error) = capturarError { correr(pdf, tipo = "campania") to "" }
        assertEquals(2, codigo)
        assertTrue(error.contains("no existe vista de impresión de campaña"))
        assertFalse(error.contains("Uso:"))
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
    fun `opcion sin valor no se traga la siguiente`() {
        val txt = File(dir, "notas.txt").apply { writeText("Hola\n") }
        val codigo = ejecutar(
            arrayOf(txt.path, "--tipo", "ficha", "--autor", "--salida", File(dir, "salida").path),
            ahora,
        )
        assertEquals(2, codigo)
        assertFalse(File(dir, "salida").exists())
        assertFalse(File("fichas/notas.json").exists())
    }

    @Test
    fun `pdf roto da error claro sin traza`() {
        val falso = File(dir, "roto.pdf").apply { writeText("esto no es un pdf") }
        val (codigo, error) = capturarError { correr(falso) to "" }
        assertEquals(2, codigo)
        assertTrue(error.contains("No se pudo leer roto.pdf"))
        assertFalse(error.contains("Exception"))
        assertFalse(File(dir, "salida").exists())
    }

    @Test
    fun `salida que es archivo da error claro`() {
        val txt = File(dir, "a.txt").apply { writeText("Hola\n") }
        val archivoSalida = File(dir, "salida").apply { writeText("ocupado") }
        val codigo = ejecutar(
            arrayOf(txt.path, "--tipo", "ficha", "--autor", "Alguien", "--salida", archivoSalida.path),
            ahora,
        )
        assertEquals(2, codigo)
    }

    @Test
    fun `autor invisible se rechaza`() {
        val txt = File(dir, "a.txt").apply { writeText("Hola\n") }
        assertEquals(2, correr(txt, autor = "\u200B\uFEFF"))
        assertFalse(File(dir, "salida").exists())
    }

    @Test
    fun `texto con bom y en latin1 se lee limpio`() {
        val bom = File(dir, "bom.txt").apply {
            writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "Primera nota\n".toByteArray())
        }
        assertEquals(0, correr(bom, tipo = "campania"))
        assertTrue(File(dir, "salida/campanias/bom.json").readText().contains("Primera nota"))

        val latin = File(dir, "latin.txt").apply {
            writeBytes("Canción del héroe\n".toByteArray(Charsets.ISO_8859_1))
        }
        assertEquals(0, correr(latin, tipo = "campania"))
        assertTrue(File(dir, "salida/campanias/latin.json").readText().contains("Canción del héroe"))
    }

    @Test
    fun `sobre fijo no se puede cambiar desde el codigo`() {
        val datos = Datos(sin_clasificar = emptyList())
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            Sobre(id = "0123456789abcdef", origen = Origen("prueba", nombre_archivo = "a.txt", hash_sha256 = "0".repeat(64)), private = false, autor = "Alguien", tipo = "ficha", convertido = "2026-12-25T00:00:00Z", datos = datos)
        }
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            Sobre(id = "0123456789abcdef", origen = Origen("prueba", nombre_archivo = "a.txt", hash_sha256 = "0".repeat(64)), redistribuible = true, autor = "Alguien", tipo = "ficha", convertido = "2026-12-25T00:00:00Z", datos = datos)
        }
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            Sobre(id = "0123456789abcdef", origen = Origen("prueba", nombre_archivo = "a.txt", hash_sha256 = "0".repeat(64)), autor = "  ", tipo = "ficha", convertido = "2026-12-25T00:00:00Z", datos = datos)
        }
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            Sobre(id = "0123456789abcdef", origen = Origen("prueba", nombre_archivo = "a.txt", hash_sha256 = "0".repeat(64)), autor = "Alguien", tipo = "ficha", sistema = "D&D 5e", convertido = "2026-12-25T00:00:00Z", datos = datos)
        }
    }

    @Test
    fun `salida existente se detecta antes de leer el archivo`() {
        val destino = File(dir, "salida/fichas/roto.json")
        destino.parentFile.mkdirs()
        destino.writeText("antes")
        val falso = File(dir, "roto.pdf").apply { writeText("esto no es un pdf") }
        val (codigo, error) = capturarError { correr(falso) to "" }
        assertEquals(2, codigo)
        assertTrue(error.contains("Ya existe la salida"))
        assertEquals("antes", destino.readText())
    }

    @Test
    fun `contrato v1 completo en la salida`() {
        val txt = File(dir, "kaelen.txt").apply { writeText("Kaelen\nNivel 3\n") }
        val codigo = ejecutar(
            arrayOf(txt.path, "--tipo", "ficha", "--autor", "Matsuki", "--sistema", "dnd5e", "--salida", File(dir, "salida").path),
            ahora,
        )
        assertEquals(0, codigo)
        val salida = File(dir, "salida/fichas/kaelen.json").readText()
        assertTrue(salida.contains("\"schema_version\": \"1.0.0\""))
        assertTrue(salida.contains("\"sistema\": \"dnd5e\""))
        assertTrue(salida.contains("\"adaptador\": \"texto-pegado\""))
        assertTrue(salida.contains("\"nombre_archivo\": \"kaelen.txt\""))
        assertTrue(Regex("\"hash_sha256\": \"[0-9a-f]{64}\"").containsMatchIn(salida))
        assertTrue(salida.contains("\"extras\": {}"))
        assertTrue(salida.contains("\"texto\": \"Kaelen\""))
        assertTrue(salida.contains("\"linea\": 1"))
        assertTrue(salida.contains("\"motivo\": \"sin parser todavía\""))
    }

    @Test
    fun `id estable entre corridas y distinto por autor`() {
        val txt = File(dir, "kaelen.txt").apply { writeText("Kaelen\n") }
        assertEquals(0, ejecutar(arrayOf(txt.path, "--tipo", "ficha", "--autor", "Matsuki", "--salida", File(dir, "uno").path), ahora))
        assertEquals(0, ejecutar(arrayOf(txt.path, "--tipo", "ficha", "--autor", "Matsuki", "--salida", File(dir, "dos").path), ahora))
        assertEquals(0, ejecutar(arrayOf(txt.path, "--tipo", "ficha", "--autor", "Otra", "--salida", File(dir, "tres").path), ahora))
        fun idDe(carpeta: String) = Regex("\"id\": \"([0-9a-f]{16})\"")
            .find(File(dir, "$carpeta/fichas/kaelen.json").readText())!!.groupValues[1]
        assertEquals(idDe("uno"), idDe("dos"))
        assertTrue(idDe("uno") != idDe("tres"))
    }

    @Test
    fun `sistema invalido no escribe`() {
        val txt = File(dir, "a.txt").apply { writeText("Hola\n") }
        val codigo = ejecutar(
            arrayOf(txt.path, "--tipo", "ficha", "--autor", "Alguien", "--sistema", "D&D", "--salida", File(dir, "salida").path),
            ahora,
        )
        assertEquals(2, codigo)
        assertFalse(File(dir, "salida").exists())
    }

    @Test
    fun `normalizar limpia ligaduras e invisibles`() {
        assertEquals("Sabiduría fina", n20convertir.Leer.Normalizar.linea("Sabiduri\u0301a \uFB01na"))
        assertEquals("uno dos", n20convertir.Leer.Normalizar.linea("uno\u00A0\u200Bdos\u00AD"))
    }

    @Test
    fun `pdf escaneado y cifrado dan error claro`() {
        val (codigoEscaneado, errorEscaneado) = capturarError { correr(fixture("pdf-escaneado.pdf")) to "" }
        assertEquals(2, codigoEscaneado)
        assertTrue(errorEscaneado.contains("escaneado"))
        val (codigoCifrado, errorCifrado) = capturarError { correr(fixture("pdf-cifrado.pdf")) to "" }
        assertEquals(2, codigoCifrado)
        assertTrue(errorCifrado.contains("contraseña"))
        assertFalse(File(dir, "salida").exists())
    }

    @Test
    fun `archivo enorme se rechaza antes de leer`() {
        val enorme = File(dir, "enorme.txt")
        java.io.RandomAccessFile(enorme, "rw").use { it.setLength(51L * 1024 * 1024) }
        val (codigo, error) = capturarError { correr(enorme) to "" }
        assertEquals(2, codigo)
        assertTrue(error.contains("50 MB"))
    }

    @Test
    fun `opcion sin valor imprime un solo mensaje`() {
        val txt = File(dir, "notas.txt").apply { writeText("Hola\n") }
        val (codigo, error) = capturarError {
            ejecutar(arrayOf(txt.path, "--tipo", "ficha", "--autor", "--salida", File(dir, "salida").path), ahora) to ""
        }
        assertEquals(2, codigo)
        assertEquals(1, error.lines().count { it.startsWith("Falta") })
    }

    @Test
    fun `generador de fixtures regenera y se puede leer`() {
        val carpeta = File(dir, "fixtures")
        carpeta.mkdirs()
        GenerarFixtures.main(arrayOf(carpeta.path))
        assertTrue(File(carpeta, "ficha-sintetica.pdf").isFile)
        assertTrue(File(carpeta, "pdf-vacio.pdf").isFile)
        assertTrue(File(carpeta, "pdf-escaneado.pdf").isFile)
        assertTrue(File(carpeta, "pdf-cifrado.pdf").isFile)
        val lineas = n20convertir.Leer.Pdf.leer(File(carpeta, "ficha-sintetica.pdf"))
        assertTrue(lineas.any { it.texto == "Personaje de prueba" })
        assertTrue(File(carpeta, "pdf-dos-columnas.pdf").isFile)
        assertTrue(File(carpeta, "pdf-escaneado-formulario.pdf").isFile)
        assertTrue(File(carpeta, "pdf-escaneado-en-linea.pdf").isFile)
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
