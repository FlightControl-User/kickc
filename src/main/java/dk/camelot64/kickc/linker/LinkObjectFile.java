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

    /** The current scope reference. */
    ScopeRef currentScope = ScopeRef.ROOT;

    /** The path to the object file. */
    Path objectFile;

    /** The JSON reader for reading the object file. */
    JsonReader jsonReader;

    /** The JSON object read from the object file. */
    JsonObject jsonReadObject;

    /** The JSON object builder for creating the object file. */
    JsonObjectBuilder objectFileBuilder;

    /** The JSON object builder for creating the procedures section. */
    JsonObjectBuilder proceduresBuilder;

    /**
     * Constructs a new LinkObjectFile instance with the specified program and object file path.
     *
     * @param program the program being linked
     * @param objectFile the path to the object file
     */
    public LinkObjectFile(Program program, Path objectFile) {
        super(program);
        this.objectFile = objectFile;
        this.proceduresBuilder = Json.createObjectBuilder();
        this.objectFileBuilder = Json.createObjectBuilder();
    }

    /**
     * Adds the target platform information to the JSON object.
     */
    public void addTargetPlatform() {
        final JsonObjectBuilder jsonPlatformBuilder = Json.createObjectBuilder();
        final JsonArrayBuilder jsonZPBuilder = Json.createArrayBuilder();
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
            if (!procedure.isAsmImportLibrary()) {
                if (callBlock != null) {
                    for (CallGraph.CallBlock.Call call : callBlock.getCalls()) {
                        ProcedureRef procedureRefCalled = call.getProcedure();
                        if (procedureRefCalled != null) {
                            Procedure procedureCalled = program.getScope().getProcedure(procedureRefCalled);
                            String procedureNameCalled = procedureCalled.getCallFullName();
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
     * Generates the JSON object for the live range equivalence classes.
     *
     * @return the JSON object builder for the live range equivalence classes
     */
    public JsonObjectBuilder jsonLiveRangeEquivalenceClasses() {
        JsonObjectBuilder jsonLrecBuilder = Json.createObjectBuilder();

        LiveRangeEquivalenceClassSet liveRangeEquivalenceClassSet = program.getLiveRangeEquivalenceClassSet();
        if (liveRangeEquivalenceClassSet != null) {
            for (LiveRangeEquivalenceClass liveRangeEquivalenceClass : liveRangeEquivalenceClassSet.getEquivalenceClasses()) {
                Registers.Register register = liveRangeEquivalenceClass.getRegister();
                if (register != null && Registers.RegisterType.ZP_MEM == register.getType()) {
                    List<VariableRef> lrecVarsRef = liveRangeEquivalenceClass.getVariables();
                    Map<String, ArrayList<String>> procedureVars = new HashMap<>();
                    JsonObjectBuilder jsonProcedureBuilder = Json.createObjectBuilder();
                    for (VariableRef variableRef : lrecVarsRef) {
                        String procedureName = variableRef.getScopeNames();
                        if (procedureVars.get(procedureName) == null) {
                            procedureVars.put(procedureName, new ArrayList<>());
                        }
                        ArrayList<String> fieldList = procedureVars.get(procedureName);
                        String fieldName = variableRef.getLocalNameUnversioned();
                        if (!fieldList.contains(fieldName))
                            fieldList.add(fieldName);
                    }
                    for (String procedureName : procedureVars.keySet()) {
                        JsonArrayBuilder jsonLrecArray = Json.createArrayBuilder();
                        for (String fieldName : procedureVars.get(procedureName)) {
                            jsonLrecArray.add(AsmFormat.asmFix2(fieldName, procedureName));
                        }
                        jsonProcedureBuilder.add(procedureName, jsonLrecArray);
                    }
                    Integer ZP = ((Registers.RegisterZpMem) register).getZp();
                    jsonLrecBuilder.add(ZP.toString(), jsonProcedureBuilder);
                }
            }
        }
        return jsonLrecBuilder;
    }

    /**
     * Generates the JSON object for the reserved zero page within the object file.
     *
     * @return the JSON object builder for the reserved zero page.
     */
    public JsonArrayBuilder jsonZeroPageReserved() {
        return Json.createArrayBuilder(program.getReservedZps());
    }

    /**
     * Generates the JSON object for the zero page variables in the specified scope.
     *
     * @param scopeRef the reference to the scope
     * @return the JSON object builder for the zero page variables
     */
    public JsonObjectBuilder jsonScopeZeroPageUsage(ScopeRef scopeRef) {
        JsonObjectBuilder jsonZPBuilder = Json.createObjectBuilder();
        JsonObjectBuilder jsonZPFields = Json.createObjectBuilder();

        Scope scope = program.getScope().getScope(scopeRef);
        List<String> added = new ArrayList<>();
        Collection<Variable> scopeVars = scope.getAllVariables(false);
        for (Variable scopeVar : scopeVars) {
            Registers.Register register = scopeVar.getAllocation();
            if (register != null && !scopeVar.isKindConstant()) {
                if (Registers.RegisterType.ZP_MEM.equals(register.getType())) {
                    Registers.RegisterZpMem registerZp = (Registers.RegisterZpMem) register;
                    String asmName = scopeVar.getAsmName();
                    if (asmName != null && !added.contains(asmName)) {
                        added.add(asmName);
                        JsonArrayBuilder jsonZpProperties = Json.createArrayBuilder();
                        jsonZpProperties.add(registerZp.getZp());
                        jsonZpProperties.add(registerZp.getBytes());
                        jsonZpProperties.add(register.isAddressHardcoded());
                        jsonZPFields.add(asmName.replace("$", scopeVar.getScope().getLocalName() + "__"), jsonZpProperties);
                    }
                }
            }
        }

        jsonZPBuilder.add("zp_fields", jsonZPFields);
        return jsonZPBuilder;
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

        objectFileBuilder.add("asm_upstart", asmUpstart);
    }

    /**
     * Adds reserved zero page to the JSON object.
     */
    public void addReservedZps() {
        objectFileBuilder.add("zp_reserved", jsonZeroPageReserved());
    }


    /**
     * Adds the live range equivalence classes to the JSON object.
     */
    public void addLiveRangeEquivalenceClasses() {
        objectFileBuilder.add("LREC", jsonLiveRangeEquivalenceClasses());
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

        zpBuilder.add("zp", jsonScopeZeroPageUsage(ScopeRef.ROOT));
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
    public void addProcedure(AsmProgram asm, ScopeRef scopeRef, Procedure procedure) {
        AsmChunks asmChunksProcedure = new AsmChunks(asm.getChunks()).getChunksScope(scopeRef);
        AsmChunks asmChunksBegin = asmChunksProcedure.getChunksTillSource("constants");
        AsmChunk asmChunkConstants = asmChunksProcedure.getChunkSource("constants");
        AsmChunk asmChunkVariables = asmChunksProcedure.getChunkSource("variables");
        AsmChunks asmChunksEnd = asmChunksProcedure.getChunksFromSourceExclusive("variables-zero-page");

        JsonObjectBuilder procedureBuilder = Json.createObjectBuilder();
        procedureBuilder.add("zp", jsonScopeZeroPageUsage(scopeRef));
        procedureBuilder.add("exported", procedure.isAsmExportLibrary());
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
        for (Procedure procedure : program.getScope().getAllProcedures(false)) {
            if (!procedure.isDeclaredExtern())
                addProcedure(asm, procedure.getRef(), procedure);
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
        addLibrary(program.getAsmLibraryLabel());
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
     * Parses the initialization code from the JSON object.
     *
     * @return the link initialization code
     */
    public LinkInit parseInit() {
        try {
            return new LinkInit(jsonReadObject.getString("asm_init", null));
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing init section " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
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
     * Parses the zero page variables from the JSON object.
     *
     * @param jsonZp the JSON object for zero page variables
     * @return the link zero pages
     */
    public LinkZeroPageVariables parseZpFields(JsonObject jsonZp, LinkLibrary linkLibrary) {
        LinkZeroPageVariables linkZeroPageVariables = new LinkZeroPageVariables();
        final JsonObject jsonZpFields = jsonZp.getJsonObject("zp_fields");
        for (String zpName : jsonZpFields.keySet()) {
            JsonArray jsonZpProperties = jsonZpFields.getJsonArray(zpName);
            int address = jsonZpProperties.getInt(0);
            int bytes = jsonZpProperties.getInt(1);
            boolean hardcoded = jsonZpProperties.getBoolean(2);
            linkZeroPageVariables.addLinkZeroPageVariable(zpName, new LinkZeroPageVariable(linkLibrary, zpName, address, bytes, hardcoded));
        }
        return linkZeroPageVariables;
    }

    /**
     * Parses reserved zero page
     */
    private LinkZeroPageAddresses parseZeroPageAddresses(JsonArray jsonZpAddresses) {
        LinkZeroPageAddresses linkZpAddresses = new LinkZeroPageAddresses();
        for(int i = 0; i < jsonZpAddresses.size(); i++) {
            linkZpAddresses.addLinkZpAddress(jsonZpAddresses.getInt(i));
        }
        return linkZpAddresses;
    }

    /**
     * Returns the reserved zero page addresses from the zp_reserved json array.
     * @return the link  reserved zero page addresses
     */
    public LinkZeroPageAddresses parseReservedZeroPageAddresses() {
        final JsonArray jsonReservedZpAddresses = jsonReadObject.getJsonArray("zp_reserved");
        return parseZeroPageAddresses(jsonReservedZpAddresses);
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
                linkProcedure.setZeroPageVariables(parseZpFields(jsonZp, linkLibrary));

                linkProcedure.setAsmBegin(jsonProcedure.getString("asm_begin", ""));
                linkProcedure.setAsmConstants(jsonProcedure.getString("asm_constants", ""));
                linkProcedure.setAsmVariables(jsonProcedure.getString("asm_variables", ""));
                linkProcedure.setAsmEnd(jsonProcedure.getString("asm_end", ""));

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
            globals.setLinkZeroPages(parseZpFields(jsonZp, linkLibrary));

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
                jsonReader = Json.createReader(new BufferedInputStream(new FileInputStream(objectFileFound)));
                jsonReadObject = jsonReader.readObject();
            } else {
                throw new CompileError("Error object file not found! " + objectFile.toFile().getName() + "\n");
            }
        } catch (CompileError | IOException | JsonParsingException e) {
            throw new CompileError("Error opening object file " + objectFile.toFile().getName() + "\n" + e.getMessage());
        }
    }
}
