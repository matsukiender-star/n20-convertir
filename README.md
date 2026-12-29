# n20-convertir

No abre páginas: convierte archivos que la persona ya guardó a mano.

Convierte en `.json` un PDF o un texto guardado previamente, por ejemplo con Imprimir → Guardar como PDF o pegando texto en un `.txt`. Sin sesión, sin cookies, sin peticiones, sin ritmo. Kotlin, escritorio, sin red.

## Uso

```
n20-convertir <archivo> --tipo ficha|campania|criatura --autor "<quien la creó>" --salida carpeta/ [--sistema dnd5e]
```

El formato se deduce de la extensión: `.pdf` o `.txt`. `--tipo` y `--autor` son obligatorios; sin autor no se escribe el archivo. `--sistema` es opcional y de fábrica va `generico`.

La salida va a `fichas/`, `campanias/` o `criaturas/` dentro de la carpeta de salida, con el sobre privado: `private: true`, `redistribuible: false`, fuente, licencia y autor. En esta etapa todo el texto va a `sin_clasificar`; la extracción de campos llega en etapas siguientes.

## Desarrollo

```
./gradlew test
```

Las pruebas usan fixtures sintéticos y no necesitan red.

El plan por etapas está en [PLAN.md](PLAN.md) y las reglas para agentes en [AGENTS.md](AGENTS.md). Ver [docs/LEGAL.md](docs/LEGAL.md).

Software libre bajo GPL-3.0, ver [LICENSE](LICENSE).
