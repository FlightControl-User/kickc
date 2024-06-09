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
public class LinkObjectFile {

    ScopeRef currentScope = ScopeRef.ROOT;
    Program program;

    Path objectFile;
    JsonReader jsonReader;
    JsonObject jsonReadObject;

    JsonObjectBuilder objectFileBuilder;
    JsonObjectBuilder proceduresBuilder;

    public LinkObjectFile(Program program) {
        this.program = program;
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
                            String procedureNameCalled = procedureRefCalled.getFullName();
                            callBuilder.add(procedureNameCalled);
                        }
                    }
                }
                procedureBuilder.add(procedureName, callBuilder);
            }
        }
        objectFileBuilder.add("call_graph", procedureBuilder);
    }


    public JsonObjectBuilder jsonZp(ScopeRef scopeRef) {

        JsonObjectBuilder globalsZPBuilder = Json.createObjectBuilder();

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
                    if (asmName != null && !added.contains(asmName)) {
                        added.add(asmName);
                        Integer allocatedZp = registerZp.getZp();
                        Integer libraryZp = addedZp.get(allocatedZp);
                        if(!program.getReservedZps().contains(allocatedZp)) {
                            if (libraryZp == null) {
                                libraryZp = Zp;
                                addedZp.put(allocatedZp, libraryZp);
                                Zp += registerZp.getBytes();
                            }
                            globalsZPBuilder.add(asmName.replace("$", scopeVar.getScope().getLocalName() + "__"), libraryZp);
                        }
                    }
                }
            }
        }

        return globalsZPBuilder;
    }

    public void addLibrary(String libraryName) {
        objectFileBuilder.add("library", libraryName);
    }

    public void addInit(AsmChunks asm_init) {
        objectFileBuilder.add("asm_init", asm_init.toString());
    }

    public void addUpstart(AsmChunks asm_upstart) {
        objectFileBuilder.add("asm_upstart", asm_upstart.toString());
    }

    public void addGlobals(ScopeRef currentScope, AsmChunks asmChunksBegin, AsmChunks asmChunksInit, AsmChunks asmChunksData) {
        JsonObjectBuilder zpBuilder = Json.createObjectBuilder();
        zpBuilder.add("zp", jsonZp(currentScope));
        zpBuilder.add("asm_begin", asmChunksBegin.toString());
        zpBuilder.add("asm_init", asmChunksInit.toString());
        zpBuilder.add("asm_data", asmChunksData.toString());
        objectFileBuilder.add("globals", zpBuilder);
    }

    public void addProcedure(ScopeRef currentScope, Procedure procedure, AsmChunks asmChunksBegin, AsmChunks asmChunksZp, AsmChunks asmChunksBody, AsmChunks asmChunksCode) {
        JsonObjectBuilder procedureBuilder = Json.createObjectBuilder();
        // Add procedure to the json list with its ZP labels.
        procedureBuilder.add("zp", jsonZp(currentScope));
        if (asmChunksCode != null)
            procedureBuilder.add("asm_code", asmChunksCode.toString());
        if (asmChunksBegin != null)
            procedureBuilder.add("asm_begin", asmChunksBegin.toString());
        if (asmChunksZp != null)
            procedureBuilder.add("asm_zp", asmChunksZp.toString());
        if (asmChunksBody != null)
            procedureBuilder.add("asm_body", asmChunksBody.toString());
        proceduresBuilder.add(procedure.getLocalName(), procedureBuilder);
    }

    private void addProcedures() {
        objectFileBuilder.add("procedures", proceduresBuilder);
    }

    public void generateObjectFile(Path objectFile) {

        addProcedures();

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

    public String parseLibrary() {
        try {
            return jsonReadObject.getString("library", null);
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing target platform " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public String parseInit() {
        try {
            return jsonReadObject.getString("asm_init", null);
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing init section " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public String parseUpstart() {
        try {
            return jsonReadObject.getString("asm_upstart", null);
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing upstart section " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public String parseTargetPlatform() {
        try {
            final JsonObject jsonTargetPlatform = jsonReadObject.getJsonObject("target_platform");
            return jsonTargetPlatform.getString("platform");
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing target platform " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkProcedureCalls parseProcedureCalls(LinkProcedures linkProcedures) {
        LinkProcedureCalls procedureCalls = new LinkProcedureCalls();
        try {
            final JsonObject jsonCallGraph = jsonReadObject.getJsonObject("call_graph");
            for (String procedureName : jsonCallGraph.keySet()) {
                final JsonArray jsonCalls = jsonCallGraph.getJsonArray(procedureName);
                LinkProcedures calls = new LinkProcedures();
                for (int i = 0; i < jsonCalls.size(); i++) {
                    calls.addProcedure(jsonCalls.getString(i), linkProcedures.getProcedure(jsonCalls.getString(i)));
                }
                procedureCalls.addProcedureCalls(procedureName, calls);
            }
            return procedureCalls;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedure calls " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkProcedures parseProcedures() {
        LinkProcedures procedures = new LinkProcedures();
        try {
            final JsonObject jsonProcedures = jsonReadObject.getJsonObject("procedures");
            for (String procedureName : jsonProcedures.keySet()) {
                final JsonObject jsonProcedure = jsonProcedures.getJsonObject(procedureName);
                final JsonObject jsonZp = jsonProcedure.getJsonObject("zp");
                LinkProcedure linkProcedure = new LinkProcedure(procedureName);
                procedures.addProcedure(procedureName, linkProcedure);
                for (String zpName:jsonZp.keySet()) {
                    linkProcedure.addZp(zpName, jsonZp.getInt(zpName));
                }
                linkProcedure.setAsmCode(jsonProcedure.getString("asm_code", null));
                linkProcedure.setAsmBegin(jsonProcedure.getString("asm_begin", null));
                linkProcedure.setAsmZp(jsonProcedure.getString("asm_zp", null));
                linkProcedure.setAsmBody(jsonProcedure.getString("asm_body", null));
                procedures.addProcedure(procedureName, linkProcedure);
            }
            return procedures;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedure calls " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public LinkGlobals parseGlobals() {
        LinkGlobals globals = new LinkGlobals();
        try {
            final JsonObject jsonGlobals = jsonReadObject.getJsonObject("globals");
            final JsonObject jsonZp = jsonGlobals.getJsonObject("zp");
            for (String globalLabel:jsonZp.keySet()) {
                globals.addZp(globalLabel, jsonZp.getInt(globalLabel));
            }
            globals.setAsmBegin(jsonGlobals.getString("asm_begin", null));
            globals.setAsmInit(jsonGlobals.getString("asm_init", null));
            globals.setAsmData(jsonGlobals.getString("asm_data", null));
            return globals;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedure calls " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    public void readObjectFile(Path objectFile, Path currentFolder, List<String> platformSearchPaths) {
        try {
            File objectFileFound = SourceLoader.loadFile(objectFile.toFile().toString(), currentFolder, platformSearchPaths);
            if(objectFileFound != null) {
                jsonReader = Json.createReader(new BufferedInputStream(new FileInputStream(objectFileFound)));
                jsonReadObject = jsonReader.readObject();
                this.objectFile = objectFile;
            } else {
                throw new CompileError("Error object file not found! " + objectFile.toFile().getName() + "\n");
            }
        } catch (CompileError | IOException | JsonParsingException e) {
            throw new CompileError("Error opening object file " + objectFile.toFile().getName() + "\n" + e.getMessage());
        }
    }


}
