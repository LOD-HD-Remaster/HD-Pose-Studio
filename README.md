# HD Pose Studio (`v0.3-beta`)

> Unofficial, noncommercial community animation editor for *The Legend of Dragoon* HD remaster.

Download from the **[v0.3-beta release](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/tag/v0.3-beta)**: Studio `65,222,811` bytes, companion `114,742,860` bytes.

[First steps](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/STUDIO_FIRST_STEPS.md) · [Live Game](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/LIVE_GAME.md) · [Known limitations](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/KNOWN_LIMITATIONS.md) · [Build from source](BUILD.md) · [License](LICENSE) · [Credits](CREDITS) · [Third-party notices](THIRD_PARTY.md) · [Companion Engine source](https://github.com/LOD-HD-Remaster/Severed-Chains-HD/tree/studio-v0.3-beta-live-engine)

## Before you download

- **HD in the game needs LOD HD Player [v0.1.0-beta](https://github.com/LOD-HD-Remaster/Severed-Chains-HD/releases/tag/v0.1.0-beta).** v0.1.1-beta and v0.1.2-beta are not accepted: their asset files differ. Install v0.1.0-beta alongside a newer Player; by default it goes to its own folder, `%LOCALAPPDATA%\Dart Remaster HD M3-2C`. Its installer needs PowerShell 7. Studio itself does not need a Player.
- **New character import is for Dart only** (battle normal form, or standing field form), and the game activates only Dart packages. v0.2-beta offered other characters for Studio-side calibration; v0.3 does not.
- **Studio does not find a running game by itself.** Connect it by hand, as described below.

## What is new since v0.2-beta

- **Import your own character for Dart.** Bring in a rigged model, assign it to Dart's battle or field form, calibrate it, and check it with diagnostics before using it.
- **Replace Dart in the game.** Build a package from a calibrated import and activate it for Play HD, in battle or in nine supported field models. Roll it back at any time. Play Native always shows the original.
- **Package your corrections.** Pick saved game exports from a list. Incompatible, conflicting, linked or oversized files are not selected or read.
- **Safer editing.** Auto Key shows whether it is recording. Keying while a correction is blended no longer weakens it. Uncommitted drafts are kept and never exported.
- **Simpler layout.** Two rows of inspector tabs, shorter captions, quick buttons for import and packaging, and a history of status messages.
- **Interactive Academy v26** covers import, calibration, packaging and the game connection.

## Downloads

| File | What it is |
|---|---|
| `HD-Pose-Studio-v0.3-beta-win64.zip` | Studio with the Academy. Java is bundled. |
| `HD-Pose-Studio-v0.3-beta-live-engine-win64.zip` | Companion game runtime that plays your packages and corrections. |
| `HD-Pose-Studio-v0.3-beta-academy-v26-learner.zip` | The Academy alone. Studio already contains it. |
| `…-studio-source.zip`, `…-engine-source.zip` | Source of the two programs. |
| `…-SHA256SUMS.txt` | Checksums of the files above. |

## Install Studio

1. Unzip into a new, writable folder with a plain (ASCII) path. Do not unzip over an older Studio, into Program Files, or into a game folder.
2. Download the Studio Starter Assets (`M3-4B1_STUDIO_STARTER_ASSETS.zip`) from [LOD-HD-Assets v0.1.0-beta](https://github.com/LOD-HD-Remaster/LOD-HD-Assets/releases/tag/v0.1.0-beta) and extract them into the folder that contains `HD Pose Studio.exe`.
3. Run **Launch Studio.cmd** and enter your extracted game files folder (the one that contains `SCUS_944.91`). Importing, original animations and packaging need it.

## Install the companion (to play your changes)

It needs Windows x64 Java 25, your own extracted NTSC-U `files` folder or four disc images, the official Severed Chains 3.0.0 Windows x64 folder and, for HD, Player v0.1.0-beta. Unzip it and run `Setup.cmd`; its README has the details. It installs to `%LOCALAPPDATA%\LOD HD Studio Companion` and does not change your Player.

- Before exporting corrections for a package, choose **File → Set Game Corrections Folder…** and select a `corrections` folder inside the companion's `state` folder (create it if needed).
- **Live Game:** start `Live Game.cmd`. In Studio set View to **Advanced**, open the **Live Game** tab, expand **Live Game diagnostics**, paste the full path of `…\LOD HD Studio Companion\state\.launch\live-session.json` into **Session file (optional)**, press Enter, then choose **Connect**.

## What was and was not checked

Checked: the automated Studio and Engine tests and an independent review of the RC4 build; one packaged end-to-end run that imported a Dart field model, replaced Dart in the game, applied a correction and connected Live Game by hand.

Not checked:

- The packaged end-to-end run covered one Dart field form only, with no battle, no live preview editing and no visual assessment. Earlier gameplay checks covered one field package with standing and walking corrections on two of the nine field models.
- Battle gameplay was not rerun for this release.
- Visual quality of replacement models and corrections has not been formally accepted.
- No unaided run by a new user, covering import, battle and field, has been recorded.
- Academy v26 content was accepted at a provisional 94.75/100. Its offline browser checks were run only by the agent that built it; **no independent browser verification** was done. Some lessons show earlier screenshots, and the Albert Harpoon live-preview exercise was not repeated with this companion.
- The Academy names application build `f4ea92249`. The released Studio contains that same application JAR; only packaging, version number and documents changed afterwards.
- One Windows file-symlink protection case could not be exercised on the test machine.
- The app is not code-signed and was tested on one machine.

## Known issues

- The import wizard can stop responding for a few seconds while it prepares animations.
- A walk correction shows only while walking. Running is the default; on a keyboard, hold Shift.
- With no animation open, Studio restores the last pose at the next start even if you chose Discard when closing.
- Once, at 200% display scaling, the Pose inspector showed the previous joint's values. Switching tabs corrected it.
- Do not reopen a project that holds a view-only draft in an earlier v0.3 build.

This independent fan project uses AI-assisted development and generated replacement artwork. It is unaffiliated with Sony, the original developers and the Severed Chains team. No game data is included. Keep local retail references and exports private.
