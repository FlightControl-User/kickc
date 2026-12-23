## Overview

This fixture exercises AOT multi-source linking with a deterministic Conway Life simulation.

- Internal grid: 80x50 cells (2x2 logical cells packed into one character)
- Render target: 40x25 screen at `$0800`
- Optional mirror target: `$0400` for compatibility with default screen tooling
- Runtime determinism: fixed seed pattern and fixed generation count (`LIFE_CYCLES`)

### Source layout

- `life-seed.c` - deterministic initial patterns
- `life-neighbor.c` - wrapped neighbor counting
- `life-rule.c` - Conway transition rules
- `life-step.c` - stepping logic across N generations
- `life-pack.c` - 2x2 cell pack to 4-bit nibble
- `life-glyph.c` - nibble to graph glyph lookup
- `life-render.c` - render to `$0800` and mirror helper
- `life-main.c` - executable consumer using generated `.i` headers

### Deployment variants

Use one of:

- `mem-varcall/life.m`
- `mem-stackcall/life.m`
- `zp-varcall/life.m`
- `zp-stackcall/life.m`

All variants should produce the same final frame in runtime `.result` output.

