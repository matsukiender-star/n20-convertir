package n20convertir

import n20convertir.Leer.Pdf
import n20convertir.Leer.Texto
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlin.system.exitProcess

private const val USO =
    "Uso: n20-convertir <archivo> --tipo ficha|campania|criatura --autor \"<quien la creó>\" --salida carpeta/"

fun ejecutar(args: Array<String>, ahora: Instant = Instant.now()): Int {
    var archivo: File? = null
    var tipo: String? = null
    var autor: String? = null
    var salida = File(".")

    fun valor(opcion: String, indice: Int): String? =
        args.getOrNull(indice)?.takeUnless { it.startsWith("--") }
            ?: run { System.err.println("Falta el valor de $opcion."); null }

    var i = 0
    while (i < args.size) {
        when (args[i]) {
            "--tipo" -> tipo = valor("--tipo", ++i) ?: return error("Falta el tipo.")
            "--autor" -> autor = valor("--autor", ++i) ?: return error("Falta el autor.")
            "--salida" -> salida = valor("--salida", ++i)?.let { File(it) } ?: return error("Falta la carpeta de salida.")
            else -> {
                if (args[i].startsWith("--")) return error("Opción no reconocida: ${args[i]}")
                if (archivo != null) return error("Solo se convierte un archivo por corrida.")
                archivo = File(args[i])
            }
        }
        i++
    }

    val entrada = archivo ?: return error("Falta el archivo a convertir.")
    if (tipo == null || tipo !in Salida.carpetas) {
        return error("Tipo inválido o ausente. Tipos válidos: ${Salida.carpetas.keys.joinToString(", ")}.")
    }
    val autorLimpio = autor?.replace(Regex("[\u200B\u200C\u200D\uFEFF]"), "")?.trim()
    if (autorLimpio.isNullOrBlank()) return error("Falta --autor. Sin autor no se escribe el archivo.")
    if (!entrada.isFile) return error("No existe el archivo: ${entrada.path}", mostrarUso = false)
    if (tipo == "campania" && entrada.extension.lowercase() == "pdf") {
        return error("Una campaña no viene en PDF: no existe vista de impresión de campaña. Péguenla como texto en un .txt.", mostrarUso = false)
    }

    if (entrada.extension.lowercase() !in setOf("pdf", "txt")) {
        return error("Extensión no soportada: .${entrada.extension}. Solo .pdf o .txt.", mostrarUso = false)
    }
    if (salida.exists() && !salida.isDirectory) {
        return error("La salida no es una carpeta: ${salida.path}", mostrarUso = false)
    }
    val destino = Salida.destino(entrada, tipo, salida)
    if (destino.exists()) {
        return error("Ya existe la salida y no se sobrescribe: ${destino.path}", mostrarUso = false)
    }

    val lineas = try {
        when (entrada.extension.lowercase()) {
            "pdf" -> Pdf.leer(entrada)
            else -> Texto.leer(entrada)
        }
    } catch (e: IOException) {
        return error("No se pudo leer ${entrada.name}: archivo dañado, protegido o no es un PDF válido.", mostrarUso = false)
    }

    Salida.escribir(destino, autorLimpio, tipo, lineas, ahora)
    System.err.println(destino.path)
    return 0
}

private fun error(mensaje: String, mostrarUso: Boolean = true): Int {
    System.err.println(mensaje)
    if (mostrarUso) System.err.println(USO)
    return 2
}

fun main(args: Array<String>) {
    exitProcess(ejecutar(args))
}
