package legend.game.posestudio;

import legend.game.combat.hd.UserBattleReplacement;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Finds the companion game installed for this Studio version, so the user does not have to browse for its state folder. Only the folder of the matching version is considered (an older companion cannot play
 * everything this Studio builds), and it is used only if the game's own marker check accepts it. A folder the user chose always wins.
 */
final class StudioCompanion {
  /** The companion's default install folder name; build_companion_runtime.py uses the same one. */
  static final String FOLDER = "LOD HD Studio Companion 0.3.2";
  static final String PREFIX = "LOD HD Studio Companion";

  private StudioCompanion() { }

  /** The matching companion's state folder, or null. */
  static Path detectState() {
    final String override = System.getProperty("posestudio.companionRoot");
    final String local = System.getenv("LOCALAPPDATA");
    final Path root;
    if(override != null && !override.isBlank()) {
      root = Path.of(override);
    } else if(System.getProperty("posestudio.home") != null && local != null && !local.isBlank()) {
      root = Path.of(local, FOLDER);
    } else {
      return null;   // a development or test run never reaches into the user's installation
    }
    final Path state = root.resolve("state");
    try {
      if(!Files.isDirectory(state)) {
        return null;
      }
      UserBattleReplacement.root(state);
      return state;
    } catch(final IOException | RuntimeException e) {
      return null;
    }
  }

  /** A note for a state folder that belongs to another companion version, or an empty string. */
  static String versionNote(final Path state) {
    final Path root = state == null ? null : state.getParent();
    final String name = root == null || root.getFileName() == null ? "" : root.getFileName().toString();
    return name.startsWith(PREFIX) && !name.equals(FOLDER)
      ? "This is the " + name + ". It may not play replacements built by this Studio; the matching one is " + FOLDER + "."
      : "";
  }
}
