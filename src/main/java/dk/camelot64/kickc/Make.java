package dk.camelot64.kickc;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

public class Make {

    final private String makefile;
    final private HashMap<String, String> defines;

    public Make(String makefile) {
        this.makefile = makefile;
        this.defines = new HashMap<>();
    }

    public List<Path> Parse() {
        return Parse("");
    }

    public List<Path> Parse(String sourceDir) {
        List<Path> processFiles = new ArrayList<Path>();
        try (BufferedReader reader = new BufferedReader(new FileReader(makefile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // TODO: Sven. Some rudimentary makefile parsing. Can be improved later.
                if (!line.isEmpty() && !line.isBlank() && !line.startsWith("#")) {
                    if (line.startsWith("-D")) {
                        String defineSymbol = line.substring(2); // Extract the define symbol after -D
                        defines.put(defineSymbol, "");
                    } else if (line.toLowerCase().endsWith(".c") || line.toLowerCase().endsWith(".o")) {
                        Path path = Paths.get(FileNameUtils.adjustPath(sourceDir + "/" + line));
                        processFiles.add(path);
                    } else {
                        System.err.println("Unsupported make file " + makefile);
                        return null;
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading make file " + makefile + ", " + e.getMessage());
            return null;
        }
        return processFiles;
    }

    public HashMap<String, String> getDefines() {
        return defines;
    }
}
