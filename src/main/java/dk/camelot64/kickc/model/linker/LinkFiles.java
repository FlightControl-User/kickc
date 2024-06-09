package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class LinkFiles {
    Map<String, LinkProcedures> procedures;
    Map<String, String> libraries;
    Map<String, LinkGlobals> globals;
    Map<String, String> init;
    Map<String, String> upstart;

    public LinkFiles() {
        procedures = new HashMap<>();
        libraries = new HashMap<>();
        globals = new HashMap<>();
        init = new HashMap<>();
        upstart = new HashMap<>();
    }

    public void addFile(String fileName, String init, String upstart, LinkProcedures procedures, LinkGlobals globals, String libraryName) {
        this.globals.put(fileName, globals);
        this.procedures.put(fileName, procedures);
        this.libraries.put(fileName, libraryName);
        this.init.put(fileName, init);
        this.upstart.put(fileName, upstart);
    }

    public LinkProcedures getProcedures(String fileName) {
        return procedures.get(fileName);
    }

    public LinkGlobals getGlobals(String fileName) {
        return globals.get(fileName);
    }

    public String getLibraryName(String fileName) {
        return libraries.get(fileName);
    }

    public Set<String> getFileNames() {
        return procedures.keySet();
    }

    public String getInit(String fileName) {
        return init.get(fileName);
    }

    public String getUpstart(String fileName) {
        return upstart.get(fileName);
    }
}
