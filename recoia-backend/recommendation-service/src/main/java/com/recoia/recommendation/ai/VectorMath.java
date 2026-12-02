package com.recoia.recommendation.ai;

import java.util.Map;

/** The small maths behind the recommendations. */
public final class VectorMath {

    private VectorMath() {}

    /**
     * Cosine similarity: 1 = same direction (very similar meaning),
     * 0 = no relation, negative = opposite.
     * cos(a, b) = (a . b) / (|a| * |b|)
     */
    public static double cosine(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length) return 0;
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0 || normB == 0) return 0;
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    /**
     * "Taste" vector of a student = weighted sum of the vectors of the books he interacted with.
     * Positive weight = liked (pulls towards similar books), negative weight = disliked.
     * Returns null when there is no activity.
     */
    public static float[] weightedSum(Map<Long, Double> weights, Map<Long, float[]> vectors) {
        float[] sum = null;
        for (Map.Entry<Long, Double> entry : weights.entrySet()) {
            float[] v = vectors.get(entry.getKey());
            if (v == null || entry.getValue() == 0) continue;
            if (sum == null) sum = new float[v.length];
            for (int i = 0; i < v.length; i++) {
                sum[i] += (float) (entry.getValue() * v[i]);
            }
        }
        return sum;
    }
}
