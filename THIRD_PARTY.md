# Studio third-party source and notices

The [dependency record](distribution-reference/STUDIO_DEPENDENCY_RECORD.json) lists the bundled JARs and their SHA-256 values. Use the engine/Studio source corresponding to the build and the exact component revisions below. Keep these notices alongside any redistributable Studio binary.

| Component | Source and license materials |
| --- | --- |
| HD Pose Studio (`v0.2-beta`) | Audited Studio source projection `51132e62b33d38e1a6666681ccfb89cf44585206` (remediated `68e19c4194153770d7361cfb9defb1ed6c42908b` from `b2a03d6535051a0c2c6eccd7f95182bcee33db35`). Retain [LICENSE](LICENSE), [CREDITS](CREDITS), [SOURCE-README.md](SOURCE-README.md), and build files. |
| Windows x64 Amazon Corretto 25.0.0.36.2 | [Corretto 25 sources](https://github.com/corretto/corretto-25) and [release records](https://github.com/corretto/corretto-25/releases). Keep the runtime's [legal files](distribution-reference/runtime/legal) and release identity. |
| JavaFX 21.0.1 base, controls and graphics | [OpenJFX 21.0.1 source](https://github.com/openjdk/jfx21u/tree/21.0.1-ga). [Gluon source and release resources](https://gluonhq.com/products/javafx/). The [Windows SDK notices](distribution-reference/licenses/javafx) cover the three shipped modules. |
| Gson 2.13.2 | [Source tag](https://github.com/google/gson/tree/gson-parent-2.13.2) and [Apache-2.0 license](distribution-reference/licenses/gson/LICENSE). |
| JOML 1.10.8 | [Source tag](https://github.com/JOML-CI/JOML/tree/1.10.8) and [MIT notice](distribution-reference/licenses/joml/LICENSE). |

The unchanged Academy v25 learner archive is bundled under `academy/` in the portable Studio ZIP (with its practice command placeholder-sanitized for public distribution).
