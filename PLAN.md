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

## Etapas

1. **Andamio.** CLI, lectura de PDF y texto, salida con sobre privado y todo el texto en `sin_clasificar`. Sin extraer campos.
2. **Ficha.** Extraer campos de ficha desde el PDF impreso. Lo no reconocido sigue en `sin_clasificar`.
3. **Texto pegado.** Extraer campos desde texto pegado a mano, con filtro de ruido para botones y menú.
4. **Criatura.** Extraer el bloque de estadísticas desde el PDF impreso.
5. **Campaña.** Extraer nombre, descripción, sesiones, PNJ, lugares y notas desde texto.
6. **Puente con Ygdrasil.** Formato JSON fijo con su esquema, e importador en Ygdrasil hacia la colección privada, separada del compendio.
7. **Ventana simple.** Arrastrar el archivo, ver qué reconoció y qué quedó en `sin_clasificar`, corregir y guardar. Sin comandos. Si la integración con plugins llega antes, esta etapa se salta y la ventana vive en Ygdrasil.
8. **Plugin.** El núcleo incrustado en Ygdrasil como plugin oficial de importación. Una sola app.
9. **Más fuentes.** Adaptadores nuevos según se necesiten: PDF impreso de otras páginas, archivos descargados de otros programas, notas en Markdown. Cada adaptador con sus fixtures sintéticos y sus pruebas.

Cada etapa es una rama aparte: `etapa-<número>-<agente>`. Ninguna etapa mete red, navegador, sesión ni ritmo.
