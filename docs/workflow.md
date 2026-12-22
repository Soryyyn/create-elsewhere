# Workflow

All work lives in GitHub issues: ideas, features, bugs, art, chores. The open issues are the list to work on.

## Labels

Each issue has one type and one status.

| Label             | Kind   | Meaning                                                          |
| ----------------- | ------ | ---------------------------------------------------------------- |
| `idea`            | type   | Not accepted yet. May be dropped.                                |
| `feature`         | type   | Accepted, will be built.                                         |
| `bug`             | type   | Something is broken.                                             |
| `art`             | type   | Texture, model, GUI or sound work.                               |
| `chore`           | type   | Tooling, tests, refactors, docs.                                 |
| `needs-refining`  | status | Too vague to start. Every new issue starts here.                 |
| `ready-for-agent` | status | Fully specified: an agent can take it without asking.            |
| `ready-for-human` | status | Needs the user. Add the reason: `decision`, `playtest` or `art`. |
| `in-progress`     | status | Claimed: someone works on it. Nobody else takes it.              |
| `blocked`         | status | Waits on another issue, linked in the issue.                     |
| `decision`        | reason | A choice only the user can make (design, names, scope).          |
| `playtest`        | reason | Needs play-testing in game.                                      |

An accepted idea becomes a `feature` (swap the label). A dropped idea is closed as "not planned", with a line saying
why.

## Ready for an agent

An issue is `ready-for-agent` when its "Done when" list says what the player sees or can do, nothing in it needs a
decision, and any art it needs can be a placeholder (see `CLAUDE.md`, Art). If one of these is missing, it is
`needs-refining` or `ready-for-human`.

## Working on an issue

Each issue gets its own branch and pull request. The user's checkout stays on `main`.

1. Take an open `ready-for-agent` issue. Swap the label for `in-progress`.
2. Make a branch `<issue>-<short-name>` from an up-to-date `main`, in its own worktree.
3. Build it there. If a decision or art comes up that you can't make, comment what is needed, swap the label for
   `ready-for-human` plus the reason, and stop.
4. Push and open a draft pull request: what and why in 1-3 lines, what to try in game, and `Closes #<issue>`. The full
   test suite runs on it.
5. Tests green: mark it ready. The user play-tests it, with the game launched from the worktree.
   The first `runClient` in a worktree copies the settings and worlds (`run/`) from the main checkout.
6. The user squash merges it, which closes the issue and deletes the branch. Then remove the worktree.
7. New work found along the way becomes a new issue, not part of this one.

Straight to `main`, without an issue or a pull request: the user's own art, docs, and fixes of a line or two. Releases
(`/bump`) are made from `main`.

```bash
gh issue list --label ready-for-agent
gh issue edit 12 --remove-label ready-for-agent --add-label in-progress
git fetch origin && git worktree add -b 12-cloning-chamber \
  ~/projects/.worktrees/create-elsewhere/12-cloning-chamber origin/main
gh pr create --draft --title "Add the Cloning Chamber" --body-file - # ends with "Closes #12"
gh issue create --template issue.md --label idea
```
