# KickC compiler design

Open [the compiler guide](index.html) directly in a browser. The guide works offline.
Start with [the build](driver.html), follow [Pass 0](pass0.html), [Pass 1](pass1.html),
[Pass 2](pass2.html), [Pass 3](pass3.html), [Pass 4](pass4.html) and [Pass 5](pass5.html),
then inspect [the linker](link.html). The [ICL reference](icl.html) and
[loop walkthrough](trace.html) connect the graph to emitted code.
The [source map](reference.html) lists every Java file in the passes package.

## Editing the compiler guide

The chapters in [author](author/) contain an overview and ordered chapter tuples.
Use headings, paragraphs, single-line list items, tables, fenced code, inline code,
bold text and relative links. Write `[[ClassName]]` to link a compiler or test class.
Links resolve relative to the generated HTML under `design/`. Edit the layout in
[generate.py](generate.py), [compiler.css](compiler.css) and [compiler.js](compiler.js).
From the repository root, use Python 3.10 or later with its standard library.

```sh
python design/generate.py
python design/generate.py --check
```

Commit the generated pages and `topics.js` with the sources. The check verifies
generated content, local link targets and anchors within the compiler guide. The
pass tables track direct constructor sites in `Compiler.java`. They cannot infer
run-time order, option guards or indirect calls. Review the prose when these change.
The existing fragment guide has its own Java generator and live solver below.

# Fragment generator design guide

Open [fragment-generator.html](fragment-generator.html) in a browser. The guide works offline.
The [A* walkthrough](fragment-generator.html#walkthrough) lets you follow a copy from Y to X.
Use **Next** to inspect one decision at a time or choose **Winner** to jump to the emitted
assembly. Switch on **Protect A** to compare a second search for the same goal.

## Read the search graph

Each numbered node is one path in the solver's queue. Read from left to right. The node
shows the instructions added by the last edge and the cumulative bytes and cycles. A dashed
branch shows a rejected candidate or a path discarded as stale. Select a node to see the
instructions leading to it, why it stopped, and the step where it entered or left the queue.
The purple outline marks the current step. The winning path turns green when A* removes
a goal from the queue. Other paths may still be waiting at that point.

Try **Next** until both `TYA` and the scratch sequence are visible. The scratch sequence
already satisfies the goal. The solver expands `TYA` first because it has the lower
estimated total cost. Choose **Winner** to see how `TAX` completes the path, then select
the scratch branch to compare costs. **Back** reverses the graph one decision at a time.

For larger searches, **Follow step** shows the current path and nearby alternatives.
Use **All paths** to explore the full recording, or **Winning path** to isolate the result.
Scroll to pan, use the minus and plus buttons to zoom, and select the percentage to reset.

## Solve a signature interactively

From the repository root with JDK 25 or newer and Maven, run the following in PowerShell.

```powershell
.\design\serve.ps1
```

Open [the live guide](http://127.0.0.1:8765/#walkthrough). Choose the CPU and whether to
optimize size or speed, then press **Solve**. Try `vbuaa=vbuz1_plus_vbuc1` for several
expansions or `vwum1=pwuc1_derefidx_vbuxx_plus_vbuaa` for competing word schedules.
**Next expansion** skips the remaining candidates in a group. **Winner** jumps to the
assembly template. **Guided example** brings back the annotated copy from Y to X.

Stop the server with Ctrl+C. The script runs the guide tests and uses their Java classpath.
Use `-NoBuild` to reuse compiled classes after a successful build, or `-Port 8766` if
the default port is busy. In an IDE, run
[`FragmentDesignServer.main`](../compiler/src/test/java/kickc/fragment/synthesis/graph/FragmentDesignServer.java)
with the compiler test classpath and `compiler/` as the working directory.

The server listens only on 127.0.0.1. It serves the generated HTML and accepts JSON at
`POST /solve`. Open the file directly for links to local Java source files.
The [parser](../compiler/src/test/java/kickc/fragment/synthesis/graph/FragmentDesignParser.java)
requires one complete signature. The generator builds the goal using default address
information, then the recorder solves that goal under the selected objective. A signature
alone lacks the caller's known addresses, live values and platform overrides. Dedicated
rules such as stack operations can return an assembly template without invoking A*.

The input limit is 512 characters. For large searches the browser receives the first 3,000
search events and the top eight queue entries at each step. The solver continues under
its regular expansion budget. If the recording ends early, the result also includes the
winning path recovered from the solver's parent links. Other branches keep their last
recorded status.

## Regeneration

The normal Maven test suite runs `TestFragmentDesign`. It refreshes the local HTML when the
rendered content changes. With the `CI` environment variable set, it checks the committed file
and fails on differences. Use either command from the repository root to choose explicitly.

```sh
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestFragmentDesign" "-Dkickc.design=update" "-Djacoco.skip=true" test
mvn -pl :KickC-Compiler -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestFragmentDesign" "-Dkickc.design=check" "-Djacoco.skip=true" test
```

These focused commands skip the project coverage report. The regular test suite keeps its
normal coverage settings. Commit the generated page with the source change.
Builds that skip tests or select unrelated
test classes skip this step. No Java installation is needed to read the generated guide.

## Editing the guide

* Edit [the template](src/fragment-generator.html) for the explanatory chapters, navigation,
  layout and interactive examples. Its links are relative to the generated page.
  The generator embeds [the graph renderer](src/search-graph.js) and
  [its styles](src/search-graph.css) in the same offline page.
* Edit [reference.json](src/reference.json) for examples and explanations. Each table key matches
  a placeholder in the template. The part before the first dot identifies the Java definition
  family. Comma-separated keys group closely related forms in one row. Each array contains the
  example and explanation, or just an explanation when Java supplies all other cells. Producer
  rows specify the source class and explanation. Values are trusted HTML fragments.
* The generator checks the documented names against Java. When adding, renaming or retiring a
  form, update its explanation in the same change. A new address variant also needs a
  representative operand in `InstructionReference.requestedModes()`. Add a new table by placing
  its placeholder inside a table body and grouping the corresponding notes under that key.
* Timing measurements from past experiments and worked examples remain authored evidence.
  Re-run the relevant experiment before updating a measured result.
* [FragmentWalkthrough](../compiler/src/test/java/kickc/fragment/synthesis/graph/FragmentWalkthrough.java)
  parses the signature and obtains its goal through normal table dispatch. It records two
  size-first solves with a per-solve observer and lowers both solutions. The open queue is
  reconstructed with the solver's comparator and checked against each poll. The page embeds
  the decisions, costs and assembly as JSON. If the example changes, review the explanations
  in the template alongside the regenerated trace.

The [generator](../compiler/src/test/java/kickc/fragment/synthesis/graph/FragmentDesign.java)
uses compiled types, producer metadata, [parser and binder probes](../compiler/src/test/java/kickc/fragment/synthesis/graph/SignatureReference.java)
and [CPU tables](../compiler/src/test/java/kickc/fragment/synthesis/graph/InstructionReference.java).
The [test](../compiler/src/test/java/kickc/fragment/synthesis/graph/TestFragmentDesign.java)
checks local links and freshness. A change to the meaning of an existing form can still require
a human review of its prose.
