# KickC development instructions

Use one permanent Git worktree per development area and one branch per
implementation task. A task may span several related commits.

## Worktree responsibilities

| Worktree | Normal branch | Responsibility |
|---|---|---|
| `kickc` | `master-kickc` | Integration and releases |
| `kickc-compiler` | `feature/compiler` | Compiler, ICL, linker and optimization |
| `kickc-ide` | `feature/ide` | KickC-IQ editor, projects and user interface |
| `kickc-debugger` | `feature/debugger` | KickC-Debug, breakpoints, watches and inspectors |
| `kickc-runtime` | `feature/runtime` | Runtime, machine emulation, peripherals and IC modules |

The four area branches are starting points for their worktrees. Switch to
the task branch in the same directory. Use local `master-kickc` as the base
for new tasks unless the user specifies another base.

## Starting a task

1. Identify the requested outcome and the area responsible for it. For
   discussion, investigation, planning or review alone, leave branches unchanged.
2. Before editing, run `git worktree list` and `git status --short --branch`.
   Check that the current worktree fits the task and read any applicable
   module `AGENTS.md` files.
3. If switching would carry unrelated changes into the task, or the branch
   is checked out elsewhere, explain the conflict before proceeding. Never
   discard, overwrite or silently stash existing work.
4. Reuse the task branch when continuing work. For a new implementation task,
   choose a descriptive branch name and create it in the appropriate worktree
   with `git switch -c <task-branch> master-kickc`.
5. Report the worktree and active branch before making changes.

## Branch naming

Use a lowercase, hyphenated description after the prefix.

| Task | Example |
|---|---|
| Enhancement | `feature/icl-object-files` |
| Bug fix | `fix/register-allocation` |
| Refactoring | `refactor/fragment-synthesis` |
| Optimization | `optimization/ssa-coalescing` |
| Experiment | `experiment/icl-format` |
| Documentation | `docs/linker-guide` |

## Task isolation

- Focus on the requested task. Report unrelated bugs separately and avoid
  unrelated fixes, refactoring and formatting changes.
- Keep required changes across modules on the same task branch. Separate
  them into logical commits when the user requests commits.
- Only modify another worktree with the user's authorization.

## Integration

- Reserve `master-kickc` for integration, releases and explicitly requested
  repository maintenance. Do implementation work on task branches.
- Get explicit approval before merging into `master-kickc`, pushing branches,
  deleting branches or worktrees, or rewriting published history.

## Testing

- Add a regression test for each bug fix and appropriate coverage for new
  functionality. See `CONTRIBUTING.md` for build and test commands.
- Run the relevant tests before declaring the task complete. Report what
  passed, what failed and anything that remains untested.

## Committing

- Commit only when requested. Review the full diff and the staged changes.
- Stage only files belonging to the task. Preserve unrelated staged work
  and exclude generated build artifacts and local IDE state.
- Write descriptive commit messages explaining the purpose and implementation
  of the change.
