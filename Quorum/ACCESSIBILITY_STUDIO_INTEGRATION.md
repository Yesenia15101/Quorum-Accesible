# Integracion del analizador accesible con Quorum Studio

## Estado actual

La logica de analisis ya no depende de la terminal. Se encuentra en la libreria
estandar y puede ser utilizada por Quorum Studio:

- `Libraries.Language.Compile.Accessibility.AccessibleAnalyzer`
- `Libraries.Language.Compile.Accessibility.AccessibleAnalysisResult`
- `Libraries.Language.Compile.Accessibility.AccessibleErrorTranslator`
- `Libraries.Language.Compile.Accessibility.AccessibleSyntaxTreePrinter`

`Main.quorum` solamente presenta el resultado en consola y activa la voz cuando
el usuario solicita `-speak-errors`.

## API compartida

Para analizar un archivo guardado:

```quorum
AccessibleAnalyzer analyzer
AccessibleAnalysisResult result = analyzer:Analyze(file)
```

Para analizar texto que todavia esta abierto en el editor:

```quorum
AccessibleAnalyzer analyzer
AccessibleAnalysisResult result = analyzer:Analyze(editorText, file)
```

La segunda variante es la recomendada para Quorum Studio porque no obliga al
usuario a guardar antes de analizar.

## Informacion disponible

```quorum
result:GetTokenCount()
result:GetTokens()
result:GetSyntaxTree()
result:GetErrors()
result:HasLexicalErrors()
result:HasSyntaxErrors()
result:WasSyntaxAnalysisAttempted()
result:IsSuccessful()
```

Si `HasLexicalErrors()` devuelve `true`, Studio no debe intentar presentar un
arbol sintactico. El analizador ya detiene internamente el parser.

## Componentes de Studio identificados

La instalacion compilada contiene estas clases:

- `Libraries.Development.Environment.Studio.Build.BuildManager`
- `Libraries.Development.Environment.Studio.Behaviors.SetErrorsBehavior`
- `Libraries.Development.Environment.Studio.Interface.ErrorTab`
- `Libraries.Development.Environment.Studio.Interface.OutputTab`
- `Libraries.Development.Environment.Studio.Behaviors.JumpToErrorBehavior`

`BuildManager` expone:

```quorum
OutputErrors(BuildInformation information, CompilerErrorManager errors, text message)
```

`ErrorTab` expone:

```quorum
Empty()
AddError(CompilerError error)
```

`OutputTab` expone:

```quorum
Empty()
Append(text value)
```

## Integracion recomendada en el codigo fuente de Studio

1. Obtener el texto del editor y el archivo asociado.
2. Ejecutar `AccessibleAnalyzer:Analyze(editorText, file)`.
3. Enviar `result:GetErrors()` al flujo existente de `SetErrorsBehavior`.
4. Mostrar `result:GetTokens()` en una pestana de salida.
5. Mostrar `result:GetSyntaxTree()` solamente si no hay errores lexicos.
6. Al seleccionar un error, usar los datos originales de `CompilerError` para
   mover el cursor a su linea y columna.
7. Para voz, leer `result:GetErrors():GetFirstAccessibleErrorAsSpeechText()`
   mediante `Libraries.Sound.Speech`.

Ejemplo conceptual:

```quorum
AccessibleAnalyzer analyzer
AccessibleAnalysisResult result = analyzer:Analyze(editorText, file)

ErrorTab errors = outputTabs:GetErrorTab()
errors:Empty()

Iterator<CompilerError> iterator = result:GetErrors():GetIterator()
repeat while iterator:HasNext()
    errors:AddError(iterator:Next())
end

OutputTab output = outputTabs:GetOutputTab()
output:Append(result:GetTokens())

if not result:HasLexicalErrors()
    output:Append(result:GetSyntaxTree())
end
```

## Limitacion actual

La instalacion en `C:\Program Files\QuorumStudio` solo contiene clases
compiladas. Para agregar botones, menus o modificar `BuildManager`, se necesita
el repositorio fuente de Quorum Studio. No se deben parchear manualmente sus
archivos `.class`.
