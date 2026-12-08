# Contributing to Bayan

Thanks for your interest! Bayan is free and open source (GPL-3.0). The Android app is in **early release**: it works end to end, and we're now testing Urdu, mixed speech and "Hey bot", and hardening reliability. See [docs/BUILD-PLAN.md](docs/BUILD-PLAN.md).

## Build and test
JDK 17 and the Android SDK (compileSdk 37). Put `sdk.dir=<your Android SDK path>` in `local.properties` (never committed), then:
```
./gradlew assembleDebug
./gradlew :shared:allTests :androidApp:testDebugUnitTest
```
Tests use fake providers; you don't need any API key to run them.

## Before you start
1. Read the [README](README.md) for the big picture.
2. Read [docs/RUNBOOK.md](docs/RUNBOOK.md), especially the objectives (§1) and the reliability rules (§2b).
3. Read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for how the code will be organised.
4. Check [docs/PROGRESS.md](docs/PROGRESS.md) for what's being worked on.

## Ways to help
- **Ideas and feedback:** open an issue describing the problem and who it helps.
- **Testing speech quality:** especially Urdu and mixed Urdu-English samples (don't upload private conversations).
- **Bug reports:** what you did, what you expected, what happened, your phone model and Android version. Never paste your API key.
- **Translations:** new UI languages are welcome.
- **Code:** pick an item from [docs/PROGRESS.md](docs/PROGRESS.md) or [docs/BUILD-PLAN.md](docs/BUILD-PLAN.md) and say in an issue that you're taking it.

## How changes get in
`main` is protected: every change goes through a pull request, and only the maintainer merges. Release APKs are built only by the maintainer.

## Pull requests
- One focused change per pull request, on its own branch.
- Say which objectives (e.g. O36, O48) your change serves.
- Follow the rules in [CLAUDE.md](CLAUDE.md): they apply to humans too (never lose recordings, theme tokens only, privacy, provider plug-ins).
- Include tests and update the docs you affect.
- Never commit API keys or other secrets.

## Using AI coding agents
You're welcome to use them. Point your agent at [CLAUDE.md](CLAUDE.md) first; you remain responsible for reviewing what it produces.

## License
By contributing, you agree your contributions are licensed under [GPL-3.0](LICENSE).
