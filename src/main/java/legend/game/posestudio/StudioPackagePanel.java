package legend.game.posestudio;

import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Phase 12C: the "Package" inspector tab of a calibrated imported character. It builds an isolated, reversible <b>development</b> package ({@link StudioCharacterPackage}) that a development Severed
 * Chains can load through an explicit opt-in, and explains how to test and how to switch it off. Definite technical defects, a stale calibration or an incompatible correction stop the build and the
 * reasons are shown; heuristic warnings are listed and never stop it. Nothing is installed anywhere and the game's files are never touched.
 *
 * <p>Beginner: the readiness checks in plain words, the Build button, the output location and how to test and disable. Intermediate: package contents, the compatible-corrections choice, the weapon
 * note and validation of an existing package. Advanced: the manifest, fingerprints, exact asset paths and the rejection reasons. Only visibility differs.
 */
final class StudioPackagePanel {
  private final PoseStudioView view;
  private final StudioRig rig;
  private final Path intakeDir;
  private final Path files;
  private Path outputRoot;
  private Path lastPackage;

  final Label readiness = new Label();
  final Label blockers = new Label();
  final Label warnings = new Label();
  final Label location = new Label();
  final Label howTo = new Label();
  final Label status = new Label();
  final Button refresh = new Button("Check again");
  final Button build = new Button("Build Character Package");
  final Button validate = new Button("Validate the built package");
  final CheckBox includeCorrections = new CheckBox("Include my current corrections (only when compatible)");
  final Label weaponNote = new Label();
  final TextArea contents = new TextArea();
  final TextArea technical = new TextArea();

  StudioPackagePanel(final PoseStudioView view, final StudioRig rig) {
    this.view = view;
    this.rig = rig;
    this.intakeDir = StudioDiagnosticsStore.intakeDirOf(rig);
    this.files = StudioNativeReference.locateGameFiles();
    final String override = System.getProperty("posestudio.packageRoot");
    this.outputRoot = override != null && !override.isBlank() ? Path.of(override)
      : StudioCharacterPackage.defaultRoot(BattleAssetCatalog.findWorkspaceRoot(view.saveDirForImport()));
  }

  VBox build() {
    final Label title = new Label("CHARACTER PACKAGE (development)");
    title.setStyle("-fx-font-weight: bold; -fx-text-fill: #7a4b00;");
    final Label note = new Label("Builds a folder that a development Severed Chains can load to show this character in battle in place of "
      + (this.profileName()) + ". It is not a mod to distribute and nothing is installed: the game's files are never touched, and without the opt-in the game is unchanged.");
    note.setWrapText(true);
    note.setStyle("-fx-font-size: 11px;");
    for(final Label l : List.of(this.readiness, this.blockers, this.warnings, this.location, this.howTo, this.status, this.weaponNote)) {
      l.setWrapText(true);
      l.setStyle("-fx-font-size: 11px;");
    }
    this.blockers.setStyle("-fx-font-size: 11px; -fx-text-fill: #a02020;");
    this.warnings.setStyle("-fx-font-size: 11px; -fx-text-fill: #8a5a00;");
    this.build.setMaxWidth(Double.MAX_VALUE);
    this.validate.setMaxWidth(Double.MAX_VALUE);
    this.refresh.setMaxWidth(Double.MAX_VALUE);
    this.build.setTooltip(new Tooltip("Checks that the calibration is current and free of technical defects, then writes the package folder shown below. Nothing else is changed."));
    this.refresh.setTooltip(new Tooltip("Runs the readiness checks again (after recalibrating, correcting or running diagnostics)."));
    this.validate.setTooltip(new Tooltip("Reopens the folder that was built and checks every file hash and the identity chain, as the game does."));
    this.includeCorrections.setTooltip(new Tooltip("Adds the corrections you made on the loaded animation. They are included only if they belong to this model and to that original animation."));
    this.weaponNote.setText("Weapon: the original character's own weapon stays in the game. An imported weapon cannot be carried by the game's battle path, so none is packaged.");
    this.contents.setEditable(false);
    this.contents.setPrefRowCount(6);
    this.contents.setStyle("-fx-font-family: monospace; -fx-font-size: 10px;");
    this.technical.setEditable(false);
    this.technical.setPrefRowCount(10);
    this.technical.setStyle("-fx-font-family: monospace; -fx-font-size: 10px;");
    this.refresh.setOnAction(e -> this.refreshReadiness());
    this.build.setOnAction(e -> this.buildNow());
    this.validate.setOnAction(e -> this.validateBuilt());
    this.includeCorrections.setOnAction(e -> this.refreshReadiness());

    final VBox intermediate = new VBox(6, this.includeCorrections, this.weaponNote, new Label("Package contents:"), this.contents, this.validate);
    final VBox advanced = new VBox(4, new Label("Manifest, fingerprints and exact asset paths:"), this.technical);
    this.view.tagForImport(intermediate, ExperienceMode.INTERMEDIATE, "package.details");
    this.view.tagForImport(advanced, ExperienceMode.ADVANCED, "package.technical");
    this.view.addModeRule(this::refreshTechnical);
    final VBox box = new VBox(8, title, note, this.readiness, this.blockers, this.warnings, this.refresh, this.build, this.location, intermediate, this.howTo, advanced, this.status);
    box.setPadding(new Insets(8));
    if(this.intakeDir == null) {
      this.build.setDisable(true);
      this.status.setText("Packages need a calibrated imported character with its saved folder.");
    } else {
      this.refreshReadiness();
    }
    this.refreshHowTo();
    return box;
  }

  private String profileName() {
    try {
      final var in = StudioCharacterIntake.open(this.intakeDir);
      final var np = StudioNativeProfiles.byId(in.profileId);
      return np == null ? in.profileId : np.displayName();
    } catch(final IOException | RuntimeException e) {
      return "the original character";
    }
  }

  /** The corrections of the loaded animation as package corrections (empty when there are none or the choice is off). */
  private List<StudioCharacterPackage.Correction> corrections() {
    final List<StudioCharacterPackage.Correction> out = new ArrayList<>();
    if(this.includeCorrections.isSelected() && this.view.clip() != null && !this.view.correctionLayer().keyframes.isEmpty()) {
      final var clip = this.view.clip();
      final String name = (clip.additionId.isEmpty() ? "clip" : clip.additionId) + "-" + clip.slot;
      out.add(new StudioCharacterPackage.Correction(name, StudioProjectIO.buildCorrectionPackage(this.rig, clip, this.view.correctionLayer(), null, this.view.scopeForPackage())));
    }
    return out;
  }

  void refreshReadiness() {
    if(this.intakeDir == null) {
      return;
    }
    final List<StudioCharacterPackage.Correction> selected;
    try {
      selected = this.corrections();
    } catch(final IllegalStateException e) {
      this.readiness.setText("The current correction cannot be included.");
      this.blockers.setText(e.getMessage());
      this.blockers.setManaged(true);
      this.blockers.setVisible(true);
      this.warnings.setManaged(false);
      this.warnings.setVisible(false);
      this.build.setDisable(true);
      return;
    }
    final var check = StudioCharacterPackage.readiness(this.intakeDir, this.files, selected);
    this.readiness.setText(check.ok() ? "Ready to build: " + check.passed().size() + " checks passed." : "Not ready: the package cannot be built yet.");
    this.blockers.setText(check.blockers().isEmpty() ? "" : "Must be fixed first:\n- " + String.join("\n- ", check.blockers()));
    this.blockers.setManaged(!check.blockers().isEmpty());
    this.blockers.setVisible(!check.blockers().isEmpty());
    this.warnings.setText(check.warnings().isEmpty() ? "" : "Worth knowing (these do not stop the build):\n- " + String.join("\n- ", check.warnings()));
    this.warnings.setManaged(!check.warnings().isEmpty());
    this.warnings.setVisible(!check.warnings().isEmpty());
    this.build.setDisable(!check.ok());
    this.location.setText("Output folder: " + this.outputRoot + "\nThe package gets its own subfolder named after this character, its iteration and its calibration, so different iterations never overwrite each other.");
    this.refreshContents(selected);
    this.refreshTechnical();
  }

  private void refreshContents(final List<StudioCharacterPackage.Correction> selected) {
    final StringBuilder sb = new StringBuilder();
    sb.append("package.json              identity, replaced character, fingerprints, file hashes, validation\n");
    sb.append("payload/manifest.json     engine payload manifest\npayload/bind.json         bind data (calibrated skeleton)\npayload/mesh.trls         geometry\n");
    sb.append("payload/native-weights.bin skin weights\npayload/basecolor.png     texture\npayload/weight-derivative.json  every weight edit and its provenance\n");
    sb.append(selected.isEmpty() ? "corrections/              none\n" : "corrections/              " + selected.get(0).name() + ".animcorr.json\n");
    sb.append("README-PACKAGE.txt        how to test and disable\n");
    sb.append("Not included: the original GLB, any original game file, any weapon.");
    this.contents.setText(sb.toString());
  }

  private void refreshHowTo() {
    final String pkg = this.lastPackage != null ? this.lastPackage.toString() : "<the package folder>";
    this.howTo.setText("To test it: start the development game with  -Dimported.battle.package=\"" + pkg + "\"  (engine\\Severed-Chains\\tools\\hdbattle\\Run-ImportedPackage.ps1 -Package \"" + pkg
      + "\" does it for the automatic battle test).\nTo disable it: start the game without that option. The original character is back at once; no file has to be restored and nothing has to be recompiled.");
  }

  private void refreshTechnical() {
    final StringBuilder sb = new StringBuilder();
    try {
      if(this.intakeDir != null) {
        final var prof = StudioCharacterProfile.read(this.intakeDir);
        if(prof != null) {
          sb.append("identity ").append(prof.identity()).append("\nsource ").append(prof.sourceSha256).append("\nrig ").append(prof.rigFingerprint).append("\nmapping ").append(prof.mappingFingerprint)
            .append("\nnative ").append(prof.nativeProfileIdentity).append("\ncalibration ").append(prof.calibrationVersion).append(", repair ").append(prof.repairMode).append(prof.tornSkinRepairApplied ? " (applied)" : "").append('\n');
        }
      }
      if(this.lastPackage != null && Files.isRegularFile(this.lastPackage.resolve("package.json"))) {
        sb.append("\npackage folder ").append(this.lastPackage).append('\n');
        try(Stream<Path> s = Files.walk(this.lastPackage)) {
          s.filter(Files::isRegularFile).sorted().forEach(p -> sb.append("  ").append(this.lastPackage.relativize(p)).append("  ").append(p.toFile().length()).append(" bytes\n"));
        }
        sb.append('\n').append(Files.readString(this.lastPackage.resolve("package.json"), StandardCharsets.UTF_8));
      } else {
        sb.append("\nNo package built yet in this session.");
      }
    } catch(final IOException e) {
      sb.append("\n").append(e.getMessage());
    }
    this.technical.setText(sb.toString());
  }

  /** Builds the package. Returns the result, or null when it was rejected or cancelled (the reason is in the status line). */
  StudioCharacterPackage.Built buildNow() {
    if(this.intakeDir == null) {
      return null;
    }
    try {
      final var probe = StudioCharacterPackage.readiness(this.intakeDir, this.files, this.corrections());
      if(!probe.ok()) {
        this.status.setText("Not built: " + String.join(" ", probe.blockers()));
        return null;
      }
      try {
        return this.finish(StudioCharacterPackage.build(this.intakeDir, this.files, this.outputRoot, this.corrections(), false));
      } catch(final StudioCharacterPackage.ReplacementRequired e) {
        final Alert ask = new Alert(Alert.AlertType.CONFIRMATION, e.getMessage() + "\n\nReplace the existing package folder with the new one?", ButtonType.YES, ButtonType.NO);
        ask.setHeaderText("A different package with this name exists");
        if(ask.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
          this.status.setText("Not built: a different package already exists and was kept.");
          return null;
        }
        return this.finish(StudioCharacterPackage.build(this.intakeDir, this.files, this.outputRoot, this.corrections(), true, e));
      }
    } catch(final IOException | RuntimeException e) {
      this.status.setText("Not built: " + e.getMessage());
      return null;
    }
  }

  private StudioCharacterPackage.Built finish(final StudioCharacterPackage.Built b) {
    this.lastPackage = b.dir();
    this.status.setText((b.alreadyExisted() ? "This exact package already existed and was left as it is: " : "Package built: ") + b.dir() + "\nIt validates. Nothing was installed.");
    this.refreshHowTo();
    this.refreshTechnical();
    return b;
  }

  void validateBuilt() {
    if(this.lastPackage == null) {
      this.status.setText("Build a package first.");
      return;
    }
    final var c = StudioCharacterPackage.validatePackage(this.lastPackage);
    final String stale = StudioCharacterPackage.staleReason(this.lastPackage, this.intakeDir);
    this.status.setText(c.ok() ? "The package validates: " + c.passed().get(0) + (stale == null ? "" : "\nBut it is stale: " + stale) : "The package is NOT valid:\n- " + String.join("\n- ", c.blockers()));
  }

  Path lastPackage() {
    return this.lastPackage;
  }

  static List<String> controlNames() {
    return List.of("package.details", "package.technical");
  }
}
