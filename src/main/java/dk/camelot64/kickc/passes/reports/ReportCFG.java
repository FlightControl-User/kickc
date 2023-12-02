package dk.camelot64.kickc.passes.reports;

import dk.camelot64.kickc.model.Graph;
import dk.camelot64.kickc.model.ProcedureCompilation;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.statements.StatementCall;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.values.LabelRef;
import dk.camelot64.kickc.model.values.ProcedureRef;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public class ReportCFG extends Report {

    public ReportCFG(Program program, String pass, String extension) {
        super(program, pass, extension);
    }

    @Override
    public String configureReport() {
        StringBuilder report = new StringBuilder();
        report.append("---\n");
        report.append("config:\n");
        report.append("    theme: dark\n");
        report.append("    flowchart:\n");
        report.append("        wrappingWidth: 800\n");
        report.append("        nodeSpacing : 40\n");
        report.append("        rankSpacing : 40\n");
        report.append("        titleTopMargin : 40\n");
        report.append("        padding : 10\n");
        report.append("        htmlLabels: false\n");



        report.append("---\n");
        report.append("graph TD\n");
        return report.toString();
    }

    private String mermaidString(String label) {
        return label.replace(":","_").replace("@","_");
    }

    public void mermaidCFGBlock(Graph graph, Graph.Block block, MermaidSubGraph mermaidSubGraph) {

        String blockName = block.getLabel().getFullName();

        MermaidNode node = mermaidSubGraph.addNode(new MermaidNode(mermaidString(blockName), blockName));

        node.setStatements(block.getStatements());

        List<Graph.Block> predecessors = program.getGraph().getPredecessors(block);
        if(!predecessors.isEmpty()) {
            for(Graph.Block predecessor : predecessors) {

                String predecessorNodeName = predecessor.getLabel().getFullName();
                String predecessorLocalNodeName = predecessor.getScope().getLocalName();

                if (program.isProcedureEntry(block)) {
                    MermaidSubGraph procedureSubGraph = mermaidSubGraph.addProcedureSubGraph(new MermaidSubGraph(mermaidString(predecessorLocalNodeName), predecessorLocalNodeName));
                    MermaidNode nodePredecessor = procedureSubGraph.addNode(new MermaidNode(mermaidString(predecessorLocalNodeName), predecessorNodeName));
                    mermaidSubGraph.addFlow(new MermaidFlow(nodePredecessor, node, "call", MermaidFlow.Type.FULL, MermaidFlow.Direction.UNI));
                    String blockReturnName = block.getLabel().getLocalName() + "::@return";
                    MermaidNode nodeReturn = mermaidSubGraph.addNode(new MermaidNode(mermaidString(blockReturnName), blockReturnName));
                    mermaidSubGraph.addFlow(new MermaidFlow(nodeReturn, nodePredecessor, "return", MermaidFlow.Type.FULL, MermaidFlow.Direction.UNI));
                } else {
                    MermaidNode nodePredecessor = mermaidSubGraph.addNode(new MermaidNode(mermaidString(predecessorNodeName), predecessorNodeName));
                    LabelRef successorLabel = predecessor.getConditionalSuccessor();
                    Graph.Block successor = null;
                    if(successorLabel != null) {
                        successor = graph.getBlock(successorLabel);
                    }
                    if( successor != null && successor.equals(block))  {
                        mermaidSubGraph.addFlow(new MermaidFlow(nodePredecessor, node, "true", MermaidFlow.Type.DOTTED, MermaidFlow.Direction.UNI));
                    } else {
                        mermaidSubGraph.addFlow(new MermaidFlow(nodePredecessor, node, null, MermaidFlow.Type.DOTTED, MermaidFlow.Direction.UNI));
                    }
                }
            }
        }

        if(!block.getStatements().isEmpty()) {
            for (Statement statement : block.getStatements()) {
                if(statement instanceof StatementCall) {
                    String procedureName = ((StatementCall) statement).getProcedureName();
                    MermaidSubGraph procedureSubGraph = mermaidSubGraph.addProcedureSubGraph(new MermaidSubGraph(mermaidString(procedureName), procedureName));
                    MermaidNode procedureNode = procedureSubGraph.addNode(new MermaidNode(procedureName, procedureName));
                    mermaidSubGraph.addFlow(new MermaidFlow(node, procedureNode,"call", MermaidFlow.Type.FULL, MermaidFlow.Direction.BI));
                }
            }
        }
    }


    private String mermaidCFGProcedure(Procedure procedure, Graph graph) {
        String procedureName = procedure.getLocalName();
        String procedureTitle = procedure.toString(program);

        MermaidSubGraph subGraphProcedure = new MermaidSubGraph(procedureName, procedureTitle);
        for(Graph.Block block : graph.getAllBlocks()) {
            mermaidCFGBlock(graph, block, subGraphProcedure);
        }

        return subGraphProcedure.getText(program);
    }

    @Override
    public String generateReport(Program program) {
        StringBuilder report = new StringBuilder();
        for(ProcedureCompilation procedureCompilation : program.getProcedureCompilations()) {
            Procedure procedure = program.getScope().getProcedure(procedureCompilation.getProcedureRef());
            Graph graph = procedureCompilation.getGraph();
            if(graph != null) {
                report.append("Procedure " + procedure.getFullName() + "\n");
                report.append("```mermaid\n");
                report.append(configureReport());
                report.append(mermaidCFGProcedure(procedure, graph));
                report.append("```\n\n");
            }
        }
        return report.toString();
    }
}
