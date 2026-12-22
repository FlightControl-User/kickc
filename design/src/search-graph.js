// An entry identifies a path, even when two paths lead to equal machine states.
// Rejected edges never entered the queue, so they get a step number but no entry ID.
function createSearchGraph(show, explain) {
  const ui = name => byId("graph" + name);
  const viewport = ui("Viewport");
  const mode = ui("View");
  const reasons = {
    POLICY: "Protected resource", PRECONDITION: "Precondition", NO_CHANGE: "Unchanged",
    CLOSED: "Known state", DOMINATED: "Dominated", STALE: "Stale"
  };
  const width = 184, height = 50, column = 224, row = 64, inset = 12;
  let run, steps, index, root, nodes, current, winner, selected;
  let scale = 1, treeWidth, treeHeight;

  function reset(recording, timeline) {
    run = recording;
    steps = timeline;
    mode.value = "follow";
    ui("Rejected").checked = true;
    scale = 1;
    byId("searchGraph").hidden = !run.events?.length;
  }

  // Replay only the observed prefix. A queue snapshot in the guide lists the top eight,
  // so membership must come from insertions and polls, never from that snapshot.
  function replay() {
    const entries = new Map();
    nodes = [];
    winner = current = null;
    function insert(id, state, edge, step) {
      const node = {id, state, edge, parent: entries.get(state.parent), step, action: "OPEN"};
      entries.set(id, node);
      nodes.push(node);
      return node;
    }
    for (let i = 0; i <= index; i++) {
      const {id, edge, action} = steps[i];
      if (action === "START" || action === "QUEUE") {
        current = insert(id, run.entries[id], edge, i);
      } else if (action === "EXPAND" || action === "STALE" || action === "GOAL") {
        current = entries.get(id);
        current.action = action;
        current.poll = i;
        if (action === "GOAL") winner = current;
      } else if (edge) {
        current = {parent: entries.get(id), action, edge, step: i};
        nodes.push(current);
      }
    }
    // A long recording can end before the winning entry is even queued. Its parent
    // chain comes from Java. Never invent expansion events for the missing interval.
    if (steps[index].action === "EMIT" && run.winnerPath) {
      for (const state of run.winnerPath)
        winner = entries.get(state.id) || insert(state.id, state, state.edge, null);
      current = winner;
    }
    for (let node = winner; node; node = node.parent) node.won = true;
    root = nodes[0];
  }

  function ancestry(node) {
    const path = [];
    for (; node; node = node.parent) path.push(node);
    return path.reverse();
  }

  function render(step) {
    index = step;
    if (!run.events?.length) return;
    selected = null;
    ui("Inspect").hidden = true;
    replay();
    ui("Intro").hidden = Boolean(root);
    ui("Body").hidden = !root;
    ui("Counts").textContent = "";
    mode.options[2].disabled = !winner;
    if (!winner && mode.value === "winner") mode.value = "follow";
    if (!root) return;
    const rejected = nodes.filter(n => reasons[n.action]).length;
    const expanded = nodes.filter(n => n.action === "EXPAND").length;
    const queued = nodes.filter(n => n.action === "OPEN" && !n.won).length;
    ui("Counts").textContent = `${expanded} expanded · ${queued} queued · ${rejected} stopped`;
    draw();
  }

  function draw() {
    const onlyWinner = mode.value === "winner";
    ui("Rejected").disabled = onlyWinner;
    const showRejected = ui("Rejected").checked;
    const focus = reasons[current.action] && !showRejected ? current.parent : current;
    const lineage = new Set(ancestry(focus));
    const branch = focus.action === "EXPAND" ? focus : focus.parent || focus;
    const compact = mode.value === "follow" && nodes.length > 14;
    const visible = nodes.filter(n => onlyWinner ? n.won :
      (showRejected || !reasons[n.action]) && (!compact || lineage.has(n) || n.parent === branch));
    for (const n of visible) {
      n.children = [];
      if (n.parent) n.parent.children.push(n);
    }
    // Allocate one row per leaf. A parent sits halfway between its first and last child.
    let leaves = 0;
    treeWidth = 0;
    function position(node, depth) {
      node.x = inset + column * depth;
      treeWidth = Math.max(treeWidth, node.x + width + inset);
      const children = node.children;
      for (const child of children) position(child, depth + 1);
      node.y = children.length ? (children[0].y + children[children.length - 1].y) / 2 : inset + row * leaves++;
    }
    position(root, 0);
    treeHeight = row * (leaves - 1) + height + inset * 2;
    ui("Nodes").replaceChildren();
    const links = ui("Links");
    links.replaceChildren();
    links.setAttribute("width", treeWidth);
    links.setAttribute("height", treeHeight);
    for (const n of visible) {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "graphNode";
      button.style.cssText = `left:${n.x}px;top:${n.y}px;width:${width}px;height:${height}px`;
      button.dataset.step = n.step ?? "";
      if (n.id !== undefined) button.dataset.entry = n.id;
      const stopped = reasons[n.action];
      if (stopped) button.classList.add("stopped");
      else if (n.won) button.classList.add("won");
      else if (n.action === "EXPAND") button.classList.add("expanded");
      if (n === focus) button.setAttribute("aria-current", "step");
      button.setAttribute("aria-pressed", "false");
      const name = document.createElement("strong");
      const assembly = n.edge ? n.edge.asm.replace(/\n/g, " / ") : "Start";
      name.textContent = (n.id === undefined ? "" : `#${n.id} `) + assembly;
      const caption = document.createElement("span");
      if (stopped) caption.textContent = "× " + stopped;
      else {
        const status = n.won ? (n === winner ? "✓ Winner" : "✓ Path") :
          n.action === "EXPAND" ? "● Expanded" : n.state.goal ? "○ Goal" : "○ Open";
        caption.textContent = `${status} · ${n.state.g} B / ${n.state.cycles} cy`;
      }
      button.append(name, caption);
      button.title = name.textContent + " · " + caption.textContent + (n.edge ? " · " + n.edge.rule : "");
      if (stopped) button.title += "\n" + explain(steps[n.poll ?? n.step]);
      button.onclick = () => inspect(n);
      n.button = button;
      ui("Nodes").append(button);
      if (n.parent) {
        const x = n.parent.x + width, y = n.parent.y + height / 2;
        const end = n.y + height / 2, mid = (x + n.x) / 2;
        const link = document.createElementNS("http://www.w3.org/2000/svg", "path");
        link.setAttribute("d", `M${x} ${y} C${mid} ${y} ${mid} ${end} ${n.x} ${end}`);
        if (stopped) link.classList.add("stopped");
        if (n.won) link.classList.add("won");
        n.link = link;
        links.append(link);
      }
    }
    const limited = run.truncated && index === steps.length - 1;
    ui("Hint").textContent = (limited ?
      "The trace ends early. The winner comes from the full solve. Other paths show their last recorded status. " : "") +
      (visible.length < nodes.length ? `Showing ${visible.length} of ${nodes.length} nodes. ` : "") +
      (compact ? "Choose All paths to see earlier branches. " : "") +
      "Read left to right. Select a node for details or jump to its step.";
    highlight(focus);
    zoom(scale, focus);
  }

  function zoom(value, focus) {
    scale = Math.max(.5, Math.min(1.5, value));
    ui("Center").textContent = Math.round(scale * 100) + "%";
    ui("Out").disabled = scale === .5;
    ui("In").disabled = scale === 1.5;
    ui("Tree").style.transform = `scale(${scale})`;
    ui("Space").style.width = Math.ceil(treeWidth * scale) + "px";
    ui("Space").style.height = Math.ceil(treeHeight * scale) + "px";
    viewport.scrollLeft = scale * (focus.x + width / 2) - viewport.clientWidth / 2;
    viewport.scrollTop = scale * (focus.y + height / 2) - viewport.clientHeight / 2;
  }

  function highlight(node) {
    ui("Links").querySelectorAll(".route").forEach(link => link.classList.remove("route"));
    for (const n of ancestry(node)) if (n.link) n.link.classList.add("route");
  }

  function inspect(node) {
    if (selected) selected.button.setAttribute("aria-pressed", "false");
    selected = node;
    node.button.setAttribute("aria-pressed", "true");
    highlight(node);
    const stopped = reasons[node.action];
    const label = node.id === undefined ? `From #${node.parent.id}` : `Entry #${node.id}`;
    ui("Name").textContent = label + " · " + (stopped || (node.won ? "Winning path" :
      node.action === "EXPAND" ? "Expanded" : "Queued"));
    ui("Route").textContent = ancestry(node).slice(1).map(n => n.edge.asm).join("\n") || "Start state";
    ui("Reason").textContent = stopped ? explain(steps[node.poll ?? node.step]) :
      node.won ? "The solver followed this entry’s parent links to reconstruct the winning assembly." :
      node.action === "EXPAND" ? "A* removed this path from the queue and asked the producers for candidates." :
      node.state.goal ? "This path meets the goal. It can win only when removed from the queue." :
      "This path is waiting in the queue at this step.";
    const before = node.parent?.state;
    if (stopped && before && before.a !== undefined)
      ui("Reason").textContent += ` At #${node.parent.id}, A = ${before.a}, X = ${before.x}, Y = ${before.y}.`;
    const cost = node.state;
    ui("Cost").textContent = (node.edge ? node.edge.rule + " · " : "") + (cost ?
      `g = ${cost.g} B · h = ${cost.h} B · f = ${cost.g + cost.h} B · ${cost.cycles} cycles` :
      `Candidate adds ${node.edge.bytes} B and ${node.edge.cycles} cycles. No queue entry was created.`);
    ui("Visit").hidden = node.step === null;
    ui("Visit").textContent = `Go to step ${node.step + 1}`;
    ui("Poll").hidden = node.poll === undefined;
    if (node.poll !== undefined) ui("Poll").textContent = `See removal at step ${node.poll + 1}`;
    ui("Inspect").hidden = false;
  }

  ui("Start").onclick = () => show(steps.findIndex(s => s.action === "START"));
  ui("Visit").onclick = () => show(selected.step);
  ui("Poll").onclick = () => show(selected.poll);
  ui("Close").onclick = () => {
    selected.button.setAttribute("aria-pressed", "false");
    selected.button.focus();
    selected = null;
    ui("Inspect").hidden = true;
    highlight(current);
  };
  mode.onchange = ui("Rejected").onchange = () => render(index);
  const center = () => selected || (reasons[current.action] && !ui("Rejected").checked ? current.parent : current);
  ui("In").onclick = () => zoom(scale + .25, center());
  ui("Out").onclick = () => zoom(scale - .25, center());
  ui("Center").onclick = () => zoom(1, center());
  return {reset, render};
}
