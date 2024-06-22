package dk.camelot64.kickc.model.linker;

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
import java.util.*;

/**
 * Object file generation for compiled source.
 * The file format is JSON.
 */
public class LinkObjectFile extends LinkBase {

    ScopeRef currentScope = ScopeRef.ROOT;

    Path objectFile;
    JsonReader jsonReader;
    JsonObject jsonReadObject;

    JsonObjectBuilder objectFileBuilder;
    JsonObjectBuilder proceduresBuilder;

//    public static Integer zpInit = 0;

    public LinkObjectFile(Program program, Path objectFile) {
        super(program);
        this.objectFile = objectFile;
        this.proceduresBuilder = Json.createObjectBuilder();
        this.objectFileBuilder = Json.createObjectBuilder();
    }


    public void addTargetPlatform() {
        final JsonObjectBuilder jsonPlatformBuilder = Json.createObjectBuilder();
        final JsonArrayBuilder jsonZPBuilder = Json.createArrayBuilder();
        final TargetPlatform targetPlatform = program.getTargetPlatform();

        jsonPlatformBuilder.add("platform", targetPlatform.getName());
        jsonPlatformBuilder.add("cpu", targetPlatform.getCpu().getName());
        for (Integer zp : targetPlatform.getReservedZps()) {
            jsonZPBuilder.add(zp);
        }
        jsonPlatformBuilder.add("zp_reserved", jsonZPBuilder);

        objectFileBuilder.add("target_platform", jsonPlatformBuilder);
    }

    public void addCallGraph() {
        CallGraph callGraph = new PassNCalcCallGraph(program).calculate();

        JsonObjectBuilder procedureBuilder = Json.createObjectBuilder();
        for (String procedureName : callGraph.getProcedures()) {
            JsonArrayBuilder callBuilder = Json.createArrayBuilder();
            ProcedureRef procedureRef = new ProcedureRef(procedureName);
            CallGraph.CallBlock callBlock = callGraph.getCallBlock(procedureRef);
            Procedure procedure = program.getScope().getProcedure(procedureRef);
            if (!procedure.isAsmImportLibrary()) {
                if(callBlock != null) {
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


    public JsonObjectBuilder jsonLiveRangeEquivalenceClasses() {

        JsonObjectBuilder jsonLrecBuilder = Json.createObjectBuilder();

        LiveRangeEquivalenceClassSet liveRangeEquivalenceClassSet = program.getLiveRangeEquivalenceClassSet();
        if(liveRangeEquivalenceClassSet != null) {
            Integer maxZP = 0;
            for(LiveRangeEquivalenceClass liveRangeEquivalenceClass : liveRangeEquivalenceClassSet.getEquivalenceClasses()) {
                Registers.Register register = liveRangeEquivalenceClass.getRegister();
                if(register != null && Registers.RegisterType.ZP_MEM == register.getType()) {
                    List<VariableRef> lrecVarsRef = liveRangeEquivalenceClass.getVariables();
                    Map<String,ArrayList<String>> procedureVars = new HashMap<>();
                    JsonObjectBuilder jsonProcedureBuilder = Json.createObjectBuilder();
                    for(VariableRef variableRef : lrecVarsRef) {
                        String procedureName = variableRef.getScopeNames();
                        if(procedureVars.get(procedureName) == null) {
                            procedureVars.put(procedureName, new ArrayList<>());
                        }
                        ArrayList<String> fieldList = procedureVars.get(procedureName);
                        String fieldName = variableRef.getLocalNameUnversioned();
                        if(!fieldList.contains(fieldName))
                            fieldList.add(fieldName);
                    }
                    for(String procedureName : procedureVars.keySet()) {
                        JsonArrayBuilder jsonLrecArray = Json.createArrayBuilder();
                        for(String fieldName : procedureVars.get(procedureName)) {
                            jsonLrecArray.add(AsmFormat.asmFix2(fieldName, procedureName));
                        }
                        jsonProcedureBuilder.add(procedureName, jsonLrecArray);
                    }
                    Integer ZP = ((Registers.RegisterZpMem) register).getZp();
                    jsonLrecBuilder.add(ZP.toString(),jsonProcedureBuilder);
                }
            }
        }
        return jsonLrecBuilder;
    }

    public JsonObjectBuilder jsonZp(ScopeRef scopeRef) {

        JsonObjectBuilder jsonZPBuilder = Json.createObjectBuilder();
        JsonObjectBuilder jsonZPFields = Json.createObjectBuilder();

        Scope scope = program.getScope().getScope(scopeRef);
        Set<String> added = new LinkedHashSet<>();
        LinkedHashMap<Integer, Integer> addedZp = new LinkedHashMap<>();
        Collection<Variable> scopeConstants = scope.getAllConstants(false);

        // Add labels for memory variables without data
        int Zp = 0;
        Collection<Variable> scopeVars = scope.getAllVariables(false);
        for (Variable scopeVar : scopeVars) {
            Registers.Register register = scopeVar.getAllocation();
            if (register != null) {
                if (Registers.RegisterType.ZP_MEM.equals(register.getType())) {
                    Registers.RegisterZpMem registerZp = (Registers.RegisterZpMem) register;
                    String asmName = scopeVar.getAsmName();
                    if (asmName != null && !added.contains(asmName) && !registerZp.isAddressHardcoded()) {
                        added.add(asmName);
                        JsonArrayBuilder jsonZpProperties = Json.createArrayBuilder();
                        jsonZpProperties.add(registerZp.getZp());
                        jsonZpProperties.add(registerZp.getBytes());
                        jsonZPFields.add(asmName.replace("$", scopeVar.getScope().getLocalName() + "__"), jsonZpProperties);
                    }
                }
            }
        }

        jsonZPBuilder.add("zp_size", Zp);
        jsonZPBuilder.add("zp_fields", jsonZPFields);

        return jsonZPBuilder;
    }

    public void addLibrary(String libraryName) {
        if(libraryName != null)
            objectFileBuilder.add("library", libraryName);
    }

    public void addUpstart() {

        String asmUpstart = "";
        final TargetPlatform targetPlatform = program.getTargetPlatform();

        // Add Target CPU - if it is not the default
        final TargetCpu targetCpu = program.getTargetCpu();
        if (!targetCpu.equals(TargetCpu.DEFAULT))
            asmUpstart += new AsmSetCpu(targetCpu).getAsm();

        String linkScriptBody = "";
        linkScriptBody += targetPlatform.getLinkScriptBody();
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

    public void addLiveRangeEquivalenceClasses() {
        objectFileBuilder.add("LREC", jsonLiveRangeEquivalenceClasses());
    }

    public void addGlobals(AsmProgram asm) {

        AsmChunks asmChunksGlobal = new AsmChunks(asm.getChunks()).getChunksScope(ScopeRef.ROOT);
        AsmChunks asmChunksBegin = asmChunksGlobal.getChunksFromSourceTillSource("start-assembler", "constants");
        AsmChunk asmChunkConstants = asmChunksGlobal.getChunkSource("constants");
        AsmChunk asmChunkVariables = asmChunksGlobal.getChunkSource("variables");
        AsmChunks asmChunksEnd = asmChunksGlobal.getChunksFromSourceTillSource("variables-zero-page", "end-assembler");

        JsonObjectBuilder zpBuilder = Json.createObjectBuilder();

        zpBuilder.add("zp", jsonZp(ScopeRef.ROOT));
        if (asmChunksBegin != null)
            zpBuilder.add("asm_begin", asmChunksBegin.toString());
        if(asmChunkConstants != null)
            zpBuilder.add("asm_constants", asmChunkConstants.toString());
        if(asmChunkVariables != null)
            zpBuilder.add("asm_variables", asmChunkVariables.toString());
        if (asmChunksEnd != null)
            zpBuilder.add("asm_end", asmChunksEnd.toString());
        objectFileBuilder.add("globals", zpBuilder);
    }

    public void addProcedure(AsmProgram asm, ScopeRef scopeRef, Procedure procedure) {

        AsmChunks asmChunksProcedure = new AsmChunks(asm.getChunks()).getChunksScope(scopeRef);
        AsmChunks asmChunksBegin = asmChunksProcedure.getChunksTillSource("constants");
        AsmChunk asmChunkConstants = asmChunksProcedure.getChunkSource("constants");
        AsmChunk asmChunkVariables = asmChunksProcedure.getChunkSource("variables");
        AsmChunks asmChunksEnd = asmChunksProcedure.getChunksFromSourceExclusive("variables-zero-page");

        JsonObjectBuilder procedureBuilder = Json.createObjectBuilder();
        // Add procedure to the json list with its ZP labels.
        procedureBuilder.add("zp", jsonZp(scopeRef));
        procedureBuilder.add("exported", procedure.isAsmExportLibrary());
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

    private void addProcedures(AsmProgram asm) {
        for(Procedure procedure: program.getScope().getAllProcedures(false)) {
            if(!procedure.isDeclaredExtern())
                addProcedure(asm, procedure.getRef(), procedure);
        }
        objectFileBuilder.add("procedures", proceduresBuilder);
    }

    public void generateObjectFile(AsmProgram asm) {

        addTargetPlatform();
        addLibrary(program.getAsmLibraryLabel());
        addUpstart();
//        addLiveRangeEquivalenceClasses();
        addCallGraph();
        addGlobals(asm);
        addProcedures(asm);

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

    public LinkLibrary parseLibrary() {
        try {
            return new LinkLibrary(jsonReadObject.getString("library", null), program);
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing target platform " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkInit parseInit() {
        try {
            return new LinkInit(jsonReadObject.getString("asm_init", null));
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing init section " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkUpstart parseUpstart() {
        try {
            return new LinkUpstart(jsonReadObject.getString("asm_upstart", null));
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing upstart section " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkPlatform parseTargetPlatform() {
        try {
            final JsonObject jsonTargetPlatform = jsonReadObject.getJsonObject("target_platform");
            return new LinkPlatform(jsonTargetPlatform.getString("platform"));
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing target platform " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkProcedureCalls parseProcedureCalls(LinkProcedures linkProcedures, LinkLibrary linkLibrary) {
        LinkProcedureCalls procedureCalls = new LinkProcedureCalls();
        try {
            final JsonObject jsonCallGraph = jsonReadObject.getJsonObject("call_graph");
            for (String procedureName : jsonCallGraph.keySet()) {
                LinkProcedure callerProcedure = linkProcedures.getProcedure(procedureName, linkLibrary.getLibraryName());
                if(callerProcedure != null) {
                    final JsonArray jsonCalls = jsonCallGraph.getJsonArray(procedureName);
                    LinkProcedures calledProcedures = new LinkProcedures(program);
                    for (int i = 0; i < jsonCalls.size(); i++) {
                        String calledProcedureJson = jsonCalls.getString(i);
                        String[] parts = calledProcedureJson.split("\\.");
                        String calledProcedureName, calledLibraryName;
                        if(parts.length == 1) {
                            calledProcedureName = parts[0];
                            calledLibraryName = linkLibrary.getLibraryName();
                        } else {
                            calledLibraryName = parts[0];
                            calledProcedureName = parts[1];
                        }
                        String jsonProcedureName = ((calledLibraryName==null)?"":calledLibraryName+".")+calledProcedureName;
                        LinkProcedure linkProcedure = linkProcedures.getProcedureCalled(calledProcedureName, calledLibraryName, linkLibrary.getLibraryName());
                        if (linkProcedure != null) {
                            calledProcedures.addProcedure(linkProcedure);
                            if(!jsonProcedureName.equals(linkProcedure.getLinkProcedureLibraryName())) {
                                throw new CompileError("Error parsing procedure calls. Conflict in procedure: " + calledProcedureName + "; " + linkProcedure.getLinkProcedureLibraryName() + "\n");
                            }
                        }
                        else
                            throw new CompileError("Error parsing procedure calls. Called procedure not found: " + calledProcedureName + ", library =" + linkLibrary.getLibraryName() + "\n");
                    }
                    procedureCalls.addProcedureCalls(callerProcedure, calledProcedures);
                } else
                    throw new CompileError("Error parsing procedure calls. Caller procedure not found:" + procedureName + ", library =" + linkLibrary.getLibraryName() + "\n");
            }
            return procedureCalls;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedure calls " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkZeroPages parseZp(JsonObject jsonZp) {
        LinkZeroPages linkZeroPages = new LinkZeroPages();
        final JsonObject jsonZpFields = jsonZp.getJsonObject("zp_fields");
        for (String zpName : jsonZpFields.keySet()) {
            JsonArray jsonZpProperties = jsonZpFields.getJsonArray(zpName);
//            linkZPHashMap.put(zpName, new LinkZP(jsonZpProperties.getInt(0), jsonZpProperties.getInt(1) ));
            int zp = jsonZpProperties.getInt(0);
            int bytes = jsonZpProperties.getInt(1);
            linkZeroPages.addLinkZeroPage(zpName, new LinkZeroPage(zp, bytes));
        }
//        linkProcedure.setZPSize(jsonZp.getInt("zp_size"));

        return linkZeroPages;
    }

    public LinkProcedures parseProcedures(LinkLibrary linkLibrary) {
        LinkProcedures procedures = new LinkProcedures(program);
        try {
            final JsonObject jsonProcedures = jsonReadObject.getJsonObject("procedures");
            for (String procedureName : jsonProcedures.keySet()) {
                final JsonObject jsonProcedure = jsonProcedures.getJsonObject(procedureName);

                final boolean isExported = jsonProcedure.getBoolean("exported");
                LinkProcedure linkProcedure = new LinkProcedure(procedureName, linkLibrary.getLibraryName(), isExported);

                final JsonObject jsonZp = jsonProcedure.getJsonObject("zp");
                linkProcedure.setZPs(parseZp(jsonZp));

                linkProcedure.setAsmBegin(jsonProcedure.getString("asm_begin", ""));
                linkProcedure.setAsmConstants(jsonProcedure.getString("asm_constants", ""));
                linkProcedure.setAsmVariables(jsonProcedure.getString("asm_variables", ""));
                linkProcedure.setAsmEnd(jsonProcedure.getString("asm_end", ""));

                procedures.addProcedure(linkProcedure);
            }
            return procedures;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedure calls " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkGlobals parseGlobals(LinkLibrary linkLibrary) {
        LinkGlobals globals = new LinkGlobals(program);
        try {
            final JsonObject jsonGlobals = jsonReadObject.getJsonObject("globals");
//            globals.setZPSize(jsonZp.getInt("zp_size"));

            final JsonObject jsonZp = jsonGlobals.getJsonObject("zp");
            globals.setZPs(parseZp(jsonZp));

            globals.setAsmBegin(jsonGlobals.getString("asm_begin", ""));
            globals.setAsmConstants(jsonGlobals.getString("asm_constants", ""));
            globals.setAsmVariables(jsonGlobals.getString("asm_variables", ""));
            globals.setAsmEnd(jsonGlobals.getString("asm_end", ""));
            return globals;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedure calls " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public void readObjectFile() {
        try {
            File objectFileFound = SourceLoader.loadFile(objectFile.toFile().toString(), null, null);
            if(objectFileFound != null) {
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
