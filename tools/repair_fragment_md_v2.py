"""
Repair manual/optimizations/fragment.md (conservative mode).

The corruption is non-uniform across the prefix (lines 1..1211), so we do
NOT attempt automatic full restructuring. We:
  1. Backup the corrupted file (once).
  2. Move the H1 + tail (originally at lines 1212+) to the front, so the
     document begins naturally with `# Fragment Generator ...`.
  3. Insert a "## Status Overview" + a "Where to Read What" mini-TOC right
     after the H1.
  4. Dedupe a duplicate `## [FRAG-FURTHER]` block in the tail.
  5. Re-emit the [FRAG-6502-FLAGS] section in correct natural reading order.
  6. Reverse the leading numbered list "7. .. 1." back to "1. .. 7.".
  7. Append the rest of the corrupt prefix verbatim under a clearly-labeled
     "# Status Updates and Architecture Addenda" wrapper.
"""
from __future__ import annotations
import re, sys, io, os

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

SRC = 'manual/optimizations/fragment.md'
DST = 'manual/optimizations/fragment.md'
BACKUP = 'manual/optimizations/fragment.md.corrupt.bak'

H1_MARKER = '# Fragment Generator'
HEADING_RE = re.compile(r'^(#{1,6}) (.+?)\s*$')
NUM_ITEM_RE = re.compile(r'^(\s*)(\d+)\.(\s+)(.*)$')


def reverse_numbered_list_top_level(body):
    items = []
    lead = []
    seen = False
    for ln in body:
        m = NUM_ITEM_RE.match(ln)
        if m and m.group(1) == '':
            items.append([ln])
            seen = True
        else:
            if seen:
                items[-1].append(ln)
            else:
                lead.append(ln)
    if len(items) < 2:
        return body
    nums = [int(NUM_ITEM_RE.match(it[0]).group(2)) for it in items]
    if not all(nums[i] > nums[i+1] for i in range(len(nums)-1)):
        return body
    items_rev = list(reversed(items))
    out = list(lead)
    for new_idx, it in enumerate(items_rev, 1):
        m = NUM_ITEM_RE.match(it[0])
        it[0] = f"{m.group(1)}{new_idx}.{m.group(3)}{m.group(4)}"
        out.extend(it)
    return out


def repair_flags_section(prefix):
    flags_h2_idx = None
    for i, l in enumerate(prefix):
        if l.startswith('## [FRAG-6502-FLAGS]'):
            flags_h2_idx = i
            break
    if flags_h2_idx is None:
        return [], 0
    block = prefix[: flags_h2_idx + 1]
    headings = []
    pending = []
    for line in block:
        m = HEADING_RE.match(line)
        if m:
            headings.append((len(m.group(1)), line, pending))
            pending = []
        else:
            pending.append(line)

    by_title = {}
    for lv, h, body in headings:
        key = h.lstrip('#').strip()
        by_title[key] = (lv, h, body)

    natural_h4_order = [
        'Load / Store / Transfer',
        'Arithmetic',
        'Increment / Decrement',
        'Bitwise Logic',
        'Shifts and Rotates',
        'Flag Set / Clear',
        'Branch Instructions',
        'Stack and Control Flow',
    ]

    out = []
    h2_keys = [k for k in by_title if k.startswith('[FRAG-6502-FLAGS]')]
    if not h2_keys:
        return [], 0
    h2_key = h2_keys[0]
    _, h2_line, _ = by_title[h2_key]
    out.append(h2_line)
    out.append('')
    out.append('Understanding which CPU flags each instruction modifies is essential for correct')
    out.append('fragment generation. On the 6502, the status register (P) contains:')
    out.append('')
    out.append('| Bit | Flag | Name | Set when |')
    out.append('|-----|------|------|----------|')
    out.append("| 7 | **N** | Negative | Result bit 7 is 1 (two's complement negative) |")
    out.append('| 6 | **V** | Overflow | Signed arithmetic overflow (result changed sign unexpectedly) |')
    out.append('| 1 | **Z** | Zero | Result is exactly zero |')
    out.append('| 0 | **C** | Carry | Unsigned carry out (add) / borrow **not** taken (subtract) |')
    out.append('')
    out.append('Other flags (D=Decimal, I=Interrupt disable, B=Break) are never implicitly set by')
    out.append('data-processing instructions and are not relevant to fragment generation.')
    out.append('')

    if 'Complete Flag Effects by Instruction' in by_title:
        _, h3, body = by_title['Complete Flag Effects by Instruction']
        out.append(h3)
        out.extend(body)
        for h4_key in natural_h4_order:
            if h4_key in by_title:
                _, h4, h4body = by_title[h4_key]
                out.append(h4)
                out.extend(h4body)

    if 'Summary: Instructions That Do NOT Touch Carry' in by_title:
        _, h3, body = by_title['Summary: Instructions That Do NOT Touch Carry']
        out.append(h3)
        out.extend(body)

    if 'Implications for Fragment Generation' in by_title:
        _, h3, body = by_title['Implications for Fragment Generation']
        out.append(h3)
        out.extend(reverse_numbered_list_top_level(body))

    return out, flags_h2_idx + 1


def dedupe_frag_further(tail):
    indices = [i for i, l in enumerate(tail) if l.startswith('## [FRAG-FURTHER]')]
    if len(indices) < 2:
        return tail
    return tail[:indices[0]] + tail[indices[1]:]


STATUS_OVERVIEW = '''## Status Overview

> Last updated: 2026-04-21. This is the authoritative phase-status table; it
> is updated as each phase lands.

| Phase | Title                                                  | Status | Coverage / scope (one line) |
|------:|--------------------------------------------------------|:------:|------|
| 1     | Table infrastructure & byte assignment                 | OK | All byte load/store/move; Stage M2 micro-op path wired. |
| 2     | Byte ALU (`_plus_`/`_minus_`/`_band_`/`_bor_`/`_bxor_`)| WIP | Legacy + micro-op parity reached for mos6502; CPU peepholes pending. |
| 3     | Byte comparisons & conditional jumps                   | WIP | 39 patterns parity; `wdc65c02` `bra` for unconditional GE 0. |
| 4     | Shifts, inc/dec, unary                                 | WIP | 61/66 byte `.asm` matched; nested-deref/word-ptr deferred to P5/indexed/indirect. |
| 4.5   | tword fragment infrastructure                          | OK | Enums + grammar updated; 3-byte width supported throughout P5. |
| 5a    | Multi-byte assignment (word/tword/dword)               | OK | All same-width / zero-extend / truncation cases. |
| 5b    | Multi-byte ALU (carry-chain + bitwise)                 | WIP | Stage M2 wired; identical output across CPUs at this phase. |
| 5c    | Multi-byte shifts (left/right unsigned + RIGHT_SIGNED) | WIP | Stage M2 wired; native equivalents on other CPUs none. |
| 5d    | Multi-byte inc/dec (Z-flag carry chain)                | WIP | Stage M2 wired; INW/DEW deferred to 65CE02. |
| 5e    | Multi-byte comparisons & zero-tests                    | WIP | EQ/NEQ/LT/GE wired; `wdc65c02` `bra` peephole pending. |
| 6     | Type casts & byte/word extraction                      | WIP | Core byte/word/zero-/sign-widening complete; tword variants deferred. |
| 7     | Indexed & indirect access patterns                     | WIP | Core 47/47 byte-exact; 4 originally-deferred items now in active implementation. |
| 8     | Retire redundant regex synthesis rules                 | TODO | Not started; pending Indexed/indirect closure + nested-deref resolver. |

Status legend: **OK** = complete, **WIP** = in progress, **TODO** = not started.

### Where to Read What

| You want to know about... | Section |
|---|---|
| What this generator is and the overall goal | `[FRAG-GOAL]` |
| How operands map to 6502 storage locations  | `[FRAG-ANALYSIS-LOCATIONS]` |
| The categories of operations to generate    | `[FRAG-ANALYSIS-OPS]` |
| The phased implementation plan + each phase | `[FRAG-PHASES]` |
| The micro-op IR architecture                | `[FRAG-MICROOP]` (in Addenda) |
| Multi-byte table-design tables A-H          | `[FRAG-MULTIBYTE-TABLES]` (in Addenda) |
| The tword type spec                         | `[FRAG-TWORD-TYPE]` (in Addenda) |
| 6502 instruction-flag reference             | `[FRAG-6502-FLAGS]` (in Addenda) |
| Test classes & validation strategy          | `[FRAG-VALIDATION]` |
| Cross-cutting design notes                  | `[FRAG-FURTHER]` |
| Detailed per-phase rich status & checklists | "Status Updates and Architecture Addenda" near the bottom of this file |
'''


ADDENDA_NOTICE = '''---

# Status Updates and Architecture Addenda

> The sections below were appended after the original design document above.
> They contain richer per-phase status, the Micro-Op IR architecture, the
> Multi-byte table designs, the tword type spec, the 6502 flag reference, and
> the Indexed/indirect implementation plan. The [FRAG-6502-FLAGS] sub-tree has been
> re-ordered to natural reading order. Some H3 sub-section ordering inside
> the other addenda may not reflect a fully-natural reading order - they were
> preserved verbatim to avoid information loss; future cleanup can fold them
> into the appropriate places (e.g. richer Phase-7 status into [FRAG-PHASES]).
'''


def main():
    with open(SRC, 'r', encoding='utf-8', newline='\n') as f:
        text = f.read()
    lines = text.split('\n')

    h1_idx = None
    for i, l in enumerate(lines):
        if l.startswith(H1_MARKER):
            h1_idx = i
            break
    if h1_idx is None:
        sys.exit('H1 marker not found')

    prefix = lines[:h1_idx]
    tail = lines[h1_idx:]

    if not os.path.exists(BACKUP):
        with open(BACKUP, 'w', encoding='utf-8', newline='\n') as f:
            f.write(text)

    flags_repaired, flags_consumed = repair_flags_section(prefix)
    remaining_prefix = prefix[flags_consumed:]

    tail = dedupe_frag_further(tail)

    out = []
    out.append(tail[0])
    out.append('')
    out.extend(STATUS_OVERVIEW.splitlines())
    out.append('')
    out.extend(tail[1:])
    out.append('')
    out.extend(ADDENDA_NOTICE.splitlines())
    out.append('')
    out.extend(flags_repaired)
    out.append('')
    out.extend(remaining_prefix)

    cleaned = []
    blank_run = 0
    for l in out:
        if l.strip() == '':
            blank_run += 1
            if blank_run <= 2:
                cleaned.append('')
        else:
            blank_run = 0
            cleaned.append(l)
    while cleaned and cleaned[-1] == '':
        cleaned.pop()
    cleaned.append('')

    with open(DST, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(cleaned))

    print(f'wrote {DST}: {len(cleaned)} lines')


if __name__ == '__main__':
    main()

