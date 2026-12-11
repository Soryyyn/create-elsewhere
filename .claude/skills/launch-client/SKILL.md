---
name: launch-client
description: Launch the game (Gradle runClient, with JEI) so the user can play-test Create - Sticky Situation. Use when the user types /launch-client or asks to start, launch or open the client or the game.
---

# Launch the client

1. **Nothing else may hold the game or Gradle.** If a game is already open, say so and stop; close it only if the
   user asks, and never kill a process this session did not start. Wait for a game test or build this session
   started to finish first.

   ```bash
   ps -axo command | grep -c '[K]notClient'   # must print 0
   ```

2. **Start it in the background** (Bash with `run_in_background: true`, so it shows under `/tasks`), from the
   repository root:

   ```bash
   cd "$(git rev-parse --show-toplevel)" \
     && export JAVA_HOME="$(ls -d ~/.gradle/jdks/eclipse_adoptium-25-*/jdk-25*/Contents/Home | tail -1)" \
     && bash gradlew runClient > "${CLAUDE_JOB_DIR:-$TMPDIR}/tmp/client.log" 2>&1
   ```

   (`mkdir -p "${CLAUDE_JOB_DIR:-$TMPDIR}/tmp"` first if that folder is missing.) runClient adds JEI and MezzConfig
   by itself; add `-Pno_jei` only if the user wants the game without JEI. The window takes about a minute.

3. **Tell the user it is starting**, in one line. Don't poll the log or sleep: the task notification comes when the
   game closes.

4. **When it closes**, read the end of the log and report in one or two lines: closed normally, or crashed and why.

   ```bash
   grep -E 'Stopping!|Minecraft Crash Report|Caused by|Exception in|BUILD (SUCCESSFUL|FAILED)' "${CLAUDE_JOB_DIR:-$TMPDIR}/tmp/client.log" | tail -20
   ```

   A crash report also lands in `run/crash-reports/`. The Flywheel "Close the existing render pass" error in the
   log is Create's, harmless, and not worth reporting.

While the game is open, don't run Gradle (builds, tests): they fight over the same files.
