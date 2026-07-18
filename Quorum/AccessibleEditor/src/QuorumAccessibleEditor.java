import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.ListSelectionEvent;
import javax.swing.filechooser.FileNameExtensionFilter;

import quorum.Libraries.Containers.Iterator_;
import quorum.Libraries.Language.Compile.Accessibility.AccessibleAnalysisResult_;
import quorum.Libraries.Language.Compile.Accessibility.AccessibleAnalyzer;
import quorum.Libraries.Language.Compile.CompilerError;
import quorum.Libraries.Language.Compile.CompilerErrorManager_;
import quorum.Libraries.Sound.Speech;

public class QuorumAccessibleEditor extends JFrame {
    private static final String JAVA_EXE = resolveJavaExecutable();
    private static final String COMPILER_MAIN =
        "quorum.Libraries.Language.Compile.Main";
    private final JTextArea editor = new JTextArea();
    private final JTextArea tokens = createResultArea("Tokens del analisis lexico");
    private final JTextArea tree = createResultArea("Arbol del analisis sintactico");
    private final JTextArea console = createResultArea("Salida de compilacion y ejecucion");
    private final DefaultListModel<ErrorItem> errorModel = new DefaultListModel<>();
    private final JList<ErrorItem> errors = new JList<>(errorModel);
    private final JLabel status = new JLabel("Listo. Abra un archivo o escriba codigo Quorum.");
    private final AccessibleAnalyzer analyzer = new AccessibleAnalyzer();
    private final List<ErrorItem> currentErrors = new ArrayList<>();
    private final Timer cursorSpeechTimer;
    private final ThreadPoolExecutor speechExecutor = new ThreadPoolExecutor(
        1,
        1,
        0L,
        TimeUnit.MILLISECONDS,
        new LinkedBlockingQueue<>(),
        runnable -> {
            Thread thread = new Thread(runnable, "quorum-accessible-speech");
            thread.setDaemon(true);
            return thread;
        }
    );

    private File currentFile;
    private boolean cursorSpeechEnabled;
    private String lastCompilerAnnouncement =
        "Todavia no se ha realizado una compilacion.";

    public QuorumAccessibleEditor() {
        super("Editor Accesible de Quorum");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 650));
        setSize(1180, 800);
        setLocationRelativeTo(null);

        configureEditor();
        configureErrors();
        cursorSpeechTimer = new Timer(300, event -> {
            if (cursorSpeechEnabled) {
                requestSpeech(getCaretContext());
            }
        });
        cursorSpeechTimer.setRepeats(false);
        editor.addCaretListener(event -> {
            if (cursorSpeechEnabled && editor.hasFocus()) {
                cursorSpeechTimer.restart();
            }
        });
        setJMenuBar(null);

        JPanel toolbar = createToolbar();
        JTabbedPane results = createResultsTabs();

        JSplitPane split = new JSplitPane(
            JSplitPane.VERTICAL_SPLIT,
            new JScrollPane(editor),
            results
        );
        split.setResizeWeight(0.62);
        split.setDividerLocation(470);
        split.setOneTouchExpandable(true);
        split.getAccessibleContext().setAccessibleName("Separador entre editor y resultados");

        status.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        status.getAccessibleContext().setAccessibleName("Estado del analisis");

        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        installShortcuts();
        loadInitialExample();
    }

    private void configureEditor() {
        editor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 17));
        editor.setTabSize(4);
        editor.setLineWrap(false);
        editor.getAccessibleContext().setAccessibleName("Editor de codigo Quorum");
        editor.getAccessibleContext().setAccessibleDescription(
            "Area principal para escribir o corregir codigo. Use F5 para analizar."
        );
    }

    private void configureErrors() {
        errors.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        errors.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        errors.getAccessibleContext().setAccessibleName("Lista de errores");
        errors.getAccessibleContext().setAccessibleDescription(
            "Seleccione un error para mover el cursor a su linea y columna."
        );
        errors.addListSelectionListener(this::errorSelected);
    }

    private JPanel createToolbar() {
        JPanel panel = new JPanel();
        panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        panel.add(createButton("Abrir", KeyEvent.VK_A, "Ctrl+O", e -> openFile()));
        panel.add(createButton("Guardar", KeyEvent.VK_G, "Ctrl+S", e -> saveFile()));
        panel.add(createButton("Analizar", KeyEvent.VK_N, "F5", e -> analyze()));
        panel.add(createButton("Leer error", KeyEvent.VK_L, "F6", e -> speakSelectedError()));
        panel.add(createButton("Siguiente error", KeyEvent.VK_S, "F7", e -> selectNextError()));
        panel.add(createButton("Ir al error", KeyEvent.VK_I, "F4", e -> goToSelectedError()));
        panel.add(createButton("Voz del cursor", KeyEvent.VK_V, "F10", e -> toggleCursorSpeech()));
        panel.add(createButton("Leer compilacion", KeyEvent.VK_R, "F11", e -> speakCompilerResult()));
        panel.add(createButton("Corregir", KeyEvent.VK_O, "F12", e -> applySuggestedCorrection()));
        panel.add(createButton("Compilar", KeyEvent.VK_C, "F8", e -> compileCode()));
        panel.add(createButton("Ejecutar", KeyEvent.VK_J, "F9", e -> runCode()));

        panel.getAccessibleContext().setAccessibleName("Barra de acciones");
        return panel;
    }

    private JButton createButton(
        String text,
        int mnemonic,
        String shortcut,
        java.awt.event.ActionListener listener
    ) {
        JButton button = new JButton(text);
        button.setMnemonic(mnemonic);
        button.addActionListener(listener);
        button.setToolTipText(text + " (" + shortcut + ")");
        button.getAccessibleContext().setAccessibleName(text);
        button.getAccessibleContext().setAccessibleDescription(
            text + ". Atajo de teclado " + shortcut + "."
        );
        return button;
    }

    private JTabbedPane createResultsTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Errores", new JScrollPane(errors));
        tabs.addTab("Tokens", new JScrollPane(tokens));
        tabs.addTab("Arbol sintactico", new JScrollPane(tree));
        tabs.addTab("Salida", new JScrollPane(console));
        tabs.setMnemonicAt(0, KeyEvent.VK_E);
        tabs.setMnemonicAt(1, KeyEvent.VK_T);
        tabs.setMnemonicAt(2, KeyEvent.VK_R);
        tabs.setMnemonicAt(3, KeyEvent.VK_D);
        tabs.getAccessibleContext().setAccessibleName("Resultados del analisis");
        return tabs;
    }

    private static JTextArea createResultArea(String accessibleName) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
        area.getAccessibleContext().setAccessibleName(accessibleName);
        return area;
    }

    private void installShortcuts() {
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_O, KeyEvent.CTRL_DOWN_MASK), "open", this::openFile);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK), "save", this::saveFile);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "analyze", this::analyze);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F6, 0), "speak", this::speakSelectedError);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F7, 0), "nextError", this::selectNextError);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F4, 0), "goToError", this::goToSelectedError);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F10, 0), "cursorSpeech", this::toggleCursorSpeech);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "compilerResult", this::speakCompilerResult);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F12, 0), "applyCorrection", this::applySuggestedCorrection);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F8, 0), "compile", this::compileCode);
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0), "run", this::runCode);
        errors.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "goToError");
        errors.getActionMap().put("goToError", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                goToSelectedError();
            }
        });
    }

    private void bind(KeyStroke key, String name, Runnable action) {
        getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
        getRootPane().getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    private void loadInitialExample() {
        editor.setText(
            "class Ejemplo\n" +
            "    action Main\n" +
            "        output \"Hola desde el editor accesible\"\n" +
            "    end\n" +
            "end\n"
        );
        editor.setCaretPosition(0);
    }

    private void openFile() {
        JFileChooser chooser = createFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            currentFile = chooser.getSelectedFile();
            editor.setText(Files.readString(currentFile.toPath(), StandardCharsets.UTF_8));
            editor.setCaretPosition(0);
            setTitle("Editor Accesible de Quorum - " + currentFile.getName());
            setStatus("Archivo abierto: " + currentFile.getAbsolutePath());
            editor.requestFocusInWindow();
        } catch (Exception error) {
            showError("No se pudo abrir el archivo: " + error.getMessage());
        }
    }

    private boolean saveFile() {
        if (currentFile == null) {
            JFileChooser chooser = createFileChooser();
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return false;
            }
            currentFile = ensureQuorumExtension(chooser.getSelectedFile());
        }

        try {
            Files.writeString(currentFile.toPath(), editor.getText(), StandardCharsets.UTF_8);
            setTitle("Editor Accesible de Quorum - " + currentFile.getName());
            setStatus("Archivo guardado: " + currentFile.getAbsolutePath());
            return true;
        } catch (Exception error) {
            showError("No se pudo guardar el archivo: " + error.getMessage());
            return false;
        }
    }

    private void analyze() {
        analyze(true);
    }

    private void analyze(boolean announceResult) {
        try {
            File analysisFile = currentFile != null
                ? currentFile
                : new File(System.getProperty("user.dir"), "CodigoSinGuardar.quorum");

            quorum.Libraries.System.File quorumFile = new quorum.Libraries.System.File();
            quorumFile.SetAbsolutePath(analysisFile.getAbsolutePath());

            AccessibleAnalysisResult_ result = analyzer.Analyze(editor.getText(), quorumFile);
            tokens.setText(result.GetTokens());
            tokens.setCaretPosition(0);
            tree.setText(result.WasSyntaxAnalysisAttempted() ? result.GetSyntaxTree() : "");
            tree.setCaretPosition(0);
            loadErrors(result.GetErrors());

            if (result.HasLexicalErrors()) {
                String message =
                    "Analisis lexico con " + currentErrors.size() +
                    " errores. El analisis sintactico no se ejecuto.";
                setStatus(message);
                if (announceResult) {
                    requestSpeech(message + " Presione F6 para escuchar el primer error.");
                }
            } else if (result.HasSyntaxErrors()) {
                String message =
                    "El analisis encontro " + currentErrors.size() + " errores.";
                setStatus(message);
                if (announceResult) {
                    requestSpeech(message + " Presione F6 para escuchar el primer error.");
                }
            } else if (result.IsSuccessful()) {
                String message =
                    "Codigo correcto. " + result.GetTokenCount() +
                    " tokens y arbol sintactico disponibles.";
                setStatus(message);
                if (announceResult) {
                    requestSpeech(
                        "Codigo correcto. El analisis lexico y sintactico no encontro errores."
                    );
                }
            }

            if (!currentErrors.isEmpty()) {
                errors.setSelectedIndex(0);
                errors.requestFocusInWindow();
            }
        } catch (Exception error) {
            showError("No se pudo completar el analisis: " + error.getMessage());
        }
    }

    private void loadErrors(CompilerErrorManager_ manager) {
        errorModel.clear();
        currentErrors.clear();
        if (manager == null) {
            return;
        }

        Iterator_ iterator = manager.GetIterator();
        while (iterator.HasNext()) {
            CompilerError error = (CompilerError) iterator.Next();
            String message = manager.GetAccessibleMessage(error);
            ErrorItem item = new ErrorItem(error, message);
            currentErrors.add(item);
            errorModel.addElement(item);
        }
    }

    private void errorSelected(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }
        ErrorItem item = errors.getSelectedValue();
        if (item == null) {
            return;
        }
        moveCaretTo(item.error);
        setStatus(item.message);
    }

    private void moveCaretTo(CompilerError error) {
        try {
            int index = error.GetIndex();
            if (index >= 0
                && index < editor.getDocument().getLength()
                && indexMatchesLocation(index, error)) {
                int end = Math.max(index + 1, error.GetIndexEnd() + 1);
                editor.select(index, Math.min(end, editor.getDocument().getLength()));
                return;
            }

            int line = error.GetLineNumber();
            int column = error.GetColumnNumber();
            int safeLine = Math.max(1, line);
            int offset = editor.getLineStartOffset(Math.min(safeLine - 1, editor.getLineCount() - 1));
            int lineEnd = editor.getLineEndOffset(Math.min(safeLine - 1, editor.getLineCount() - 1));
            offset = Math.min(offset + Math.max(0, column - 1), lineEnd);
            int selectionEnd = Math.min(offset + 1, Math.max(offset, lineEnd - 1));
            editor.select(offset, selectionEnd);
        } catch (Exception ignored) {
            // Keep focus in the error list even if the location is unavailable.
        }
    }

    private boolean indexMatchesLocation(int index, CompilerError error) {
        try {
            int lineIndex = editor.getLineOfOffset(index);
            int lineStart = editor.getLineStartOffset(lineIndex);
            int column = index - lineStart + 1;
            return lineIndex + 1 == error.GetLineNumber()
                && column == error.GetColumnNumber();
        } catch (Exception ignored) {
            return false;
        }
    }

    private void goToSelectedError() {
        ErrorItem item = errors.getSelectedValue();
        if (item == null) {
            setStatus("No hay un error seleccionado.");
            return;
        }
        moveCaretTo(item.error);
        editor.requestFocusInWindow();
        setStatus(
            "Cursor ubicado en linea " + item.error.GetLineNumber() +
            ", columna " + item.error.GetColumnNumber() + ". " + item.message
        );
    }

    private void speakSelectedError() {
        ErrorItem item = errors.getSelectedValue();
        if (item == null) {
            setStatus("No hay un error seleccionado para leer.");
            return;
        }

        goToSelectedError();
        String selected = editor.getSelectedText();
        String selectionMessage = selected == null || selected.isBlank()
            ? ""
            : " Se selecciono solamente el texto " + selected +
                ". Puede escribir para reemplazarlo o presionar F12 para aplicar la correccion sugerida.";
        requestSpeech(item.message + selectionMessage + " " + getCaretContext());
        setStatus("Error leido y cursor ubicado: " + item.message);
    }

    private void applySuggestedCorrection() {
        ErrorItem item = errors.getSelectedValue();
        if (item == null) {
            requestSpeech("No hay un error seleccionado para corregir.");
            return;
        }

        List<String> quoted = getQuotedParts(item.message);
        if (quoted.size() < 2) {
            requestSpeech(
                "Este error no tiene una correccion automatica. Use F6 para escuchar su ubicacion."
            );
            return;
        }

        String original = quoted.get(0);
        String replacement = quoted.get(quoted.size() - 1);
        int start = item.error.GetIndex();
        int end = item.error.GetIndexEnd() + 1;
        if (start < 0 || end <= start || end > editor.getDocument().getLength()) {
            requestSpeech("No se pudo determinar con seguridad el texto que debe corregirse.");
            return;
        }

        try {
            String current = editor.getText(start, end - start);
            if (!current.equals(original)) {
                requestSpeech(
                    "El codigo cambio desde el ultimo analisis. Presione F5 antes de corregir."
                );
                return;
            }
            editor.replaceRange(replacement, start, end);
            editor.setCaretPosition(start + replacement.length());
            analyze(false);
            if (currentErrors.isEmpty()) {
                requestSpeech(
                    "Correccion aplicada. Se reemplazo " + original + " por " +
                    replacement + ". El analisis no encontro errores."
                );
            } else {
                requestSpeech(
                    "Correccion aplicada. Se reemplazo " + original + " por " +
                    replacement + ". Todavia hay " + currentErrors.size() +
                    " errores. Presione F6 para escuchar el error seleccionado."
                );
            }
        } catch (Exception error) {
            requestSpeech("No se pudo aplicar la correccion: " + error.getMessage());
        }
    }

    private List<String> getQuotedParts(String message) {
        List<String> parts = new ArrayList<>();
        int position = 0;
        while (position < message.length()) {
            int start = message.indexOf('\'', position);
            if (start < 0) {
                break;
            }
            int end = message.indexOf('\'', start + 1);
            if (end < 0) {
                break;
            }
            parts.add(message.substring(start + 1, end));
            position = end + 1;
        }
        return parts;
    }

    private void toggleCursorSpeech() {
        cursorSpeechEnabled = !cursorSpeechEnabled;
        String message = cursorSpeechEnabled
            ? "Lectura del cursor activada."
            : "Lectura del cursor desactivada.";
        setStatus(message);
        requestSpeech(message);
    }

    private String getCaretContext() {
        try {
            int position = editor.getSelectionStart() != editor.getSelectionEnd()
                ? editor.getSelectionStart()
                : editor.getCaretPosition();
            int lineIndex = editor.getLineOfOffset(position);
            int lineStart = editor.getLineStartOffset(lineIndex);
            int lineEnd = editor.getLineEndOffset(lineIndex);
            String lineText = editor.getText(lineStart, lineEnd - lineStart)
                .replace("\r", "")
                .replace("\n", "");
            int column = position - lineStart + 1;
            String current = "fin de linea";
            if (position < editor.getDocument().getLength() && position < lineEnd) {
                char character = editor.getText(position, 1).charAt(0);
                current = Character.isWhitespace(character)
                    ? "espacio"
                    : "caracter " + character;
            }
            return "Cursor en linea " + (lineIndex + 1) + ", columna " + column +
                ", " + current + ". Texto de la linea: " + lineText + ".";
        } catch (Exception error) {
            return "No se pudo obtener el contexto del cursor.";
        }
    }

    private void requestSpeech(String text) {
        speechExecutor.getQueue().clear();
        speechExecutor.execute(() -> {
            Speech speech = new Speech();
            if (speech.CanSetVolume()) {
                speech.SetVolume(1.0);
            }
            if (speech.CanSetSpeed()) {
                speech.SetSpeed(0.45);
            }
            speech.Say(text, true);
        });
    }

    private void speakCompilerResult() {
        requestSpeech(lastCompilerAnnouncement);
        setStatus(lastCompilerAnnouncement);
    }

    private void selectNextError() {
        if (errorModel.isEmpty()) {
            setStatus("No hay errores para recorrer.");
            return;
        }
        int next = errors.getSelectedIndex() + 1;
        if (next >= errorModel.size()) {
            next = 0;
        }
        errors.setSelectedIndex(next);
        errors.ensureIndexIsVisible(next);
        errors.requestFocusInWindow();
    }

    private void compileCode() {
        if (!saveBeforeBuild() || !validateBeforeBuild()) {
            return;
        }
        lastCompilerAnnouncement = "La compilacion esta en proceso.";
        requestSpeech(lastCompilerAnnouncement);
        String programName = getProgramName();
        File workingDirectory = currentFile.getParentFile();
        File jar = new File(workingDirectory, "Run\\" + programName + ".jar");
        long compileStarted = System.currentTimeMillis();
        console.setText("");
        runProcess(
            createCompileCommand(programName),
            workingDirectory,
            "Compilando " + currentFile.getName(),
            exitCode -> {
                if (exitCode == 0 && isFreshBuild(jar, compileStarted)) {
                    installRuntimeDependencies(jar.getParentFile());
                    lastCompilerAnnouncement =
                        "Compilacion satisfactoria. El programa no contiene errores de compilacion.";
                    setStatus(lastCompilerAnnouncement + " Archivo: " + jar.getAbsolutePath());
                    requestSpeech(lastCompilerAnnouncement);
                } else {
                    lastCompilerAnnouncement =
                        "La compilacion fallo y no genero el programa ejecutable.";
                    setStatus(lastCompilerAnnouncement + " Revise la pestana Salida.");
                    requestSpeech(lastCompilerAnnouncement);
                }
            }
        );
    }

    private void runCode() {
        if (!saveBeforeBuild() || !validateBeforeBuild()) {
            return;
        }
        String programName = getProgramName();
        File workingDirectory = currentFile.getParentFile();
        File jar = new File(workingDirectory, "Run\\" + programName + ".jar");
        console.setText("");
        long compileStarted = System.currentTimeMillis();

        runProcess(
            createCompileCommand(programName),
            workingDirectory,
            "Compilando antes de ejecutar " + currentFile.getName(),
            exitCode -> {
                if (exitCode == 0 && isFreshBuild(jar, compileStarted)) {
                    installRuntimeDependencies(jar.getParentFile());
                    executeJar(jar, workingDirectory);
                } else {
                    setStatus("No se pudo ejecutar porque la compilacion no genero el archivo jar.");
                }
            }
        );
    }

    private void executeJar(File jar, File workingDirectory) {
        runProcess(
            List.of(
                JAVA_EXE,
                "-jar",
                jar.getAbsolutePath()
            ),
            workingDirectory,
            "Ejecutando " + jar.getName(),
            null
        );
    }

    private boolean saveBeforeBuild() {
        if (!saveFile() || currentFile == null || !currentFile.exists()) {
            setStatus("Guarde el archivo antes de compilar o ejecutar.");
            return false;
        }
        return true;
    }

    private boolean validateBeforeBuild() {
        try {
            quorum.Libraries.System.File quorumFile = new quorum.Libraries.System.File();
            quorumFile.SetAbsolutePath(currentFile.getAbsolutePath());

            AccessibleAnalysisResult_ result = analyzer.Analyze(editor.getText(), quorumFile);
            tokens.setText(result.GetTokens());
            tokens.setCaretPosition(0);
            tree.setText(result.WasSyntaxAnalysisAttempted() ? result.GetSyntaxTree() : "");
            tree.setCaretPosition(0);
            loadErrors(result.GetErrors());

            if (result.IsSuccessful()) {
                return true;
            }

            setStatus(
                "La compilacion se detuvo: corrija los " + currentErrors.size() +
                " errores mostrados."
            );
            lastCompilerAnnouncement =
                "La compilacion se detuvo porque el analisis encontro " +
                currentErrors.size() + " errores.";
            requestSpeech(
                lastCompilerAnnouncement +
                " Presione F6 para escuchar el error seleccionado."
            );
            if (!currentErrors.isEmpty()) {
                errors.setSelectedIndex(0);
                errors.requestFocusInWindow();
            }
            return false;
        } catch (Exception error) {
            showError("No se pudo validar el codigo antes de compilar: " + error.getMessage());
            return false;
        }
    }

    private boolean isFreshBuild(File jar, long compileStarted) {
        // Windows file timestamps can have less precision than System.currentTimeMillis().
        return jar.exists() && jar.lastModified() >= compileStarted - 2000;
    }

    private String getProgramName() {
        String name = currentFile.getName();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private List<String> createCompileCommand(String programName) {
        File quorumFolder = getQuorumFolder();
        String classpath = createCompilerClasspath(quorumFolder);

        return List.of(
            JAVA_EXE,
            "-cp",
            classpath,
            COMPILER_MAIN,
            "-name",
            programName,
            "-compile",
            currentFile.getAbsolutePath(),
            "-library",
            new File(quorumFolder, "Library").getAbsolutePath(),
            "-accessible-errors"
        );
    }

    private void installRuntimeDependencies(File runFolder) {
        try {
            File quorumFolder = getQuorumFolder();
            Files.createDirectories(runFolder.toPath());
            Files.copy(
                new File(new File(quorumFolder, "Run"), "QuorumStandardLibrary.jar").toPath(),
                new File(runFolder, "QuorumStandardLibrary.jar").toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING
            );
            Files.copy(
                new File(new File(quorumFolder, "Run"), "QuorumStandardPlugins.jar").toPath(),
                new File(runFolder, "QuorumStandardPlugins.jar").toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING
            );
        } catch (Exception error) {
            appendConsole(
                "No se pudieron copiar las dependencias de ejecucion: " +
                error.getMessage() + System.lineSeparator()
            );
        }
    }

    private static String resolveJavaExecutable() {
        String configured = System.getenv("QUORUM_JAVA");
        if (configured != null && !configured.isBlank()) {
            return configured;
        }

        String javaHome = System.getenv("JAVA_HOME");
        if (javaHome != null && !javaHome.isBlank()) {
            File executable = new File(
                new File(javaHome, "bin"),
                isWindows() ? "java.exe" : "java"
            );
            if (executable.exists()) {
                return executable.getAbsolutePath();
            }
        }

        File studioJava = new File(
            "C:\\Program Files\\QuorumStudio\\Java\\jdk\\bin\\java.exe"
        );
        if (studioJava.exists()) {
            return studioJava.getAbsolutePath();
        }

        return "java";
    }

    private static File getQuorumFolder() {
        return new File(System.getProperty("user.dir")).getParentFile();
    }

    private static String createCompilerClasspath(File quorumFolder) {
        List<String> entries = new ArrayList<>();
        File runFolder = new File(quorumFolder, "Run");
        entries.add(new File(runFolder, "Quorum.jar").getAbsolutePath());
        entries.add(new File(runFolder, "QuorumStandardLibrary.jar").getAbsolutePath());
        entries.add(new File(runFolder, "QuorumStandardPlugins.jar").getAbsolutePath());

        File asm = findAsmJar(quorumFolder);
        if (asm != null) {
            entries.add(asm.getAbsolutePath());
        }

        return String.join(File.pathSeparator, entries);
    }

    private static File findAsmJar(File quorumFolder) {
        String configured = System.getenv("QUORUM_ASM_JAR");
        if (configured != null && !configured.isBlank()) {
            File file = new File(configured);
            if (file.exists()) {
                return file;
            }
        }

        File repoRoot = quorumFolder.getParentFile();
        File repoDependency = new File(
            repoRoot,
            "QuorumTomcat" + File.separator + "dependencies" +
            File.separator + "libraries" + File.separator + "asm-all-5.2.jar"
        );
        if (repoDependency.exists()) {
            return repoDependency;
        }

        File studioDependency = new File(
            "C:\\Program Files\\QuorumStudio\\libraries\\asm-all-5.2.jar"
        );
        if (studioDependency.exists()) {
            return studioDependency;
        }

        return null;
    }

    private static boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("win");
    }

    private void runProcess(
        List<String> command,
        File workingDirectory,
        String activity,
        java.util.function.IntConsumer completed
    ) {
        setStatus(activity + "...");
        appendConsole(activity + System.lineSeparator());

        new SwingWorker<Integer, String>() {
            @Override
            protected Integer doInBackground() throws Exception {
                ProcessBuilder builder = new ProcessBuilder(command);
                builder.directory(workingDirectory);
                builder.redirectErrorStream(true);
                Process process = builder.start();
                try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)
                )) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        publish(line);
                    }
                }
                return process.waitFor();
            }

            @Override
            protected void process(List<String> lines) {
                for (String line : lines) {
                    appendConsole(line + System.lineSeparator());
                }
            }

            @Override
            protected void done() {
                try {
                    int exitCode = get();
                    setStatus(
                        exitCode == 0
                            ? activity + " finalizado correctamente."
                            : activity + " termino con errores."
                    );
                    if (completed != null) {
                        completed.accept(exitCode);
                    }
                } catch (Exception error) {
                    showError("No se pudo iniciar el proceso: " + error.getMessage());
                }
            }
        }.execute();
    }

    private void appendConsole(String text) {
        console.append(text);
        console.setCaretPosition(console.getDocument().getLength());
    }

    private JFileChooser createFileChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Archivos Quorum (*.quorum)", "quorum"));
        chooser.getAccessibleContext().setAccessibleName("Selector de archivo Quorum");
        return chooser;
    }

    private File ensureQuorumExtension(File file) {
        if (file.getName().toLowerCase().endsWith(".quorum")) {
            return file;
        }
        return new File(file.getParentFile(), file.getName() + ".quorum");
    }

    private void setStatus(String message) {
        status.setText(message);
        status.getAccessibleContext().setAccessibleDescription(message);
    }

    private void showError(String message) {
        setStatus(message);
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private static final class ErrorItem {
        private final CompilerError error;
        private final String message;

        private ErrorItem(CompilerError error, String message) {
            this.error = error;
            this.message = message;
        }

        @Override
        public String toString() {
            return message;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The default Swing look and feel remains usable.
            }
            new QuorumAccessibleEditor().setVisible(true);
        });
    }
}
