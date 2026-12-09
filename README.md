# HD Pose Studio (`v0.3.1-beta`)

> Unofficial, noncommercial community animation editor for *The Legend of Dragoon* HD remaster.

Download from the **[v0.3.1-beta release](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/tag/v0.3.1-beta)** (Studio `62.2 MiB`, optional Companion `109.6 MiB`).

[First Steps](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/STUDIO_FIRST_STEPS.md) · [Live Game](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/LIVE_GAME.md) · [Known Limitations](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/KNOWN_LIMITATIONS.md) · [Build from Source](BUILD.md) · [License](LICENSE) · [Credits](CREDITS) · [Third-Party Notices](THIRD_PARTY.md) · [Companion Engine Source](https://github.com/LOD-HD-Remaster/Severed-Chains-HD/tree/studio-v0.3.1-beta-live-engine)

> **Beta Scope:** Custom character import and in-game replacement currently support **Dart only** (battle normal form and 9 supported field models). Other party members available for Studio-side calibration in `v0.2-beta` are not active for import in `v0.3.1-beta`.

---

## Which File Should I Download?

| File | Size | Do I need it? | What it is |
| --- | ---: | --- | --- |
| **[`HD-Pose-Studio-v0.3.1-beta-win64.zip`](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/download/v0.3.1-beta/HD-Pose-Studio-v0.3.1-beta-win64.zip)** | 62.2 MiB | **Yes (Everyone)** | Main Studio app + bundled Java + Interactive Academy v26.1. |
| **[`HD-Pose-Studio-v0.3.1-beta-live-engine-win64.zip`](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/download/v0.3.1-beta/HD-Pose-Studio-v0.3.1-beta-live-engine-win64.zip)** | 109.6 MiB | **Optional (In-game play)** | Companion runtime to test packaged Dart models, corrections, and Live Game. |

<details>
<summary><strong>Other Downloads (Standalone Academy, Source Archives &amp; Checksums)</strong></summary>

- `HD-Pose-Studio-v0.3.1-beta-academy-v26.1-learner.zip` (14.2 MiB) — Standalone offline Interactive Academy v26.1 (already bundled inside `win64.zip`).
- `HD-Pose-Studio-v0.3.1-beta-studio-source.zip` (2.6 MiB) — Studio source ([`v0.3.1-beta`](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/tree/v0.3.1-beta)).
- `HD-Pose-Studio-v0.3.1-beta-engine-source.zip` (2.8 MiB) — Companion Engine source ([`studio-v0.3.1-beta-live-engine`](https://github.com/LOD-HD-Remaster/Severed-Chains-HD/tree/studio-v0.3.1-beta-live-engine)).
- `HD-Pose-Studio-v0.3.1-beta-companion-third-party-source.zip` (74.6 MiB) — Corresponding source for bundled companion libraries (FFmpeg, LAME, OpenAL Soft, OpenJFX, Mod Loader, Script Recompiler, Dig Dabas).
- `HD-Pose-Studio-v0.3.1-beta-SHA256SUMS.txt` — SHA-256 checksums for all release archives.

</details>

---

## Quick Start: Choose Your Setup

### Path A: Studio Only (Pose, Calibrate & Interactive Academy)
*Java is bundled—no Player or separate Java installation is required.*

1. Download [`HD-Pose-Studio-v0.3.1-beta-win64.zip`](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/download/v0.3.1-beta/HD-Pose-Studio-v0.3.1-beta-win64.zip) and unzip it into a new, writable folder with a plain ASCII path (do not unzip over an older Studio, into `Program Files`, or into a game folder).
2. Download [`M3-4B1_STUDIO_STARTER_ASSETS.zip`](https://github.com/LOD-HD-Remaster/LOD-HD-Assets/releases/download/v0.1.0-beta/M3-4B1_STUDIO_STARTER_ASSETS.zip) from [LOD-HD-Assets v0.1.0-beta](https://github.com/LOD-HD-Remaster/LOD-HD-Assets/releases/tag/v0.1.0-beta) *(current Assets release—distinct from the superseded Player `v0.1.0-beta`)* and extract it into the folder containing `HD Pose Studio.exe`.
3. Run **`Launch Studio.cmd`** and select your extracted NTSC-U game files folder (containing `SCUS_944.91`).
4. **First-Launch Check:** Confirm the 3D viewport renders and open the bundled **Interactive Academy** or a starter character before importing a custom `.glb`.

### Path B: Play & Live-Preview In-Game (Optional)
*Requires Windows x64 [Java 25](https://docs.aws.amazon.com/corretto/latest/corretto-25-ug/downloads-list.html), official [Severed Chains 3.0.0 (Windows x64)](https://github.com/Legend-of-Dragoon-Modding/Severed-Chains/releases/tag/release-3.0.0), your NTSC-U game files or four disc images, and [LOD HD Player v0.1.2-beta](https://github.com/LOD-HD-Remaster/Severed-Chains-HD/releases/tag/v0.1.2-beta) for HD play.*

1. Download [`HD-Pose-Studio-v0.3.1-beta-live-engine-win64.zip`](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/download/v0.3.1-beta/HD-Pose-Studio-v0.3.1-beta-live-engine-win64.zip), extract it, and run **`Setup.cmd`** (uses built-in Windows PowerShell 5.1). It installs to `%LOCALAPPDATA%\LOD HD Studio Companion 0.3.1` without modifying your Player.
2. In Studio, choose **File → Set Game Corrections Folder…** and select (or create) a `corrections` folder inside the companion's `state` folder before exporting.
3. **Connect Live Game (manual step in `v0.3.1-beta`):** Start `Live Game.cmd`, switch Studio to **View → Advanced → Live Game**, expand **Live Game diagnostics**, paste the full path to `…\LOD HD Studio Companion 0.3.1\state\.launch\live-session.json` into **Session file (optional)**, press **Enter**, and click **Connect**.

**Upgrading from `v0.3-beta`:** Companion `Setup.cmd` installs side-by-side and copies your saves, packages, corrections, and settings. For Studio, copy `state` and `library\pose-studio\outputs` into the new Studio folder, re-select the corrections and companion `state` folders, and load an imported character before opening its saved project.

---

## Beta Status & Known Issues

- Tested on one Windows machine using scripted battle and field checks, fresh Player `v0.1.2-beta` + Companion installs, and `v0.3-beta` upgrade migration. Natural story play, field gameplay by playing, live-preview editing, and unaided new-user walkthroughs have not been verified in this beta.
- Visual quality of replacement models and corrections has not been formally accepted, and Windows binaries are not code-signed.
- See the **[v0.3.1-beta release notes](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/tag/v0.3.1-beta)** for the full list of changes, known issues, and detailed qualification record.

*This independent fan project uses AI-assisted development and generated replacement artwork. It is unaffiliated with Sony, the original developers, and the Severed Chains team. No original PS1 game data is included. Keep local retail references and exports private.*
