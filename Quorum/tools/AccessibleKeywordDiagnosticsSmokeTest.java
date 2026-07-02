import quorum.Libraries.Language.Compile.Accessibility.AccessibleTokenDiagnostics;

public class AccessibleKeywordDiagnosticsSmokeTest {
    public static void main(String[] args) {
        String[][] cases = {
            {"outpu", "output"}, {"onn", "on"}, {"crete", "create"},
            {"constnt", "constant"}, {"elseiff", "elseif"}, {"mee", "me"},
            {"untl", "until"}, {"publc", "public"}, {"privte", "private"},
            {"alrt", "alert"}, {"detct", "detect"}, {"alwys", "always"},
            {"chek", "check"}, {"parnt", "parent"}, {"blueprit", "blueprint"},
            {"systm", "system"}, {"iss", "is"}, {"cst", "cast"},
            {"inpt", "input"}, {"sy", "say"}, {"nw", "now"},
            {"whle", "while"}, {"pakage", "package"}, {"tims", "times"},
            {"repea", "repeat"}, {"elze", "else"}, {"retrns", "returns"},
            {"retrn", "return"}, {"adn", "and"}, {"oor", "or"},
            {"undefind", "undefined"}, {"share", "shared"}, {"acton", "action"},
            {"intger", "integer"}, {"numbr", "number"}, {"tet", "text"},
            {"boolen", "boolean"}, {"uze", "use"}, {"nnot", "not"},
            {"modd", "mod"}, {"iff", "if"}, {"edn", "end"},
            {"clas", "class"}, {"tru", "true"}, {"flase", "false"}
        };

        AccessibleTokenDiagnostics diagnostics = new AccessibleTokenDiagnostics();
        int failures = 0;
        for (String[] test : cases) {
            String actual = diagnostics.GetKeywordSuggestion(test[0]);
            if (!test[1].equals(actual)) {
                failures++;
                System.out.println(
                    "FALLO: " + test[0] + " esperaba " + test[1] + " y obtuvo " + actual
                );
            }
        }

        if (failures > 0) {
            throw new AssertionError(failures + " casos fallaron.");
        }
        System.out.println("OK: " + cases.length + " palabras reservadas detectadas.");
    }
}
