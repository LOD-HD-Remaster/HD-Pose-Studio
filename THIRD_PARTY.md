# Studio third-party source and notices

The [dependency record](distribution-reference/STUDIO_DEPENDENCY_RECORD.json) lists the six bundled JARs and their SHA-256 values. Use the engine/Studio source corresponding to the build and the exact component revisions below. Keep these notices alongside any redistributable Studio binary.

| Component | Source and license materials |
| --- | --- |
| HD Pose Studio | This checkout at `9d9d64af403623937cd6252d8c3b4f7b3d10ebc5`. Retain [LICENSE](LICENSE), [CREDITS](CREDITS) and the build files. |
| Windows x64 Amazon Corretto 25.0.0.36.2 | [Corretto 25 sources](https://github.com/corretto/corretto-25) and [release records](https://github.com/corretto/corretto-25/releases). Keep the runtime's [legal files](distribution-reference/runtime/legal) and release identity. Pin and validate the vendor source for the exact shipped build before publishing the binary. |
| JavaFX 21.0.1 base, controls and graphics | [OpenJFX 21.0.1 source](https://github.com/openjdk/jfx21u/tree/21.0.1-ga). [Gluon source and release resources](https://gluonhq.com/products/javafx/). The [Windows SDK notices](distribution-reference/licenses/javafx) cover the three shipped modules. Preserve these and offer corresponding module and native source for the exact build. |
| Gson 2.13.2 | [Source tag](https://github.com/google/gson/tree/gson-parent-2.13.2) and [Apache-2.0 license](distribution-reference/licenses/gson/LICENSE). |
| JOML 1.10.8 | [Source tag](https://github.com/JOML-CI/JOML/tree/1.10.8) and [MIT notice](distribution-reference/licenses/joml/LICENSE). |

The accepted Studio ZIP remains the qualification reference. Supply required additional license material and corresponding-source access with the public distribution after the owner approves the final bundle. The unchanged Academy learner archive has its own provenance and release disposition.
