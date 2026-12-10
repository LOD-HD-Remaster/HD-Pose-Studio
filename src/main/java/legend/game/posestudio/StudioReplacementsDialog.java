package legend.game.posestudio;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import legend.game.combat.hd.BattleCharacters;
import legend.game.combat.hd.UserBattleReplacement;
import legend.game.combat.hd.UserFieldReplacement;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One place to see and change which imported models the game will use: the battle form of all nine characters and Dart's field family. It only changes the per-character selection files; built packages,
 * built-in HD models and corrections are never touched.
 */
final class StudioReplacementsDialog {
  /** Row id of Dart's field replacement; the other rows use the character id. */
  static final String DART_FIELD = "dart-field";

  /** One row's controls. */
  static final class Row {
    final String id;
    final String name;
    final Label active = new Label();
    final ComboBox<String> stored = new ComboBox<>();
    final Button enable = new Button("Enable");
    final Button disable = new Button("Disable");

    private Row(final String id, final String name) {
      this.id = id;
      this.name = name;
    }
  }

  final Map<String, Row> rows = new LinkedHashMap<>();
  final Label environment = new Label();
  final Label status = new Label();
  final Button choose = new Button("Choose Game Environment...");
  final Button restoreAll = new Button("Restore All Built-in Models");
  private Path state;

  StudioReplacementsDialog(final Path state) {
    this.state = state;
    for(final BattleCharacters.Entry c : BattleCharacters.ALL) {
      this.rows.put(c.id(), new Row(c.id(), c.displayName() + " · Battle"));
    }
    this.rows.put(DART_FIELD, new Row(DART_FIELD, "Dart · Field"));
  }

  VBox build() {
    final GridPane grid = new GridPane();
    grid.setHgap(8);
    grid.setVgap(4);
    int line = 0;
    for(final Row row : this.rows.values()) {
      row.active.setWrapText(true);
      row.active.setPrefWidth(250);
      row.stored.setPrefWidth(240);
      row.stored.setPromptText("Built packages");
      row.stored.setAccessibleText(row.name + " packages");
      row.stored.setCellFactory(this::packageCell);
      row.stored.setButtonCell(this.packageCell(null));
      row.stored.valueProperty().addListener((o, a, b) -> row.enable.setDisable(b == null));
      row.enable.setOnAction(e -> this.enable(row.id, row.stored.getValue()));
      row.disable.setOnAction(e -> this.disable(row.id));
      grid.addRow(line++, new Label(row.name), row.active, row.stored, row.enable, row.disable);
    }
    this.environment.setWrapText(true);
    this.status.setWrapText(true);
    final Label note = new Label("Changes apply at the next Play HD launch. Disabling returns that character to the built-in model; built packages are kept.");
    note.setWrapText(true);
    this.choose.setOnAction(e -> this.chooseEnvironment());
    this.restoreAll.setOnAction(e -> this.restoreAll());
    final VBox box = new VBox(10, this.environment, this.choose, grid, this.restoreAll, note, this.status);
    box.setPadding(new Insets(8));
    this.refresh();
    return box;
  }

  private ListCell<String> packageCell(final ListView<String> list) {
    return new ListCell<>() {
      @Override
      protected void updateItem(final String name, final boolean empty) {
        super.updateItem(name, empty);
        this.setText(empty || name == null ? null : StudioReplacementsDialog.this.label(name));
      }
    };
  }

  private String label(final String packageId) {
    return this.state == null ? packageId : StudioDisplayNames.packageLabel(this.state.resolve(UserBattleReplacement.DIRECTORY).resolve(packageId));
  }

  void refresh() {
    final String versionNote = StudioCompanion.versionNote(this.state);
    this.environment.setText(this.state == null ? "No game environment chosen. Choose the \"state\" folder of the game that Play HD launches."
      : "Game environment: " + this.state + (versionNote.isEmpty() ? "" : "\n" + versionNote));
    this.restoreAll.setDisable(this.state == null);
    for(final Row row : this.rows.values()) {
      row.stored.getItems().clear();
      row.stored.setValue(null);
      row.stored.setDisable(this.state == null);
      row.enable.setDisable(true);
      row.disable.setDisable(true);
      if(this.state == null) {
        row.active.setText("Unknown");
        continue;
      }
      try {
        final boolean field = DART_FIELD.equals(row.id);
        row.stored.getItems().setAll(field ? StudioFieldReplacement.stored(this.state) : StudioBattleReplacement.stored(this.state, row.id));
        final Path selection = UserBattleReplacement.root(this.state).resolve(field ? UserFieldReplacement.SELECTION : UserBattleReplacement.selectionName(row.id));
        row.disable.setDisable(!AssetPublication.exists(selection));
        final var selected = field ? UserFieldReplacement.selected(this.state) : UserBattleReplacement.selected(this.state, row.id);
        row.active.setText(selected == null ? "Built-in" : "Imported: " + this.label(selected.packageId()));
      } catch(final IOException | RuntimeException e) {
        row.active.setText("Built-in (the selected package failed its check)");
      }
    }
  }

  void enable(final String id, final String packageName) {
    final Row row = this.rows.get(id);
    try {
      if(DART_FIELD.equals(id)) {
        StudioFieldReplacement.activate(this.state, packageName);
      } else {
        StudioBattleReplacement.activate(this.state, packageName, id);
      }
      this.refresh();
      this.status.setText(row.name + ": enabled. Restart Play HD to use it.");
    } catch(final IOException | RuntimeException e) {
      this.status.setText(row.name + ": not enabled; the previous selection was kept. " + e.getMessage());
    }
  }

  void disable(final String id) {
    final Row row = this.rows.get(id);
    try {
      this.deselect(id);
      this.refresh();
      this.status.setText(row.name + ": back to the built-in model at the next launch.");
    } catch(final IOException | RuntimeException e) {
      this.status.setText(row.name + ": could not be disabled. " + e.getMessage());
    }
  }

  void restoreAll() {
    final List<String> failed = new ArrayList<>();
    for(final Row row : this.rows.values()) {
      try {
        this.deselect(row.id);
      } catch(final IOException | RuntimeException e) {
        failed.add(row.name + " (" + e.getMessage() + ")");
      }
    }
    this.refresh();
    this.status.setText(failed.isEmpty() ? "Every character uses its built-in model at the next launch." : "Not restored: " + String.join(", ", failed));
  }

  private void deselect(final String id) throws IOException {
    if(DART_FIELD.equals(id)) {
      StudioFieldReplacement.disable(this.state);
    } else {
      StudioBattleReplacement.disable(this.state, id);
    }
  }

  private void chooseEnvironment() {
    final DirectoryChooser chooser = new DirectoryChooser();
    chooser.setTitle("Choose the game environment (the \"state\" folder used by Play HD)");
    final var chosen = chooser.showDialog(this.choose.getScene().getWindow());
    if(chosen == null) {
      return;
    }
    try {
      final Path folder = chosen.toPath().toAbsolutePath().normalize();
      StudioPackagePanel.rememberState(folder);
      this.state = folder;
      this.status.setText("");
      this.refresh();
    } catch(final IOException | RuntimeException e) {
      this.status.setText("Could not use this game environment. " + e.getMessage());
    }
  }

  static void show(final PoseStudioView view) {
    final StudioReplacementsDialog content = new StudioReplacementsDialog(StudioPackagePanel.configuredState());
    final Dialog<Void> dialog = new Dialog<>();
    dialog.setTitle("Character Replacements");
    dialog.setHeaderText("Imported models the game will use");
    dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
    dialog.getDialogPane().setContent(content.build());
    dialog.setResizable(true);
    dialog.initOwner(view.root().getScene() != null ? view.root().getScene().getWindow() : null);
    view.showImportDialog(dialog, () -> { });
  }
}
