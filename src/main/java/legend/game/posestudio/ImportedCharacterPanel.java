package legend.game.posestudio;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Phase 12B.1: the "Imported" inspector tab of a calibrated imported character. It names the character as imported and Studio-only, and lets the user play the ORIGINAL game's native battle
 * animations (idle, standard clips and the retail Additions) on it. A clip is generated on demand from the game files through the rig's own calibration into the intake folder; nothing is authored by
 * hand, and animations embedded in the imported GLB are never used.
 */
final class ImportedCharacterPanel {
  private static final String NO_PREVIOUS_VERSION = "No previous version linked";
  private final PoseStudioView view;
  private final StudioRig rig;
  private final StudioNativeProfiles.Profile profile;
  private final Path files;
  final ComboBox<StudioNativeClips.ClipSpec> clipBox = new ComboBox<>();
  final Label status = new Label();
  final Label activeClip = new Label();
  final Button play = new Button("Apply Native Animation");

  ImportedCharacterPanel(final PoseStudioView view, final StudioRig rig) {
    this.view = view;
    this.rig = rig;
    StudioNativeProfiles.Profile p = null;
    try {
      final JsonObject man = JsonParser.parseString(Files.readString(rig.rigDir.resolve("manifest.json"), StandardCharsets.UTF_8)).getAsJsonObject();
      p = StudioNativeProfiles.byId(man.get("character").getAsString());
    } catch(final IOException | RuntimeException e) {
      // the panel then explains that the character it replaces is unknown
    }
    this.profile = p;
    this.files = StudioNativeReference.locateGameFiles();
  }

  VBox build() {
    final Label identity = new Label("Imported model: " + this.rig.importedId
      + "\nAssigned native motion source: " + (this.profile != null ? this.profile.displayName() : "Unknown"));
    identity.setWrapText(true);
    identity.setStyle("-fx-font-weight: bold; -fx-text-fill: #7a4b00;");
    final Label note = new Label("Native animations drive this imported model"
      + (this.profile == null ? "" : " using " + this.profile.displayName() + "’s motion")
      + " without replacing the character. You can author and save Studio-only corrections locally in a project; runtime export and live preview stay unavailable.");
    note.setWrapText(true);
    note.setStyle("-fx-font-size: 11px;");
    final Label animHeading = new Label("Animations for Current Character");
    animHeading.setStyle("-fx-font-weight: bold;");
    final Label how = new Label("Original game animation");
    how.setLabelFor(this.clipBox);
    this.clipBox.setAccessibleText("Original game animation");
    this.clipBox.setPromptText("Choose an original animation");
    this.clipBox.setMaxWidth(Double.MAX_VALUE);
    if(this.profile != null && this.files != null) {
      this.clipBox.getItems().setAll(StudioNativeClips.available(this.profile, this.files));
    }
    this.play.disableProperty().bind(this.clipBox.valueProperty().isNull());
    this.clipBox.setConverter(new javafx.util.StringConverter<>() {
      @Override
      public String toString(final StudioNativeClips.ClipSpec c) {
        return c == null ? "" : c.label();
      }

      @Override
      public StudioNativeClips.ClipSpec fromString(final String s) {
        return null;
      }
    });
    this.play.setMaxWidth(Double.MAX_VALUE);
    this.play.setTooltip(new Tooltip("Apply the selected native animation to this imported character without replacing the model."));
    this.play.setOnAction(e -> this.playSelected());
    this.status.setWrapText(true);
    this.status.setStyle("-fx-font-size: 11px;");
    this.activeClip.setWrapText(true);
    this.activeClip.setId("imported.active-clip");
    this.syncClip(this.view.clip());
    final Button diagnostics = new Button("Open Diagnostics");
    diagnostics.setOnAction(e -> this.view.selectInspectorTab(PoseStudioView.InspectorTab.DIAGNOSTICS));
    final VBox animGroup = new VBox(6, animHeading, this.activeClip, how, this.clipBox, this.play);
    final VBox box = new VBox(8, identity, note, animGroup, diagnostics, this.status, this.profileBox());
    box.setPadding(new Insets(8));
    return box;
  }

  /** Uses verified native identity after the editor has successfully installed its clip. */
  void syncClip(final StudioClip clip) {
    this.status.setText("");
    final StudioNativeClips.ClipSpec match = this.match(clip);
    if(match == null) {
      this.clipBox.getSelectionModel().clearSelection();
      this.clipBox.setValue(null);
    } else {
      this.clipBox.getSelectionModel().select(match);
    }
    this.activeClip.setText(this.clipStatus(clip, match));
  }

  private String clipStatus(final StudioClip clip, final StudioNativeClips.ClipSpec match) {
    if(this.profile == null) {
      return "The original character identity is missing from this profile.";
    }
    if(this.files == null) {
      return "The extracted game files are required to identify and load original animations.";
    }
    if(clip == null) {
      return "No animation open. Choose an original animation or use File to open a clip or project.";
    }
    if(match == null) {
      return "The open clip could not be linked to this profile’s animation list. Editor use is available within its existing compatibility limits.";
    }
    return "Open animation: " + match.label() + (clip.isProduction() ? " · Production reference" : " · Native reference");
  }

  private StudioNativeClips.ClipSpec match(final StudioClip clip) {
    if(clip == null || this.profile == null || !clip.isBattle() || !this.rig.importedId.equals(clip.character)
      || clip.nativeModelSha.isBlank() || !this.rig.nativeModelSha.equals(clip.nativeModelSha)
      || clip.keyframeFingerprint.isBlank()
      || !((!this.rig.rigFingerprint.isBlank() && this.rig.rigFingerprint.equals(clip.importedRigFingerprint()))
        || (!this.rig.calibrationFingerprint.isBlank() && this.rig.calibrationFingerprint.equals(clip.calibrationFingerprint())))) {
      return null;
    }
    for(final var spec : this.clipBox.getItems()) {
      if(spec.slot() != clip.slot || !spec.drgnDir().equalsIgnoreCase(clip.drgnDir)) {
        continue;
      }
      try {
        final var nativeClip = StudioNativeReference.readClip(spec.file(), this.profile.nativeParts());
        if(clip.keyframeFingerprint.equals(StudioNativeClips.fingerprint(nativeClip))) {
          return spec;
        }
      } catch(final IOException | RuntimeException unavailable) {
        return null;
      }
    }
    return null;
  }

  final Label profileLine = new Label();
  final Label profileDetail = new Label();
  private final Label previousVersionHint = new Label();
  final javafx.scene.control.TextField iterationLabel = new javafx.scene.control.TextField();
  final javafx.scene.control.ComboBox<String> predecessorBox = new javafx.scene.control.ComboBox<>();
  final Button saveLineage = new Button("Save profile details");
  final Button recalibrate = new Button("Recalibrate this character...");

  /** Phase 12B.2: the reusable profile of this character: whether its calibration is current, which iteration it is, and the identity everything made on it is tied to. */
  VBox profileBox() {
    final Path intake = StudioDiagnosticsStore.intakeDirOf(this.rig);
    final Label title = new Label("Character profile");
    title.setStyle("-fx-font-weight: bold;");
    this.profileLine.setWrapText(true);
    this.profileLine.setStyle("-fx-font-size: 11px;");
    this.profileDetail.setWrapText(true);
    this.profileDetail.setStyle("-fx-font-size: 10px; -fx-font-family: monospace;");
    final Label version = new Label("Version label");
    version.setLabelFor(this.iterationLabel);
    this.iterationLabel.setPromptText("Name for this saved version");
    final Label previous = new Label("Previous saved version (optional)");
    previous.setLabelFor(this.predecessorBox);
    this.predecessorBox.setPromptText(NO_PREVIOUS_VERSION);
    this.previousVersionHint.setWrapText(true);
    this.predecessorBox.setMaxWidth(Double.MAX_VALUE);
    this.saveLineage.setMaxWidth(Double.MAX_VALUE);
    this.recalibrate.setMaxWidth(Double.MAX_VALUE);
    this.recalibrate.setManaged(false);
    this.recalibrate.setVisible(false);
    final VBox lineage = new VBox(4, version, this.iterationLabel, previous, this.predecessorBox, this.previousVersionHint, this.saveLineage);
    final VBox box = new VBox(4, title, this.profileLine, this.recalibrate, lineage, this.profileDetail);
    this.view.tagForImport(lineage, ExperienceMode.INTERMEDIATE, "imported.lineage");
    this.view.tagForImport(this.profileDetail, ExperienceMode.ADVANCED, "imported.profileDetail");
    if(intake == null) {
      this.profileLine.setText("No saved profile: this rig is not inside an imported-character folder.");
      lineage.setDisable(true);
      return box;
    }
    this.refreshProfile(intake);
    this.saveLineage.setOnAction(e -> {
      try {
        final String pred = this.predecessorBox.getValue();
        StudioCharacterProfile.setLineage(intake, this.iterationLabel.getText(), pred == null || pred.equals(NO_PREVIOUS_VERSION) ? "" : pred.split(" ")[0]);
        this.status.setText("Saved the version label and previous-version link.");
        this.refreshProfile(intake);
      } catch(final IOException ex) {
        this.status.setText("Not saved: " + ex.getMessage());
      }
    });
    this.recalibrate.setOnAction(e -> {
      if(this.files == null) {
        this.status.setText("Recalibrating needs the game's extracted files (-Dposestudio.gameFiles).");
        return;
      }
      try {
        final String revision = StudioCharacterIntake.calibrationRevision(intake);
        if(!this.view.importConfirmDiscard("recalibrate this character")) {
          return;
        }
        StudioCharacterProfile.recalibrate(intake, this.files, revision);
        this.view.openPreparedImportedCharacter(StudioCharacterIntake.calibratedRigDir(intake), this.rig.importedId);
      } catch(final Exception ex) {
        this.status.setText("Recalibration failed: " + ex.getMessage());
      }
    });
    return box;
  }

  /** Reads the profile record and compares it with the files (never changes them). */
  void refreshProfile(final Path intake) {
    final var check = StudioCharacterProfile.check(intake, this.files);
    this.profileLine.setText(check.plain());
    final boolean stale = check.status() == StudioCharacterProfile.Status.RECALIBRATE;
    this.recalibrate.setVisible(stale);
    this.recalibrate.setManaged(stale);
    StudioCharacterProfile.Data found = check.recorded();
    try {
      if(found == null) {
        found = StudioCharacterProfile.read(intake);
      }
    } catch(final IOException e) {
      found = null;
    }
    final StudioCharacterProfile.Data d = found;
    if(d != null) {
      this.profileLine.setText(check.plain() + "\nOriginal character: " + d.originalCharacter + ". Iteration " + d.iteration + (d.label.isBlank() ? "" : " (" + d.label + ")")
        + (d.predecessor.isBlank() ? "" : ", after " + d.predecessor) + ".");
      this.iterationLabel.setText(d.label);
      final java.util.List<String> others = new java.util.ArrayList<>();
      others.add(NO_PREVIOUS_VERSION);
      for(final var o : StudioCharacterProfile.iterations(intake.getParent(), d.series)) {
        if(!o.assetId.equals(d.assetId)) {
          others.add(o.assetId + " (iteration " + o.iteration + (o.label.isBlank() ? "" : ", " + o.label) + ")");
        }
      }
      this.previousVersionHint.setText(others.size() == 1
        ? "A previous version links this profile to an earlier saved profile of the same model. This is the only version available here."
        : "Link this profile to an earlier saved profile of the same model.");
      this.predecessorBox.getItems().setAll(others);
      this.predecessorBox.setValue(d.predecessor.isBlank() ? NO_PREVIOUS_VERSION
        : others.stream().filter(s -> s.startsWith(d.predecessor + " ")).findFirst().orElse(d.predecessor + " (unavailable here)"));
      this.profileDetail.setText("identity " + d.identity() + "\nsource " + d.sourceSha256 + "\nmapping " + d.mappingFingerprint + "\nrig " + d.rigFingerprint + "\ncalibration " + d.calibrationVersion
        + ", mapper " + d.mapperVersion + ", profiles v" + d.profileSetVersion + "\nnative " + d.nativeProfileIdentity + "\nstray cleanup " + d.strayCleanup + ", torn-skin repair " + d.repairMode + (d.tornSkinRepairApplied ? " (applied)" : " (not needed)")
        + "\nrecord " + d.profileVersion + ", origin " + d.origin);
    } else {
      this.profileDetail.setText("No profile record yet.");
    }
  }

  /** The clip files of this rig are generated next to it (calibrated/battle/clips). */
  Path clipsDir() {
    return this.rig.rigDir.resolveSibling("clips");
  }

  void playSelected() {
    final StudioNativeClips.ClipSpec spec = this.clipBox.getValue();
    if(spec == null || this.profile == null || this.files == null) {
      this.status.setText("Choose an animation first.");
      return;
    }
    try {
      final Path clip = StudioNativeClips.generate(this.rig.rigDir, this.rig, spec, this.profile, this.files, this.clipsDir(), this.rig.importedId);
      if(!this.view.loadClip(clip)) {
        return;
      }
      this.status.setText("Loaded " + spec.label() + ". Use the timeline to play and scrub.");
    } catch(final Exception ex) {
      this.status.setText("Could not load the animation: " + ex.getMessage());
    }
  }

  List<StudioNativeClips.ClipSpec> clips() {
    return this.clipBox.getItems();
  }
}
