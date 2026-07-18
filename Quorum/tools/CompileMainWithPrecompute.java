public class CompileMainWithPrecompute {
    public static void main(String[] args) {
        java.io.File quorumRoot = new java.io.File(System.getProperty("user.dir"));
        java.io.File libraryRoot = new java.io.File(quorumRoot, "Library");
        java.io.File sourceRoot = new java.io.File(quorumRoot, "SourceCode");
        java.io.File mainSource = new java.io.File(sourceRoot, "Main.quorum");

        quorum.Libraries.Language.Compile.Compiler compiler =
            new quorum.Libraries.Language.Compile.Compiler();
        compiler.SetName("Quorum");

        quorum.Libraries.System.File root = new quorum.Libraries.System.File();
        root.SetPath("");
        compiler.SetOutputFolder(root);

        quorum.Libraries.System.File outputLocation = new quorum.Libraries.System.File();
        outputLocation.SetPath("Library/Compiled");
        System.out.println("Output location: " + outputLocation.GetAbsolutePath());

        quorum.Libraries.Language.Compile.Library library =
            new quorum.Libraries.Language.Compile.Library();
        library.SetCachingLibraryOpcodes(false);
        library.SetOutputFolder(outputLocation);

        quorum.Libraries.System.File standardLibraryFolder = new quorum.Libraries.System.File();
        standardLibraryFolder.SetWorkingDirectory(libraryRoot.getAbsolutePath());
        standardLibraryFolder.SetPath("Standard");
        compiler.SetStandardLibraryFolder(standardLibraryFolder);
        library.SetLocation(standardLibraryFolder);
        System.out.println("Standard library: " + standardLibraryFolder.GetAbsolutePath());

        quorum.Libraries.Language.Compile.CompilerErrorManager_ scanErrors = library.Scan();
        if (!scanErrors.IsCompilationErrorFree()) {
            System.out.println(scanErrors.GetCompilerErrorsAsText());
            System.exit(1);
        }

        quorum.Libraries.Containers.Array files = new quorum.Libraries.Containers.Array();
        quorum.Libraries.System.File main = addSourceFile(files, mainSource.getAbsolutePath());
        addSourceTree(files, sourceRoot, main.GetAbsolutePath());

        quorum.Libraries.Language.Compile.CompilerRequest request =
            new quorum.Libraries.Language.Compile.CompilerRequest();
        request.main = main;
        request.files = files;
        request.library = library;
        request.isWebRequest = false;

        quorum.Libraries.Language.Compile.CompilerResult_ result = compiler.Compile(request);
        quorum.Libraries.Language.Compile.CompilerErrorManager_ errors =
            result.Get_Libraries_Language_Compile_CompilerResult__compilerErrorManager_();

        if (errors.IsCompilationErrorFree()) {
            System.out.println("Build Successful");
        } else {
            System.out.println(errors.GetCompilerErrorsAsAccessibleText());
            System.exit(1);
        }
    }

    private static quorum.Libraries.System.File addSourceFile(
        quorum.Libraries.Containers.Array files,
        String absolutePath
    ) {
        quorum.Libraries.System.File file = new quorum.Libraries.System.File();
        file.SetAbsolutePath(absolutePath);
        files.Add(file);
        return file;
    }

    private static void addSourceTree(
        quorum.Libraries.Containers.Array files,
        java.io.File folder,
        String mainPath
    ) {
        java.io.File[] children = folder.listFiles();
        if (children == null) {
            return;
        }

        for (java.io.File child : children) {
            if (child.isDirectory()) {
                addSourceTree(files, child, mainPath);
            } else if (child.getName().endsWith(".quorum")) {
                String path = child.getAbsolutePath();
                if (!path.equalsIgnoreCase(mainPath)) {
                    addSourceFile(files, path);
                }
            }
        }
    }
}
