package legend.game.posestudio;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import legend.game.combat.hd.BattleCalibrationFingerprint;
import legend.game.types.Keyframe0c;
import legend.game.unpacker.FileData;
import org.joml.Matrix3f;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Phase 12B.1: the ORIGINAL game's native battle animations played on a calibrated imported character, with nothing authored by hand. A native clip is read from the game files, every key is
 * pushed through the calibration of the rig (native part rotation times the joint's rotation basis, then the rig's own bone frames) and written as an ordinary {@code hd-pose-studio-clip} with the
 * same layout the engine exporter ({@code ExportBattleAnimation}, V3 path) writes, so the existing timeline, playback and editing tools work on it unchanged. Timing is the native timing (15 fps,
 * two frames per key); bone lengths are the imported model's own. Animations that are embedded in the imported GLB are never read.
 *
 * <p>Clips are generated on demand into the calibrated folder; the game files are only read.
 */
public final class StudioNativeClips {
  public static final String ADDITIONS_RESOURCE = "/hdposestudio/native-battle-additions-v1.json";
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

  /** One clip the user can pick. */
  public record ClipSpec(String label, String type, Path file, String additionId, int slot, String drgnDir) { }

  private StudioNativeClips() { }

  // ---- catalogue ----------------------------------------------------------------------------------------------------------------------------------------------------

  /** The standard battle clips of the character's own model folder (idle first) and the retail Addition clips whose files match the character model. */
  public static List<ClipSpec> available(final StudioNativeProfiles.Profile profile, final Path files) {
    final List<ClipSpec> out = new ArrayList<>();
    final Path dir = StudioNativeReference.nativeDir(files, profile);
    final List<String> standard = List.of("0", "1", "5", "10", "11", "14", "29");
    for(final String c : standard) {
      final Path f = dir.resolve(c);
      if(matches(f, profile.nativeParts())) {
        out.add(new ClipSpec(c.equals("0") ? "Idle (combat clip 0)" : "Standard battle clip " + c, c.equals("0") ? "idle" : "standard", f, "", Integer.parseInt(c), ""));
      }
    }
    try(InputStream in = StudioNativeClips.class.getResourceAsStream(ADDITIONS_RESOURCE)) {
      if(in != null) {
        final JsonObject root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        for(final JsonElement ce : root.getAsJsonArray("characters")) {
          final JsonObject co = ce.getAsJsonObject();
          if(!co.get("id").getAsString().equals(profile.id())) {
            continue;
          }
          for(final JsonElement ae : co.getAsJsonArray("additions")) {
            final JsonObject a = ae.getAsJsonObject();
            final int id = a.get("id").getAsInt();
            final List<Integer> slots = new ArrayList<>();
            if(a.has("slots") && a.get("slots").isJsonArray()) {
              for(final JsonElement se : a.getAsJsonArray("slots")) {
                slots.add(se.getAsInt());
              }
            } else {
              for(int s = 16; s <= 25; s++) {
                slots.add(s);
              }
            }
            for(final int slot : slots) {
              final Path f = files.resolve("SECT").resolve("DRGN0.BIN").resolve(String.valueOf(id)).resolve(String.valueOf(slot));
              if(matches(f, profile.nativeParts())) {
                out.add(new ClipSpec(a.get("name").getAsString() + " (Addition clip " + slot + ")", "addition_hit", f, a.get("name").getAsString().toLowerCase().replace(' ', '-'), slot, "DRGN0.BIN/" + id));
              }
            }
          }
        }
      }
    } catch(final IOException e) {
      // no Addition catalogue: the standard clips remain
    }
    return out;
  }

  private static boolean matches(final Path f, final int parts) {
    try {
      if(!Files.isRegularFile(f)) {
        return false;
      }
      return StudioNativeReference.readClip(f, parts).partCount == parts;
    } catch(final IOException | RuntimeException e) {
      return false;
    }
  }

  // ---- conversion ---------------------------------------------------------------------------------------------------------------------------------------------------

  /** Calibration data read back from a rig folder's {@code bind.json}. */
  public record Calibration(int hipsPart, double[] hipsReference, double scale, int[] drivers, double[][] bases, int[] parents) {
    public static Calibration load(final Path rigDir) throws IOException {
      final JsonObject b = JsonParser.parseString(Files.readString(rigDir.resolve("bind.json"), StandardCharsets.UTF_8)).getAsJsonObject();
      final int n = b.getAsJsonArray("joint_names").size();
      final int[] drivers = new int[n];
      final int[] parents = new int[n];
      final double[][] bases = new double[n][9];
      for(int j = 0; j < n; j++) {
        drivers[j] = b.getAsJsonArray("native_drivers").get(j).getAsInt();
        parents[j] = b.getAsJsonArray("parents").get(j).getAsInt();
        final JsonArray rows = b.getAsJsonArray("rotation_bases").get(j).getAsJsonArray();
        for(int r = 0; r < 3; r++) {
          for(int c = 0; c < 3; c++) {
            bases[j][r * 3 + c] = rows.get(r).getAsJsonArray().get(c).getAsDouble();
          }
        }
      }
      final JsonArray hr = b.getAsJsonArray("native_hips_reference");
      return new Calibration(b.get("hips_part").getAsInt(), new double[] {hr.get(0).getAsDouble(), hr.get(1).getAsDouble(), hr.get(2).getAsDouble()}, b.get("scale").getAsDouble(), drivers, bases, parents);
    }
  }

  private static double[] frameOf(final StudioRig rig, final int j) {
    final Matrix3f f = rig.frame(j);
    final double[] o = new double[9];
    for(int r = 0; r < 3; r++) {
      for(int c = 0; c < 3; c++) {
        o[r * 3 + c] = f.get(c, r);
      }
    }
    return o;
  }

  /** Euler angles (degrees) of Q = Rx * Ry * Rz, as the exporter computes them. */
  static double[] euler(final double[] q) {
    final double r02 = q[2], r12 = q[5], r22 = q[8], r01 = q[1], r00 = q[0];
    final double y = Math.asin(Math.max(-1, Math.min(1, r02)));
    final double x;
    final double z;
    if(Math.abs(r02) < 0.999999) {
      x = Math.atan2(-r12, r22);
      z = Math.atan2(-r01, r00);
    } else {
      x = Math.atan2(q[7], q[4]);
      z = 0;
    }
    return new double[] {Math.toDegrees(x), Math.toDegrees(y), Math.toDegrees(z)};
  }

  private static float round2(final double v) {
    return Math.round((float)v * 100f) / 100f;
  }

  private static float round4(final double v) {
    return Math.round((float)v * 10000f) / 10000f;
  }

  /** The Studio clip JSON of one native clip played through the calibration of {@code rigDir} (a rig folder produced by the calibration). */
  public static JsonObject toStudioClip(final Path rigDir, final StudioRig rig, final StudioNativeReference.NativeClip clip, final ClipSpec spec, final String character, final String nativeModelSha,
                                        final Path nativeModelFile) throws IOException {
    final Calibration cal = Calibration.load(rigDir);
    final int n = rig.jointCount;
    if(cal.drivers().length != n) {
      throw new IOException("The calibration and the rig have different joint counts.");
    }
    final int[] order = rig.order();
    final double[][] frames = new double[n][];
    for(int j = 0; j < n; j++) {
      frames[j] = frameOf(rig, j);
    }
    final JsonArray keyframes = new JsonArray();
    final float fps = 15.0f;
    for(int k = 0; k < clip.keyCount(); k++) {
      final short[][] key = clip.poses[k];
      final double[][] nativeRot = new double[key.length][];
      for(int p = 0; p < key.length; p++) {
        nativeRot[p] = StudioNativeReference.rotation(key[p][0], key[p][1], key[p][2]);
      }
      final double[][] mapping = new double[n][];
      for(int j = 0; j < n; j++) {
        mapping[j] = Mat3.mul(nativeRot[cal.drivers()[j]], cal.bases()[j]);
      }
      final JsonObject joints = new JsonObject();
      for(final int j : order) {
        final int p = cal.parents()[j];
        final double[] local = p < 0 ? Mat3.mul(Mat3.diag(1, -1, -1), mapping[j]) : Mat3.mul(Mat3.transpose(mapping[p]), mapping[j]);
        final double[] q = Mat3.mul(Mat3.mul(Mat3.transpose(frames[j]), local), frames[j]);
        final double[] e = euler(q);
        // the exporter compares the float angles with zero before rounding
        if((float)e[0] != 0 || (float)e[1] != 0 || (float)e[2] != 0) {
          final JsonArray a = new JsonArray();
          a.add(round2(e[0]));
          a.add(round2(e[1]));
          a.add(round2(e[2]));
          joints.add(rig.names[j], a);
        }
      }
      final JsonArray root = new JsonArray();
      final short[] hips = key[cal.hipsPart()];
      final double inv = 1.0 / cal.scale();
      root.add(round4((hips[3] - cal.hipsReference()[0]) * inv));
      root.add(round4(-(hips[4] - cal.hipsReference()[1]) * inv));
      root.add(round4(-(hips[5] - cal.hipsReference()[2]) * inv));
      final JsonObject pose = new JsonObject();
      pose.add("joints", joints);
      pose.add("root_offset_m", root);
      pose.addProperty("ground", false);
      final JsonObject kf = new JsonObject();
      kf.addProperty("index", k);
      kf.addProperty("time_s", round4(k / fps));
      kf.add("pose", pose);
      keyframes.add(kf);
    }
    final JsonObject o = new JsonObject();
    o.addProperty("version", 1);
    o.addProperty("format", "hd-pose-studio-clip");
    o.addProperty("domain", "battle");
    o.addProperty("character", character);
    o.addProperty("source_sha256", rig.sourceSha);
    if(!rig.rigFingerprint.isEmpty()) {
      o.addProperty("rig_fingerprint", rig.rigFingerprint);
    }
    if(!rig.calibrationFingerprint.isEmpty()) {
      o.addProperty(BattleCalibrationFingerprint.KEY, rig.calibrationFingerprint);
    }
    o.addProperty("clip_sha256", clip.sha256);
    o.addProperty("keyframe_fingerprint", fingerprint(clip));
    o.addProperty("native_model_sha256", nativeModelSha);
    o.addProperty("rig_dir", rigDir.toAbsolutePath().normalize().toString());
    if(spec != null) {
      if(!spec.type().isBlank()) {
        o.addProperty("battle_clip_type", spec.type());
      }
      if(!spec.additionId().isBlank()) {
        o.addProperty("addition_id", spec.additionId());
      }
      if(!spec.drgnDir().isBlank()) {
        o.addProperty("drgn_dir", spec.drgnDir());
      }
      if(spec.slot() >= 0) {
        o.addProperty("battle_slot", spec.slot());
      }
    }
    o.addProperty("native_anim_file", spec != null ? spec.file().toString() : clip.name);
    if(nativeModelFile != null) {
      o.addProperty("native_model_file", nativeModelFile.toString());
    }
    o.addProperty("bpe_compressed", clip.bpe);
    o.addProperty("total_frames", clip.totalFrames);
    o.addProperty("keyframe_count", clip.keyCount());
    o.addProperty("fps", fps);
    o.addProperty("imported_character", true);
    o.add("keyframes", keyframes);
    return o;
  }

  /** Same value the engine computes for the decoded keyframes ({@code BattleAnimationCorrection.fingerprint}), so a correction and the clip it was made on stay tied together. */
  public static String fingerprint(final StudioNativeReference.NativeClip clip) {
    try {
      final MessageDigest h = MessageDigest.getInstance("SHA-256");
      final ByteBuffer head = ByteBuffer.allocate(8);
      head.putInt(clip.keyCount()).putInt(clip.keyCount() == 0 ? 0 : clip.partCount);
      h.update(head.array());
      final ByteBuffer b = ByteBuffer.allocate(24);
      final ByteBuffer raw = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN);
      for(final short[][] key : clip.poses) {
        for(final short[] part : key) {
          raw.clear();
          for(final short v : part) {
            raw.putShort(v);
          }
          final Keyframe0c kf = new Keyframe0c(new FileData(raw.array()));
          b.clear();
          b.putFloat(kf.rotate_00.x).putFloat(kf.rotate_00.y).putFloat(kf.rotate_00.z).putFloat(kf.translate_06.x).putFloat(kf.translate_06.y).putFloat(kf.translate_06.z);
          h.update(b.array());
        }
      }
      return HexFormat.of().formatHex(h.digest());
    } catch(final java.security.NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Writes the clip into {@code clipsDir} (created if needed) and returns the file. */
  public static Path generate(final Path rigDir, final StudioRig rig, final ClipSpec spec, final StudioNativeProfiles.Profile profile, final Path files, final Path clipsDir, final String character) throws IOException {
    final StudioNativeReference.NativeClip clip = StudioNativeReference.readClip(spec.file(), profile.nativeParts());
    final Path modelFile = StudioNativeReference.nativeDir(files, profile).resolve("32");
    final JsonObject json = toStudioClip(rigDir, rig, clip, spec, character, profile.nativeSha256(), modelFile);
    Files.createDirectories(clipsDir);
    final String name = (spec.additionId().isBlank() ? spec.type() + "-" + spec.slot() : spec.additionId() + "-" + spec.slot()).replaceAll("[^a-z0-9-]", "-");
    final Path out = clipsDir.resolve(name + ".anim.json");
    Files.writeString(out, GSON.toJson(json), StandardCharsets.UTF_8);
    return out;
  }
}
