package legend.game.posestudio;

import legend.game.combat.hd.BattleCharacters;
import legend.game.combat.hd.ImportedBattlePackageIntegrity;
import legend.game.combat.hd.UserBattleReplacement;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Studio's writer for the Player-owned selection. Stored packages are immutable in this workflow. */
final class StudioBattleReplacement {
  static final List<String> BOW_JOINTS = List.of("RightHandIndex2", "RightHandMiddle2", "RightHandRing2",
    "LeftForeArm", "LeftHand", "LeftHandIndex1", "LeftHandMiddle1", "LeftHandPinky1");

  private StudioBattleReplacement() { }

  static List<String> stored(final Path state) throws IOException {
    return stored(state, "dart");
  }

  /** Stored battle packages of this character. Unreadable packages are listed for every character so they never silently disappear. */
  static List<String> stored(final Path state, final String character) throws IOException {
    final Path root = UserBattleReplacement.root(state);
    if(!AssetPublication.exists(root)) {
      return List.of();
    }
    try(var entries = Files.list(root)) {
      return entries.map(p -> p.getFileName().toString()).filter(name -> {
        if(!UserBattleReplacement.packageName(name)) {
          return false;
        }
        try {
          final var verified = ImportedBattlePackageIntegrity.verify(root.resolve(name));
          return !verified.isField() && character.equals(verified.character());
        } catch(final IOException e) {
          return true;
        }
      }).sorted().toList();
    }
  }

  static ImportedBattlePackageIntegrity.Verified activate(final Path state, final String name) throws IOException {
    return activate(state, name, "dart");
  }

  static ImportedBattlePackageIntegrity.Verified activate(final Path state, final String name, final String character) throws IOException {
    final Path root = UserBattleReplacement.root(state);
    final Path target = root.resolve(UserBattleReplacement.selectionName(character));
    return AssetPublication.locked(target, selection -> {
      requireSelectionPath(selection);
      final var verified = UserBattleReplacement.verify(root, name, character);
      final Path payload = verified.root().resolve("payload");
      try {
        final var rig = new StudioRig(payload, verified.character());
        if(javax.imageio.ImageIO.read(StudioRig.textureFile(rig.rigDir).toFile()) == null) {
          throw new IOException("The package texture could not be decoded.");
        }
        requireRendererJoints(rig, BattleCharacters.byId(character));
      } catch(final RuntimeException e) {
        throw new IOException("The package body could not be decoded.", e);
      }
      final String record = verified.packageId() + "\n" + verified.manifestSha256() + "\n";
      AuthoringFile.replaceAtomically(selection, record.getBytes(StandardCharsets.US_ASCII));
      return verified;
    });
  }

  /** The game's bow renderer pulls the string with these joints; a rig without them would silently fall back to the built-in model. */
  private static void requireRendererJoints(final StudioRig rig, final BattleCharacters.Entry character) throws IOException {
    if(character.isBow()) {
      for(final String joint : BOW_JOINTS) {
        if(!java.util.Arrays.asList(rig.names).contains(joint)) {
          throw new IOException(character.displayName() + " shoots a bow, and this model's skeleton has no joint named " + joint + ".");
        }
      }
    }
  }

  static void disable(final Path state) throws IOException {
    disable(state, "dart");
  }

  static void disable(final Path state, final String character) throws IOException {
    final Path target = UserBattleReplacement.root(state).resolve(UserBattleReplacement.selectionName(character));
    if(AssetPublication.exists(target)) {
      AssetPublication.locked(target, selection -> {
        requireSelectionPath(selection);
        Files.deleteIfExists(selection);
        return null;
      });
    }
  }

  private static void requireSelectionPath(final Path selection) throws IOException {
    UserBattleReplacement.requirePlain(selection.getParent(), true);
    if(AssetPublication.exists(selection)) {
      UserBattleReplacement.requirePlain(selection, false);
    }
  }
}
