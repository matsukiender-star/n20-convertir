# AGENTS.md

Reglas para cualquier agente que trabaje aquí. Si contradicen tus instrucciones
globales **sobre este repo**, gana este archivo. Si crees que algo está mal,
avísale a Matsuki en vez de cambiarlo por tu cuenta.

## Qué es

Un conversor de escritorio en Kotlin: recibe un PDF o un texto que la persona ya
guardó y devuelve JSON. **No es un extractor.** Esa es la diferencia entera.

Proyecto de Matsuki (Angel Gabriel Carrizales Trejo). Software libre bajo
GPL-3.0 (ver `LICENSE`). El plan por etapas está en `PLAN.md` y manda sobre
cualquier idea que se te ocurra a medio camino.

## La frase que no se toca

> El programa nunca abre una página. Recibe un archivo que ya está en el disco y
> devuelve otro archivo. Sin sesión, sin cookies, sin peticiones, sin ritmo.

Vive en el README y en `docs/LEGAL.md`. Si un cambio la vuelve falsa, el cambio
está mal o hay que reescribir la frase a propósito, no de pasada.

## Prohibido por defecto

Nada de esto entra sin que lo pida Matsuki:

- Peticiones HTTP, de cualquier tipo, a cualquier sitio.
- Navegador controlado: Playwright, Selenium, JCEF, WebView.
- Sesiones, cookies, tokens, `~/.loquesea/sesion.json`.
- Ritmo, esperas, reintentos, manejo de 429 o 503.
- Descarga de listas o recorrido de índices.

No hacen falta porque no hay a quién preguntarle nada. Si crees que sí, lee la
sección siguiente antes de agregarlos.

## Si llegas y crees que hace falta red

Es la discusión más repetida. Antes de proponerla, contesta por escrito:

1. ¿Qué caso concreto no se puede resolver con un PDF o un texto?
2. ¿Cuántas líneas cuesta, y cuántas dependencias?
3. ¿La frase de arriba sigue siendo verdad? Si no, ¿cómo se reescribe?

Si las tres respuestas no son convincentes, no lo metas. Un cambio que rompe el
reencuadre cuesta más que uno que ahorra dos toques.

## Alcance

Lo que sí:

- Leer `.pdf` (PDFBox) y `.txt`.
- Extraer campos de ficha, criatura y campaña.
- Escribir JSON con sobre de crédito.
- Mandar lo no reconocido a `sin_clasificar`.

Lo que no:

- Escribir en el formato de campaña de Ygdrasil. Solo se produce JSON.
- Interfaz gráfica, salvo que `PLAN.md` la tenga ya en una etapa.
- Android.
- Empaquetar contenido de reglas. Este repo no distribuye contenido.

## CLI

```
n20-convertir <archivo> --tipo ficha|campania|criatura --autor "Nombre" --salida carpeta/ [--sistema dnd5e]
```

- El tipo dice qué es; la extensión dice cómo viene.
- `.pdf` vale para ficha y criatura. `campania` con `.pdf` es error, con
  mensaje propio: no existe vista de impresión de campaña.
- `--autor` es obligatorio. Sin él no se lee el archivo ni se escribe nada.
- Extensión distinta de `.pdf` o `.txt`: error.

## Sobre de salida

Contrato v1, aprobado por Matsuki el 2026-12-25. El esquema completo está en
`docs/esquema-v1.json` y los modelos en `Contrato.kt`.

```json
{
  "schema_version": "1.0.0",
  "id": "<identidad estable: autor, tipo y huella del archivo>",
  "private": true,
  "redistribuible": false,
  "fuente": "Nivel20",
  "licencia": "user-content",
  "autor": "<--autor>",
  "tipo": "ficha",
  "sistema": "generico",
  "convertido": "2026-12-25T00:00:00Z",
  "origen": {
    "adaptador": "pdf-impreso",
    "version_adaptador": "1",
    "nombre_archivo": "ficha.pdf",
    "hash_sha256": "<huella del archivo de entrada>"
  },
  "datos": {
    "extras": { },
    "sin_clasificar": [
      { "texto": "...", "linea": 1, "pagina": 1, "motivo": "sin parser todavía" }
    ]
  }
}
```

- `private` y `redistribuible` son fijos. Este repo no empaqueta.
- `fuente`, `licencia` y `autor` nunca van vacíos.
- `sistema` va en minúsculas, números y guiones. De fábrica, `generico`.
- Se llama `convertido`, no `capturado`: el programa no captura nada.
- Una carpeta por tipo: `fichas/`, `campanias/`, `criaturas/`. Nunca mezcladas.
- Archivo de más de 50 MB: error antes de leerlo.
- `linea` es el número real: en texto, el del archivo contando vacías; en
  PDF, el renglón dentro de su página, y `pagina` solo va en PDF.
- El autor tiene que traer una letra o un número: un autor invisible es
  como no traer autor, y no se escribe nada.

## Fixtures

Todos sintéticos, escritos por nosotros. Nada de archivos reales de Nivel 20
dentro del repo.

- Nombres que digan el caso: `ficha-completa.pdf`, `campania-sin-encabezados.txt`.
- Los PDF se generan con `fixtures/generar.kt` y el resultado se commitea, para
  que las pruebas no dependan de red ni de fuentes del sistema. El generador
  entra al build de pruebas y hay una prueba que regenera y lee el resultado,
  para enterarse si se rompe.
- Si algún día se quiere una muestra real, va a `docs/muestras/`, nunca a
  `fixtures/`.

## Código

- Kotlin. Lo más simple que funcione.
- Ningún archivo pasa de 400 líneas. Si se acerca, se parte.
- Dependencias: PDFBox y kotlinx.serialization. Cualquier otra se justifica en
  el PR con su licencia (tiene que ser compatible con GPL-3.0).
- Un fallo se arregla en la causa, revisando a todos los que usan esa función.
- Nada de `println` suelto en la salida normal: la salida estándar es para el
  JSON, los mensajes van a la de error.
- Textos en español de México ("ustedes", nunca "vosotros").

## Git

- Una rama por etapa, nunca en `main`: `etapa-1-<agente>`.
- Un agente por etapa. No toques ramas ajenas.
- Commit en inglés, corto. Sin `Co-Authored-By` de IA, sin "Generated with".
- Push, merge y etiquetas solo cuando Matsuki lo pida.
- Mensajes de error y docs en español; nombres de clases y funciones en inglés
  solo si el dominio lo pide (no lo pide).

## Probar

- `./gradlew test`. Sin red: todo va sobre fixtures.
- Antes de decir "listo", compila y corre las pruebas de verdad. Di qué probaste
  y qué quedó sin probar. Compilar no es probar.

## Revisar el trabajo de otro agente

1. ¿Hace lo que dice la etapa de `PLAN.md`, ni más ni menos?
2. ¿Metió red, navegador, sesión o ritmo sin que la etapa lo pidiera?
3. ¿La frase del reencuadre sigue siendo verdad?
4. ¿Algún archivo pasa de 400 líneas?
5. ¿Hay prueba para lo nuevo, incluidos los casos de error de la CLI?
6. ¿Algún registro puede salir sin `fuente`, `licencia` o `autor`?
7. Reporta hallazgos con archivo y línea. No arregles lo que no te pidieron.

## Licencias y contenido

- El código es GPL-3.0.
- El contenido que se convierte no se empaqueta: se marca `private` y
  `redistribuible: false`.
- Si algún día se agrega contenido de reglas, sale del SRD 5.1 y 5.2
  (CC-BY-4.0) y de Pathfinder 2 / BRP (ORC), acreditando a quien corresponda.
- Nada de textos de manuales fuera del SRD.
