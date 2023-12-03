package dk.camelot64.kickc.passes.reports;

import dk.camelot64.kickc.model.Graph;
import dk.camelot64.kickc.model.ProcedureCompilation;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.statements.StatementCall;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.values.LabelRef;
import dk.camelot64.kickc.model.values.ProcedureRef;

import java.util.List;

/**
 * Create a report of the Call Graph (CFG) of the procedures of the whole Program.
 * The report is generated in markdown with embedded mermaid graphics.
 */
public class ReportCG extends Report {

    public MermaidGraph mermaidGraph;

    public ReportCG(Program program, String pass, String extension) {
        super(program, pass, extension);
        this.mermaidGraph = new MermaidGraph(MermaidGraph.Direction.TOP_DOWN);
        generateReport();
    }

    public ReportCG(Program program, String pass, String extension, MermaidGraph mermaidGraph) {
        super(program, pass, extension);
        this.mermaidGraph = mermaidGraph;
        generateReport();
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
        return report.toString();
    }


    public void mermaidCGBlock(Graph.Block block, MermaidNode node) {

        if(!block.getStatements().isEmpty()) {
            for (Statement statement : block.getStatements()) {
                if(statement instanceof StatementCall) {
                    String procedureName = ((StatementCall) statement).getProcedureName();
                    Procedure procedure = program.getScope().getProcedure(new ProcedureRef(procedureName));
                    ProcedureCompilation procedureCompilation = program.getProcedureCompilation(new ProcedureRef(procedureName));
                    Graph procedureGraph = procedureCompilation.getGraph();
                    MermaidNode procedureNode = mermaidCGProcedure(procedure, procedureGraph);
                    MermaidFlow flow = mermaidGraph.getFlow(node, procedureNode);
                    String flowTitle = "1";
                    if(flow != null) {
                        flowTitle = flow.getTitle();
                        Integer count = Integer.parseInt(flowTitle);
                        count++;
                        flowTitle = count.toString();
                        mermaidGraph.removeFlow(flow);
                    }
                    mermaidGraph.addFlow(node, procedureNode, flowTitle, MermaidFlow.Type.FULL, MermaidFlow.Direction.BI);
                }
            }
        }
    }


    private MermaidNode mermaidCGProcedure(Procedure procedure, Graph graph) {
        String procedureName = procedure.getLocalName();
        String procedureTitle = procedure.toString(program);

        MermaidNode node = new MermaidNode(procedureName, procedureTitle);
        for(Graph.Block block : graph.getAllBlocks()) {
            mermaidCGBlock(block, node);
        }
        return node;
    }

    private String mermaidCGRoot(Procedure procedure, Graph graph) {
        String procedureName = procedure.getLocalName();
        String procedureTitle = procedure.toString(program);

        MermaidNode node = new MermaidNode(procedureName, procedureTitle);
        mermaidGraph.addNode(node);
        for(Graph.Block block : graph.getAllBlocks()) {
            mermaidCGBlock(block, node);
        }
        return mermaidGraph.getText(program);
    }

    @Override
    public String generateReport(Program program) {
        StringBuilder report = new StringBuilder();
        ProcedureCompilation procedureCompilation = program.getProcedureCompilation(new ProcedureRef("main"));
        if(procedureCompilation != null) {
            Procedure procedure = program.getScope().getProcedure(procedureCompilation.getProcedureRef());
            Graph graph = procedureCompilation.getGraph();
            if(graph != null) {
                report.append("Procedure " + procedure.getFullName() + "\n");
                report.append("```mermaid\n");
                report.append(configureReport());
                report.append(mermaidCGRoot(procedure, graph));
                report.append("```\n\n");
            }
        }
        return report.toString();
    }
}
