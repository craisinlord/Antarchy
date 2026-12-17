package com.craisinlord.antarchy.content.client.renderer;

import java.util.ArrayList;
import java.util.List;

public final class BroodWombFillClipper {
    public record Vertex(float x, float y, float z, float u, float v, float height) {
        private Vertex interpolate(Vertex other, float amount) {
            return new Vertex(x + (other.x - x) * amount, y + (other.y - y) * amount,
                    z + (other.z - z) * amount, u + (other.u - u) * amount,
                    v + (other.v - v) * amount, height + (other.height - height) * amount);
        }
    }

    private BroodWombFillClipper() {}

    public static List<Vertex> below(List<Vertex> polygon, float fillHeight) {
        int insideCount = 0;
        for (Vertex vertex : polygon) {
            if (vertex.height <= fillHeight) {
                insideCount++;
            }
        }
        if (insideCount == 0) {
            return List.of();
        }
        if (insideCount == polygon.size()) {
            return polygon;
        }
        List<Vertex> result = new ArrayList<>(6);
        Vertex previous = polygon.get(polygon.size() - 1);
        boolean previousInside = previous.height <= fillHeight;
        for (Vertex current : polygon) {
            boolean inside = current.height <= fillHeight;
            if (inside != previousInside) {
                float amount = (fillHeight - previous.height) / (current.height - previous.height);
                if (amount > 0 && amount < 1) {
                    result.add(previous.interpolate(current, amount));
                }
            }
            if (inside) {
                result.add(current);
            }
            previous = current;
            previousInside = inside;
        }
        return result;
    }
}
