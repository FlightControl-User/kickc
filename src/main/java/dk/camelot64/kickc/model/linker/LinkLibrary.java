package dk.camelot64.kickc.model.linker;

public class LinkLibrary {
    private String libraryName;

    public LinkLibrary(String libraryName) {
        this.libraryName = libraryName;
    }

    public String getLibraryName() {
        return libraryName;
    }

    public String toString() {
        return libraryName;
    }
}
