import java.util.ArrayList;
import java.util.Arrays;

/******************************************************************************
 *  BruteCollinearPoints.java                         *** STUDENT FILE ***
 *
 *  Finds every line segment that connects exactly 4 points, by examining
 *  every combination of 4 points (brute force).
 *
 *  REQUIREMENTS
 *  - For each group of 4 collinear points p, q, r, s, check whether the
 *    slopes p->q, p->r, and p->s are all equal.
 *  - Include each line segment containing 4 points exactly once.
 *    If 4 points appear on a segment in the order p -> q -> r -> s, include
 *    either p -> s or s -> p (but not both), and do not include sub-segments
 *    such as p -> r or q -> r.
 *  - You may assume the input has NO 5 or more collinear points.
 *  - Throw an IllegalArgumentException if the argument to the constructor
 *    is null, if any point in the array is null, or if the argument
 *    contains a repeated point.
 *  - Do NOT mutate the array passed to the constructor. Make a copy.
 *  - segments() must not let the caller change your data: if the caller
 *    modifies the returned array, the next call to segments() must still
 *    return the correct segments.
 *
 *  PERFORMANCE
 *  - Time proportional to n^4 in the worst case.
 *  - Space proportional to n plus the number of segments returned.
 *
 *  You may only use these methods on Point: compareTo(), slopeTo(),
 *  slopeOrder(), and toString(). You may use java.util.Arrays and
 *  java.util.ArrayList.
 ******************************************************************************/
public class BruteCollinearPoints {

    private Point[] points;
    int size;
    LineSegment[] ls;

    /**
     * Finds all line segments containing 4 points.
     *
     * @param  points the array of points
     * @throws IllegalArgumentException if points is null, contains null,
     *         or contains a repeated point
     */
    public BruteCollinearPoints(Point[] points) {
        if (points == null) {
            throw new IllegalArgumentException();
        }

        size = points.length;
        this.points = new Point[size];


        for (int i = 0; i < size; i++) {
            if (points[i] != null) {
                this.points[i] = points[i];
            }
            else {
                throw new IllegalArgumentException();
            }

            for (int j = i-1; j >= 0; j--) {
                if (this.points[j].compareTo(this.points[i]) == 0) {
                    throw new IllegalArgumentException();
                }
            }
        }

        Arrays.sort(this.points);

        ls = solveSegments();
    }

    /**
     * Returns the number of line segments.
     */
    public int numberOfSegments() {
        return ls.length;
    }

    /**
     * Returns the line segments, each one exactly once.
     */
    public LineSegment[] segments() {
        return Arrays.copyOf(ls, ls.length);
    }

    private LineSegment[] solveSegments() {
        ArrayList<LineSegment> ls = new ArrayList<>();

        for (int i = 0; i < size; i++) {
            for (int j = i + 1; j < size; j++) {
                double slope1 = points[i].slopeTo(points[j]);

                for (int k = j + 1; k < size; k++) {
                    if (points[j].slopeTo(points[k]) != slope1) {
                        continue;
                    }

                    for (int l = k + 1; l < size; l++) {
                        if (points[k].slopeTo(points[l]) == slope1) {
                            ls.add(new LineSegment(points[i], points[l]));
                        }
                    }
                }
            }
        }

        LineSegment[] ls2 = new LineSegment[ls.size()];

        for (int i = 0; i < ls.size(); i++) {
            ls2[i] = ls.get(i);
        }

        return ls2;
    }
}
