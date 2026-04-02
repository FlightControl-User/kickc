package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.SourceLoader;
import dk.camelot64.kickc.asm.*;
import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.symbols.*;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeProcedure;
import dk.camelot64.kickc.model.values.*;
import dk.camelot64.kickc.passes.calcs.PassNCalcCallGraph;
import dk.camelot64.kickc.fragment.signature.AsmFragmentBindings;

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
     * Writes the new [AOT-FORMAT-01] fields[] binding array plus the legacy zp section for migration.
     *
     * @param asm the assembly program
     */
    public void addGlobals(AsmProgram asm) {
        AsmChunks asmChunksGlobal = new AsmChunks(asm.getChunks()).getChunksScope(ScopeRef.ROOT);
        AsmChunks asmChunksBegin = asmChunksGlobal.getChunksFromSourceTillSource("start-assembler", "constants");
        AsmChunk asmChunkConstants = asmChunksGlobal.getChunkSource("constants");
        AsmChunk asmChunkVariables = asmChunksGlobal.getChunkSource("variables");
        AsmChunks asmChunksEnd = asmChunksGlobal.getChunksFromSourceTillSource("variables-zero-page", "end-assembler");

        JsonObjectBuilder globalsBuilder = Json.createObjectBuilder();

        // [AOT-FORMAT-01] New fields[] binding array (spec-compliant format)
        globalsBuilder.add("fields", jsonScopeFieldBindings(ScopeRef.ROOT));
        // Legacy zp section — kept during migration window
        globalsBuilder.add("zp", jsonScopeZpUsage(ScopeRef.ROOT));

        if (asmChunksBegin != null)
            globalsBuilder.add("asm_begin", asmChunksBegin.toString());
        if (asmChunkConstants != null)
            globalsBuilder.add("asm_constants", asmChunkConstants.toString());
        if (asmChunkVariables != null)
            globalsBuilder.add("asm_variables", asmChunkVariables.toString());
        if (asmChunksEnd != null)
            globalsBuilder.add("asm_end", asmChunksEnd.toString());
        objectFileBuilder.add("globals", globalsBuilder);
    }

    /**
     * Builds a JSON array of field binding objects for all allocated (non-constant) variables
     * in the given scope. [AOT-FORMAT-01] / [AOT-ABI-DESCRIPTOR-01]
     * <p>
     * Format per entry: { "name", "type", "register", "size" [, "zp_addr" | "mem_ref"] }
     *
     * @param scopeRef the scope to enumerate variables from
     * @return a JSON array builder with binding objects
     */
    public JsonArrayBuilder jsonScopeFieldBindings(ScopeRef scopeRef) {
        JsonArrayBuilder fieldsBuilder = Json.createArrayBuilder();
        Scope scope = program.getScope().getScope(scopeRef);
        List<String> added = new ArrayList<>();
        for (Variable scopeVar : scope.getAllVariables(false)) {
            if (scopeVar.isKindConstant()) continue;
            Registers.Register register = scopeVar.getAllocation();
            if (register == null) continue;
            // Deduplicate by asm name (same variable may appear as phi-versions)
            String asmName = scopeVar.getAsmName();
            if (asmName == null) asmName = scopeVar.getName();
            if (added.contains(asmName)) continue;
            added.add(asmName);

            JsonObjectBuilder bindingBuilder = Json.createObjectBuilder();
            bindingBuilder.add("name", asmName);
            bindingBuilder.add("type", AsmFragmentBindings.getTypePrefix(scopeVar.getType()));

            if (register instanceof Registers.RegisterAByte) {
                bindingBuilder.add("register", "A");
                bindingBuilder.add("size", 1);
            } else if (register instanceof Registers.RegisterXByte) {
                bindingBuilder.add("register", "X");
                bindingBuilder.add("size", 1);
            } else if (register instanceof Registers.RegisterYByte) {
                bindingBuilder.add("register", "Y");
                bindingBuilder.add("size", 1);
            } else if (register instanceof Registers.RegisterZByte) {
                bindingBuilder.add("register", "Z");
                bindingBuilder.add("size", 1);
            } else if (register.getType().equals(Registers.RegisterType.ZP_MEM)) {
                Registers.RegisterZpMem zpReg = (Registers.RegisterZpMem) register;
                if (!program.getReservedZps().contains(zpReg.getZp())) {
                    bindingBuilder.add("register", "ZP");
                    bindingBuilder.add("zp_addr", zpReg.getZp());
                    bindingBuilder.add("size", zpReg.getBytes());
                } else {
                    continue; // skip reserved ZP
                }
            } else if (register.getType().equals(Registers.RegisterType.MAIN_MEM)) {
                bindingBuilder.add("register", "MEM");
                bindingBuilder.add("mem_ref", asmName);
                bindingBuilder.add("size", register.getBytes());
            } else {
                continue; // unrecognised register type — skip
            }
            fieldsBuilder.add(bindingBuilder);
        }
        return fieldsBuilder;
    }

    /**
     * Builds the local section JSON object for a procedure. [AOT-FORMAT-02]
     * Wraps jsonScopeFieldBindings() in { "fields": [...] }.
     *
     * @param scopeRef the procedure scope reference
     * @return a JSON object builder for the local section
     */
    public JsonObjectBuilder jsonScopeLocalSection(ScopeRef scopeRef) {
        JsonObjectBuilder localBuilder = Json.createObjectBuilder();
        localBuilder.add("fields", jsonScopeFieldBindings(scopeRef));
        return localBuilder;
    }

    /**
     * Builds the ABI descriptor for an exported procedure. [AOT-ABI-DESCRIPTOR-01]
     * The abi block contains only params[] and optional returns — NOT calling_convention
     * (that is written at the procedure root by addProcedure()).
     *
     * @param procedure the compiled procedure
     * @param scopeRef the scope reference for variable lookup
     * @return a JSON object builder for the abi block, or null if not exported
     */
    private JsonObjectBuilder buildProcedureAbi(Procedure procedure, ScopeRef scopeRef) {
        if (!procedure.isAsmExportLibraryProcedure()) {
            return null;
        }

        JsonObjectBuilder abiBuilder = Json.createObjectBuilder();
        // NOTE: calling_convention is NOT added here — it lives at the procedure root [AOT-ABI-DESCRIPTOR-01]

        // Add parameters
        JsonArrayBuilder paramsBuilder = Json.createArrayBuilder();
        for (Variable param : procedure.getParameters()) {
            JsonObjectBuilder paramBinding = buildAbiBinding(param);
            if (paramBinding != null) {
                paramsBuilder.add(paramBinding);
            }
        }
        abiBuilder.add("params", paramsBuilder);

        // Add return binding only if procedure is not void [AOT-ABI-DESCRIPTOR-01]
        SymbolType returnType = procedure.getReturnType();
        if (returnType != null && !SymbolType.VOID.equals(returnType)) {
            JsonObjectBuilder returnBinding = buildReturnAbiBinding(procedure);
            if (returnBinding != null) {
                abiBuilder.add("returns", returnBinding);
            }
        }

        return abiBuilder;
    }

     /**
      * Builds a single ABI register binding for a parameter or local variable. [AOT-ABI-DESCRIPTOR-01]
      * Maps register allocations to the ABI enum values: A, X, Y, Z, ZP, MEM.
      *
      * @param variable the variable to build a binding for
      * @return a JSON object for the binding, or null if no register allocation
      */
    private JsonObjectBuilder buildAbiBinding(Variable variable) {
        Registers.Register register = variable.getAllocation();
        if (register == null) {
            return null;
        }

        JsonObjectBuilder binding = Json.createObjectBuilder();
        binding.add("name", variable.getName());

        // Add type and size
        String typePrefix = AsmFragmentBindings.getTypePrefix(variable.getType());
        binding.add("type", typePrefix);

        int size = 1;
        if (register.getType().equals(Registers.RegisterType.ZP_MEM)) {
            Registers.RegisterZpMem zpReg = (Registers.RegisterZpMem) register;
            size = zpReg.getBytes();
        }
        binding.add("size", size);

        // Map register to ABI enum value
        if (register instanceof Registers.RegisterAByte) {
            binding.add("register", "A");
        } else if (register instanceof Registers.RegisterXByte) {
            binding.add("register", "X");
        } else if (register instanceof Registers.RegisterYByte) {
            binding.add("register", "Y");
        } else if (register instanceof Registers.RegisterZByte) {
            binding.add("register", "Z");
        } else if (register.getType().equals(Registers.RegisterType.ZP_MEM)) {
            Registers.RegisterZpMem zpReg = (Registers.RegisterZpMem) register;
            binding.add("register", "ZP");
            binding.add("zp_addr", zpReg.getZp());  // Object-relative ZP address
        } else if (register.getType().equals(Registers.RegisterType.MAIN_MEM)) {
            Registers.RegisterMainMem memReg = (Registers.RegisterMainMem) register;
            binding.add("register", "MEM");
            // The mem_ref should be the variable name or a symbolic label
            binding.add("mem_ref", variable.getAsmName() != null ? variable.getAsmName() : variable.getName());
        }

        return binding;
    }

    /**
     * Builds the return ABI binding for a procedure's return value.
     *
     * @param procedure the procedure
     * @return a JSON object for the return binding
     */
    private JsonObjectBuilder buildReturnAbiBinding(Procedure procedure) {
        // Find the return variable in the procedure scope
        Scope procScope = program.getScope().getScope(procedure.getRef());
        Variable returnVar = procScope.getLocalVariable("return");

        if (returnVar == null) {
            // No explicit return variable found; create a synthetic return binding from the type
            JsonObjectBuilder returnBinding = Json.createObjectBuilder();
            String typePrefix = AsmFragmentBindings.getTypePrefix(procedure.getReturnType());
            returnBinding.add("type", typePrefix);
            returnBinding.add("register", "A");  // Default return in A
            returnBinding.add("size", 1);  // Conservative default
            return returnBinding;
        }

        return buildAbiBinding(returnVar);
    }

    /**
     * Adds a procedure to the JSON object. [AOT-FORMAT-02]
     * <p>
     * Writes calling_convention at procedure root (NOT inside abi), abi block for exported
     * procedures (params + optional returns), and local section with fields[] binding array.
     * Also retains legacy zp section for migration compatibility.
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

        // [AOT-ABI-DESCRIPTOR-01] calling_convention at procedure ROOT — NOT inside abi.
        // Value is the convention name without the leading __ (e.g. __varcall → "varcall").
        Procedure.CallingConvention cc = procedure.getCallingConvention();
        String ccJsonName = (cc != null) ? cc.getName().substring(2) : "varcall";
        procedureBuilder.add("calling_convention", ccJsonName);

        procedureBuilder.add("exported", procedure.isAsmExportLibraryProcedure());
        if (procedure.getInterruptType() != null)
            procedureBuilder.add("interrupt", true);

        if (asmChunksBegin != null)
            procedureBuilder.add("asm_begin", asmChunksBegin.toString());
        if (asmChunkConstants != null)
            procedureBuilder.add("asm_constants", asmChunkConstants.toString());
        if (asmChunkVariables != null)
            procedureBuilder.add("asm_variables", asmChunkVariables.toString());
        if (asmChunksEnd != null)
            procedureBuilder.add("asm_end", asmChunksEnd.toString());

        // [AOT-FORMAT-02] abi block for exported procedures — only params + returns
        if (procedure.isAsmExportLibraryProcedure()) {
            JsonObjectBuilder abiBuilder = buildProcedureAbi(procedure, scopeRef);
            if (abiBuilder != null) {
                procedureBuilder.add("abi", abiBuilder);
            }
        }

        // [AOT-FORMAT-02] local section: fields[] binding array (spec-compliant)
        procedureBuilder.add("local", jsonScopeLocalSection(scopeRef));
        // Legacy zp section — kept during migration window for existing linker code
        procedureBuilder.add("zp", jsonScopeZpUsage(scopeRef));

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
     * Adds unresolved imported functions to the JSON object. [AOT-UNRESOLVED-01]
     * Records which imported functions this module requires but does not define.
     */
    public void addUnresolvedExterns() {
        JsonArrayBuilder unresolvedBuilder = Json.createArrayBuilder();

        // Collect all declared-extern procedures (unresolved imported functions)
        for (Procedure procedure : program.getScope().getAllProcedures(false)) {
            if (procedure.isDeclaredExtern() && !procedure.isAsmExportLibraryProcedure()) {
                JsonObjectBuilder externEntry = Json.createObjectBuilder();
                externEntry.add("name", procedure.getLocalName());

                // Build type signature from the procedure's signature
                String typeSignature = buildTypeSignature(procedure);
                externEntry.add("type_signature", typeSignature);

                unresolvedBuilder.add(externEntry);
            }
        }

        objectFileBuilder.add("unresolved_externs", unresolvedBuilder);
    }

    /**
     * Builds a type signature string for a procedure in the form "return_type(param_type1,param_type2,...)".
     * Uses AsmFragmentBindings.getTypePrefix() encoding.
     *
     * @param procedure the procedure
     * @return the compact type signature string
     */
    private String buildTypeSignature(Procedure procedure) {
        StringBuilder sig = new StringBuilder();

        // Return type
        SymbolType returnType = procedure.getReturnType();
        if (returnType != null && !SymbolType.VOID.equals(returnType)) {
            sig.append(AsmFragmentBindings.getTypePrefix(returnType));
        } else {
            sig.append("vv");  // void return
        }

        // Parameter types
        sig.append("(");
        boolean first = true;
        for (Variable param : procedure.getParameters()) {
            if (!first) sig.append(",");
            String typePrefix = AsmFragmentBindings.getTypePrefix(param.getType());
            sig.append(typePrefix);
            first = false;
        }
        sig.append(")");

        return sig.toString();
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
        addUnresolvedExterns();  // [AOT1] Add unresolved externs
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
     * Parses procedure ABI metadata from the JSON object. [AOT-ABI-DESCRIPTOR-01]
     * <p>
     * calling_convention is read from the procedure root (passed as parameter).
     * For migration compatibility, if callingConvention is null we fall back to the legacy
     * "calling_convention" key inside the abi block.
     *
     * @param jsonAbi            the abi JSON object (params + returns only in new format)
     * @param callingConvention  value read from the procedure root (may be null for old files)
     */
    private LinkProcedure.ProcedureAbi parseProcedureAbi(JsonObject jsonAbi, String callingConvention) {
        // Fallback: old files may embed calling_convention inside abi
        if (callingConvention == null) {
            callingConvention = jsonAbi.getString("calling_convention", null);
        }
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
     * Parses a single ABI register binding from the JSON object. [AOT-ABI-DESCRIPTOR-01]
     * Reads the register enum value plus optional zp_addr (for ZP) and mem_ref (for MEM).
     */
    private LinkProcedure.ProcedureAbi.AbiBinding parseAbiBinding(JsonObject jsonBinding) {
        String name     = jsonBinding.getString("name", null);
        String type     = jsonBinding.getString("type", null);
        String register = jsonBinding.getString("register", null);
        int    size     = jsonBinding.getInt("size", 0);
        // Optional payload fields — present only for ZP and MEM bindings respectively
        Integer zpAddr = jsonBinding.containsKey("zp_addr") ? jsonBinding.getInt("zp_addr") : null;
        String  memRef = jsonBinding.getString("mem_ref", null);
        return new LinkProcedure.ProcedureAbi.AbiBinding(name, type, register, size, zpAddr, memRef);
    }

    /**
     * Parses the procedures from the JSON object. [AOT-FORMAT-02]
     * <p>
     * Reads calling_convention from the procedure root (new schema) and passes it to
     * parseProcedureAbi(). Falls back to legacy zp section when local.fields[] is absent.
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
                final boolean isInterrupt = jsonProcedure.getBoolean("interrupt", false);
                // [AOT-FORMAT-02] calling_convention is at procedure root
                final String callingConvention = jsonProcedure.getString("calling_convention", null);

                LinkProcedure linkProcedure = new LinkProcedure(procedureName, linkLibrary.getLibraryName());
                linkProcedure.setExported(isExported);
                linkProcedure.setInterrupt(isInterrupt);

                // ZP variable lookup: prefer local.fields[], fall back to legacy zp section
                if (jsonProcedure.containsKey("local")) {
                    JsonObject jsonLocal = jsonProcedure.getJsonObject("local");
                    if (jsonLocal.containsKey("fields")) {
                        linkProcedure.setZpVariables(parseLocalFieldBindings(jsonLocal.getJsonArray("fields"), linkLibrary));
                    } else if (jsonLocal.containsKey("zp_fields")) {
                        // local with legacy zp_fields sub-key
                        linkProcedure.setZpVariables(parseZpFields(jsonLocal, linkLibrary));
                    }
                } else if (jsonProcedure.containsKey("zp")) {
                    // Pure legacy file without local section
                    linkProcedure.setZpVariables(parseZpFields(jsonProcedure.getJsonObject("zp"), linkLibrary));
                }

                linkProcedure.setAsmBegin(jsonProcedure.getString("asm_begin", ""));
                linkProcedure.setAsmConstants(jsonProcedure.getString("asm_constants", ""));
                linkProcedure.setAsmVariables(jsonProcedure.getString("asm_variables", ""));
                linkProcedure.setAsmEnd(jsonProcedure.getString("asm_end", ""));

                if (jsonProcedure.containsKey("abi") && !jsonProcedure.isNull("abi")) {
                    // Pass callingConvention from procedure root into parseProcedureAbi
                    linkProcedure.setAbi(parseProcedureAbi(jsonProcedure.getJsonObject("abi"), callingConvention));
                }

                procedures.addProcedure(linkProcedure);
            }
            return procedures;
        } catch (CompileError | JsonParsingException e) {
            throw new CompileError("Error parsing procedures " + objectFile.toFile().getAbsolutePath() + "\n" + e.getMessage());
        }
    }

    /**
     * Parses a local.fields[] binding array into LinkZpVariables for the linker's ZP allocation.
     * Only ZP register bindings are extracted (CPU and MEM bindings are not ZP variables).
     *
     * @param jsonFields  the fields[] JSON array
     * @param linkLibrary the enclosing library
     * @return the parsed ZP variables
     */
    private LinkZpVariables parseLocalFieldBindings(JsonArray jsonFields, LinkLibrary linkLibrary) {
        LinkZpVariables linkZpVariables = new LinkZpVariables();
        for (int i = 0; i < jsonFields.size(); i++) {
            JsonObject field = jsonFields.getJsonObject(i);
            String register = field.getString("register", null);
            if ("ZP".equals(register)) {
                String name    = field.getString("name", null);
                int    zpAddr  = field.getInt("zp_addr", 0);
                int    size    = field.getInt("size", 1);
                linkZpVariables.addLinkZpVariable(name, new LinkZpVariable(linkLibrary, name, zpAddr, size, false));
            }
        }
        return linkZpVariables;
    }

    /**
     * Parses the global variables from the JSON object. [AOT-FORMAT-01]
     * Reads fields[] binding array when present; falls back to legacy zp.zp_fields.
     *
     * @param linkLibrary the link library
     * @return the link globals
     */
    public LinkGlobals parseGlobals(LinkLibrary linkLibrary) {
        LinkGlobals globals = new LinkGlobals(program);
        try {
            final JsonObject jsonGlobals = jsonReadObject.getJsonObject("globals");

            // Prefer new fields[] format; fall back to legacy zp section
            if (jsonGlobals.containsKey("fields")) {
                globals.setLinkZpVariables(parseLocalFieldBindings(jsonGlobals.getJsonArray("fields"), linkLibrary));
            } else if (jsonGlobals.containsKey("zp")) {
                globals.setLinkZpVariables(parseZpFields(jsonGlobals.getJsonObject("zp"), linkLibrary));
            }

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
