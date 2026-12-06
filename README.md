# HD Pose Studio (`v0.2-beta`)

> **Unofficial, noncommercial community animation editor & Native Actor Explorer** for *The Legend of Dragoon HD Remaster*.

**No previous Studio version is required.** Download `HD-Pose-Studio-v0.2-beta-win64.zip` directly for a fresh installation.

- **LOD HD Player `v0.1.2-beta`** is for playing the existing HD remaster.
- **HD Pose Studio `v0.2-beta`** is for **native actor inspection** and **supported HD animation authoring**:
  - Live native actor discovery (party members, NPCs, and enemies) with individual actor instance identification
  - Textured native model preview and skeleton hierarchy inspection
  - Native animation browsing and playback
  - Bookmarking and supported local reference exports (OBJ / MTL / PNG / supported animation sequences)
  - Existing HD animation correction tools with Live Game preview and baseline restoration

## Quick Start (First-Time Setup)

1. **Download Portable Studio:** Get `HD-Pose-Studio-v0.2-beta-win64.zip` (`61,703,419` bytes) from **[v0.2-beta Releases](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/tag/v0.2-beta)** and extract into a writable folder (ASCII path recommended for bundled Java 25; Unicode paths are supported with an external Windows x64 Java 25 and writable ASCII `TEMP`).
2. **Download Starter Assets:** Get `M3-4B1_STUDIO_STARTER_ASSETS.zip` from **[LOD-HD-Assets Releases](https://github.com/LOD-HD-Remaster/LOD-HD-Assets/releases/tag/v0.1.0-beta)** and extract into the `HD Pose Studio` folder so `library` sits beside `Launch Studio.cmd` and `HD Pose Studio.exe`.
3. **Choose your workflow:**
   - **Offline HD animation authoring:** Double-click `Launch Studio.cmd` and press Enter at both prompts (or run `HD Pose Studio.exe`). Add `M3-4B1_AUTHORING_ASSETS_01.zip` / `02.zip` and locally generated timelines for all 9 characters.
   - **Native actor inspection (Live Game):** Also extract `HD-Pose-Studio-v0.2-beta-live-engine-win64.zip` (`114,694,977` bytes, matching companion Engine `4ce74ecaf83ee7ff4cd1ce3cd144a8ef147dfd5f`) beside `HD Pose Studio`, start `Launch Live Game.cmd` with Windows x64 Java 25, your extracted NTSC-U v5 `files`, and official Severed Chains `3.0.0` support files, then start `Launch Studio.cmd` and connect on the **Live Game** tab.
   - **Supported HD Live Game editing:** Pass `-HdAssets` to `Launch Live Game.ps1` pointing to a separately installed **`LOD HD Player v0.1.0-beta`** `runtime` folder (the exact HD asset prerequisite qualified for Studio `v0.2-beta` Live Game; standalone Player `v0.1.2-beta` is a separate runtime and its assets are not interchangeable without separate verification).

See **[Studio First Steps](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/STUDIO_FIRST_STEPS.md)**, **[Live Game Guide](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/LIVE_GAME.md)**, **[Known Limitations](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/KNOWN_LIMITATIONS.md)**, and **[Build from Source](BUILD.md)**.

- **Companion Engine Source:** [`Severed-Chains-HD` (`studio-v0.2-beta-live-engine`)](https://github.com/LOD-HD-Remaster/Severed-Chains-HD/tree/studio-v0.2-beta-live-engine)
- **Licensing & Notices:** [License](LICENSE) · [Credits](CREDITS) · [Third-Party Notices](THIRD_PARTY.md) · [Dependency Record](distribution-reference/STUDIO_DEPENDENCY_RECORD.json)
