# Workflow

All work lives in GitHub issues: ideas, features, bugs, art, chores. The open issues are the list to work on.

## Labels

Each issue has one type and one status.

| Label | Kind | Meaning |
|---|---|---|
| `idea` | type | Not accepted yet. May be dropped. |
| `feature` | type | Accepted, will be built. |
| `bug` | type | Something is broken. |
| `art` | type | Texture, model, GUI or sound work. |
| `chore` | type | Tooling, tests, refactors, docs. |
| `needs-refining` | status | Too vague to start. Every new issue starts here. |
| `ready-for-agent` | status | Fully specified: an agent can take it without asking. |
| `ready-for-human` | status | Needs the user. Add the reason: `decision`, `playtest` or `art`. |
| `in-progress` | status | Claimed: someone works on it. Nobody else takes it. |
| `blocked` | status | Waits on another issue, linked in the issue. |
| `decision` | reason | A choice only the user can make (design, names, scope). |
| `playtest` | reason | Needs play-testing in game. |

An accepted idea becomes a `feature` (swap the label). A dropped idea is closed as "not planned", with a line saying
why.

## Ready for an agent

An issue is `ready-for-agent` when its "Done when" list says what the player sees or can do, nothing in it needs a
decision, and any art it needs can be a placeholder (see `CLAUDE.md`, Art). If one of these is missing, it is
`needs-refining` or `ready-for-human`.

## Working on an issue

1. Take an open `ready-for-agent` issue. Swap the label for `in-progress`.
2. Build it. If a decision or art comes up that you can't make, comment what is needed, swap the label for
   `ready-for-human` plus the reason, and stop.
3. Done: commit, then close the issue with a comment naming the commit.
4. New work found along the way becomes a new issue, not part of this one.

```bash
gh issue list --label ready-for-agent
gh issue edit 12 --remove-label ready-for-agent --add-label in-progress
gh issue close 12 --comment "Done in abc1234."
gh issue create --template issue.md --label idea
```
