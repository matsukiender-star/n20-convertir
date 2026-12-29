# Plan por etapas

Conversor local, sin red. La frase que no se toca está en `AGENTS.md`.

## Visión

Esto es un puente de compatibilidad, no un conversor de una página. El núcleo
es fijo: sobre privado, JSON de salida y colecciones separadas. Cada fuente
nueva es un adaptador chico que sabe leer ese acomodo, siempre desde un archivo
que la persona ya guardó. Ningún adaptador abre páginas ni pide cuentas.

Ygdrasil solo aprende a leer un formato, el nuestro. Cada fuente nueva se
resuelve en el puente sin tocar la app.

El objetivo final es que pase a ser un plugin dentro de Ygdrasil: una sola app
abierta, sin programa aparte. Por eso el núcleo se mantiene independiente de
la CLI, para poder incrustarlo como librería cuando llegue la integración con
plugins.

## Contrato de salida

Se fija en la etapa 2, antes de escribir parsers, para no rehacerlos después:

- Sobre con `schema_version`, `sistema`, autor, fecha y bloque de origen:
  adaptador, su versión, nombre de archivo y huella SHA-256.
- Tres capas por entidad: campos tipados, mapa `extras` para lo propio de un
  sistema o adaptador, y `sin_clasificar` estructurado con texto, página o
  línea y motivo. Nada se pierde.
- Identidad estable por entidad, para reimportar sin duplicar ni pisar notas
  del usuario en Ygdrasil.
- Alias y relaciones explícitas en campaña, para enlazar menciones en la
  Libreta sin reconectar a mano.
- Mecánicas separadas junto al texto original cuando se puedan leer con
  certeza: bono de ataque, daño, tipo de daño, CD y atributo de salvación,
  recarga y usos. Opcionales, nunca a costa del texto íntegro.

## Etapas

1. **Andamio.** CLI, lectura de PDF y texto, salida con sobre privado y todo el texto en `sin_clasificar`. Sin extraer campos.
2. **Contrato JSON v1.** Esquema, modelos serializables y validación de la salida. Incluye la capa previa de PDF: normalización Unicode, ligaduras, guiones suaves y agrupación por coordenadas para no cruzar columnas. Validaciones tempranas: PDF cifrado, escaneado sin texto y archivos enormes fallan rápido con mensaje claro.
3. **Ficha.** En dos partes: 3A bloque base (identidad, clase y nivel, atributos, salvaciones, habilidades, PG, CA, iniciativa, competencias) y 3B listas largas (conjuros, rasgos e inventario). Primero se buscan campos AcroForm del PDF y solo si no hay se cae a texto. Aviso accionable si el PDF se guardó mal, por ejemplo con encabezados y pies de página. Resumen tipo semáforo al terminar: leído, inferido y sin clasificar.
4. **Texto pegado.** El camino Ctrl+A, con filtro de ruido para botones y menú, por reglas, sin entrenar modelos. Entrada también por stdin o portapapeles, sin crear el `.txt` intermedio.
5. **Criatura.** Bloque de estadísticas en formato estándar, el mismo acomodo que traen blogs, aventuras y foros, para cubrir muchas fuentes con un solo adaptador.
6. **Campaña.** Nombre, sesiones, PNJ, lugares y notas, con alias y relaciones.
7. **Puente con Ygdrasil.** Importador en Ygdrasil hacia la colección privada, separada del compendio. Reimportación idempotente: crear copia, actualizar números conservando notas, o reemplazar todo.
8. **Plugin.** Componente de revisión embebible en Ygdrasil, sin ventana independiente: arrastrar o pegar sobre la Libreta con enlace automático, soltar una criatura sobre el modo Mesa para meterla al encuentro, reasignar fragmentos de `sin_clasificar` en un clic y bandeja diferida para revisar después sin bloquear la importación.
9. **Más fuentes.** Adaptadores nuevos según se necesiten: Markdown y bóvedas estilo Obsidian, JSON exportado de VTT y generadores, HTML guardado a mano con Ctrl+S, PDF impreso de otras páginas. Cada adaptador con sus fixtures sintéticos y sus pruebas.

Cada etapa es una rama aparte: `etapa-<número>-<agente>`. Ninguna etapa mete red, navegador, sesión ni ritmo. Las fixtures son sintéticas; las muestras reales, si algún día se quieren, van a `docs/muestras/`, nunca a `fixtures/`.
