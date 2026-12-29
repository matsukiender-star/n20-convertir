package n20convertir

import n20convertir.Leer.LecturaException
import n20convertir.Leer.Limite
import n20convertir.Leer.Pdf
import n20convertir.Leer.Texto
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlin.system.exitProcess

private const val USO =
    "Uso: n20-convertir <archivo> --tipo ficha|campania|criatura --autor \"<quien la creó>\" --salida carpeta/ [--sistema dnd5e]"

fun ejecutar(args: Array<String>, ahora: Instant = Instant.now()): Int {
    var archivo: File? = null
    var tipo: String? = null
    var autor: String? = null
    var salida = File(".")
    var sistema = "generico"

    fun valor(indice: Int): String? =
        args.getOrNull(indice)?.takeUnless { it.startsWith("--") }

    var i = 0
    while (i < args.size) {
        when (args[i]) {
            "--tipo" -> tipo = valor(++i) ?: return error("Falta el tipo.")
            "--autor" -> autor = valor(++i) ?: return error("Falta el autor.")
            "--salida" -> salida = valor(++i)?.let { File(it) } ?: return error("Falta la carpeta de salida.")
            "--sistema" -> sistema = valor(++i) ?: return error("Falta el sistema.")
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
    val autorLimpio = Contrato.limpiarAutor(autor)
        ?: return error("Falta --autor. Sin autor no se escribe el archivo.")
    if (!sistema.matches(Regex("[a-z0-9][a-z0-9-]*"))) return error("Sistema no válido: $sistema. Usa minúsculas, números y guiones.")
    if (!entrada.isFile) return error("No existe el archivo: ${entrada.path}", mostrarUso = false)
    try {
        Limite.verificar(entrada)
    } catch (e: LecturaException) {
        return error(e.message ?: "Archivo demasiado grande.", mostrarUso = false)
    }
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
    } catch (e: LecturaException) {
        return error(e.message ?: "No se pudo leer ${entrada.name}.", mostrarUso = false)
    } catch (e: IOException) {
        return error("No se pudo leer ${entrada.name}: archivo dañado, protegido o no es un PDF válido.", mostrarUso = false)
    }

    try {
        Salida.escribir(destino, entrada, autorLimpio, tipo, sistema, lineas, ahora)
    } catch (e: LecturaException) {
        return error(e.message ?: "No se pudo escribir la salida.", mostrarUso = false)
    } catch (e: IOException) {
        return error("No se pudo escribir la salida: ${destino.path}", mostrarUso = false)
    }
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
