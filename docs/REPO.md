# The MyriadThunder repository: flow for build threads

Repository: https://github.com/danieljport/MyriadThunder (public). It holds the mod source from 2.5.1.15 on. The project folder `/mnt/project-files/minecraft-mod-2026-11-10/` stays the place where jar zips, screenshots and release notes are delivered to Daniel; the repository is the source of record.

## What is in it, and what never goes in

In: `src/`, `tools/`, `fixtures/`, `data/`, `assets/`, Gradle wrapper and build files, `docs/` (`SETUP.md`, `RECIPE_BOOK.md`, `release-notes/RELEASE_NOTES-<version>.md`), `README.md`, `LICENSE` (all rights reserved), `.github/workflows/`.

Never commit (the `.gitignore` covers most of it, but check `git status` before every commit):
- Build output and caches: `build/`, `.gradle/`, `run/`, `out/`, jars (only `gradle/wrapper/gradle-wrapper.jar` is allowed), zips, wheels.
- Minecraft or Mojang files, `eula.txt`, world saves, screenshots, build logs (`logs/`).
- Internal hand-off notes (`handoff/`), design docs still in progress, anything naming the martial-realm source work, links to private claude.ai pages.
- Secrets, `.env`, `settings.local.json`, emails or user names in paths. Run a quick scan before pushing: `grep -rIniE 'claude\.ai|@gmail|ghp_|github_pat_|sk-ant|PRIVATE KEY|/Users/' --exclude-dir=.git .`
- Anything over about 100 MB in total: ask the coordinator first. The whole repository is about 60 MB today.

## Commit, branch and PR flow

1. Each thread works on its own branch (the harness gives the name, `claude/project-thread-...`). Never push to `main` directly, never force-push.
2. Start from the latest `main`: `git fetch origin main && git merge origin/main` (or branch from it).
3. Put the new source in the tree. For a normal release copy only what changed; for a whole-tree refresh unpack the published source zip over the tree. The zip also holds old copies of `RELEASE_NOTES.md`, `SETUP.md` and `RECIPE_BOOK.md`, `handoff/`, `logs/` and two `.whl` files: do not copy those into the root. The notes, SETUP and RECIPE_BOOK from the project folder go to `docs/`:
   - `docs/release-notes/RELEASE_NOTES-<version>.md` (new file per publish, older ones stay)
   - `docs/SETUP.md`, `docs/RECIPE_BOOK.md` (overwrite)
4. Keep `mod_version` in `gradle.properties` equal to the published version, and add a row to the version table in `README.md`.
5. Commit with a message that names the version and what changed, ending with the attribution lines the harness gives. One commit per published release is the norm; the pacing and `†` items go in the release notes, not the commit.
6. Push with `git push -u origin <branch>` (retry up to four times on network errors) and open a PR to `main`. The PR body starts with the attribution lines from the session context, lists what changed, what was left out, and the test plan. Assign `danieljport`.
7. Watch the `Build and self-test` check (about 3 minutes: `./gradlew build coretest townprints` on JDK 25). It must be green before Daniel merges. Never skip or disable a test to get green.
8. Daniel merges. The thread does not merge.

## Tags and releases

- After the PR is merged, run the **Draft release** workflow (Actions tab, Run workflow, on `main`, tag `v<version>`; or `workflow_dispatch` through the GitHub tools). A plain `git push` of a tag is refused (403) in the cloud sessions, so do not rely on it. A tag pushed by Daniel from his own machine also starts the workflow.
- The workflow builds the jar, runs the core self-test, zips the jar (some browsers refuse a bare jar download) and creates a **draft** GitHub Release with both attached, using `docs/release-notes/RELEASE_NOTES-<version>.md` as its text. The tag appears at the build commit when Daniel publishes the draft.
- The GitHub MCP tools here cannot create a release or a tag directly.
- Delivery to Daniel as before: jar zip, release notes and SETUP in the project folder.

## CI notes

- Workflows pin actions by major tag (`actions/checkout@v4`, `actions/setup-java@v4` with Temurin 25, `gradle/actions/setup-gradle@v4`). The cloud-only gotchas (Oracle JDK download, the Maven Central mirror for 429 errors) do not apply on GitHub runners.
- CI does not run the client game tests (they need a display and take long). Run those in the cloud as before (`MT_TEST=<name> LIBGL_ALWAYS_SOFTWARE=1 SDL_VIDEO_FORCE_EGL=1 xvfb-run -a ./gradlew runClientGameTest -PclientTests`) and report them in the release notes.
- `tools/release.sh` writes to `/mnt/project-files/...` paths of the cloud builder; it is kept in the repository for the record.

## Rules that still apply

British English, no em dashes anywhere (code comments, docs, in-game text). Never hand-edit `myriadthunder_tune.json`: change the rules, then `./gradlew calibrate` and `pacing`. Generated files come from `tools/` generators, so edit the generator.
