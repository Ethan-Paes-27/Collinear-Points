import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/******************************************************************************
 *  Checker.java                             *** PROVIDED - DO NOT MODIFY ***
 *
 *  Self-check tests for your Point, BruteCollinearPoints, and
 *  FastCollinearPoints classes.
 *
 *  Run:   choose one of these run configurations in IntelliJ and press Run:
 *           "Checker (all tests)"
 *           "Checker - Point"     (only Point)
 *           "Checker - Brute"     (only BruteCollinearPoints)
 *           "Checker - Fast"      (only FastCollinearPoints)
 *  Passing every test here does not guarantee full credit, but failing
 *  one means something needs fixing.
 ******************************************************************************/
public class Checker {

    private static final long TIMEOUT_SECONDS = 10;          // small tests
    private static final long LARGE_TIMEOUT_SECONDS = 60;    // data files with 1000+ points
    private static final ExecutorService EXEC = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        return t;
    });

    private static int passed = 0;
    private static int failed = 0;

    private interface Test { void run() throws Exception; }

    private static final class CheckFailed extends RuntimeException {
        private static final long serialVersionUID = 1L;
        CheckFailed(String msg) { super(msg); }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new CheckFailed(message);
    }

    private static void test(String name, Test body) {
        test(name, body, TIMEOUT_SECONDS);
    }

    private static void test(String name, Test body, long timeoutSeconds) {
        Future<?> f = EXEC.submit(() -> { body.run(); return null; });
        try {
            f.get(timeoutSeconds, TimeUnit.SECONDS);
            passed++;
            System.out.println("  PASS  " + name);
        } catch (TimeoutException e) {
            f.cancel(true);
            failed++;
            System.out.println("  FAIL  " + name + "\n        took longer than " + timeoutSeconds + " seconds (infinite loop or too slow?)");
        } catch (java.util.concurrent.ExecutionException e) {
            failed++;
            Throwable cause = e.getCause();
            if (cause instanceof CheckFailed) {
                System.out.println("  FAIL  " + name + "\n        " + cause.getMessage());
            } else {
                System.out.println("  FAIL  " + name + "\n        threw " + cause + where(cause));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String where(Throwable t) {
        for (StackTraceElement e : t.getStackTrace()) {
            String c = e.getClassName();
            if (c.equals("Point") || c.startsWith("Point$") || c.startsWith("BruteCollinearPoints") || c.startsWith("FastCollinearPoints")) {
                return " at " + e.getFileName() + " line " + e.getLineNumber();
            }
        }
        return "";
    }

    // ===================================================================== Point

    private static void pointTests() {
        System.out.println("\nPoint");

        test("slopeTo: general slope (1000, 1000) -> (3000, 2000) is 0.5", () -> {
            double s = new Point(1000, 1000).slopeTo(new Point(3000, 2000));
            check(s == 0.5, "expected 0.5 but got " + s);
        });
        test("slopeTo: no integer division, (0, 0) -> (3, 1) is 1/3", () -> {
            double s = new Point(0, 0).slopeTo(new Point(3, 1));
            check(Math.abs(s - 1.0 / 3) < 1e-12, "expected 0.3333... but got " + s);
        });
        test("slopeTo: negative slope (0, 4000) -> (2000, 0) is -2.0", () -> {
            double s = new Point(0, 4000).slopeTo(new Point(2000, 0));
            check(s == -2.0, "expected -2.0 but got " + s);
        });
        test("slopeTo: horizontal is +0.0 in both directions (not -0.0)", () -> {
            Point a = new Point(1000, 500), b = new Point(4000, 500);
            double s1 = a.slopeTo(b), s2 = b.slopeTo(a);
            check(Double.compare(s1, 0.0) == 0, "a.slopeTo(b) should be +0.0 but got " + s1);
            check(Double.compare(s2, 0.0) == 0, "b.slopeTo(a) should be +0.0 but got " + s2);
        });
        test("slopeTo: vertical is +Infinity in both directions", () -> {
            Point a = new Point(700, 100), b = new Point(700, 9000);
            double s1 = a.slopeTo(b), s2 = b.slopeTo(a);
            check(s1 == Double.POSITIVE_INFINITY, "a.slopeTo(b) should be Infinity but got " + s1);
            check(s2 == Double.POSITIVE_INFINITY, "b.slopeTo(a) should be Infinity but got " + s2);
        });
        test("slopeTo: a point with itself (or an equal point) is -Infinity", () -> {
            Point a = new Point(1234, 5678);
            double s1 = a.slopeTo(a), s2 = a.slopeTo(new Point(1234, 5678));
            check(s1 == Double.NEGATIVE_INFINITY, "a.slopeTo(a) should be -Infinity but got " + s1);
            check(s2 == Double.NEGATIVE_INFINITY, "slope to an equal point should be -Infinity but got " + s2);
        });

        test("compareTo: smaller y comes first", () -> {
            int c = new Point(9000, 1).compareTo(new Point(1, 2));
            check(c < 0, "(9000, 1) vs (1, 2): expected negative but got " + c);
            c = new Point(1, 2).compareTo(new Point(9000, 1));
            check(c > 0, "(1, 2) vs (9000, 1): expected positive but got " + c);
        });
        test("compareTo: equal y, smaller x comes first", () -> {
            int c = new Point(3, 50).compareTo(new Point(4, 50));
            check(c < 0, "(3, 50) vs (4, 50): expected negative but got " + c);
            c = new Point(4, 50).compareTo(new Point(3, 50));
            check(c > 0, "(4, 50) vs (3, 50): expected positive but got " + c);
        });
        test("compareTo: equal points return 0", () -> {
            int c = new Point(10, 20).compareTo(new Point(10, 20));
            check(c == 0, "expected 0 but got " + c);
        });
        test("compareTo: Arrays.sort puts points in the right order", () -> {
            Point[] pts = { new Point(5, 5), new Point(0, 9), new Point(2, 5), new Point(7, 0), new Point(9, 9) };
            Arrays.sort(pts);
            String got = Arrays.toString(pts);
            String want = "[(7, 0), (2, 5), (5, 5), (0, 9), (9, 9)]";
            check(got.equals(want), "expected " + want + " but got " + got);
        });

        test("slopeOrder: returns a Comparator (not null)", () -> {
            check(new Point(0, 0).slopeOrder() != null, "slopeOrder() returned null");
        });
        test("slopeOrder: compares by slope relative to the invoking point", () -> {
            Point o = new Point(1000, 1000);
            Comparator<Point> cmp = o.slopeOrder();
            check(cmp != null, "slopeOrder() returned null");
            Point flat = new Point(5000, 1000);   // slope 0
            Point up = new Point(2000, 3000);     // slope 2
            Point down = new Point(2000, 0);      // slope -1
            check(cmp.compare(down, flat) < 0, "slope -1 should come before slope 0");
            check(cmp.compare(up, flat) > 0, "slope 2 should come after slope 0");
            check(cmp.compare(flat, new Point(9000, 1000)) == 0, "two points with slope 0 should compare equal");
        });
        test("slopeOrder: sorting puts points in slope order", () -> {
            Point o = new Point(10, 10);
            Point[] pts = { new Point(11, 15), new Point(14, 9), new Point(10, 13), new Point(13, 13), new Point(15, 10), new Point(10, 10) };
            Comparator<Point> cmp = o.slopeOrder();
            check(cmp != null, "slopeOrder() returned null");
            Arrays.sort(pts, cmp);
            String got = Arrays.toString(pts);
            // slopes from (10, 10): itself -inf, (14, 9) -0.25, (15, 10) 0, (13, 13) 1, (11, 15) 5, (10, 13) +inf
            String want = "[(10, 10), (14, 9), (15, 10), (13, 13), (11, 15), (10, 13)]";
            check(got.equals(want), "expected " + want + " but got " + got);
        });
    }

    // ===================================================================== Brute / Fast

    private interface Finder {
        String name();
        Object create(Point[] pts);
        LineSegment[] segments(Object finder);
        int count(Object finder);
    }

    private static final Finder BRUTE = new Finder() {
        public String name() { return "BruteCollinearPoints"; }
        public Object create(Point[] pts) { return new BruteCollinearPoints(pts); }
        public LineSegment[] segments(Object f) { return ((BruteCollinearPoints) f).segments(); }
        public int count(Object f) { return ((BruteCollinearPoints) f).numberOfSegments(); }
    };

    private static final Finder FAST = new Finder() {
        public String name() { return "FastCollinearPoints"; }
        public Object create(Point[] pts) { return new FastCollinearPoints(pts); }
        public LineSegment[] segments(Object f) { return ((FastCollinearPoints) f).segments(); }
        public int count(Object f) { return ((FastCollinearPoints) f).numberOfSegments(); }
    };

    private static void expectIAE(Finder finder, Point[] pts, String what) {
        try {
            finder.create(pts);
        } catch (IllegalArgumentException e) {
            return;
        } catch (RuntimeException e) {
            throw new CheckFailed(what + ": expected IllegalArgumentException but got " + e + where(e));
        }
        throw new CheckFailed(what + ": expected IllegalArgumentException but nothing was thrown");
    }

    private static void finderTests(Finder f, boolean isBrute) {
        System.out.println("\n" + f.name());

        test("constructor throws IllegalArgumentException for a null array", () ->
                expectIAE(f, null, "points == null"));
        test("constructor throws IllegalArgumentException if a point is null", () ->
                expectIAE(f, new Point[] { new Point(1, 1), null, new Point(3, 3), new Point(4, 4) }, "points[1] == null"));
        test("constructor throws IllegalArgumentException for repeated points", () ->
                expectIAE(f, new Point[] { new Point(1, 1), new Point(5, 7), new Point(3, 3), new Point(5, 7) },
                        "(5, 7) appears twice (as two different Point objects)"));
        test("works with 0 and 1 points", () -> {
            Object a = f.create(new Point[0]);
            check(f.segments(a) != null && f.segments(a).length == 0, "0 points should give 0 segments");
            Object b = f.create(new Point[] { new Point(3, 4) });
            check(f.segments(b) != null && f.segments(b).length == 0, "1 point should give 0 segments");
        });
        test("finds a single segment of 4 points", () -> {
            Point[] pts = { new Point(4000, 4000), new Point(1000, 1000), new Point(3000, 3000), new Point(2000, 2000),
                    new Point(1000, 5000), new Point(6000, 2000) };
            Object finder = f.create(pts);
            assertSegments(f.segments(finder), new String[] { "(1000, 1000) -> (4000, 4000)" }, f.count(finder));
        });
        test("does not change the array passed to the constructor", () -> {
            Point[] pts = { new Point(4000, 4000), new Point(1000, 1000), new Point(3000, 3000), new Point(2000, 2000),
                    new Point(8000, 100), new Point(50, 7000) };
            Point[] before = pts.clone();
            f.create(pts);
            for (int i = 0; i < pts.length; i++) {
                check(pts[i] == before[i], "points[" + i + "] was changed (did you sort the original array instead of a copy?)");
            }
        });
        test("changing the array returned by segments() does not change your data", () -> {
            Point[] pts = { new Point(1000, 1000), new Point(2000, 2000), new Point(3000, 3000), new Point(4000, 4000) };
            Object finder = f.create(pts);
            LineSegment[] first = f.segments(finder);
            check(first != null && first.length == 1, "expected 1 segment");
            first[0] = null;
            LineSegment[] second = f.segments(finder);
            check(second != null && second.length == 1 && second[0] != null,
                    "after setting segments()[0] = null, the next call to segments() changed too (return a copy)");
        });

        File dir = dataDir();
        File expectedDir = new File(dir, "expected");
        File[] files = expectedDir.listFiles((d, n) -> n.endsWith(".txt"));
        if (files == null || files.length == 0) {
            System.out.println("  SKIP  data file tests (could not find " + expectedDir.getPath() + ")");
            return;
        }
        Arrays.sort(files);
        for (File exp : files) {
            Expected e = readExpected(exp);
            if (e == null) continue;
            if (isBrute && !e.bruteOk) continue;     // Brute is not required to handle 5+ collinear points
            File input = new File(dir, exp.getName());
            test(input.getName() + " (" + e.n + " points, " + e.segments.size() + " segments)", () -> {
                Point[] pts = readPoints(input);
                Object finder = f.create(pts);
                assertSegments(f.segments(finder), e.segments.toArray(new String[0]), f.count(finder));
            }, e.n >= 1000 ? LARGE_TIMEOUT_SECONDS : TIMEOUT_SECONDS);
        }
    }

    private static void assertSegments(LineSegment[] got, String[] want, int reportedCount) {
        check(got != null, "segments() returned null");
        TreeSet<String> wantSet = new TreeSet<>();
        for (String s : want) wantSet.add(normalize(s));
        TreeSet<String> gotSet = new TreeSet<>();
        List<String> dupes = new ArrayList<>();
        for (LineSegment s : got) {
            check(s != null, "segments() contains null");
            String norm = normalize(s.toString());
            if (!gotSet.add(norm)) dupes.add(s.toString());
        }
        if (!dupes.isEmpty()) {
            throw new CheckFailed("segment listed more than once: " + dupes.get(0)
                    + (dupes.size() > 1 ? " (and " + (dupes.size() - 1) + " more)" : "")
                    + "  (each maximal segment should appear exactly once; sub-segments do not count)");
        }
        TreeSet<String> missing = new TreeSet<>(wantSet);
        missing.removeAll(gotSet);
        TreeSet<String> extra = new TreeSet<>(gotSet);
        extra.removeAll(wantSet);
        if (!missing.isEmpty() || !extra.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append("expected ").append(wantSet.size()).append(" segment(s) but got ").append(got.length);
            if (!missing.isEmpty()) sb.append("\n        missing: ").append(pretty(missing.first()))
                    .append(missing.size() > 1 ? " (and " + (missing.size() - 1) + " more)" : "");
            if (!extra.isEmpty()) sb.append("\n        wrong:   ").append(pretty(extra.first()))
                    .append(extra.size() > 1 ? " (and " + (extra.size() - 1) + " more)" : "")
                    .append("  (not a maximal segment of 4+ collinear points)");
            throw new CheckFailed(sb.toString());
        }
        check(reportedCount == got.length,
                "numberOfSegments() returned " + reportedCount + " but segments() has " + got.length);
    }

    // ===================================================================== helpers

    private static final Pattern SEG = Pattern.compile(
            "\\(\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*\\)\\s*->\\s*\\(\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*\\)");

    // Puts the endpoints in a fixed order, so "p -> q" and "q -> p" compare equal.
    private static String normalize(String s) {
        Matcher m = SEG.matcher(s.trim());
        if (!m.matches()) throw new CheckFailed("could not read segment \"" + s + "\" (did you change toString()?)");
        int x1 = Integer.parseInt(m.group(1)), y1 = Integer.parseInt(m.group(2));
        int x2 = Integer.parseInt(m.group(3)), y2 = Integer.parseInt(m.group(4));
        if (y1 > y2 || (y1 == y2 && x1 > x2)) {
            int tx = x1, ty = y1;
            x1 = x2; y1 = y2; x2 = tx; y2 = ty;
        }
        return String.format("%06d %06d %06d %06d", y1, x1, y2, x2);
    }

    private static String pretty(String norm) {
        String[] v = norm.split(" ");
        return "(" + Integer.parseInt(v[1]) + ", " + Integer.parseInt(v[0]) + ") -> ("
                + Integer.parseInt(v[3]) + ", " + Integer.parseInt(v[2]) + ")";
    }

    private static final class Expected {
        int n;
        boolean bruteOk;
        List<String> segments = new ArrayList<>();
    }

    // Expected-answer files: "# points: N", "# brute: yes|no", then one segment per line.
    private static Expected readExpected(File f) {
        Expected e = new Expected();
        try (Scanner in = new Scanner(f)) {
            while (in.hasNextLine()) {
                String line = in.nextLine().trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("# points:")) e.n = Integer.parseInt(line.substring(9).trim());
                else if (line.startsWith("# brute:")) e.bruteOk = line.substring(8).trim().startsWith("yes");
                else if (!line.startsWith("#")) e.segments.add(line);
            }
        } catch (FileNotFoundException ex) {
            return null;
        }
        return e;
    }

    private static Point[] readPoints(File f) throws FileNotFoundException {
        try (Scanner in = new Scanner(f)) {
            int n = in.nextInt();
            Point[] pts = new Point[n];
            for (int i = 0; i < n; i++) pts[i] = new Point(in.nextInt(), in.nextInt());
            return pts;
        }
    }

    private static File dataDir() {
        File d = new File("data");
        if (d.isDirectory()) return d;
        d = new File("../data");
        if (d.isDirectory()) return d;
        return new File("data");
    }

    // ===================================================================== main

    public static void main(String[] args) {
        String which = args.length > 0 ? args[0].toLowerCase() : "all";
        System.out.println("Collinear Points self-check");
        if (which.equals("all") || which.equals("point")) pointTests();
        if (which.equals("all") || which.equals("brute")) finderTests(BRUTE, true);
        if (which.equals("all") || which.equals("fast")) finderTests(FAST, false);
        System.out.println("\n" + passed + " passed, " + failed + " failed.");
        if (failed == 0 && passed > 0) System.out.println("All tests passed!");
        EXEC.shutdownNow();
        System.exit(failed == 0 ? 0 : 1);
    }
}
