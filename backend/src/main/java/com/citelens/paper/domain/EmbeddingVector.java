/*
 * @citelens-id: CL-PPR-DOM-019
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 768차원 L2 정규화 임베딩 벡터 불변 값 객체 및 pgvector 리터럴 변환기
 * @citelens-reqs: FR-101, NFR-01
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-019.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

import java.util.Locale;

public record EmbeddingVector(float[] values) {
    public static final int EXPECTED_DIMENSIONS = 768;

    public EmbeddingVector {
        if (values == null || values.length != EXPECTED_DIMENSIONS) {
            throw new IllegalArgumentException(
                    "Embedding must have exactly " + EXPECTED_DIMENSIONS + " dimensions");
        }
        float[] copy = new float[values.length];
        double sumSquares = 0.0;
        for (int i = 0; i < values.length; i++) {
            float v = values[i];
            if (!Float.isFinite(v)) {
                throw new IllegalArgumentException("Embedding contains non-finite value at index " + i);
            }
            sumSquares += (double) v * (double) v;
        }
        double norm = Math.sqrt(sumSquares);
        if (norm == 0.0 || !Double.isFinite(norm)) {
            throw new IllegalArgumentException("Embedding vector L2 norm must be positive and finite");
        }
        for (int i = 0; i < values.length; i++) {
            copy[i] = (float) (values[i] / norm);
        }
        values = copy;
    }

    public static EmbeddingVector of(double[] raw) {
        if (raw == null || raw.length != EXPECTED_DIMENSIONS) {
            throw new IllegalArgumentException(
                    "Embedding must have exactly " + EXPECTED_DIMENSIONS + " dimensions");
        }
        float[] converted = new float[raw.length];
        for (int i = 0; i < raw.length; i++) {
            double v = raw[i];
            if (!Double.isFinite(v)) {
                throw new IllegalArgumentException("Embedding contains non-finite value at index " + i);
            }
            converted[i] = (float) v;
        }
        return new EmbeddingVector(converted);
    }

    @Override
    public float[] values() {
        return values.clone();
    }

    public int dimensions() {
        return values.length;
    }

    public String toPgVectorLiteral() {
        StringBuilder sb = new StringBuilder(values.length * 10 + 2);
        sb.append('[');
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(String.format(Locale.ROOT, "%.6f", values[i]));
        }
        sb.append(']');
        return sb.toString();
    }
}
