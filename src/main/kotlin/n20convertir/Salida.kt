package n20convertir

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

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
        lineas: List<String>,
        ahora: Instant,
    ) {
        val adaptador = if (entrada.extension.lowercase() == "pdf") "pdf-impreso" else "texto-pegado"
        val sobre = Sobre(
            id = Contrato.idEstable(autor, tipo, nombreBase(entrada)),
            autor = autor,
            tipo = tipo,
            sistema = sistema,
            convertido = ahora.toString(),
            origen = Origen(
                adaptador = adaptador,
                nombre_archivo = entrada.name,
                hash_sha256 = Contrato.huella(entrada),
            ),
            datos = Datos(
                sin_clasificar = lineas.mapIndexed { indice, texto ->
                    Fragmento(texto = texto, linea = indice + 1, motivo = "sin parser todavía")
                },
            ),
        )
        destino.parentFile.mkdirs()
        destino.writeText(json.encodeToString(sobre) + "\n", Charsets.UTF_8)
    }
}
