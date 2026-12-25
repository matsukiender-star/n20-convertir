# Plan por etapas

Conversor local, sin red. La frase que no se toca está en `AGENTS.md`.

1. **Andamio.** CLI, lectura de PDF y texto, salida con sobre privado y todo el texto en `sin_clasificar`. Sin extraer campos.
2. **Ficha.** Extraer campos de ficha desde el PDF impreso. Lo no reconocido sigue en `sin_clasificar`.
3. **Texto pegado.** Extraer campos desde texto de campaña pegado a mano.
4. **Criatura.** Extraer el bloque de estadísticas desde el PDF impreso.
5. **Campaña.** Extraer nombre, descripción, sesiones, PNJ, lugares y notas desde texto.

Cada etapa es una rama aparte: `etapa-<número>-<agente>`. Ninguna etapa mete red, navegador, sesión ni ritmo. Interfaz gráfica solo si una etapa futura la agrega aquí primero.
