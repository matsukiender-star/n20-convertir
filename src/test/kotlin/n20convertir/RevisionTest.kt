package n20convertir

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import java.time.Instant

/** Regresiones de la revisión de Claude del 26-12-2026. */
class RevisionTest {
    @TempDir
    lateinit var dir: File

    private val ahora: Instant = Instant.parse("2026-12-29T00:00:00.123456789Z")

    private fun fixture(nombre: String): File {
        var carpeta: File? = File("").absoluteFile
        while (carpeta != null) {
            val candidato = File(carpeta, "fixtures/$nombre")
            if (candidato.isFile) return candidato
            carpeta = carpeta.parentFile
        }
        // Si la fixture binaria todavía no se subió al repo, se regenera.
        val carpetaGenerada = File(dir, "fixtures-generadas")
        carpetaGenerada.mkdirs()
        GenerarFixtures.main(arrayOf(carpetaGenerada.path))
        val generado = File(carpetaGenerada, nombre)
        if (generado.isFile) return generado
        error("No se encontró el fixture $nombre")
    }

    private fun capturarError(bloque: () -> Int): Pair<Int, String> {
        val salida = ByteArrayOutputStream()
        val original = System.err
        System.setErr(PrintStream(salida, true, "UTF-8"))
        try {
            return bloque() to salida.toString("UTF-8")
        } finally {
            System.setErr(original)
        }
    }

    private fun correr(archivo: File, autor: String = "Autora Sintética", salida: File = File(dir, "salida")): Int =
        ejecutar(arrayOf(archivo.path, "--tipo", "ficha", "--autor", autor, "--salida", salida.path), ahora)

    @Test
    fun `autor invisible de cualquier clase se rechaza y no escribe`() {
        val txt = File(dir, "a.txt").apply { writeText("Hola\n") }
        val invisibles = listOf(
            "\u2060", "\u3164", "\u2800", "\u00AD", "\u180E",
            "\u115F", "\u1160", "\uFFA0", "\u200B\u200C\u200D\uFEFF", "\u00B7\u00B7\u00B7", "   ",
        )
        for (autor in invisibles) {
            assertEquals(2, correr(txt, autor = autor), "autor invisible aceptado")
            assertFalse(File(dir, "salida").exists())
        }
        assertThrows<IllegalArgumentException> {
            Sobre(
                id = "0123456789abcdef", autor = "\u2060", tipo = "ficha",
                convertido = "2026-12-29T00:00:00Z",
                origen = Origen("prueba", nombre_archivo = "a.txt", hash_sha256 = "0".repeat(64)),
                datos = Datos(sin_clasificar = emptyList()),
            )
        }
    }

    @Test
    fun `escaneado en formulario y en linea se rechaza sin escribir`() {
        for (nombre in listOf("pdf-escaneado-formulario.pdf", "pdf-escaneado-en-linea.pdf")) {
            val (codigo, error) = capturarError { correr(fixture(nombre)) }
            assertEquals(2, codigo, nombre)
            assertTrue(error.contains("escaneado"), nombre)
            assertFalse(File(dir, "salida").exists(), nombre)
        }
    }

    @Test
    fun `dos columnas no se mezclan en una linea`() {
        assertEquals(0, correr(fixture("pdf-dos-columnas.pdf")))
        val salida = File(dir, "salida/fichas/pdf-dos-columnas.json").readText()
        assertTrue(salida.contains("\"texto\": \"Fuerza 10\""))
        assertTrue(salida.contains("\"texto\": \"Conjuros: Bola de fuego\""))
        assertFalse(salida.contains("Fuerza 10 Conjuros"))
        assertTrue(salida.contains("\"pagina\": 1"))
    }

    @Test
    fun `linea real del archivo y pagina solo en pdf`() {
        val txt = File(dir, "notas.txt").apply { writeText("Primera nota\n\nSegunda nota\n") }
        assertEquals(0, ejecutar(
            arrayOf(txt.path, "--tipo", "campania", "--autor", "Alguien", "--salida", File(dir, "salida").path),
            ahora,
        ))
        val salida = File(dir, "salida/campanias/notas.json").readText()
        assertTrue(salida.contains("\"texto\": \"Segunda nota\""))
        assertTrue(Regex("\"linea\": 3").containsMatchIn(salida))
        assertFalse(salida.contains("\"pagina\""))
        assertTrue(salida.contains("\"convertido\": \"2026-12-29T00:00:00Z\""))
    }

    @Test
    fun `id no depende del nombre y distingue archivos con el mismo nombre`() {
        val uno = File(dir, "uno/ficha.txt").apply { parentFile.mkdirs(); writeText("Kaelen\n") }
        val renombrado = File(dir, "otro-nombre.txt").apply { writeText("Kaelen\n") }
        val distinto = File(dir, "dos/ficha.txt").apply { parentFile.mkdirs(); writeText("Otra ficha\n") }
        assertEquals(0, correr(uno, salida = File(dir, "s1")))
        assertEquals(0, correr(renombrado, salida = File(dir, "s2")))
        assertEquals(0, correr(distinto, salida = File(dir, "s3")))
        fun idDe(ruta: String) = Regex("\"id\": \"([0-9a-f]{16})\"")
            .find(File(dir, ruta).readText())!!.groupValues[1]
        assertEquals(idDe("s1/fichas/ficha.json"), idDe("s2/fichas/otro-nombre.json"))
        assertTrue(idDe("s1/fichas/ficha.json") != idDe("s3/fichas/ficha.json"))
        // Autor compuesto y descompuesto dan la misma identidad.
        assertEquals(
            Contrato.idEstable("José", "ficha", "0".repeat(64)),
            Contrato.idEstable("Jose\u0301", "ficha", "0".repeat(64)),
        )
    }

    @Test
    fun `sobre y origen exigen lo que exige el esquema`() {
        val origen = Origen("prueba", nombre_archivo = "a.txt", hash_sha256 = "0".repeat(64))
        val datos = Datos(sin_clasificar = emptyList())
        fun sobre(
            schema: String = Contrato.VERSION_ESQUEMA,
            tipo: String = "ficha",
            id: String = "0123456789abcdef",
        ) = Sobre(
            schema_version = schema, id = id, autor = "Alguien", tipo = tipo,
            convertido = "2026-12-29T00:00:00Z", origen = origen, datos = datos,
        )
        assertThrows<IllegalArgumentException> { sobre(schema = "2.0.0") }
        assertThrows<IllegalArgumentException> { sobre(tipo = "otro") }
        assertThrows<IllegalArgumentException> { sobre(id = "no-es-hex") }
        assertThrows<IllegalArgumentException> {
            Origen("prueba", nombre_archivo = "a.txt", hash_sha256 = "corta")
        }
    }

    @Test
    fun `salida rara da error claro sin traza`() {
        val txt = File(dir, "a.txt").apply { writeText("Hola\n") }
        val archivo = File(dir, "archivo").apply { writeText("ocupado") }
        val (codigo1, error1) = capturarError { correr(txt, salida = File(archivo, "sub")) }
        assertEquals(2, codigo1)
        assertFalse(error1.contains("Exception"))
        assertFalse(error1.contains("\tat "))

        val salida = File(dir, "salida2")
        File(salida, "fichas").apply { parentFile.mkdirs(); writeText("ocupado") }
        val (codigo2, error2) = capturarError { correr(txt, salida = salida) }
        assertEquals(2, codigo2)
        assertFalse(error2.contains("Exception"))
        assertFalse(error2.contains("\tat "))
    }

    @Test
    fun `texto en windows 1252 se lee limpio`() {
        val txt = File(dir, "ansi.txt")
        txt.writeBytes(
            byteArrayOf(0x93.toByte()) + "Hola".toByteArray() +
                byteArrayOf(0x94.toByte(), 0x20, 0x80.toByte(), 0x0A),
        )
        assertEquals(0, correr(txt))
        val salida = File(dir, "salida/fichas/ansi.json").readText()
        assertTrue(salida.contains("“Hola” €"))
    }
}
