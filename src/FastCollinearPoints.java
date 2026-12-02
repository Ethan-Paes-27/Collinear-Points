import java.util.ArrayList;
import java.util.Arrays;

/******************************************************************************
 *  FastCollinearPoints.java                          *** STUDENT FILE ***
 *
 *  Finds every maximal line segment that connects 4 or more points, using
 *  a sorting-based algorithm that is much faster than brute force.
 *
 *  THE IDEA
 *  Given a point p, decide whether p is part of a set of 4 or more
 *  collinear points:
 *    1. Think of p as the origin.
 *    2. For each other point q, find the slope it makes with p.
 *    3. Sort the other points by the slope they make with p.
 *    4. Check whether any 3 or more ADJACENT points in the sorted order
 *       have equal slopes with p. If so, those points together with p
 *       are collinear.
 *  Repeat for every point p.
 *
 *  REQUIREMENTS
 *  - Include each MAXIMAL line segment exactly once. If 5 points are on a
 *    segment in the order p -> q -> r -> s -> t, include either p -> t or
 *    t -> p (but not both), and do not include sub-segments such as p -> s
 *    or q -> t.
 *  - Unlike BruteCollinearPoints, the input MAY contain 5 or more
 *    collinear points.
 *  - Throw an IllegalArgumentException if the argument to the constructor
 *    is null, if any point in the array is null, or if the argument
 *    contains a repeated point.
 *  - Do NOT mutate the array passed to the constructor. Make a copy.
 *  - segments() must not let the caller change your data (return a copy).
 *
 *  PERFORMANCE
 *  - Time proportional to n^2 log n in the worst case.
 *  - Space proportional to n plus the number of segments returned.
 *
 *  HINT: Arrays.sort() is STABLE for arrays of objects. If you sort the
 *  points by natural order (compareTo) first, and then by slope, the points
 *  with equal slopes stay in natural order. That makes it easy to find a
 *  segment's endpoints and to avoid adding the same segment more than once.
 *
 *  You may only use these methods on Point: compareTo(), slopeTo(),
 *  slopeOrder(), and toString(). You may use java.util.Arrays and
 *  java.util.ArrayList.
 ******************************************************************************/
public class FastCollinearPoints {

    Point[] p;
    int size;
    LineSegment[] ls;

    /**
     * Finds all maximal line segments containing 4 or more points.
     *
     * @param  points the array of points
     * @throws IllegalArgumentException if points is null, contains null,
     *         or contains a repeated point
     */
    public FastCollinearPoints(Point[] points) {
        if (points == null) {
            throw new IllegalArgumentException();
        }

        size = points.length;
        p = new Point[size];

        for (int i = 0; i < size; i++) {
            if (points[i] != null) {
                p[i] = points[i];
            }
            else {
                throw new IllegalArgumentException();
            }

            for (int j = i-1; j >= 0; j--) {
                if (p[j].compareTo(p[i]) == 0) {
                    throw new IllegalArgumentException();
                }
            }
        }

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
        Point[] dupe = Arrays.copyOf(p, p.length);
        ArrayList<LineSegment> ls = new ArrayList<>();

        for (int i = 0 ; i < size; i++) {
            Point main = p[i];

            Arrays.sort(dupe, main.slopeOrder());

            for (int j = 0; j < size; j++) {
                double curr = main.slopeTo(dupe[j]);

                int k = j+1;

                while (k < size && Double.compare(curr, main.slopeTo(dupe[k])) == 0) {
                    k++;
                }

                int count = k - j;

                if (count >= 3) {
                    Point[] collinear = new Point[count];

                    if (k - j >= 0) System.arraycopy(dupe, j, collinear, 0, count);

                    Arrays.sort(collinear);

                    if (main.compareTo(collinear[0]) < 0) {
                        ls.add(new LineSegment(main, collinear[collinear.length - 1]));
                    }
                }

                j = k-1;
            }
        }

        LineSegment[] ls2 = new LineSegment[ls.size()];

        for (int i = 0; i < ls.size(); i++) {
            ls2[i] = ls.get(i);
        }

        return ls2;
    }
}
