package legend.game.posestudio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Phase 12B.1: the accepted preparation's skin-weight repair ({@code tools/fieldintake/repair_weights.py}), as a Java port that works on a derivative of the weights and leaves the model untouched.
 *
 * <p>Method (unchanged): find the edges that tear in any key of the original animations (see {@link StudioTearMeter}); take their vertices dilated by a number of mesh rings; Laplacian-smooth the
 * per-joint weight vectors over the mesh edges inside that region; keep the four largest joints per vertex and renormalise; try five fixed parameter sets and keep the one with the fewest tears per key
 * (then the shortest worst tear). Everything outside the region is byte-identical. Unlike the accepted script the result is only used when it improves the tear count, every changed vertex is recorded with
 * its old and new skin, and the caller decides whether it is applied at all (the importer applies it by default because the model shreds without it, lets the user keep the skin as exported, and says so).
 */
public final class StudioWeightRepair {
  public record Params(int rings, double alpha, int iterations) { }

  /** The accepted script's five candidate parameter sets. */
  public static final Params[] CANDIDATES = {new Params(1, .5, 10), new Params(2, .5, 20), new Params(2, .7, 40), new Params(3, .6, 40), new Params(3, .8, 80)};

  public record Outcome(boolean applied, StudioCharacterCalibration.Tearing before, StudioCharacterCalibration.Tearing after, Params params, int[] joints, float[] weights,
                        List<StudioCharacterCalibration.WeightEdit> edits) { }

  private StudioWeightRepair() { }

  /** Runs the repair on {@code joints}/{@code weights} (not modified) and returns the best candidate, applied only when it lowers the worst-key tear count. */
  public static Outcome run(final StudioTearMeter meter, final int jointCount, final int[] joints, final float[] weights) {
    final StudioTearMeter.Measurement before = meter.measure(joints, weights);
    final int n = meter.m.vertexCount;
    if(before.tearing().tornEdges() == 0) {
      return new Outcome(false, before.tearing(), before.tearing(), null, joints, weights, List.of());
    }
    // adjacency (CSR)
    final int[] deg = new int[n];
    for(int i = 0; i < meter.ea.length; i++) {
      deg[meter.ea[i]]++;
      deg[meter.eb[i]]++;
    }
    final int[] start = new int[n + 1];
    for(int v = 0; v < n; v++) {
      start[v + 1] = start[v] + deg[v];
    }
    final int[] fill = new int[n];
    final int[] nb = new int[start[n]];
    for(int i = 0; i < meter.ea.length; i++) {
      nb[start[meter.ea[i]] + fill[meter.ea[i]]++] = meter.eb[i];
      nb[start[meter.eb[i]] + fill[meter.eb[i]]++] = meter.ea[i];
    }
    final boolean[] region = new boolean[n];
    for(int i = 0; i < meter.ea.length; i++) {
      if(before.torn()[i]) {
        region[meter.ea[i]] = true;
        region[meter.eb[i]] = true;
      }
    }
    // dense weights
    final double[] w0 = new double[n * jointCount];
    for(int v = 0; v < n; v++) {
      for(int k = 0; k < 4; k++) {
        w0[v * jointCount + joints[v * 4 + k]] += weights[v * 4 + k];
      }
    }
    Outcome best = null;
    for(final Params p : CANDIDATES) {
      // grow the region by rings
      boolean[] mask = region.clone();
      for(int r = 0; r < p.rings(); r++) {
        final boolean[] grow = mask.clone();
        for(int v = 0; v < n; v++) {
          if(mask[v]) {
            for(int e = start[v]; e < start[v + 1]; e++) {
              grow[nb[e]] = true;
            }
          }
        }
        mask = grow;
      }
      int count = 0;
      for(final boolean b : mask) {
        if(b) {
          count++;
        }
      }
      final int[] idx = new int[count];
      int c = 0;
      for(int v = 0; v < n; v++) {
        if(mask[v]) {
          idx[c++] = v;
        }
      }
      // smoothing: simultaneous update of the vertices in the region, neighbours outside keep their weights
      final double[] out = w0.clone();
      final double[] next = new double[count * jointCount];
      for(int it = 0; it < p.iterations(); it++) {
        for(int i = 0; i < count; i++) {
          final int v = idx[i];
          final int d = Math.max(1, deg[v]);
          for(int j = 0; j < jointCount; j++) {
            double acc = 0;
            for(int e = start[v]; e < start[v + 1]; e++) {
              acc += out[nb[e] * jointCount + j];
            }
            next[i * jointCount + j] = (1 - p.alpha()) * out[v * jointCount + j] + p.alpha() * (acc / d);
          }
        }
        for(int i = 0; i < count; i++) {
          System.arraycopy(next, i * jointCount, out, idx[i] * jointCount, jointCount);
        }
      }
      // top four joints per vertex, renormalised
      final int[] nj = joints.clone();
      final float[] nw = weights.clone();
      final Integer[] order = new Integer[jointCount];
      for(int i = 0; i < count; i++) {
        final int v = idx[i];
        for(int j = 0; j < jointCount; j++) {
          order[j] = j;
        }
        final int base = v * jointCount;
        Arrays.sort(order, (a, b) -> Double.compare(out[base + b], out[base + a]));
        double sum = 0;
        for(int k = 0; k < 4; k++) {
          sum += out[base + order[k]];
        }
        final double norm = Math.max(sum, 1e-12);
        for(int k = 0; k < 4; k++) {
          nj[v * 4 + k] = order[k];
          nw[v * 4 + k] = (float)(out[base + order[k]] / norm);
        }
      }
      final StudioTearMeter.Measurement after = meter.measure(nj, nw);
      final boolean better = best == null || after.tearing().worstKeyEdges() < best.after().worstKeyEdges()
        || (after.tearing().worstKeyEdges() == best.after().worstKeyEdges() && after.tearing().longest() < best.after().longest());
      if(better) {
        final List<StudioCharacterCalibration.WeightEdit> edits = new ArrayList<>();
        for(int i = 0; i < count; i++) {
          final int v = idx[i];
          boolean diff = false;
          for(int k = 0; k < 4; k++) {
            if(nj[v * 4 + k] != joints[v * 4 + k] || nw[v * 4 + k] != weights[v * 4 + k]) {
              diff = true;
            }
          }
          if(diff) {
            edits.add(new StudioCharacterCalibration.WeightEdit(v, -1, Arrays.copyOfRange(joints, v * 4, v * 4 + 4), Arrays.copyOfRange(weights, v * 4, v * 4 + 4), Arrays.copyOfRange(nj, v * 4, v * 4 + 4),
              Arrays.copyOfRange(nw, v * 4, v * 4 + 4)));
          }
        }
        best = new Outcome(true, before.tearing(), after.tearing(), p, nj, nw, edits);
      }
    }
    if(best == null || best.after().worstKeyEdges() >= before.tearing().worstKeyEdges()) {
      return new Outcome(false, before.tearing(), best == null ? before.tearing() : best.after(), best == null ? null : best.params(), joints, weights, List.of());
    }
    return best;
  }
}
