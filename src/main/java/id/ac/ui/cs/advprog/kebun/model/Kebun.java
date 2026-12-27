package id.ac.ui.cs.advprog.kebun.model;

import org.locationtech.jts.algorithm.ConvexHull;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;

import java.util.List;
import java.util.Objects;

public record Kebun(String name, String code, double luas, List<Point> coordinates) {

    private static final GeometryFactory GEOMETRY = new GeometryFactory();

    public Kebun {
        require(name != null && !name.isBlank(), "Kebun name is required");
        require(code != null && !code.isBlank(), "Kebun code is required");
        require(luas > 0, "Kebun luas must be greater than 0");
        require(coordinates != null, "Kebun coordinates are required");
        require(coordinates.size() == 4, "Kebun must have exactly 4 coordinate points");
        require(coordinates.stream().allMatch(Objects::nonNull), "Kebun coordinate points are required");
        // A ring repeats its first point, so 4 real corners means 5 points.
        // Duplicate or collinear points disappear from the hull.
        require(toArea(coordinates).getNumPoints() == 5, "Kebun coordinates must form a valid 4-sided polygon");
    }

    /** Neighbouring kebun may share a border, only a shared area counts as an overlap. */
    public boolean overlaps(Kebun other) {
        Geometry area = toArea(coordinates);
        Geometry otherArea = toArea(other.coordinates);
        return area.intersects(otherArea) && !area.touches(otherArea);
    }

    // Using the convex hull means the corners can be sent in any order.
    private static Geometry toArea(List<Point> points) {
        Coordinate[] corners = points.stream()
                .map(p -> new Coordinate(p.x(), p.y()))
                .toArray(Coordinate[]::new);
        return new ConvexHull(corners, GEOMETRY).getConvexHull();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    public record Point(double x, double y) {
        public Point {
            require(Double.isFinite(x) && Double.isFinite(y), "Kebun point coordinates must be finite numbers");
        }
    }
}
