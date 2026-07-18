public class StudioAccessibleAnalyzerSmokeTest {
    public static void main(String[] args) {
        String source =
            "class StudioExample\n" +
            "    action Main\n" +
            "        output @\n" +
            "    end\n" +
            "end\n";

        quorum.Libraries.System.File file = new quorum.Libraries.System.File();
        java.io.File sourceFile = args.length > 0
            ? new java.io.File(args[0])
            : new java.io.File(System.getProperty("user.dir"), "StudioExample.quorum");
        file.SetAbsolutePath(sourceFile.getAbsolutePath());

        quorum.Libraries.Language.Compile.Accessibility.AccessibleAnalyzer analyzer =
            new quorum.Libraries.Language.Compile.Accessibility.AccessibleAnalyzer();
        quorum.Libraries.Language.Compile.Accessibility.AccessibleAnalysisResult_ result =
            analyzer.Analyze(source, file);

        System.out.println("Lexical errors: " + result.HasLexicalErrors());
        System.out.println("Syntax attempted: " + result.WasSyntaxAnalysisAttempted());
        System.out.println(result.GetErrors().GetCompilerErrorsAsAccessibleText());
    }
}
