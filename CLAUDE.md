# CLAUDE.md: guide for AI agents working on Bayan

Read this file before doing anything in this repository. It is the single reference point for AI coding agents (Claude Code and others). Humans: see [CONTRIBUTING.md](CONTRIBUTING.md).

## What this project is
Bayan is an open-source (GPL-3.0) Android app, iOS later. A floating bubble appears over any app when a text box is focused; the user taps it, speaks, and clean AI-formatted text (English/Urdu) is typed into the box and copied to the clipboard. Saying "Hey bot …" turns the speech into an instruction for the AI.

**Current status: building the MVP.** Follow [docs/BUILD-PLAN.md](docs/BUILD-PLAN.md); check [docs/PROGRESS.md](docs/PROGRESS.md) for what is done and what is next.

## Read these first
0. [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md): the plain list of what must keep working. Before every change, merge or new feature, check the change against it and do not break a MUST item.
1. [docs/RUNBOOK.md](docs/RUNBOOK.md): the source of truth. Objectives **O1–O48** (§1), modes, settings, reliability rules (§2b), decisions log, open questions.
2. [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): diagrams, layers, patterns, tech stack, theming rules.
3. [docs/PROGRESS.md](docs/PROGRESS.md): current phase and to-do list.

If anything here conflicts with the runbook, the runbook wins. If the runbook seems wrong or incomplete, ask the maintainer; don't silently change a requirement.

## Non-negotiable rules
1. **Never lose a recording (O36).** Audio is written to disk while recording; the history entry exists before any network call; failures keep the audio. Never add code that deletes audio before its transcript is safely stored, and never let the history limit remove an item that is still waiting to retry.
2. **Theme tokens only (O48).** No hard-coded colors or fonts outside `shared/theme/`. Every new screen, overlay, dialog or notification uses theme tokens and works in every theme in light and dark.
3. **Privacy (O14, O34, O41).** No backend, no analytics, no cloud backup. The app never reads chats or screen content. API keys stay encrypted in the Android Keystore, are never logged, and are sent only to their own provider.
4. **Providers are plug-ins.** New AI services implement the existing provider interfaces (Strategy pattern). Don't call a provider directly from UI or domain code.
5. **Simple by default (O38).** New options go in Advanced settings unless the maintainer says otherwise, and every option gets a plain-language pros/cons description (O35).
6. **Requirements trace.** Reference objective IDs (e.g. "O36") in pull requests and in comments where behaviour exists because of a requirement.

## How to work here
- **Plan before coding:** state which objectives your change serves and which files it touches.
- **Architecture:** Clean architecture (UI → domain → data), MVVM with one-way data flow, Koin for DI, Kotlin Flow for state. Shared logic goes in the Kotlin Multiplatform `shared/` module; Android-only code (overlay, Accessibility, recorder services) in `androidApp/`.
- **Tests:** add unit tests for domain logic; screenshot tests for UI in every theme × light/dark; the reliability tests in RUNBOOK §2b must keep passing.
- **Docs are part of the change:** update `docs/PROGRESS.md` when you finish an item, add new decisions to the decisions log in `docs/RUNBOOK.md`, and update `docs/ARCHITECTURE.md` if the structure changes.
- **Git:** work on a branch and open a pull request. Never push to `main` directly, and never push without the maintainer's approval.
- **Secrets:** never commit API keys, keystores or `.env` files. Tests use fake providers.
- **Licensing:** only add dependencies whose licenses are compatible with GPL-3.0.

## Repository map
```
README.md            project overview
CLAUDE.md            this guide (AGENTS.md points here)
CONTRIBUTING.md      guide for human contributors
LICENSE              GPL-3.0
docs/
  RUNBOOK.md         requirements, objectives, decisions (source of truth)
  ARCHITECTURE.md    diagrams, patterns, stack, theming
  PROGRESS.md        done / to do
  BUILD-PLAN.md      MVP build steps, toolchain, who owns which package
androidApp/          Android app: UI, overlay, Accessibility, recorder service
shared/              Kotlin Multiplatform: domain, data, providers, theme
```
