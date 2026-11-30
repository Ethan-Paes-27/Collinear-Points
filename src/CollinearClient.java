import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;
import edu.princeton.cs.algs4.StdDraw;

/******************************************************************************
 *  CollinearClient.java                     *** PROVIDED - DO NOT MODIFY ***
 *
 *  Reads points from a file, prints the segments your code finds, and
 *  draws the points and segments with StdDraw (the assignment's sample client).
 *
 *  Run:   choose the "CollinearClient (input8)" run configuration in
 *         IntelliJ and press Run.
 *
 *  To try another file or Brute, edit the run configuration
 *  (Run > Edit Configurations...) and change Program arguments, e.g.
 *         data/grid4x4.txt
 *         data/input8.txt brute
 *
 *  Input format: the number of points n, followed by n pairs of
 *  integers x y, each between 0 and 32,767.
 ******************************************************************************/
public class CollinearClient {

    public static void main(String[] args) throws FileNotFoundException {
        String file = args.length > 0 ? args[0] : "data/input8.txt";
        Point[] points;
        try (Scanner in = new Scanner(new File(file))) {
            int n = in.nextInt();
            points = new Point[n];
            for (int i = 0; i < n; i++) {
                points[i] = new Point(in.nextInt(), in.nextInt());
            }
        }

        // draw the points
        StdDraw.enableDoubleBuffering();
        StdDraw.setXscale(0, 32768);
        StdDraw.setYscale(0, 32768);
        StdDraw.setPenRadius(0.01);
        for (Point p : points) {
            p.draw();
        }
        StdDraw.setPenRadius(0.002);
        StdDraw.show();

        boolean brute = args.length > 1 && args[1].equalsIgnoreCase("brute");
        LineSegment[] segments;
        long start = System.nanoTime();
        if (brute) {
            segments = new BruteCollinearPoints(points).segments();
        } else {
            segments = new FastCollinearPoints(points).segments();
        }
        long ms = (System.nanoTime() - start) / 1_000_000;

        for (LineSegment segment : segments) {
            System.out.println(segment);
            segment.draw();
        }
        StdDraw.show();
        System.out.println("-- " + segments.length + " segment(s) found by "
            + (brute ? "BruteCollinearPoints" : "FastCollinearPoints") + " in " + ms + " ms");
    }
}
