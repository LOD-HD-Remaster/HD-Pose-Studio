package legend.game.posestudio;

import legend.game.combat.hd.BattleCalibrationFingerprint;

/**
 * Phase 9.1 refinement: what the game can actually replay for the loaded character and animation (the facts of the Phase 8.1 replay, not just "a weapon is loaded"). Used only to decide which tools the
 * simpler views offer and to refuse authoring a channel the game would reject. Advanced keeps every existing control.
 *
 * <ul>
 *   <li>Field animations and static poses: everything is supported (grounding included).</li>
 *   <li>Battle, version-3 body with a rigid weapon (or no weapon): joints, weapon and whole-character position are replayed; grounding never is.</li>
 *   <li>Battle, version-3 body holding a bow (two-part prop): joint corrections only.</li>
 *   <li>Battle, version-2 body (Dart's older rig): nothing is replayed yet.</li>
 * </ul>
 */
public record ReplaySupport(boolean joints, boolean weapon, boolean root, boolean grounding, String note) {
  /** Eligibility for correction output is independent of which editing tools the Studio offers. */
  static String correctionProblem(final StudioRig rig, final StudioClip clip, final StudioWeapon weapon) {
    if(rig.imported) {
      return "This imported character is for Studio only. You can still edit and save it as a Studio project.";
    }
    if(weapon != null && weapon.imported) {
      return StudioProjectIO.IMPORTED_WEAPON_NO_EXPORT;
    }
    if(clip == null) {
      return "Load an animation first.";
    }
    final String identity = correctionIdentityProblem(rig, clip);
    if(identity != null) {
      return identity + " You can still edit and save this animation as a Studio project.";
    }
    return null;
  }

  static String correctionIdentityProblem(final StudioRig rig, final StudioClip clip) {
    // Battle binds record the native part fingerprint used by the game, even when the rig folder has moved.
    final String rigDomain = rig.nativeModelFingerprint.isEmpty() ? "field" : "battle";
    if(!rigDomain.equals(clip.domain)) {
      return "The animation domain does not match the loaded rig.";
    }
    if(!rig.character.equals(clip.character) || !rig.sourceSha.equals(clip.sourceSha)) {
      return "The animation does not identify the loaded character and source model.";
    }
    final String nativeProblem = nativeModelProblem(clip.nativeModelSha, rig.nativeModelSha);
    if(nativeProblem != null) {
      return nativeProblem;
    }
    if(clip.isBattle() && !BattleCalibrationFingerprint.valid(clip.keyframeFingerprint)) {
      return "The battle animation has no valid decoded keyframe fingerprint. Open a current export of the original animation for game replay.";
    }
    if(clip.totalFrames <= 0) {
      return "The animation has an invalid frame count.";
    }
    if(!clip.isBattle()) {
      if(clip.fieldActorSlot() >= 0 && (clip.cut < 0 || clip.scene < 0 || clip.slot < 0 || !BattleCalibrationFingerprint.valid(clip.clipSha))) {
        return "An actor-scoped field correction needs a cut, scene, animation slot and native animation hash.";
      }
      return null;
    }
    if(rig.bindVersion == 2) {
      if(!"dart".equalsIgnoreCase(rig.character)) {
        return "The game replays version-2 battle corrections for accepted Dart V2 only.";
      }
      if(!BattleCalibrationFingerprint.valid(rig.calibrationFingerprint)) {
        return "The loaded Dart V2 rig has no valid calibration fingerprint.";
      }
      final String recorded = clip.calibrationFingerprint();
      if(recorded != null) {
        if(!BattleCalibrationFingerprint.valid(recorded)) {
          return "This animation's calibration fingerprint is malformed.";
        }
        if(!recorded.equals(rig.calibrationFingerprint)) {
          return "This animation was authored for a different Dart V2 calibration.";
        }
      }
      return null;
    }
    if(rig.bindVersion != 3) {
      return "The game replays battle corrections on version-3 rigs and accepted Dart V2 only.";
    }
    final String recorded = clip.calibrationFingerprint();
    if(recorded == null) {
      return BattleCalibrationFingerprint.allowsLegacy(rig.character, rig.calibrationFingerprint, rig.imported) ? null
        : "This animation has no recorded calibration fingerprint. Open a fresh export for this body and re-author the correction there.";
    }
    if(!BattleCalibrationFingerprint.valid(recorded)) {
      return "This animation's calibration fingerprint is malformed.";
    }
    return recorded.equals(rig.calibrationFingerprint) ? null : "This animation was authored for a different calibrated body.";
  }

  static String nativeModelProblem(final String clipSha, final String rigSha) {
    if(!BattleCalibrationFingerprint.valid(clipSha)) {
      return "The animation has no valid native model hash.";
    }
    if(!BattleCalibrationFingerprint.valid(rigSha)) {
      return "The loaded rig has no valid native model hash.";
    }
    return clipSha.equals(rigSha) ? null : "The animation was exported for a different native model than the loaded rig.";
  }

  public static ReplaySupport of(final StudioRig rig, final StudioClip clip, final StudioWeapon weapon) {
    if(rig.imported) {
      return new ReplaySupport(false, false, false, false, "This is an imported, Studio-only character: the game cannot use it, so corrections cannot be exported or previewed in the game. You can still pose it, play the original animations on it and save the project.");
    }
    final boolean battle = clip != null ? clip.isBattle() : false;
    if(!battle) {
      return new ReplaySupport(true, true, true, true, "");
    }
    if(rig.bindVersion == 2) {
      if("dart".equalsIgnoreCase(rig.character)) {
        return new ReplaySupport(true, weapon != null && weapon.replaysAsRigidProp(), true, false, "");
      }
      return new ReplaySupport(false, false, false, false, "The game cannot replay corrections for this character's battle animations yet (its older body is not supported). You can still edit and preview.");
    }
    if(weapon != null && !weapon.replaysAsRigidProp()) {
      return new ReplaySupport(true, false, false, false, "This character holds a bow: the game replays joint corrections only, not the bow's position or whole-character moves.");
    }
    return new ReplaySupport(true, weapon != null, true, false, "");
  }

  public boolean isFull() {
    return this.joints && this.root && this.note.isEmpty();
  }

  /** Why a key made with this scope (and a selected weapon) would include something the game does not replay, or null when it is fine. */
  public String scopeProblem(final StudioCorrectionLayer.Scope scope, final BodyRegion region, final boolean weaponSelected) {
    if(!this.joints) {
      return "the game does not replay corrections for this character's battle animations yet";
    }
    final boolean needsWeapon = switch(scope) {
      case WEAPON_ONLY, BODY_AND_WEAPON -> true;
      case SELECTED_JOINTS -> weaponSelected;
      case SELECTED_REGION -> region == BodyRegion.WEAPON_POS || region == BodyRegion.WEAPON_ROT;
      default -> false;
    };
    final boolean needsRoot = switch(scope) {
      case ROOT_TRANSLATION_ONLY, FULL_BODY, BODY_AND_WEAPON -> true;
      case SELECTED_REGION -> region == BodyRegion.HIPS_ROOT;
      default -> false;
    };
    if(needsWeapon && !this.weapon) {
      return "the game does not replay weapon corrections for this character";
    }
    if(needsRoot && !this.root) {
      return "the game does not replay whole-character position corrections for this character";
    }
    return null;
  }
}
