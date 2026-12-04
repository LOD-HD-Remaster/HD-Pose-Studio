package legend.game.posestudio;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * File &gt; Import Custom Character: a five-step guided workflow (one step visible at a time).
 * <ol>
 * <li><b>Model:</b> choose the rigged GLB and the original character it replaces, validate it.</li>
 * <li><b>Skeleton:</b> review the automatic mapping, resolve open items, look at the rest-pose schematic, optionally save the validated intake.</li>
 * <li><b>Calibrate:</b> derive the calibration against the original character's native battle model and write the Studio-only rig into the intake (Phase 12B.1).</li>
 * <li><b>Preview:</b> open the textured, calibrated character in the Studio window with one of the ORIGINAL game animations.</li>
 * <li><b>Saved:</b> where the calibrated character is stored and how to open it again.</li>
 * </ol>
 * The logic is in {@link StudioCharacterGlb}, {@link StudioCharacterMapper}, {@link StudioNativeProfiles}, {@link StudioCharacterIntake}, {@link StudioCharacterCalibration} and
 * {@link StudioNativeClips}; this class only builds the window. Imported characters stay Studio-only: there is no game export, live preview or deployment path.
 */
final class CharacterImportUi {
  static final String BANNER = "Imported characters are Studio-only: they can be calibrated and previewed here with the original game animations, but they cannot be exported to or used in the game.";
  static final String[] STEP_TITLES = {"1 of 5: Choose the model and the original character", "2 of 5: Check the skeleton", "3 of 5: Calibrate", "4 of 5: Preview the original animations", "5 of 5: Saved"};

  /** Row of the mapping table. */
  static final class Row {
    final int index;
    final SimpleStringProperty joint = new SimpleStringProperty();
    final SimpleStringProperty parent = new SimpleStringProperty();
    final SimpleStringProperty role = new SimpleStringProperty();
    final SimpleStringProperty rule = new SimpleStringProperty();
    final SimpleStringProperty status = new SimpleStringProperty();

    Row(final int index) {
      this.index = index;
    }
  }

  private final ExperienceMode mode;
  private final Path root;
  private final boolean asyncValidate;
  private Task<StudioCharacterGlb.Result> validation;
  /** Game files folder (native battle data); null when not found. */
  Path gameFiles = StudioNativeReference.locateGameFiles();
  /** Called with (rig folder, first clip or null, character name) when the calibrated character should open in the Studio window. */
  Consumer<OpenRequest> opener;

  record OpenRequest(Path rigDir, Path clip, String character) { }

  final TextField file = new TextField();
  final ComboBox<StudioNativeProfiles.Profile> profileBox = new ComboBox<>();
  final Button validateButton = new Button("Validate model");
  final Button saveButton = new Button("Save validated intake");
  final Label statusBanner = new Label("Choose a model and the original character it replaces, then press Validate model.");
  final TextArea attention = new TextArea();
  final TextArea details = new TextArea();
  final VBox actions = new VBox(6);
  final TableView<Row> table = new TableView<>();
  final ObservableList<Row> rows = FXCollections.observableArrayList();
  final Canvas schematic = new Canvas(560, 300);
  final Label saved = new Label();
  final Label stepTitle = new Label();
  final Button back = new Button("Back");
  final Button next = new Button("Next");
  final StackPane stepStack = new StackPane();
  final VBox[] steps = new VBox[5];
  int step;
  // step 3
  final Button calibrateButton = new Button("Calibrate this character");
  final CheckBox cleanupBox = new CheckBox();
  final ComboBox<String> repairBox = new ComboBox<>();
  final Label calibrateInfo = new Label();
  final TextArea calibrationReport = new TextArea();
  // step 4
  final ComboBox<StudioNativeClips.ClipSpec> clipBox = new ComboBox<>();
  final Button openButton = new Button("Open in the Studio window");
  final Label previewInfo = new Label();
  // step 5
  final Label doneInfo = new Label();

  StudioCharacterGlb.Result read;
  StudioCharacterMapper.Mapping mapping;
  final StudioCharacterMapper.Resolutions resolutions = new StudioCharacterMapper.Resolutions();
  StudioCharacterIntake.Intake lastSaved;
  StudioCharacterIntake.Calibrated calibrated;
  /** "ready", "attention" or "unsupported" (or "" before validation). */
  String readiness = "";

  CharacterImportUi(final ExperienceMode mode, final Path root, final boolean asyncValidate) {
    this.mode = mode;
    this.root = root;
    this.asyncValidate = asyncValidate;
  }

  /** {@code -Dposestudio.importCharacterRoot=<folder>} (tests, or a custom location); default {@code <workspace>/pose-studio/outputs/imported-characters}. */
  static Path importRoot(final Path saveDirHint) {
    final String o = System.getProperty("posestudio.importCharacterRoot");
    if(o != null && !o.isBlank()) {
      return Path.of(o);
    }
    return StudioCharacterIntake.defaultRoot(BattleAssetCatalog.findWorkspaceRoot(saveDirHint));
  }

  // ---- window ----------------------------------------------------------------------------------------------------------------------------------------------------------

  static void showImportDialog(final PoseStudioView view) {
    final CharacterImportUi ui = new CharacterImportUi(view.experienceMode(), importRoot(view.saveDirForImport()), true);
    final Dialog<Void> dlg = new Dialog<>();
    dlg.setTitle("Import Custom Character");
    dlg.setHeaderText("Bring your own rigged character (.glb) to life with the original game animations. " + BANNER);
    dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
    final ScrollPane sp = new ScrollPane(ui.build());
    sp.setFitToWidth(true);
    sp.setPrefViewportHeight(600);
    dlg.getDialogPane().setContent(sp);
    dlg.getDialogPane().setMinWidth(760);
    dlg.setResizable(true);
    dlg.initOwner(view.root().getScene() != null ? view.root().getScene().getWindow() : null);
    ui.browseOwner = dlg;
    ui.opener = req -> {
      dlg.close();
      try {
        view.importSwitchCharacter(req.rigDir(), req.clip(), req.character());
      } catch(final Exception ex) {
        view.importSay("Cannot open the imported character: " + ex.getMessage());
      }
    };
    view.showImportDialog(dlg, ui::dismiss);
  }

  private Dialog<Void> browseOwner;

  private void dismiss() {
    if(this.validation != null) {
      final var task = this.validation;
      this.validation = null;
      task.cancel();
    }
    this.opener = null;
    this.browseOwner = null;
  }

  /** File &gt; Open Imported Character: a calibrated intake opens in the Studio window; a validated-only intake shows its summary. */
  static void showOpenDialog(final PoseStudioView view) {
    final Path root = importRoot(view.saveDirForImport());
    final List<Path> dirs = StudioCharacterIntake.list(root);
    if(dirs.isEmpty()) {
      view.importSay("No saved imported characters yet (looked in " + root + ").");
      return;
    }
    final ChoiceDialog<Path> dlg = new ChoiceDialog<>(dirs.get(dirs.size() - 1), dirs);
    dlg.setTitle("Open Imported Character");
    dlg.setHeaderText("Saved intakes. " + BANNER);
    dlg.setContentText("Character:");
    dlg.showAndWait().ifPresent(dir -> openSaved(view, dir));
  }

  static void openSaved(final PoseStudioView view, final Path dir) {
    try {
      final StudioCharacterIntake.Intake in = StudioCharacterIntake.open(dir);
      if(in.calibrated) {
        final Path files = StudioNativeReference.locateGameFiles();
        // Phase 12B.2: the saved profile decides. A current calibration is reused as it is; a valid one from before profiles is adopted; a stale or incompatible one is never applied silently.
        final StudioCharacterProfile.OpenPlan plan = StudioCharacterProfile.planOpen(in.dir, files);
        if(plan.action() == StudioCharacterProfile.OpenAction.CANNOT_OPEN) {
          view.importSay("Cannot open " + in.id + ": " + plan.check().plain());
          return;
        }
        if(plan.action() == StudioCharacterProfile.OpenAction.RECALIBRATE_FIRST && files == null) {
          view.importSay(in.id + " was not opened. " + plan.check().plain() + " Recalibrating needs the game's extracted files (-Dposestudio.gameFiles).");
          return;
        }
        if(!view.importConfirmDiscard("open an imported character (the Studio reloads)")) {
          return;
        }
        if(plan.action() == StudioCharacterProfile.OpenAction.RECALIBRATE_FIRST) {
          final String revision = StudioCharacterIntake.calibrationRevision(in.dir);
          final javafx.scene.control.Alert ask = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION, plan.check().plain() + "\n\nDetails:\n- " + String.join("\n- ", plan.check().messages())
            + "\n\nCalibrate it again now, with the same choices as before? Your GLB is not changed. Animations and corrections made for the old calibration will not load afterwards.", javafx.scene.control.ButtonType.YES, javafx.scene.control.ButtonType.NO);
          ask.setHeaderText("Recalibrate " + in.id);
          if(ask.showAndWait().orElse(javafx.scene.control.ButtonType.NO) != javafx.scene.control.ButtonType.YES) {
            view.importSay(in.id + " was not opened: its calibration is out of date. Open it again and choose Yes to recalibrate.");
            return;
          }
          StudioCharacterProfile.recalibrate(in.dir, files, revision);
        } else if(plan.action() == StudioCharacterProfile.OpenAction.ADOPT_AND_OPEN) {
          StudioCharacterProfile.adopt(in.dir, files);
          view.importSay(in.id + ": the existing calibration still matches; its profile record was written and nothing was recalibrated.");
        }
        view.openPreparedImportedCharacter(StudioCharacterIntake.calibratedRigDir(in.dir), in.id);
      } else {
        final Path files = StudioNativeReference.locateGameFiles();
        if(files == null) {
          view.importSay(summary(dir) + " It cannot be calibrated here: the game's extracted files were not found (-Dposestudio.gameFiles).");
          return;
        }
        final javafx.scene.control.Alert ask = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION, "This saved intake is not calibrated yet.\n\nCalibrate it now against the original " + in.profileId
          + " and open it in the Studio window? The original GLB is not changed; the accepted stray-vertex cleanup and the torn-skin repair are applied, and every change is listed in weight-derivative.json.", javafx.scene.control.ButtonType.OK, javafx.scene.control.ButtonType.CANCEL);
        ask.setHeaderText("Calibrate " + in.id);
        if(ask.showAndWait().orElse(javafx.scene.control.ButtonType.CANCEL) != javafx.scene.control.ButtonType.OK || !view.importConfirmDiscard("open an imported character (the Studio reloads)")) {
          return;
        }
        final StudioCharacterIntake.Calibrated c = StudioCharacterIntake.calibrate(in.dir, files, true, StudioCharacterCalibration.RepairMode.ON, false);
        view.openPreparedImportedCharacter(StudioCharacterIntake.calibratedRigDir(c.intake().dir), c.intake().id);
      }
    } catch(final Exception e) {
      view.importSay("Cannot open the imported character: " + e.getMessage());
    }
  }

  static String summary(final Path dir) {
    try {
      final StudioCharacterIntake.Intake in = StudioCharacterIntake.open(dir);
      return "Imported character " + in.displayName + " (" + in.id + "): replaces " + in.profileId + ", " + in.joints.size() + " joints, rest pose " + in.poseClass + ", source SHA-256 "
        + in.sourceSha256.substring(0, 12) + ", " + in.issueCount + " notes, " + (in.calibrated ? "calibrated" : "not calibrated yet") + ". " + (in.calibrated ? StudioCharacterCalibration.STATUS_TEXT : StudioCharacterIntake.STATUS_TEXT);
    } catch(final Exception e) {
      return "Cannot open the imported character: " + e.getMessage();
    }
  }

  Node build() {
    final Label banner = new Label(BANNER);
    banner.setWrapText(true);
    banner.setStyle("-fx-text-fill: #7a4b00; -fx-font-weight: bold;");

    this.file.setPromptText("my-character.glb");
    this.file.setPrefColumnCount(36);
    this.file.setTooltip(new Tooltip("The rigged, textured humanoid .glb to check. The file is never changed."));
    final Button browse = new Button("Browse...");
    browse.setOnAction(e -> {
      final FileChooser fc = new FileChooser();
      fc.setTitle("Choose a rigged character (.glb)");
      fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Binary glTF (*.glb)", "*.glb"));
      final Path home = Path.of(System.getProperty("user.home", "."), "Downloads");
      if(Files.isDirectory(home)) {
        fc.setInitialDirectory(home.toFile());
      }
      final File chosen = fc.showOpenDialog(this.browseOwner == null ? null : this.browseOwner.getDialogPane().getScene().getWindow());
      if(chosen != null) {
        this.file.setText(chosen.getAbsolutePath());
      }
    });
    this.profileBox.getItems().setAll(StudioNativeProfiles.all());
    this.profileBox.getSelectionModel().selectFirst();
    this.profileBox.setConverter(new javafx.util.StringConverter<>() {
      @Override
      public String toString(final StudioNativeProfiles.Profile p) {
        return p == null ? "" : p.displayName() + " (" + StudioNativeProfiles.weaponText(p) + ")";
      }

      @Override
      public StudioNativeProfiles.Profile fromString(final String s) {
        return null;
      }
    });
    this.profileBox.setTooltip(new Tooltip("The original Legend of Dragoon character this model replaces. Only the eight characters with an HD battle rig are offered (not Dart's older rig, not Dragoon forms)."));
    this.profileBox.valueProperty().addListener((o, a, b) -> {
      this.calibrated = null;
      this.refresh();
    });
    this.validateButton.setOnAction(e -> this.onValidate());
    this.saveButton.setDisable(true);
    this.saveButton.setStyle("-fx-base: #4a8a72;");
    this.saveButton.setTooltip(new Tooltip("Stores a copy of the .glb, its hash, the mapping and the results in an isolated folder. Nothing is added to the game."));
    this.saveButton.setOnAction(e -> this.onSave());

    this.statusBanner.setWrapText(true);
    this.statusBanner.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 6; -fx-background-color: #eeeeee;");
    this.attention.setEditable(false);
    this.attention.setWrapText(true);
    this.attention.setPrefRowCount(5);
    this.details.setEditable(false);
    this.details.setWrapText(false);
    this.details.setPrefRowCount(this.mode == ExperienceMode.ADVANCED ? 14 : 6);
    this.details.setStyle("-fx-font-family: 'Consolas', monospace;");

    // ---- step 1
    final GridPane g = new GridPane();
    g.setHgap(8);
    g.setVgap(8);
    g.add(new Label("Model (.glb)"), 0, 0);
    g.add(this.file, 1, 0);
    g.add(browse, 2, 0);
    g.add(new Label("Original character"), 0, 1);
    g.add(this.profileBox, 1, 1);
    g.add(new Label("Check"), 0, 2);
    g.add(new FlowPane(8, 8, this.validateButton), 1, 2);
    final Label step1Help = new Label("Pick your rigged, textured humanoid model and the Legend of Dragoon character it should replace, then validate. Nothing is written until you save or calibrate.");
    step1Help.setWrapText(true);
    this.steps[0] = new VBox(10, step1Help, g, this.statusBanner);

    // ---- step 2
    this.buildTable();
    final Label tableTitle = new Label("Mapping table (Intermediate and Advanced): double-click a Role to assign it by hand.");
    final VBox tableBox = new VBox(4, tableTitle, this.table);
    final boolean showTable = this.mode != ExperienceMode.BEGINNER;
    tableBox.setVisible(showTable);
    tableBox.setManaged(showTable);
    final Label restTitle = new Label("Rest pose (joint schematic: front view left, side view right; blue = left side, red = right side). The textured model appears in step 4.");
    restTitle.setWrapText(true);
    restTitle.setStyle("-fx-font-weight: bold;");
    final Label detailTitle = new Label(this.mode == ExperienceMode.ADVANCED ? "Joint names, hierarchy, transforms, hashes and diagnostics" : "Summary");
    detailTitle.setStyle("-fx-font-weight: bold;");
    this.saved.setWrapText(true);
    this.steps[1] = new VBox(10, boldLabel("What needs attention"), this.attention, boldLabel("Resolve open items"), this.actions, tableBox, restTitle, this.schematic, detailTitle, this.details,
      new HBox(10, this.saveButton), this.saved);

    // ---- step 3
    this.cleanupBox.setWrapText(true);
    this.cleanupBox.setTooltip(new Tooltip("The accepted characters were prepared this way: a vertex that carries weight on the stray joint takes the skin of its nearest unaffected vertex. Positions are untouched, nothing is deleted, and every edit is listed. Leave it off to keep the model's skin exactly as exported."));
    this.calibrateInfo.setWrapText(true);
    this.calibrateButton.setStyle("-fx-base: #4a8a72;");
    this.calibrateButton.setDisable(true);
    this.calibrateButton.setOnAction(e -> this.onCalibrate());
    this.calibrationReport.setEditable(false);
    this.calibrationReport.setWrapText(true);
    this.calibrationReport.setPrefRowCount(this.mode == ExperienceMode.ADVANCED ? 16 : 8);
    final Label calHelp = new Label("Calibration measures the original character's native battle model (read from the game's files, never changed) and works out how its animation drives your skeleton: scale, orientation of every joint and where the body stands. Your bone lengths, geometry, UVs and texture are kept.");
    calHelp.setWrapText(true);
    this.repairBox.getItems().setAll("Repair torn skin (recommended)", "Keep the skin exactly as exported");
    this.repairBox.getSelectionModel().selectFirst();
    this.repairBox.setTooltip(new Tooltip("Skin weights that stretch triangles to more than twice their length in the original animations can make the model shred in those poses (Meru's Double Smack did). The repair smooths the weights only around those edges (the accepted preparation's method, every change listed in weight-derivative.json, your GLB untouched); the other choice keeps the skin exactly as exported."));
    final HBox repairRow = new HBox(8, new Label("Torn skin repair"), this.repairBox);
    this.steps[2] = new VBox(10, calHelp, this.cleanupBox, repairRow, this.calibrateInfo, this.calibrateButton, this.calibrationReport);

    // ---- step 4
    this.clipBox.setMaxWidth(Double.MAX_VALUE);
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
    this.openButton.setDisable(true);
    this.openButton.setStyle("-fx-base: #4a8a72;");
    this.openButton.setOnAction(e -> this.onOpen());
    this.previewInfo.setWrapText(true);
    final Label prevHelp = new Label("Choose one of the original game animations. The Studio window opens with your textured character playing it; you can rotate and zoom the camera, show the skeleton and pose it. Nothing is authored by hand, and animations inside your .glb are not used.");
    prevHelp.setWrapText(true);
    this.steps[3] = new VBox(10, prevHelp, this.clipBox, this.openButton, this.previewInfo);

    // ---- step 5
    this.doneInfo.setWrapText(true);
    this.steps[4] = new VBox(10, this.doneInfo);

    for(final VBox s : this.steps) {
      s.setPadding(new Insets(4));
      s.setVisible(false);
      s.setManaged(false);
      this.stepStack.getChildren().add(s);
    }
    this.stepTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
    this.back.setOnAction(e -> this.go(this.step - 1));
    this.next.setOnAction(e -> this.go(this.step + 1));
    final HBox nav = new HBox(10, this.back, this.next);
    final VBox box = new VBox(10, banner, this.stepTitle, this.stepStack, nav);
    box.setPadding(new Insets(10));
    VBox.setVgrow(this.stepStack, Priority.ALWAYS);
    this.go(0);
    this.drawSchematic();
    return box;
  }

  private static Label boldLabel(final String t) {
    final Label l = new Label(t);
    l.setStyle("-fx-font-weight: bold;");
    return l;
  }

  /** Shows one step. The step is refused (nothing changes) when its predecessor is not finished. */
  void go(final int target) {
    final int t = Math.max(0, Math.min(4, target));
    if(t > this.step && !this.canEnter(t)) {
      return;
    }
    this.step = t;
    for(int i = 0; i < this.steps.length; i++) {
      this.steps[i].setVisible(i == t);
      this.steps[i].setManaged(i == t);
    }
    this.stepTitle.setText(STEP_TITLES[t]);
    this.refreshNav();
    if(t == 2) {
      this.prepareCalibrationStep();
    } else if(t == 3) {
      this.preparePreviewStep();
    } else if(t == 4) {
      this.prepareDoneStep();
    }
  }

  boolean canEnter(final int target) {
    return switch(target) {
      case 1 -> this.read != null && this.read.ok();
      case 2 -> "ready".equals(this.readiness);
      case 3, 4 -> this.calibrated != null;
      default -> true;
    };
  }

  private void refreshNav() {
    this.back.setDisable(this.step == 0);
    this.next.setDisable(this.step >= 4 || !this.canEnter(this.step + 1));
  }

  @SuppressWarnings("unchecked")
  private void buildTable() {
    this.table.setItems(this.rows);
    this.table.setEditable(true);
    this.table.setPrefHeight(this.mode == ExperienceMode.ADVANCED ? 260 : 200);
    final TableColumn<Row, String> cj = new TableColumn<>("Joint");
    cj.setCellValueFactory(c -> c.getValue().joint);
    cj.setPrefWidth(190);
    final TableColumn<Row, String> cp = new TableColumn<>("Parent");
    cp.setCellValueFactory(c -> c.getValue().parent);
    cp.setPrefWidth(140);
    final TableColumn<Row, String> cr = new TableColumn<>("Role");
    cr.setCellValueFactory(c -> c.getValue().role);
    cr.setCellFactory(ComboBoxTableCell.forTableColumn(roleChoices()));
    cr.setOnEditCommit(ev -> {
      final int idx = ev.getRowValue().index;
      final String v = ev.getNewValue();
      if(v == null) {
        return;
      }
      for(int r = 0; r < StudioCharacterMapper.ROLES.length; r++) {
        if(StudioCharacterMapper.ROLES[r].equals(v)) {
          this.assign(idx, r);
          return;
        }
      }
    });
    cr.setEditable(true);
    cr.setPrefWidth(130);
    final TableColumn<Row, String> cu = new TableColumn<>("How");
    cu.setCellValueFactory(c -> c.getValue().rule);
    cu.setPrefWidth(130);
    final TableColumn<Row, String> cs = new TableColumn<>("Status");
    cs.setCellValueFactory(c -> c.getValue().status);
    cs.setPrefWidth(130);
    this.table.getColumns().setAll(cj, cp, cr, cu, cs);
  }

  private static ObservableList<String> roleChoices() {
    return FXCollections.observableArrayList(StudioCharacterMapper.ROLES);
  }

  // ---- actions ---------------------------------------------------------------------------------------------------------------------------------------------------------

  private String chosenText() {
    return this.file.getText() == null ? "" : this.file.getText().trim().replaceAll("^\"|\"$", "");
  }

  void onValidate() {
    final String text = this.chosenText();
    if(text.isEmpty()) {
      this.statusBanner.setText("Choose a .glb file first.");
      return;
    }
    if(!this.asyncValidate) {
      this.validateNow(Path.of(text));
      return;
    }
    if(this.validation != null) {
      return;
    }
    this.validateButton.setDisable(true);
    this.statusBanner.setText("Validating... (large models take a few seconds)");
    final Task<StudioCharacterGlb.Result> task = new Task<>() {
      @Override
      protected StudioCharacterGlb.Result call() {
        return StudioCharacterGlb.read(Path.of(text));
      }
    };
    this.validation = task;
    task.setOnSucceeded(e -> {
      if(this.validation == task) {
        this.validation = null;
        this.validateButton.setDisable(false);
        if(this.chosenText().equals(text)) {
          this.applyRead(task.getValue());
        } else {
          this.statusBanner.setText("The selected file changed. Validate the new file to continue.");
        }
      }
    });
    task.setOnFailed(e -> {
      if(this.validation == task) {
        this.validation = null;
        this.validateButton.setDisable(false);
        this.statusBanner.setText("Validation failed: " + task.getException().getMessage());
      }
    });
    final Thread t = new Thread(task, "character-intake-validate");
    t.setDaemon(true);
    t.start();
  }

  /** Synchronous validation (tests and the worker body). */
  void validateNow(final Path glb) {
    this.applyRead(StudioCharacterGlb.read(glb));
  }

  void applyRead(final StudioCharacterGlb.Result r) {
    this.read = r;
    this.resolutions.roles.clear();
    this.resolutions.confirmed.clear();
    this.lastSaved = null;
    this.calibrated = null;
    this.saved.setText("");
    this.refresh();
    if(this.step > 0 && !this.canEnter(this.step)) {
      this.go(0);
    }
  }

  void assign(final int joint, final int role) {
    this.resolutions.roles.put(joint, role);
    this.calibrated = null;
    this.lastSaved = null;
    this.refresh();
  }

  void confirm(final String key) {
    this.resolutions.confirmed.add(key);
    this.calibrated = null;
    this.lastSaved = null;
    this.refresh();
  }

  void clearAssignment(final int joint) {
    this.resolutions.roles.remove(joint);
    this.calibrated = null;
    this.lastSaved = null;
    this.refresh();
  }

  /** Recomputes the mapping and every display from the current read and resolutions. */
  void refresh() {
    this.actions.getChildren().clear();
    this.rows.clear();
    this.mapping = null;
    final StringBuilder att = new StringBuilder();
    final StudioNativeProfiles.Profile profile = this.profileBox.getValue();
    if(this.read == null) {
      this.readiness = "";
      this.saveButton.setDisable(true);
      this.drawSchematic();
      this.refreshNav();
      return;
    }
    if(!this.read.ok()) {
      this.readiness = "unsupported";
      this.statusBanner.setText("Not supported: this model cannot be used as it is. " + plain(this.read.errors().get(0).message()));
      this.statusBanner.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 6; -fx-background-color: #f4c7c3;");
      for(final StudioCharacterGlb.Issue i : this.read.errors()) {
        att.append("- ").append(i.message()).append('\n');
      }
      this.attention.setText(att.toString());
      this.details.setText(this.detailText());
      this.saveButton.setDisable(true);
      this.drawSchematic();
      this.refreshNav();
      return;
    }
    this.mapping = StudioCharacterMapper.map(this.read.model, this.resolutions);
    final StudioCharacterMapper.Mapping m = this.mapping;
    for(int j = 0; j < this.read.model.jointCount; j++) {
      final Row row = new Row(j);
      row.joint.set(m.normalized[j]);
      row.parent.set(m.parents[j] < 0 ? "(root)" : m.normalized[m.parents[j]]);
      row.role.set(m.role[j] < 0 ? "" : StudioCharacterMapper.ROLES[m.role[j]]);
      row.rule.set(m.rule[j].name().toLowerCase(Locale.ROOT).replace('_', ' '));
      row.status.set(m.status[j].name().toLowerCase(Locale.ROOT).replace('_', ' '));
      this.rows.add(row);
    }
    final boolean blockers = !m.blockers().isEmpty();
    for(final StudioCharacterMapper.Issue i : m.issues) {
      att.append(i.blocker() ? "[must fix in your 3D tool] " : i.resolvable() ? "[needs your decision] " : "[note] ").append(i.message()).append('\n');
      if(i.resolvable() && !i.blocker()) {
        this.addAction(i);
      }
    }
    for(final StudioCharacterGlb.Issue i : this.read.warnings()) {
      att.append("[note] ").append(i.message()).append('\n');
    }
    final boolean accepted = m.accepted() && profile != null;
    this.readiness = accepted ? "ready" : blockers ? "unsupported" : "attention";
    if(profile == null) {
      att.append("[needs your decision] Choose the original character this model replaces.\n");
    }
    switch(this.readiness) {
      case "ready" -> {
        this.statusBanner.setText("Ready: the model is valid and every joint is mapped. Continue to calibrate it.");
        this.statusBanner.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 6; -fx-background-color: #c9e8d4;");
      }
      case "attention" -> {
        this.statusBanner.setText("Needs attention: resolve the items in step 2, then continue.");
        this.statusBanner.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 6; -fx-background-color: #f7e3b0;");
      }
      default -> {
        this.statusBanner.setText("Not supported yet: fix the items marked [must fix in your 3D tool] and validate again.");
        this.statusBanner.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 6; -fx-background-color: #f4c7c3;");
      }
    }
    this.attention.setText(att.toString());
    this.details.setText(this.detailText());
    this.saveButton.setDisable(!accepted);
    this.drawSchematic();
    this.refreshNav();
  }

  private static String plain(final String s) {
    return s == null ? "" : s;
  }

  private void addAction(final StudioCharacterMapper.Issue i) {
    final StudioCharacterGlb.Model model = this.read.model;
    final Label l = new Label(i.message());
    l.setWrapText(true);
    l.setMaxWidth(640);
    if(i.code().equals("STRAY_ROOT")) {
      final Button confirm = new Button("Confirm: treat \"" + model.jointNames[i.joint()] + "\" as a child of Hips");
      confirm.setMnemonicParsing(false);
      confirm.setOnAction(e -> this.confirm(StudioCharacterMapper.strayKey(model.jointNames[i.joint()])));
      this.actions.getChildren().addAll(l, confirm);
    } else if(i.code().equals("UNMAPPED_JOINT")) {
      final ComboBox<String> roles = new ComboBox<>(roleChoices());
      roles.setPromptText("Choose a role");
      final Button assign = new Button("Assign");
      assign.setOnAction(e -> {
        final int r = roles.getSelectionModel().getSelectedIndex();
        if(r >= 0) {
          this.assign(i.joint(), r);
        }
      });
      this.actions.getChildren().addAll(l, new HBox(8, roles, assign));
    } else {
      this.actions.getChildren().add(l);
    }
  }

  void onSave() {
    final StudioNativeProfiles.Profile profile = this.profileBox.getValue();
    try {
      this.lastSaved = StudioCharacterIntake.create(this.root, this.read, this.mapping, this.resolutions, profile, null);
      this.saved.setText("Saved " + this.lastSaved.id + " in " + this.lastSaved.dir + ". " + StudioCharacterIntake.STATUS_TEXT);
    } catch(final Exception ex) {
      this.lastSaved = null;
      this.saved.setText("Not saved: " + ex.getMessage());
    }
  }

  // ---- step 3: calibrate ----------------------------------------------------------------------------------------------------------------------------------------------

  private int strayVertices() {
    if(this.read == null || !this.read.ok() || this.mapping == null) {
      return 0;
    }
    int n = 0;
    for(int j = 0; j < this.read.model.jointCount; j++) {
      if(this.mapping.rule[j] == StudioCharacterMapper.Rule.STRAY_ROOT) {
        n += this.read.model.weightedVertices[j];
      }
    }
    return n;
  }

  private void prepareCalibrationStep() {
    final int strays = this.strayVertices();
    this.cleanupBox.setVisible(strays > 0);
    this.cleanupBox.setManaged(strays > 0);
    if(strays > 0) {
      this.cleanupBox.setText("Apply the accepted stray-vertex cleanup: " + strays + " vertices are weighted to the stray joint and would move with the hips instead of their body part. Leave unticked to keep the skin exactly as exported.");
      this.cleanupBox.setSelected(true);
    }
    final StudioNativeProfiles.Profile profile = this.profileBox.getValue();
    final boolean files = this.gameFiles != null && profile != null && Files.isRegularFile(StudioNativeReference.nativeDir(this.gameFiles, profile).resolve("32"));
    this.calibrateButton.setDisable(!"ready".equals(this.readiness) || !files);
    this.calibrateInfo.setText(files ? "The original " + profile.displayName() + " battle model will be read from " + this.gameFiles + " (read-only)."
      : "The game's extracted files were not found, so the native battle model cannot be measured. Start the Studio with -Dposestudio.gameFiles=<folder>.");
    if(this.calibrated != null) {
      this.showCalibration();
    }
  }

  void onCalibrate() {
    try {
      if(this.lastSaved == null) {
        this.onSave();
      }
      if(this.lastSaved == null) {
        this.calibrationReport.setText(this.saved.getText());
        return;
      }
      final boolean cleanup = this.cleanupBox.isVisible() && this.cleanupBox.isSelected();
      final String revision = StudioCharacterIntake.calibrationRevision(this.lastSaved.dir);
      final boolean again = StudioCharacterIntake.open(this.lastSaved.dir).calibrated;
      this.calibrated = StudioCharacterIntake.calibrate(this.lastSaved.dir, this.gameFiles, cleanup, this.repairMode(), again, revision);
      this.lastSaved = this.calibrated.intake();
      this.showCalibration();
      this.refreshNav();
    } catch(final Exception ex) {
      this.calibrated = null;
      this.calibrationReport.setText("Calibration did not finish: " + ex.getMessage());
      this.refreshNav();
    }
  }

  StudioCharacterCalibration.RepairMode repairMode() {
    return this.repairBox.getSelectionModel().getSelectedIndex() == 1 ? StudioCharacterCalibration.RepairMode.OFF : StudioCharacterCalibration.RepairMode.ON;
  }

  private void showCalibration() {
    final StudioCharacterCalibration.Result c = this.calibrated.calibration();
    final StringBuilder b = new StringBuilder();
    b.append("Calibrated against the original ").append(this.profileBox.getValue().displayName()).append(".\n");
    b.append(String.format(Locale.ROOT, "Scale: your model's height %.3f becomes the original's %.1f (factor %.3f). Proportions and bone lengths are yours.%n", c.meshHeight, c.nativeBodyHeight, c.scale));
    b.append(String.format(Locale.ROOT, "Stands at: x %.1f, y %.1f, z %.1f (original units); the lowest point rests on the original's floor.%n", c.rootTarget[0], c.rootTarget[1], c.rootTarget[2]));
    b.append(c.strayCleanupApplied ? "Skin: the stray-vertex cleanup was applied to " + c.weightEdits.size() + " vertices (listed in weight-derivative.json); everything else is exactly as exported.\n" : "Skin: exactly as exported (no weight was changed).\n");
    b.append(c.tornEdges < 0 ? "" : c.tornEdges == 0 ? "Skin check: no edge stretches to more than twice its length in the original idle and standard clips.\n"
      : "Skin check: " + c.tornEdges + " mesh edges stretch to more than twice their length somewhere in the original idle and standard clips, so some skin weights may tear in those poses. For comparison, the accepted characters measure between about 100 and 950 on this test (a measurement, not a pass or fail).\n");
    b.append("Limitation: weights are never repaired here (the accepted characters were repaired by a separate, character-specific step); check the animations in step 4.\n");
    for(final StudioCharacterCalibration.Issue i : c.issues) {
      b.append(i.blocker() ? "[problem] " : "[note] ").append(i.message()).append('\n');
    }
    if(this.mode == ExperienceMode.ADVANCED) {
      b.append(String.format(Locale.ROOT, "%nRole fit (axial stretch, end point variation):%n"));
      c.bind.getAsJsonArray("role_fit").forEach(e -> b.append(String.format(Locale.ROOT, "  %-13s stretch %.4f variation %.3f%n", StudioCharacterMapper.ROLES[e.getAsJsonObject().get("role").getAsInt()], e.getAsJsonObject().get("axial_scale").getAsDouble() / c.scale, e.getAsJsonObject().get("endpoint_rms_variation").getAsDouble())));
      b.append("Rotation basis per role (row-major):\n");
      for(int r = 0; r < 15; r++) {
        final double[] bs = c.roleLinears[r];
        final double[] p = Mat3.polar(bs);
        b.append(String.format(Locale.ROOT, "  %-13s [% .4f % .4f % .4f | % .4f % .4f % .4f | % .4f % .4f % .4f]%n", StudioCharacterMapper.ROLES[r], p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8]));
      }
      b.append("Rig folder: ").append(StudioCharacterIntake.calibratedRigDir(this.lastSaved.dir)).append('\n');
    }
    this.calibrationReport.setText(b.toString());
    this.refreshNav();
  }

  // ---- step 4: preview ------------------------------------------------------------------------------------------------------------------------------------------------

  private void preparePreviewStep() {
    this.clipBox.getItems().clear();
    final StudioNativeProfiles.Profile profile = this.profileBox.getValue();
    if(this.calibrated != null && profile != null && this.gameFiles != null) {
      this.clipBox.getItems().setAll(StudioNativeClips.available(profile, this.gameFiles));
      if(!this.clipBox.getItems().isEmpty()) {
        this.clipBox.setValue(this.clipBox.getItems().get(0));
      }
    }
    this.openButton.setDisable(this.calibrated == null || this.clipBox.getItems().isEmpty());
    this.previewInfo.setText(this.clipBox.getItems().isEmpty() ? "No original animation could be read from the game's files." : this.clipBox.getItems().size() + " original animations are available (idle, standard clips and the retail Additions).");
  }

  void onOpen() {
    if(this.calibrated == null) {
      return;
    }
    final StudioNativeProfiles.Profile profile = this.profileBox.getValue();
    final Path rigDir = StudioCharacterIntake.calibratedRigDir(this.calibrated.intake().dir);
    try {
      Path clip = null;
      final StudioNativeClips.ClipSpec spec = this.clipBox.getValue();
      if(spec != null) {
        final StudioRig rig = new StudioRig(rigDir, this.calibrated.intake().id);
        clip = StudioNativeClips.generate(rigDir, rig, spec, profile, this.gameFiles, rigDir.resolveSibling("clips"), this.calibrated.intake().id);
      }
      this.previewInfo.setText("Opening " + this.calibrated.intake().id + (spec != null ? " with " + spec.label() : "") + " in the Studio window...");
      if(this.opener != null) {
        this.opener.accept(new OpenRequest(rigDir, clip, this.calibrated.intake().id));
      }
    } catch(final Exception ex) {
      this.previewInfo.setText("Could not open it: " + ex.getMessage());
    }
  }

  private void prepareDoneStep() {
    if(this.calibrated == null) {
      this.doneInfo.setText("");
      return;
    }
    final StudioCharacterIntake.Intake in = this.calibrated.intake();
    this.doneInfo.setText("The calibrated character is saved as " + in.id + " in " + in.dir + " (original GLB, validation, mapping and the Studio-only rig). Open it again at any time with File > Open Imported Character... "
      + StudioCharacterCalibration.STATUS_TEXT);
  }

  // ---- text and drawing -------------------------------------------------------------------------------------------------------------------------------------------------

  String detailText() {
    final StringBuilder b = new StringBuilder();
    final StudioNativeProfiles.Profile profile = this.profileBox.getValue();
    if(this.read == null) {
      return "";
    }
    if(!this.read.ok()) {
      b.append("The file could not be used. ").append(this.read.errors().size()).append(" problem(s).\n");
      if(this.mode == ExperienceMode.ADVANCED) {
        for(final StudioCharacterGlb.Issue i : this.read.issues) {
          b.append(i.severity()).append(' ').append(i.code()).append('\n');
        }
      }
      return b.toString();
    }
    final StudioCharacterGlb.Model m = this.read.model;
    b.append(String.format(Locale.ROOT, "%s: %d vertices, %d triangles, %d joints, texture %dx%d %s%n", m.fileName, m.vertexCount, m.triangleCount, m.jointCount, m.textureWidth, m.textureHeight, m.textureMime));
    if(this.mapping != null && this.mapping.restPose != null) {
      final StudioCharacterMapper.RestPose rp = this.mapping.restPose;
      b.append(String.format(Locale.ROOT, "Rest pose: %s (arms %.0f / %.0f degrees from straight down)%n", rp.poseClass, rp.leftArmAngle, rp.rightArmAngle));
    }
    if(profile != null) {
      b.append("Replaces: ").append(profile.displayName()).append(" (").append(StudioNativeProfiles.weaponText(profile)).append(")\n");
    }
    if(this.mode == ExperienceMode.ADVANCED) {
      b.append("Source SHA-256: ").append(m.sha256).append('\n');
      b.append(String.format(Locale.ROOT, "Bounds: [%.4f %.4f %.4f] to [%.4f %.4f %.4f]%n", m.boundsMin[0], m.boundsMin[1], m.boundsMin[2], m.boundsMax[0], m.boundsMax[1], m.boundsMax[2]));
      b.append(String.format(Locale.ROOT, "Largest weight-sum error %.2e; largest bind-pose deviation %.2e; animation clips in file %d%n", m.maxWeightSumError, m.maxBindPoseDeviation, m.animationCount));
      if(profile != null) {
        b.append("Native profile: ").append(profile.identity()).append(", native model ").append(profile.nativeFile()).append(" sha ").append(profile.nativeSha256()).append('\n');
      }
      b.append("Joints (index, name, parent, pivot, weighted vertices, role):\n");
      for(int j = 0; j < m.jointCount; j++) {
        b.append(String.format(Locale.ROOT, "%3d %-28s %-3d (%.4f, %.4f, %.4f) %6d %s%n", j, m.jointNames[j], m.parents[j], m.pivots[j][0], m.pivots[j][1], m.pivots[j][2], m.weightedVertices[j],
          this.mapping != null && this.mapping.role[j] >= 0 ? StudioCharacterMapper.ROLES[this.mapping.role[j]] : "-"));
      }
      b.append("Diagnostics:\n");
      for(final StudioCharacterGlb.Issue i : this.read.issues) {
        b.append("  ").append(i.severity()).append(' ').append(i.code()).append('\n');
      }
    }
    return b.toString();
  }

  void drawSchematic() {
    final GraphicsContext g = this.schematic.getGraphicsContext2D();
    final double w = this.schematic.getWidth(), h = this.schematic.getHeight();
    g.setFill(Color.WHITESMOKE);
    g.fillRect(0, 0, w, h);
    g.setStroke(Color.GRAY);
    g.strokeRect(0.5, 0.5, w - 1, h - 1);
    if(this.read == null || !this.read.ok() || this.mapping == null || this.mapping.restPose == null || this.mapping.restPose.up == null) {
      g.setFill(Color.GRAY);
      g.fillText("The rest-pose schematic appears here after a model passes validation and every role is found.", 20, h / 2);
      return;
    }
    final StudioCharacterGlb.Model m = this.read.model;
    final StudioCharacterMapper.RestPose rp = this.mapping.restPose;
    final double[] origin = m.pivots[this.mapping.anchors[StudioCharacterMapper.HIPS]];
    final double[] up = rp.up;
    final double[] side = rp.left != null ? rp.left : rp.lateral;
    if(side == null) {
      return;
    }
    final double[] fwd = rp.forward;
    final double scale = (h - 30) / Math.max(1e-6, rp.bodyHeight);
    drawView(g, m, origin, up, side, 0, w / 2, h, scale, "front");
    if(fwd != null) {
      drawView(g, m, origin, up, fwd, w / 2, w / 2, h, scale, "side");
    } else {
      g.setFill(Color.GRAY);
      g.fillText("(no toe joints: no side view)", w / 2 + 20, h / 2);
    }
  }

  private void drawView(final GraphicsContext g, final StudioCharacterGlb.Model m, final double[] origin, final double[] up, final double[] horizontal, final double x0, final double width,
                        final double height, final double scale, final String label) {
    final double cx = x0 + width / 2;
    final double baseY = height - 14 - (-this.minAlongUp(m, origin, up)) * scale;
    final double[][] pt = new double[m.jointCount][];
    for(int j = 0; j < m.jointCount; j++) {
      final double dx = m.pivots[j][0] - origin[0], dy = m.pivots[j][1] - origin[1], dz = m.pivots[j][2] - origin[2];
      final double hx = dx * horizontal[0] + dy * horizontal[1] + dz * horizontal[2];
      final double hy = dx * up[0] + dy * up[1] + dz * up[2];
      pt[j] = new double[] {cx + hx * scale, baseY - hy * scale};
    }
    for(int j = 0; j < m.jointCount; j++) {
      final int p = this.mapping.parents[j];
      final int role = this.mapping.role[j];
      final int sd = role < 0 ? -1 : (role == StudioCharacterMapper.LEFT_FOREARM || role == StudioCharacterMapper.LEFT_FOOT || role == StudioCharacterMapper.LEFT_HAND || role == StudioCharacterMapper.LEFT_LEG
        || role == StudioCharacterMapper.LEFT_ARM || role == StudioCharacterMapper.LEFT_UPLEG) ? 0 : (role == StudioCharacterMapper.RIGHT_FOREARM || role == StudioCharacterMapper.RIGHT_FOOT
        || role == StudioCharacterMapper.RIGHT_HAND || role == StudioCharacterMapper.RIGHT_LEG || role == StudioCharacterMapper.RIGHT_ARM || role == StudioCharacterMapper.RIGHT_UPLEG) ? 1 : -1;
      final Color c = this.mapping.status[j] == StudioCharacterMapper.Status.UNRESOLVED ? Color.ORANGE : sd == 0 ? Color.web("#2a5db0") : sd == 1 ? Color.web("#b02a2a") : Color.web("#333333");
      g.setStroke(c);
      g.setLineWidth(role == StudioCharacterMapper.LEFT_HAND || role == StudioCharacterMapper.RIGHT_HAND ? 1.0 : 1.6);
      if(p >= 0) {
        g.strokeLine(pt[p][0], pt[p][1], pt[j][0], pt[j][1]);
      }
      g.setFill(c);
      g.fillOval(pt[j][0] - 2, pt[j][1] - 2, 4, 4);
    }
    g.setFill(Color.BLACK);
    g.fillText(label, x0 + 8, 16);
  }

  private double minAlongUp(final StudioCharacterGlb.Model m, final double[] origin, final double[] up) {
    double lo = Double.MAX_VALUE;
    for(int j = 0; j < m.jointCount; j++) {
      lo = Math.min(lo, (m.pivots[j][0] - origin[0]) * up[0] + (m.pivots[j][1] - origin[1]) * up[1] + (m.pivots[j][2] - origin[2]) * up[2]);
    }
    return lo;
  }

  /** Names of the controls, for the control inventory and tests. */
  static List<String> controlNames() {
    return List.of("Model (.glb)", "Browse...", "Original character", "Validate model", "Resolve open items", "Mapping table", "Rest pose schematic", "Save validated intake", "Calibrate this character", "Stray cleanup option",
      "Original animation list", "Open in the Studio window", "Back", "Next");
  }
}
