# Editor Accesible de Quorum

Aplicacion grafica que utiliza `AccessibleAnalyzer` desde la libreria estandar
de Quorum.

## Ejecutar

Desde PowerShell:

```powershell
cd ruta\del\repositorio\Quorum\AccessibleEditor
.\run.bat
```

El script intenta usar Java en este orden:

1. Variable `QUORUM_JAVA`, si existe.
2. Variable `JAVA_HOME`, si existe.
3. Java incluido en Quorum Studio, si esta instalado.
4. Comando `java` del `PATH`.

Para compilar la interfaz se puede usar:

```powershell
.\build.bat
```

Si la compilacion de programas Quorum necesita ASM y no esta instalado en la
ruta de Quorum Studio, definir:

```powershell
$env:QUORUM_ASM_JAR = "ruta\al\asm-all-5.2.jar"
```

## Atajos

- `Ctrl+O`: abrir archivo.
- `Ctrl+S`: guardar archivo.
- `F4`: ir al error seleccionado.
- `F5`: analizar el codigo.
- `F6`: leer el error seleccionado y mover el foco a su linea y columna.
- `F7`: seleccionar el siguiente error.
- `F8`: guardar y compilar.
- `F9`: guardar, compilar y ejecutar.
- `F10`: activar o desactivar la lectura de la posicion del cursor.
- `F11`: volver a escuchar el resultado de la ultima compilacion.
- `F12`: aplicar la correccion sugerida al error seleccionado y volver a analizar.
- `Alt+E`: pestana de errores.
- `Alt+T`: pestana de tokens.
- `Alt+R`: pestana del arbol sintactico.
- `Alt+D`: pestana de salida de compilacion y ejecucion.

La lista de errores mueve el cursor a la linea y columna correspondientes. Al
presionar `Enter` sobre un error, el editor recibe el foco y selecciona la
ubicacion indicada.

Cuando se usa `F6`, primero se lee el mensaje completo y despues el foco pasa al
editor en la linea y columna del error. Esto permite comenzar a corregir sin
buscar manualmente la ubicacion. La palabra erronea queda seleccionada de forma
exacta. Al escribir se reemplaza solamente esa palabra. `F12` realiza ese
reemplazo automaticamente cuando el mensaje contiene una sugerencia.

La pestana `Salida` muestra el resultado de la compilacion y la ejecucion. El
editor copia las librerias necesarias al directorio `Run` del programa. `F8`
anuncia por voz el resultado y `F11` permite escucharlo nuevamente.
