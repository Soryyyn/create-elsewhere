---
name: bump
description: Release a new version of Create - Elsewhere - bump mod_version to the next 0.n, wait for the full test suite on GitHub Actions, tag, add the notes to CHANGELOG.md, and publish a GitHub pre-release with the jar and the notes. Use when the user types /bump or asks to release, cut or publish a new version.
---

# Release a new version

Every release is a **pre-release** and stays below 1.0: versions are `0.n.0`. `/bump` goes to the next minor
(`0.16.0` -> `0.17.0`). Only when the user asks for a patch or fix release does it bump the last number
(`0.16.0` -> `0.16.1`). Never touch the leading `0`; if `mod_version` doesn't start with `0.`, stop and ask.

The tag is `v<version>+<minecraft_version>` (`v0.17.0+26.3`), the release title is the tag, and the jar
`create-elsewhere-26.3-<version>.jar` is attached. The same notes go on top of `CHANGELOG.md` in the root,
under `## <version> - <date>`, newest first.

The user's unfinished art sits uncommitted in the tree, so the jar comes from a clean worktree of the commit, never
from the working tree. The tests run on GitHub Actions (`.github/workflows/tests.yml`) on every pull request and every push to `main`.

## 1. Check

```bash
cd "$(git rev-parse --show-toplevel)" && git fetch origin --tags
git status -sb | head -1
git diff --quiet HEAD -- gradle.properties CHANGELOG.md || echo "gradle.properties or CHANGELOG.md has uncommitted changes"
last=$(git describe --tags --abbrev=0) && echo "last: $last" && git log --format='%h %s' "$last"..HEAD
```

Stop and say why if: not on `main`, `main` is behind `origin/main`, `gradle.properties` or `CHANGELOG.md` has
uncommitted changes, or there are no commits since the last tag. Ahead of `origin/main` is fine: those commits go out with the release.

## 2. Draft version and notes, then ask

Work out the new version and tag from `gradle.properties` (`mod_version`, `minecraft_version`).

Write the notes from the commits since the last tag (read their bodies, and `docs/features.md` and
`docs/glossary.md` for names), to `$TMPDIR/elsewhere-release-notes.md`. Match the earlier releases (`gh release view <last tag>`):

- First line: a bold headline naming the theme, e.g. `**Honey sticks, slime bounces, and wax**`.
- Then bullets for what a player sees: new, changed and removed items, blocks, fluids and mechanics, with recipes
  and numbers. New names in bold. Sub-bullets for the parts of one feature.
- A last bullet when new items or blocks have placeholder art.
- Leave out ideas-list, docs, test, tooling and refactor commits.

Run the `unslop` skill over the notes. Then show the user the version, the tag and the notes, and **wait for their
OK**. Apply their changes to the notes first. From here on it runs without asking.

## 3. Wait for the tests on GitHub Actions

Push `main` (if it is ahead), then wait for the `Tests` run of that commit, in the background (Bash
`run_in_background: true`, so it shows under `/tasks`). A push that only changes docs, skills or art sources runs
no tests (the workflow's `paths-ignore`): then this starts a run by hand. A run takes about 12 minutes; one that
already finished returns at once.

```bash
cd "$(git rev-parse --show-toplevel)" && git push -q origin main && sha=$(git rev-parse HEAD) \
  && run() { gh run list --workflow tests.yml --commit "$sha" --limit 1 --json databaseId -q '.[0].databaseId'; } \
  && for i in $(seq 15); do id=$(run); [ -n "$id" ] && break; sleep 2; done \
  && { [ -n "$id" ] || { gh workflow run tests.yml --ref main \
       && for i in $(seq 30); do sleep 2; id=$(run); [ -n "$id" ] && break; done; }; } \
  && gh run watch "$id" --exit-status --interval 60 > /dev/null; gh run view "$id" --json conclusion,url -q '"\(.conclusion) \(.url)"'
```

Don't poll: wait for the task notification. Go on only on `success`. If it failed, stop: report the failing test
from `gh run view <id> --log-failed | grep -E 'FAILED|Caused by|BUILD' | tail -20`, and get the screenshots with
`gh run download <id> -p 'screenshots-*' -D "$TMPDIR/ci-screenshots"` (one folder for each of the four parts). Nothing is committed or tagged. If it was
cancelled, a newer push to `main` replaced it: wait for that commit's run instead.

## 4. Bump, build, tag, publish

Only after the tests pass. Replace `0.17.0` / `v0.17.0+26.3` with the real version and tag. Bump the version and
put the notes on top of `CHANGELOG.md` (above the first `## `), in one commit:

```bash
cd "$(git rev-parse --show-toplevel)" \
  && sed -i '' 's/^mod_version = .*/mod_version = 0.17.0/' gradle.properties \
  && { printf '## %s - %s\n\n' 0.17.0 "$(date +%F)"; cat "$TMPDIR/elsewhere-release-notes.md"; } > "$TMPDIR/elsewhere-changelog-entry.md" \
  && awk -v entry="$TMPDIR/elsewhere-changelog-entry.md" \
       '!done && /^## /{while((getline l < entry)>0) print l; print ""; done=1} {print}' CHANGELOG.md > CHANGELOG.md.new \
  && mv CHANGELOG.md.new CHANGELOG.md \
  && git diff --stat \
  && git add gradle.properties CHANGELOG.md \
  && git commit -F - <<'EOF'
Release 0.17.0

Claude-Session: <session link from the attribution reminder>
EOF
```

Then build the jar from that commit in the worktree, tag, push and publish:

```bash
cd "$(git rev-parse --show-toplevel)" \
  && wt="$TMPDIR/elsewhere-release" && v=0.17.0 && tag="v0.17.0+26.3" \
  && { git worktree remove --force "$wt" 2>/dev/null; true; } \
  && git worktree add --detach "$wt" HEAD \
  && export JAVA_HOME="$(command ls -d ~/.gradle/jdks/eclipse_adoptium-25-*/jdk-25*/Contents/Home | tail -1)" \
  && (cd "$wt" && bash gradlew build -q) \
  && git tag "$tag" \
  && git push origin main "$tag" \
  && gh release create "$tag" "$wt/build/libs/create-elsewhere-26.3-$v.jar" \
       --verify-tag --prerelease --title "$tag" --notes-file "$TMPDIR/elsewhere-release-notes.md" \
  && git worktree remove --force "$wt"
```

Stage only `gradle.properties` and `CHANGELOG.md`, never `-A`. If the build or push fails, report it and stop; don't retry with
force.

## 5. Report

One line: the version and the release URL `gh release create` printed.
