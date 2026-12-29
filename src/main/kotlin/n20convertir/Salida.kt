package n20convertir

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import n20convertir.Leer.LecturaException
import n20convertir.Leer.LineaLeida
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.temporal.ChronoUnit

object Salida {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    val carpetas = mapOf(
        "ficha" to "fichas",
        "campania" to "campanias",
        "criatura" to "criaturas",
    )

    fun nombreBase(archivo: File): String {
        val limpio = archivo.nameWithoutExtension
            .lowercase()
            .replace(Regex("[^a-z0-9áéíóúñü]+"), "-")
            .trim('-')
        return limpio.ifEmpty { "convertido" }
    }

    fun destino(archivo: File, tipo: String, salida: File): File =
        File(File(salida, carpetas.getValue(tipo)), nombreBase(archivo) + ".json")

    fun escribir(
        destino: File,
        entrada: File,
        autor: String,
        tipo: String,
        sistema: String,
        lineas: List<LineaLeida>,
        ahora: Instant,
    ) {
        val adaptador = if (entrada.extension.lowercase() == "pdf") "pdf-impreso" else "texto-pegado"
        val huella = Contrato.huella(entrada)
        val sobre = Sobre(
            id = Contrato.idEstable(autor, tipo, huella),
            autor = autor,
            tipo = tipo,
            sistema = sistema,
            convertido = ahora.truncatedTo(ChronoUnit.SECONDS).toString(),
            origen = Origen(
                adaptador = adaptador,
                nombre_archivo = entrada.name,
                hash_sha256 = huella,
            ),
            datos = Datos(
                sin_clasificar = lineas.map { linea ->
                    Fragmento(
                        texto = linea.texto,
                        linea = linea.linea,
                        pagina = linea.pagina,
                        motivo = "sin parser todavía",
                    )
                },
            ),
        )
        val carpeta = destino.parentFile
        if (!carpeta.isDirectory && !carpeta.mkdirs() && !carpeta.isDirectory) {
            throw LecturaException("No se pudo crear la carpeta de salida: ${carpeta.path}")
        }
        // Escritura atómica y sin sobrescribir: temporal en la misma carpeta
        // y movimiento sin reemplazo, para que dos corridas no se pisen.
        val temporal = File.createTempFile(destino.nameWithoutExtension + "-", ".tmp", carpeta)
        try {
            temporal.writeText(json.encodeToString(sobre) + "\n", Charsets.UTF_8)
            try {
                Files.move(temporal.toPath(), destino.toPath(), StandardCopyOption.ATOMIC_MOVE)
            } catch (e: IOException) {
                Files.move(temporal.toPath(), destino.toPath())
            }
        } catch (e: IOException) {
            temporal.delete()
            if (destino.exists()) {
                throw LecturaException("Ya existe la salida y no se sobrescribe: ${destino.path}")
            }
            throw LecturaException("No se pudo escribir la salida: ${destino.path}")
        }
    }
}
