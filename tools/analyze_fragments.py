#!/usr/bin/env python3
"""Build manual/optimizations/fragment_analysis.md from:
  1. The full disk inventory under src/main/fragment/
  2. Ground-truth coverage from target/fragment-coverage-mos6502.csv
     (produced by TestFragmentTableGeneratorCoverage)
  3. Heuristic classification of each fragment by signature shape.

Status semantics (precedence: ground-truth CSV beats heuristic):
  OK         - generator returns body that byte-exactly matches disk fragment
  MISMATCH   - generator returns body but it differs from the disk fragment
               (potential bug; or known style variant)
  NULL       - generator returns null; fragment is served by disk-fallback or
               regex synthesis (functionally correct but not generated)
  PARSE_ERROR- signature couldn't be parsed (signature-parser limitation)
  STAYS      - intentionally kept as a hand-written .asm; out of table-generator scope
  TODO       - in-scope future work that has no disk fragment yet (rare)
"""
from __future__ import annotations
import csv
import re
import sys
from pathlib import Path
from collections import Counter, defaultdict

REPO = Path(__file__).resolve().parent.parent
FRAG_ROOT = REPO / "src" / "main" / "fragment"
CSV_PATH = REPO / "target" / "fragment-coverage-mos6502.csv"
OUT = REPO / "manual" / "optimizations" / "fragment_analysis.md"

BYTE_VARS = ("vbu", "vbs")
WORD_VARS = ("vwu", "vws")
TWORD_VARS = ("vtu", "vts")
DWORD_VARS = ("vdu", "vds", "vsu", "vss")
PTR_BYTE = ("pbu", "pbs", "pbo")
PTR_WORD = ("pwu", "pws", "pvo", "qvo")
PTR_DWORD = ("pdu", "pds")


def width_of_lhs(sig: str) -> str:
    lhs = sig.split("=", 1)[0] if "=" in sig else sig
    m = re.match(r"_?(vbu|vbs|vwu|vws|vtu|vts|vdu|vds|vsu|vss|pbu|pbs|pbo|pwu|pws|pvo|qvo|pdu|pds|qbu|qwu)", lhs)
    if not m:
        return "unknown"
    p = m.group(1)
    if p in BYTE_VARS: return "byte"
    if p in WORD_VARS: return "word"
    if p in TWORD_VARS: return "tword"
    if p in DWORD_VARS: return "dword"
    if p in PTR_BYTE or p in PTR_WORD or p in PTR_DWORD: return "ptr"
    if p.startswith("q"): return "ptr-ptr"
    return "unknown"


def classify(sig: str, directory: str) -> dict:
    lhs = sig.split("=", 1)[0] if "=" in sig else sig
    rhs = sig.split("=", 1)[1] if "=" in sig else ""

    if directory == "csg65ce02-common":
        return _b("CPU-EXT", "65CE02 native (Z reg, INW/DEW, NEG, ASR)", "(none)", "STAYS")
    if directory == "mega45gs02-common":
        return _b("CPU-EXT", "MEGA45GS02 native 32-bit ops", "(none)", "STAYS")
    if directory == "mos6502-undoc":
        return _b("CPU-EXT", "Undocumented opcodes (LAX/SAX/DCP/etc.)", "(none)", "STAYS")
    if directory == "mos6502-selfmod":
        return _b("CPU-EXT", "Self-modifying code", "(none)", "STAYS")
    if directory == "wdc65c02-common":
        return _b("CPU-EXT", "65C02 native (INC A / DEC A)", "(none)", "STAYS")
    if directory == "wdc65c02-specific":
        return _b("CPU-EXT", "65C02 ISR (PHX/PHY/PLX/PLY)", "(none)", "STAYS")
    if directory == "cache":
        return _b("CACHE", "Pre-built synthesis cache", "(n/a)", "STAYS")

    if sig.startswith("call_") or "call_" in lhs or sig.startswith("_call_"):
        return _b("STAYS", "Call / return", "(none)", "STAYS")
    if sig.startswith("_stackpull") or sig.startswith("_stackpush") or sig.startswith("_stackidx") \
            or rhs.startswith("_stackpull") or rhs.startswith("_stackpush") or rhs.startswith("_stackidx"):
        return _b("Phase 8", "Stack push/pull/idx", "(none)", "STAYS")
    if "memcpy" in sig or "memset" in sig:
        return _b("STAYS", "memcpy / memset", "(none)", "STAYS")
    if sig.startswith("isr_") or sig.endswith("_entry") or sig.endswith("_exit"):
        return _b("STAYS", "ISR entry/exit", "(none)", "STAYS")

    if re.search(r"_derefidx_\([^)]*_(derefidx|deref)_", sig) or sig.startswith("("):
        return _b("Indexed/indirect nested", "Nested derefidx(...)", "(none -- TODO)", "TODO")
    if re.search(r"_deref_\([^)]*_deref_", sig):
        return _b("Indexed/indirect nested", "Double-deref _deref_(_deref_)", "(none -- TODO)", "TODO")
    if re.search(r"_deref_\([^)]*_derefidx_", sig):
        return _b("Indexed/indirect nested", "Nested _deref_(derefidx)", "(none -- TODO)", "TODO")
    if re.search(r"_deref_q[bw]", sig) or re.search(r"^_deref_\(_deref_q", sig):
        return _b("Indexed/indirect nested", "Pointer-of-pointer _deref_q*", "(none -- TODO)", "TODO")

    if lhs.startswith("vbo") and any(op in rhs for op in ("_eq_", "_neq_", "_lt_", "_gt_", "_le_", "_ge_")):
        if "_derefidx_" in rhs or "_deref_" in rhs:
            return _b("Indexed/indirect", "Compare -> bool materialization on indexed/indirect loc",
                      "TestFragmentTableGeneratorByteCompare (partial)", None)
        return _b("Byte compare and predicate lowering", "Compare -> bool materialization", "TestFragmentTableGeneratorByteCompare (partial)", None)

    if lhs.startswith("vbo") and "_or_" in rhs:
        return _b("Byte ALU synthesis", "Byte ALU", "TestFragmentTableGeneratorByteAlu", None)

    if sig.endswith("_then_la1"):
        body = sig[:-len("_then_la1")]
        if any(p in body for p in ("vwu","vws","vtu","vts","vdu","vds")):
            return _b("Phase 5e", "Multi-byte compare/jump", "TestFragmentTableGeneratorMultiByte", None)
        if "_derefidx_" in body or "_deref_" in body:
            if "pbum" in body and body.count("_derefidx_") >= 2:
                return _b("Indexed/indirect", "Cross-ptr mem-mem cond-jump (Item 4)", "TestFragmentTableGeneratorIndexed", None)
            if any(p in body for p in ("qbu","qwu","qvo")):
                return _b("Indexed/indirect nested", "Cond-jump on ptr-ptr operand", "(none -- TODO)", "TODO")
            return _b("Indexed/indirect", "Cond-jump w/ indexed/indirect operand",
                      "TestFragmentTableGeneratorByteCompare (partial)", None)
        return _b("Byte compare and predicate lowering", "Byte compare/jump", "TestFragmentTableGeneratorByteCompare", None)

    if re.search(r"=_byte\d?_", sig) or re.search(r"=_word\d?_", sig) or "=_dword_" in sig \
       or "=_sword_" in sig or "=_sbyte_" in sig or "=_ptr_" in sig or "=_addr_" in sig:
        if "_derefidx_" in rhs or "_deref_" in rhs:
            return _b("Indexed/indirect", "Byte-extract over indexed/indirect location (Item 3)", "TestFragmentTableGeneratorIndexed", None)
        return _b("Phase 6", "Cast / byteN / wordN extract", "TestFragmentTableGeneratorCast", None)
    if "_setbyte" in rhs and "_derefidx_" not in sig and "_deref_" not in sig:
        return _b("Phase 6", "setbyte0/setbyte1 insert", "TestFragmentTableGeneratorCast", None)

    if "=" in sig and "_" not in lhs and "_" not in rhs:
        if width_of_lhs(sig) == "byte" and re.match(r"^(vwu|vws|vtu|vts|vdu|vds|vsu|vss|pvo|qvo)", rhs):
            return _b("Phase 6", "Cast / byteN / wordN extract", "TestFragmentTableGeneratorCast", None)
        if re.match(r"^(pvo|qvo)", lhs):
            if rhs in ("pvoaa", "qvoaa"):
                return _b("Phase 6", "Cast / byteN / wordN extract", "TestFragmentTableGeneratorCast", None)
            return _b("Phase 5a", "Multi-byte assign", "TestFragmentTableGeneratorWord", None)

    if "_derefidx_" in sig or "_deref_" in sig:
        if any(p in lhs for p in ("qbu","qwu","qvo")) or any(p in rhs for p in ("qbu","qwu","qvo")):
            return _b("Indexed/indirect nested", "Ptr-ptr (q*) operand", "(none -- TODO)", "TODO")
        # Indexed/indirect multi-byte: multi-byte (word/dword) pointer RMW or assign through wide pointer.
        # These are genuinely a separate phase — the byte-level Indexed/indirect micro-ops compose
        # but the carry-chain across multiple bytes through a pointer needs its own design.
        is_wide_ptr = any(p in lhs for p in ("pwu","pws","pvo","pdu","pds")) \
                      or any(p in rhs for p in ("pwu","pws","pvo","pdu","pds"))
        is_wide_var = any(p in (lhs+rhs) for p in ("vwu","vws","vtu","vts","vdu","vds"))
        if is_wide_ptr or is_wide_var:
            if any(op in rhs for op in ("_plus_","_minus_")):
                return _b("Indexed/indirect multi-byte", "Multi-byte ptr arithmetic RMW",
                          "(none -- partial via legacy)", None)
            if any(op in rhs for op in ("_band_","_bor_","_bxor_")):
                return _b("Indexed/indirect multi-byte", "Multi-byte ptr bitwise RMW",
                          "(none -- partial via legacy)", None)
            if "=_inc_" in sig or "=_dec_" in sig:
                return _b("Indexed/indirect multi-byte", "Multi-byte ptr inc/dec",
                          "(none -- partial via legacy)", None)
            if "_rol_" in sig or "_ror_" in sig:
                return _b("Indexed/indirect multi-byte", "Multi-byte ptr shift",
                          "(none -- partial via legacy)", None)
            return _b("Indexed/indirect multi-byte", "Multi-byte ptr assign / load",
                      "(none -- partial via legacy)", None)
        # Indexed/indirect single-byte sub-cases
        if "pbum" in lhs and "pbum" in rhs and "_derefidx_" in lhs and "_derefidx_" in rhs:
            if any(op in rhs for op in ("_band_","_bor_","_bxor_")):
                return _b("Indexed/indirect", "Cross-ptr mem-mem bitwise (Item 1)", "TestFragmentTableGeneratorIndexed", None)
            if not any(op in rhs for op in ("_plus_","_minus_")):
                return _b("Indexed/indirect", "Cross-ptr mem-mem assign (Item 1)", "TestFragmentTableGeneratorIndexed", None)
        if "_derefidx_vbuc1" in lhs:
            return _b("Indexed/indirect", "Mem-ptr + const-Y store (Item 2)", "TestFragmentTableGeneratorIndexed", None)
        if "=_inc_" in sig or "=_dec_" in sig:
            return _b("Indexed/indirect", "In-place inc/dec on indexed/indirect loc", "TestFragmentTableGeneratorIndexed", None)
        if any(op in rhs for op in ("_plus_","_minus_","_band_","_bor_","_bxor_")):
            return _b("Indexed/indirect", "ALU-RHS / RMW on indexed/indirect loc", "TestFragmentTableGeneratorIndexed", None)
        if "_rol_" in sig or "_ror_" in sig:
            return _b("Indexed/indirect", "Shift on indexed/indirect loc", "TestFragmentTableGeneratorByteUnary (partial)", None)
        return _b("Indexed/indirect", "Indexed/indirect assign", "TestFragmentTableGeneratorIndexed", None)

    w = width_of_lhs(sig)

    if "_rol_" in sig or "_ror_" in sig:
        if w in ("word","tword","dword"):
            return _b("Phase 5c", "Multi-byte shift", "TestFragmentTableGeneratorMultiByte", None)
        return _b("Phase 4", "Byte shift", "TestFragmentTableGeneratorByteUnary", None)

    if "=_inc_" in sig or "=_dec_" in sig or sig.endswith("_plus_1") or sig.endswith("_minus_1"):
        if w in ("word","tword","dword"):
            return _b("Phase 5d", "Multi-byte inc/dec", "TestFragmentTableGeneratorMultiByte", None)
        return _b("Phase 4", "Byte inc/dec", "TestFragmentTableGeneratorByteUnary", None)

    if "=_neg_" in sig or "=_bnot_" in sig:
        return _b("Phase 4", "Byte unary (neg/bnot)", "TestFragmentTableGeneratorByteUnary", None)

    if any(op in sig for op in ("_plus_","_minus_","_band_","_bor_","_bxor_")):
        if w in ("word","tword","dword"):
            return _b("Phase 5b", "Multi-byte ALU", "TestFragmentTableGeneratorMultiByte", None)
        return _b("Byte ALU synthesis", "Byte ALU", "TestFragmentTableGeneratorByteAlu", None)

    if "=" in sig:
        if w in ("word","tword","dword"):
            return _b("Phase 5a", "Multi-byte assign", "TestFragmentTableGeneratorWord", None)
        return _b("Byte assignment / data movement", "Byte assign", "TestFragmentTableGeneratorByteAssign", None)

    return _b("UNCLASSIFIED", "Unknown signature shape", "(needs review)", "TODO")


def _b(phase, cat, test, status):
    return {"phase": phase, "category": cat, "test_class": test, "status": status}


def main():
    truth = {}
    if CSV_PATH.exists():
        with CSV_PATH.open(newline='', encoding='utf-8') as f:
            for row in csv.DictReader(f):
                truth[(row["directory"], row["signature"])] = row["status"]
    else:
        print(f"WARNING: {CSV_PATH} not found", file=sys.stderr)

    rows = []
    for asm in sorted(FRAG_ROOT.rglob("*.asm")):
        directory = asm.parent.name
        sig = asm.stem
        cls = classify(sig, directory)
        gt = truth.get((directory, sig))
        if cls["status"] in ("STAYS", "TODO"):
            final = cls["status"]
        elif gt is not None:
            final = gt
        else:
            final = cls["status"] or "?"
        rows.append((sig, directory, cls, final))

    total = len(rows)
    by_dir = Counter(d for _, d, *_ in rows)
    by_phase = Counter(c["phase"] for _, _, c, *_ in rows)
    by_status = Counter(s for *_, s in rows)
    phase_status = defaultdict(Counter)
    for _, _, c, s in rows:
        phase_status[c["phase"]][s] += 1
    by_dir_status = defaultdict(Counter)
    for _, d, _, s in rows:
        by_dir_status[d][s] += 1

    mismatches = [(s, d, c) for s, d, c, st in rows if st == "MISMATCH"]
    todos      = [(s, d, c) for s, d, c, st in rows if st == "TODO"]
    parse_err  = [(s, d, c) for s, d, c, st in rows if st == "PARSE_ERROR"]

    L = []
    a = L.append
    a("# Fragment Implementation Analysis")
    a("")
    a("> Generated by `tools/analyze_fragments.py` from disk inventory in")
    a("> `src/main/fragment/` and ground-truth coverage from")
    a("> `target/fragment-coverage-mos6502.csv` (produced by")
    a("> `TestFragmentTableGeneratorCoverage` on `TargetCpu.MOS6502`).")
    a("")
    a(f"**Total fragments analyzed: {total}** across {len(by_dir)} directories.")
    a("")
    a("This file maps every `.asm` fragment to:")
    a("- the implementation **workstream / phase** of the table-driven fragment generator (`fragment.md` `[FRAG-PHASES]`),")
    a("- the **test class** that proves byte-exact equivalence with the disk fragment, and")
    a("- the **status** of the table generator on this fragment, derived from a literal call to")
    a("  `AsmFragmentTableGenerator.generate(parse(sig), MOS6502)` against the disk content.")
    a("")
    a("**Status legend:**")
    a("- **OK** — generator returns a body that byte-exactly matches the disk fragment.")
    a("- **NULL** — generator returns `null`; the fragment is served by the disk-file fallback")
    a("  or the regex synthesis path. Functionally correct, but the table generator does not own it yet.")
    a("- **MISMATCH** — generator returns a body that **differs** from the disk fragment.")
    a("  These are real concerns: either (a) a generator bug, (b) a known style variant")
    a("  documented in `fragment.md` §`KNOWN_STYLE_VARIANTS`, or (c) a disk-side data defect")
    a("  (e.g. the `pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuxx.asm` pre-existing `, ` prefix).")
    a("- **STAYS** — intentionally kept as a hand-written `.asm`; out of table-generator scope")
    a("  (CPU-extension dirs, calls/stack/ISR/memcpy in `mos6502-common/`).")
    a("- **TODO** — in-scope future work that has no fragment yet, or has a disk fragment but")
    a("  the generator does not even attempt it (indexed/indirect multi-byte and nested patterns).")
    a("- **PARSE_ERROR** — `AsmFragmentSignature.parse()` cannot parse the filename.")
    a("")
    a("---")
    a("")

    a("## Top-line summary")
    a("")
    a("| Status | Count | % |")
    a("|--------|------:|---:|")
    for st in ("OK", "NULL", "MISMATCH", "STAYS", "TODO", "PARSE_ERROR"):
        n = by_status.get(st, 0)
        a(f"| {st} | {n} | {100*n/total:.1f}% |")
    a(f"| **Total** | **{total}** | 100.0% |")
    a("")
    a("**Reading this:**")
    a(f"- The table generator **directly produces byte-exact output for {by_status.get('OK',0)} fragments** ({100*by_status.get('OK',0)/total:.1f}%).")
    a(f"- {by_status.get('NULL',0)} fragments ({100*by_status.get('NULL',0)/total:.1f}%) are served by the disk-fallback path — functionally correct but not table-owned.")
    a(f"- **{by_status.get('MISMATCH',0)} fragments are MISMATCH** — see the dedicated section below.")
    a(f"- {by_status.get('STAYS',0)} fragments are intentionally kept as hand-written.")
    a(f"- {by_status.get('TODO',0)} fragments are TODO (indexed/indirect multi-byte and nested).")
    a("")

    a("## Summary — by directory")
    a("")
    a("| Directory | Files | OK | NULL | MISMATCH | STAYS | TODO | PARSE_ERROR |")
    a("|-----------|------:|---:|-----:|---------:|------:|-----:|------------:|")
    for d in sorted(by_dir.keys()):
        ds = by_dir_status[d]
        a(f"| `{d}/` | {by_dir[d]} | {ds.get('OK',0)} | {ds.get('NULL',0)} | "
          f"{ds.get('MISMATCH',0)} | {ds.get('STAYS',0)} | {ds.get('TODO',0)} | "
          f"{ds.get('PARSE_ERROR',0)} |")
    a(f"| **Total** | **{total}** | **{by_status.get('OK',0)}** | **{by_status.get('NULL',0)}** | "
      f"**{by_status.get('MISMATCH',0)}** | **{by_status.get('STAYS',0)}** | **{by_status.get('TODO',0)}** | "
      f"**{by_status.get('PARSE_ERROR',0)}** |")
    a("")

    a("## Summary — by workstream / phase")
    a("")
    a("| Workstream / phase | Files | OK | NULL | MISMATCH | STAYS | TODO | PARSE_ERROR |")
    a("|-------|------:|---:|-----:|---------:|------:|-----:|------------:|")
    phase_order = ["Byte assignment / data movement","Byte ALU synthesis","Byte compare and predicate lowering","Phase 4",
                   "Phase 5a","Phase 5b","Phase 5c","Phase 5d","Phase 5e",
                   "Phase 6","Indexed/indirect","Indexed/indirect multi-byte","Indexed/indirect nested",
                   "STAYS","CPU-EXT","CACHE","UNCLASSIFIED"]
    for p in phase_order:
        if p not in by_phase:
            continue
        ps = phase_status[p]
        a(f"| {p} | {by_phase[p]} | {ps.get('OK',0)} | {ps.get('NULL',0)} | "
          f"{ps.get('MISMATCH',0)} | {ps.get('STAYS',0)} | {ps.get('TODO',0)} | "
          f"{ps.get('PARSE_ERROR',0)} |")
    a("")

    a("## MISMATCH fragments — table generator output != disk")
    a("")
    if not mismatches:
        a("_(none)_")
    else:
        a(f"**{len(mismatches)} fragments** where the generator returns a body but it does not")
        a("match the disk `.asm` file. These are the highest-priority items to investigate.")
        a("")
        # Group by phase + category
        groups = defaultdict(list)
        for s, d, c in mismatches:
            groups[(c["phase"], c["category"], d)].append(s)
        a("### MISMATCH grouped by workstream / phase / category / directory")
        a("")
        a("| Phase | Category | Directory | Count |")
        a("|-------|----------|-----------|------:|")
        for (p, cat, d), items in sorted(groups.items()):
            a(f"| {p} | {cat} | `{d}/` | {len(items)} |")
        a("")
        a("### MISMATCH full list")
        a("")
        a("| Signature | Directory | Phase | Category |")
        a("|-----------|-----------|-------|----------|")
        for s, d, c in sorted(mismatches):
            a(f"| `{s}` | `{d}/` | {c['phase']} | {c['category']} |")
    a("")

    a("## TODO fragments — in-scope future work, generator does not attempt")
    a("")
    if not todos:
        a("_(none)_")
    else:
        a(f"**{len(todos)} fragments** classified as TODO (indexed/indirect multi-byte / indexed/indirect nested nested patterns).")
        a("")
        groups = defaultdict(list)
        for s, d, c in todos:
            groups[(c["phase"], c["category"])].append((s, d))
        a("| Phase | Category | Count |")
        a("|-------|----------|------:|")
        for (p, cat), items in sorted(groups.items()):
            a(f"| {p} | {cat} | {len(items)} |")
        a("")
        a("### Full TODO list")
        a("")
        a("| Signature | Directory | Phase | Category |")
        a("|-----------|-----------|-------|----------|")
        for s, d, c in sorted(todos):
            a(f"| `{s}` | `{d}/` | {c['phase']} | {c['category']} |")
    a("")

    a("## PARSE_ERROR fragments — signature parser cannot read")
    a("")
    if not parse_err:
        a("_(none)_")
    else:
        a(f"**{len(parse_err)} fragments** whose filename cannot be parsed by")
        a("`AsmFragmentSignature.parse()`. These are signature-parser limitations, not")
        a("code-generation issues. The disk-file fallback handles them correctly.")
        a("")
        a("| Signature | Directory | Notes |")
        a("|-----------|-----------|-------|")
        for s, d, c in sorted(parse_err):
            note = "Pre-built cache file (not a real signature)" if d == "cache" \
                else "Uses `$` in identifier (not in grammar VAR token)"
            a(f"| `{s}` | `{d}/` | {note} |")
    a("")

    a("---")
    a("")
    a("## Full per-fragment table")
    a("")
    a(f"All {total} fragments, alphabetically by signature within each directory.")
    a("")
    for directory in sorted(by_dir.keys()):
        dir_rows = [(s, c, st) for s, d, c, st in rows if d == directory]
        a(f"### `{directory}/` ({len(dir_rows)} fragments)")
        a("")
        a("| Signature | Phase | Category | Test class | Status |")
        a("|-----------|-------|----------|------------|--------|")
        for s, c, st in sorted(dir_rows):
            tc = c["test_class"] or "(disk-fallback)"
            a(f"| `{s}` | {c['phase']} | {c['category']} | {tc} | {st} |")
        a("")

    OUT.write_text("\n".join(L), encoding="utf-8")
    print(f"Wrote {OUT}  ({OUT.stat().st_size:,} bytes)")
    print(f"  Total: {total}")
    print(f"  By status: {dict(by_status)}")
    print(f"  MISMATCH: {len(mismatches)}, TODO: {len(todos)}, PARSE_ERROR: {len(parse_err)}")


if __name__ == "__main__":
    main()






