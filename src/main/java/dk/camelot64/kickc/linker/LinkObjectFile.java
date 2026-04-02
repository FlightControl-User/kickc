package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.SourceLoader;
import dk.camelot64.kickc.asm.*;
import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.symbols.*;
import dk.camelot64.kickc.model.values.*;
import dk.camelot64.kickc.passes.calcs.PassNCalcCallGraph;

import javax.json.*;
import javax.json.stream.JsonGenerator;
import javax.json.stream.JsonParsingException;
import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Object file generation for compiled source.
 * The file format is JSON.
 */
public class LinkObjectFile extends LinkBase {

    /** Unresolved imported function entry parsed from object-file schema metadata. */
    public static class UnresolvedExtern {

        private final String name;
        private final String typeSignature;

        public UnresolvedExtern(String name, String typeSignature) {
            this.name = name;
            this.typeSignature = typeSignature;
        }

        public String getName() {
            return name;
        }

        public String getTypeSignature() {
            return typeSignature;
        }
    }

    /** The path to the object file. */
    private final Path objectFile;

    /** The JSON object read from the object file. */
    private JsonObject jsonReadObject;

    /** The JSON object builder for creating the object file. */
    private final JsonObjectBuilder objectFileBuilder;

    /**
     * Constructs a new LinkObjectFile instance with the specified program and object file path.
     *
     * @param program the program being linked
     * @param objectFile the path to the object file
     */
    public LinkObjectFile(Program program, Path objectFile) {
        super(program);
        this.objectFile = objectFile;
        this.objectFileBuilder = Json.createObjectBuilder();
    }

    /**
     * Adds the target platform information to the JSON object.
     */
    public void addTargetPlatform() {
        final JsonObjectBuilder jsonPlatformBuilder = Json.createObjectBuilder();
        final TargetPlatform targetPlatform = program.getTargetPlatform();

        jsonPlatformBuilder.add("platform", targetPlatform.getName());
        jsonPlatformBuilder.add("cpu", targetPlatform.getCpu().getName());

        objectFileBuilder.add("target_platform", jsonPlatformBuilder);
    }

    /**
     * Adds the call graph to the JSON object.
     */
    public void addCallGraph() {
        CallGraph callGraph = new PassNCalcCallGraph(program).calculate();

        JsonObjectBuilder procedureBuilder = Json.createObjectBuilder();
        for (String procedureName : callGraph.getProcedures()) {
            JsonArrayBuilder callBuilder = Json.createArrayBuilder();
            ProcedureRef procedureRef = new ProcedureRef(procedureName);
            CallGraph.CallBlock callBlock = callGraph.getCallBlock(procedureRef);
            Procedure procedure = program.getScope().getProcedure(procedureRef);
            if (!procedure.isAsmImportLibraryProcedure()) {
                if (callBlock != null) {
                    for (CallGraph.CallBlock.Call call : callBlock.getCalls()) {
                        ProcedureRef procedureRefCalled = call.getProcedure();
                        if (procedureRefCalled != null) {
                            Procedure procedureCalled = program.getScope().getProcedure(procedureRefCalled);
                            String procedureNameCalled = procedureCalled.getProcedureLibraryAndFullName();
                            callBuilder.add(procedureNameCalled);
                        }
                    }
                }
                procedureBuilder.add(procedureName, callBuilder);
            }
        }
        objectFileBuilder.add("call_graph", procedureBuilder);
    }

    /**
     * Generates the JSON object for the reserved zero-page within the object file.
     *
     * @return the JSON object builder for the reserved zero-page.
     */
    public JsonArrayBuilder jsonZpReserved() {
        return Json.createArrayBuilder(program.getReservedZps());
    }

    /**
     * Generates the JSON object for the zero-page variables in the specified scope.
     *
     * @param scopeRef the reference to the scope
     * @return the JSON object builder for the zero-page variables
     */
    public JsonObjectBuilder jsonScopeZpUsage(ScopeRef scopeRef) {
        JsonObjectBuilder jsonZpBuilder = Json.createObjectBuilder();
        JsonObjectBuilder jsonZpFields = Json.createObjectBuilder();

        Scope scope = program.getScope().getScope(scopeRef);
        List<String> added = new ArrayList<>();
        Collection<Variable> scopeVars = scope.getAllVariables(false);
        for (Variable scopeVar : scopeVars) {
            Registers.Register register = scopeVar.getAllocation();
            if (register != null && !scopeVar.isKindConstant()) {
                if (Registers.RegisterType.ZP_MEM.equals(register.getType())) {
                    Registers.RegisterZpMem registerZp = (Registers.RegisterZpMem) register;
                    String asmName = scopeVar.getAsmName();
                    if (asmName != null && !added.contains(asmName) && !program.getReservedZps().contains(registerZp.getZp())) {
                        added.add(asmName);
                        JsonArrayBuilder jsonZpProperties = Json.createArrayBuilder();
                        jsonZpProperties.add(registerZp.getZp());
                        jsonZpProperties.add(registerZp.getBytes());
                        jsonZpProperties.add(register.isAddressHardcoded());
                        jsonZpFields.add(asmName.replace("$", scopeVar.getScope().getLocalName() + "__"), jsonZpProperties);
                    }
                }
            }
        }

        jsonZpBuilder.add("zp_fields", jsonZpFields);
        return jsonZpBuilder;
    }

    /**
     * Adds the library name to the JSON object.
     *
     * @param libraryName the name of the library to add
     */
    public void addLibrary(String libraryName) {
        if (libraryName != null)
            objectFileBuilder.add("library", libraryName);
    }

    /**
     * Adds the upstart assembly code to the JSON object.
     */
    public void addUpstart() {
        String asmUpstart = "";
        final TargetPlatform targetPlatform = program.getTargetPlatform();

        final TargetCpu targetCpu = program.getTargetCpu();
        if (!targetCpu.equals(TargetCpu.DEFAULT))
            asmUpstart += new AsmSetCpu(targetCpu).getAsm();

        if(!program.isAsmExportLibrary() || (program.isAsmExportLibrary() && !targetPlatform.isDefaultLinkScriptFile())) {
            // If the output isn't a library or if it is a library but requiring the default link script file ...
            String linkScriptBody = targetPlatform.getLinkScriptBody();
            String outputFileName = program.getOutputFileManager().getBinaryOutputFile().getFileName().toString();
            linkScriptBody = linkScriptBody.replace("%O", outputFileName);
            linkScriptBody = linkScriptBody.replace("%_O", outputFileName.toLowerCase());
            linkScriptBody = linkScriptBody.replace("%^O", outputFileName.toUpperCase());
            String entryName = program.getStartProcedure().getFullName();
            linkScriptBody = linkScriptBody.replace("%E", entryName);
            Number startAddress = program.getTargetPlatform().getStartAddress();
            if (startAddress != null)
                linkScriptBody = linkScriptBody.replace("%P", AsmFormat.getAsmNumber(startAddress));
            asmUpstart += linkScriptBody;
        } else {
            // #820/31 - Generate Code and Data segment stub for libraries,
            // to have a Code and Data segment defined when exporting, but not when importing.
            asmUpstart += "\n" +
                    "   .segmentdef Code\n" +
                    "   .segmentdef Data\n";
        }

        objectFileBuilder.add("asm_upstart", asmUpstart);
    }

    /**
     * Adds reserved zero-page to the JSON object.
     */
    public void addReservedZps() {
        objectFileBuilder.add("zp_reserved", jsonZpReserved());
    }

    /**
     * Adds the global variables to the JSON object.
     *
     * @param asm the assembly program
     */
    public void addGlobals(AsmProgram asm) {
        AsmChunks asmChunksGlobal = new AsmChunks(asm.getChunks()).getChunksScope(ScopeRef.ROOT);
        AsmChunks asmChunksBegin = asmChunksGlobal.getChunksFromSourceTillSource("start-assembler", "constants");
        AsmChunk asmChunkConstants = asmChunksGlobal.getChunkSource("constants");
        AsmChunk asmChunkVariables = asmChunksGlobal.getChunkSource("variables");
        AsmChunks asmChunksEnd = asmChunksGlobal.getChunksFromSourceTillSource("variables-zero-page", "end-assembler");

        JsonObjectBuilder zpBuilder = Json.createObjectBuilder();

        zpBuilder.add("zp", jsonScopeZpUsage(ScopeRef.ROOT));
        if (asmChunksBegin != null)
            zpBuilder.add("asm_begin", asmChunksBegin.toString());
        if (asmChunkConstants != null)
            zpBuilder.add("asm_constants", asmChunkConstants.toString());
        if (asmChunkVariables != null)
            zpBuilder.add("asm_variables", asmChunkVariables.toString());
        if (asmChunksEnd != null)
            zpBuilder.add("asm_end", asmChunksEnd.toString());
        objectFileBuilder.add("globals", zpBuilder);
    }

    /**
     * Adds a procedure to the JSON object.
     *
     * @param asm the assembly program
     * @param scopeRef the reference to the scope of the procedure
     * @param procedure the procedure to add
     */
    public void addProcedure(JsonObjectBuilder proceduresBuilder, AsmProgram asm, ScopeRef scopeRef, Procedure procedure) {
        AsmChunks asmChunksProcedure = new AsmChunks(asm.getChunks()).getChunksScope(scopeRef);
        AsmChunks asmChunksBegin = asmChunksProcedure.getChunksTillSource("constants");
        AsmChunk asmChunkConstants = asmChunksProcedure.getChunkSource("constants");
        AsmChunk asmChunkVariables = asmChunksProcedure.getChunkSource("variables");
        AsmChunks asmChunksEnd = asmChunksProcedure.getChunksFromSourceExclusive("variables-zero-page");

        JsonObjectBuilder procedureBuilder = Json.createObjectBuilder();
        procedureBuilder.add("zp", jsonScopeZpUsage(scopeRef));
        procedureBuilder.add("exported", procedure.isAsmExportLibraryProcedure());
        if(procedure.getInterruptType() != null)
            procedureBuilder.add("interrupt", procedure.getInterruptType() != null);
        if (asmChunksBegin != null)
            procedureBuilder.add("asm_begin", asmChunksBegin.toString());
        if (asmChunkConstants != null)
            procedureBuilder.add("asm_constants", asmChunkConstants.toString());
        if (asmChunkVariables != null)
            procedureBuilder.add("asm_variables", asmChunkVariables.toString());
        if (asmChunksEnd != null)
            procedureBuilder.add("asm_end", asmChunksEnd.toString());
        proceduresBuilder.add(procedure.getLocalName(), procedureBuilder);
    }

    /**
     * Adds all procedures to the JSON object.
     *
     * @param asm the assembly program
     */
    private void addProcedures(AsmProgram asm) {
        JsonObjectBuilder proceduresBuilder = Json.createObjectBuilder();
        for (Procedure procedure : program.getScope().getAllProcedures(false)) {
            if (!procedure.isDeclaredExtern())
                addProcedure(proceduresBuilder, asm, procedure.getRef(), procedure);
        }
        objectFileBuilder.add("procedures", proceduresBuilder);
    }

    /**
     * Add all asm resources that need to be copied to make the library executable.
     * These are asm files or other files that come part as resources supporting the library functionality.
     */
    public void addResources() {
        JsonArrayBuilder resourceBuilder = Json.createArrayBuilder();

        for(Path resourcePath : program.getAsmResourceFiles()) {
            resourceBuilder.add(resourcePath.toString());
        }
        objectFileBuilder.add("resources", resourceBuilder);
    }

    /**
     * Generates the object file in JSON format.
     *
     * @param asm the assembly program
     */
    public void generateObjectFile(AsmProgram asm) {
        addTargetPlatform();
        addLibrary(program.getAsmExportLibraryLabel());
        addUpstart();
        addReservedZps();
        addCallGraph();
        addGlobals(asm);
        addProcedures(asm);
        addResources();

        Map<String, Object> config = Map.of(JsonGenerator.PRETTY_PRINTING, true);
        JsonWriterFactory writerFactory = Json.createWriterFactory(config);

        try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(objectFile.toFile()));
             JsonWriter jsonWriter = writerFactory.createWriter(bos)) {

            JsonObject jsonObject = objectFileBuilder.build();
            jsonWriter.writeObject(jsonObject);
        } catch (CompileError | IOException | JsonParsingException e) {
            throw new CompileError("Error generating object file " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parses the library information from the JSON object.
     *
     * @return the link library
     */
    public LinkLibrary parseLibrary() {
        try {
            return new LinkLibrary(jsonReadObject.getString("library", null), program);
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing target platform " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parses the upstart code from the JSON object.
     *
     * @return the link upstart code
     */
    public LinkUpstart parseUpstart() {
        try {
            return new LinkUpstart(jsonReadObject.getString("asm_upstart", null));
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing upstart section " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parses the target platform information from the JSON object.
     *
     * @return the link platform
     */
    public LinkPlatform parseTargetPlatform() {
        try {
            final JsonObject jsonTargetPlatform = jsonReadObject.getJsonObject("target_platform");
            return new LinkPlatform(jsonTargetPlatform.getString("platform"));
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing target platform " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parses the procedure calls from the JSON object.
     *
     * @param linkProcedures the link procedures
     * @param linkLibrary the link library
     * @return the link procedure calls
     */
    public LinkProcedureCalls parseProcedureCalls(LinkProcedures linkProcedures, LinkLibrary linkLibrary) {
        LinkProcedureCalls procedureCalls = new LinkProcedureCalls();
        try {
            final JsonObject jsonCallGraph = jsonReadObject.getJsonObject("call_graph");
            for (String procedureName : jsonCallGraph.keySet()) {
                LinkProcedure callerProcedure = linkProcedures.getProcedure(procedureName, linkLibrary.getLibraryName());
                if (callerProcedure != null) {
                    final JsonArray jsonCalls = jsonCallGraph.getJsonArray(procedureName);
                    LinkProcedures calledProcedures = new LinkProcedures(program);
                    for (int i = 0; i < jsonCalls.size(); i++) {
                        String calledProcedureJson = jsonCalls.getString(i);
                        String[] parts = calledProcedureJson.split("\\.");
                        String calledProcedureName, calledLibraryName;
                        if (parts.length == 1) {
                            calledProcedureName = parts[0];
                            calledLibraryName = linkLibrary.getLibraryName();
                        } else {
                            calledLibraryName = parts[0];
                            calledProcedureName = parts[1];
                        }
                        String jsonProcedureName = ((calledLibraryName == null) ? "" : calledLibraryName + ".") + calledProcedureName;
                        LinkProcedure linkProcedure = linkProcedures.getProcedureCalled(calledProcedureName, calledLibraryName, linkLibrary.getLibraryName());
                        if (linkProcedure != null) {
                            calledProcedures.addProcedure(linkProcedure);
                            if (!jsonProcedureName.equals(linkProcedure.getLinkProcedureLibraryName())) {
                                throw new CompileError("Error parsing procedure calls. Conflict in procedure: " + calledProcedureName + "; " + linkProcedure.getLinkProcedureLibraryName() + "\n");
                            }
                        } else {
                            throw new CompileError("Error parsing procedure calls. Called procedure not found: " + calledProcedureName + ", library =" + linkLibrary.getLibraryName() + "\n");
                        }
                    }
                    procedureCalls.addProcedureCalls(callerProcedure.getLinkProcedureLibraryName(), calledProcedures);
                } else {
                    throw new CompileError("Error parsing procedure calls. Caller procedure not found:" + procedureName + ", library =" + linkLibrary.getLibraryName() + "\n");
                }
            }
            return procedureCalls;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedure calls " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parses the zero-page variables from the JSON object.
     *
     * @param jsonZp the JSON object for zero-page variables
     * @return the link zero-pages
     */
    public LinkZpVariables parseZpFields(JsonObject jsonZp, LinkLibrary linkLibrary) {
        LinkZpVariables linkZpVariables = new LinkZpVariables();
        final JsonObject jsonZpFields = jsonZp.getJsonObject("zp_fields");
        for (String zpName : jsonZpFields.keySet()) {
            JsonArray jsonZpProperties = jsonZpFields.getJsonArray(zpName);
            int address = jsonZpProperties.getInt(0);
            int bytes = jsonZpProperties.getInt(1);
            boolean hardcoded = jsonZpProperties.getBoolean(2);
            linkZpVariables.addLinkZpVariable(zpName, new LinkZpVariable(linkLibrary, zpName, address, bytes, hardcoded));
        }
        return linkZpVariables;
    }

    /**
     * Parses reserved zero-page
     */
    private LinkZpAddresses parseZpAddresses(JsonArray jsonZpAddresses) {
        LinkZpAddresses linkZpAddresses = new LinkZpAddresses();
        for(int i = 0; i < jsonZpAddresses.size(); i++) {
            linkZpAddresses.addLinkZpAddress(jsonZpAddresses.getInt(i));
        }
        return linkZpAddresses;
    }

    /**
     * Returns the reserved zero-page addresses from the zp_reserved json array.
     * @return the link  reserved zero-page addresses
     */
    public LinkZpAddresses parseReservedZpAddresses() {
        final JsonArray jsonReservedZpAddresses = jsonReadObject.getJsonArray("zp_reserved");
        return parseZpAddresses(jsonReservedZpAddresses);
    }

    /**
     * Parses unresolved imported-function metadata from the JSON object.
     *
     * @return the unresolved imported-function entries in declaration order
     */
    public List<UnresolvedExtern> parseUnresolvedExterns() {
        List<UnresolvedExtern> unresolvedExterns = new ArrayList<>();
        try {
            final JsonArray jsonUnresolvedExterns = jsonReadObject.getJsonArray("unresolved_externs");
            if (jsonUnresolvedExterns == null) {
                return unresolvedExterns;
            }
            for (int i = 0; i < jsonUnresolvedExterns.size(); i++) {
                final JsonObject jsonUnresolvedExtern = jsonUnresolvedExterns.getJsonObject(i);
                unresolvedExterns.add(new UnresolvedExtern(
                        jsonUnresolvedExtern.getString("name"),
                        jsonUnresolvedExtern.getString("type_signature", null)
                ));
            }
            return unresolvedExterns;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing unresolved externs " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parses procedure ABI metadata from the JSON object.
     */
    private LinkProcedure.ProcedureAbi parseProcedureAbi(JsonObject jsonAbi) {
        final String callingConvention = jsonAbi.getString("calling_convention", null);
        final List<LinkProcedure.ProcedureAbi.AbiBinding> params = new ArrayList<>();
        final JsonArray jsonParams = jsonAbi.getJsonArray("params");
        if (jsonParams != null) {
            for (int i = 0; i < jsonParams.size(); i++) {
                params.add(parseAbiBinding(jsonParams.getJsonObject(i)));
            }
        }
        final JsonObject jsonReturns = jsonAbi.getJsonObject("returns");
        final LinkProcedure.ProcedureAbi.AbiBinding returns = jsonReturns == null ? null : parseAbiBinding(jsonReturns);
        return new LinkProcedure.ProcedureAbi(callingConvention, params, returns);
    }

    /**
     * Parses a single ABI register binding from the JSON object.
     */
    private LinkProcedure.ProcedureAbi.AbiBinding parseAbiBinding(JsonObject jsonBinding) {
        return new LinkProcedure.ProcedureAbi.AbiBinding(
                jsonBinding.getString("name", null),
                jsonBinding.getString("type", null),
                jsonBinding.getString("register", null),
                jsonBinding.getInt("size", 0)
        );
    }

    /**
     * Parses the procedures from the JSON object.
     *
     * @param linkLibrary the link library
     * @return the link procedures
     */
    public LinkProcedures parseProcedures(LinkLibrary linkLibrary) {
        LinkProcedures procedures = new LinkProcedures(program);
        try {
            final JsonObject jsonProcedures = jsonReadObject.getJsonObject("procedures");
            for (String procedureName : jsonProcedures.keySet()) {
                final JsonObject jsonProcedure = jsonProcedures.getJsonObject(procedureName);

                final boolean isExported = jsonProcedure.getBoolean("exported", false);
                final boolean isInterrupt = jsonProcedure.getBoolean( "interrupt", false);
                LinkProcedure linkProcedure = new LinkProcedure(procedureName, linkLibrary.getLibraryName());
                linkProcedure.setExported(isExported);
                linkProcedure.setInterrupt(isInterrupt);

                final JsonObject jsonZp = jsonProcedure.getJsonObject("zp");
                linkProcedure.setZpVariables(parseZpFields(jsonZp, linkLibrary));

                linkProcedure.setAsmBegin(jsonProcedure.getString("asm_begin", ""));
                linkProcedure.setAsmConstants(jsonProcedure.getString("asm_constants", ""));
                linkProcedure.setAsmVariables(jsonProcedure.getString("asm_variables", ""));
                linkProcedure.setAsmEnd(jsonProcedure.getString("asm_end", ""));
                if (jsonProcedure.containsKey("abi") && !jsonProcedure.isNull("abi")) {
                    linkProcedure.setAbi(parseProcedureAbi(jsonProcedure.getJsonObject("abi")));
                }

                procedures.addProcedure(linkProcedure);
            }
            return procedures;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedures " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parses the global variables from the JSON object.
     *
     * @param linkLibrary the link library
     * @return the link globals
     */
    public LinkGlobals parseGlobals(LinkLibrary linkLibrary) {
        LinkGlobals globals = new LinkGlobals(program);
        try {
            final JsonObject jsonGlobals = jsonReadObject.getJsonObject("globals");

            final JsonObject jsonZp = jsonGlobals.getJsonObject("zp");
            globals.setLinkZpVariables(parseZpFields(jsonZp, linkLibrary));

            globals.setAsmBegin(jsonGlobals.getString("asm_begin", ""));
            globals.setAsmConstants(jsonGlobals.getString("asm_constants", ""));
            globals.setAsmVariables(jsonGlobals.getString("asm_variables", ""));
            globals.setAsmEnd(jsonGlobals.getString("asm_end", ""));
            return globals;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing globals " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parse the resource files from the JSON object.
     *
     * @return the list of resource file paths.
     */
    public List<Path> parseResources() {
        List<Path> linkResources = new ArrayList<>();
        try {
            final JsonArray jsonResources = jsonReadObject.getJsonArray("resources");
            for(int i = 0; i < jsonResources.size(); i++) {
                linkResources.add(Paths.get(jsonResources.getString(i)));
            }
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing resource files " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
        return linkResources;
    }

    /**
     * Reads the object file and parses the JSON content.
     */
    public void readObjectFile() {
        try {
            File objectFileFound = SourceLoader.loadFile(objectFile.toFile().toString(), null, null);
            if (objectFileFound != null) {
                JsonReader jsonReader = Json.createReader(new BufferedInputStream(new FileInputStream(objectFileFound)));
                jsonReadObject = jsonReader.readObject();
            } else {
                throw new CompileError("Error object file not found! " + objectFile.toFile().getName() + "\n");
            }
        } catch (CompileError | IOException | JsonParsingException e) {
            throw new CompileError("Error opening object file " + objectFile.toFile().getName() + "\n" + e.getMessage());
        }
    }
}
