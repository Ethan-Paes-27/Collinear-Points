import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

/******************************************************************************
 *  Visualizer.java                          *** PROVIDED - DO NOT MODIFY ***
 *
 *  An interactive tool for testing your collinear points code.
 *
 *  Run:   choose the "Visualizer" run configuration in IntelliJ and press Run.
 *
 *  - Randomize: generate N random points (optionally with planted lines)
 *  - Left-click on the canvas to add a point; right-click to remove one
 *  - Load / Save point files (same format as the files in data/)
 *  - Run Brute or Fast to draw the segments YOUR code finds
 *  - Compare runs both and tells you whether they agree
 *
 *  Your code is used only through its public API. Until you finish the
 *  TODOs, the Visualizer will simply report 0 segments.
 ******************************************************************************/
@SuppressWarnings("serial")
public class Visualizer extends JFrame {

    // Coordinates in the assignment run from 0 to 32,767.
    private static final int MAX_COORD = 32768;
    // Random and snapped points sit on a lattice so collinear points are common.
    private static final int LATTICE = 1000;
    private static final int LATTICE_MIN = 1;    // 1,000
    private static final int LATTICE_MAX = 31;   // 31,000

    private static final String BRUTE = "Brute force (n^4)";
    private static final String FAST = "Fast (sort by slope)";
    private static final int BRUTE_WARN_N = 300;

    private static final Color[] PALETTE = {
        new Color(0x2563EB), new Color(0xDC2626), new Color(0x059669), new Color(0xD97706),
        new Color(0x7C3AED), new Color(0xDB2777), new Color(0x0891B2), new Color(0x65A30D),
    };

    // ---------------------------------------------------------------- state
    private final List<int[]> points = new ArrayList<>();      // {x, y}
    private final List<int[]> segments = new ArrayList<>();    // {x1, y1, x2, y2}
    private int highlighted = -1;
    private int[] hoverCoord = null;
    private boolean running = false;
    private final Random random = new Random();

    // ------------------------------------------------------------- widgets
    private final Canvas canvas = new Canvas();
    private final JSpinner countSpinner = new JSpinner(new SpinnerNumberModel(30, 0, 5000, 5));
    private final JCheckBox plantBox = new JCheckBox("Plant lines", true);
    private final JCheckBox snapBox = new JCheckBox("Snap clicks to grid", true);
    private final JCheckBox gridBox = new JCheckBox("Show grid", true);
    private final JComboBox<String> algoBox = new JComboBox<>(new String[] { FAST, BRUTE });
    private final JButton runButton = new JButton("Find segments");
    private final JButton compareButton = new JButton("Compare both");
    private final JLabel status = new JLabel(" ");
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> segmentList = new JList<>(listModel);
    private final JLabel listTitle = new JLabel("Segments");

    public Visualizer() {
        super("Collinear Points Visualizer");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // --- toolbar row 1: points
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row1.add(new JLabel("Points:"));
        row1.add(countSpinner);
        JButton randomize = new JButton("Randomize");
        randomize.addActionListener(e -> randomize());
        row1.add(randomize);
        plantBox.setToolTipText("Hide some lines of 4-7 collinear points among the random points");
        row1.add(plantBox);
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> { points.clear(); clearResults(); updateStatus("Cleared. Click to add points."); });
        row1.add(clear);
        JButton load = new JButton("Load file...");
        load.addActionListener(e -> loadDialog());
        row1.add(load);
        JButton save = new JButton("Save points...");
        save.addActionListener(e -> saveDialog());
        row1.add(save);

        // --- toolbar row 2: algorithm
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row2.add(new JLabel("Algorithm:"));
        row2.add(algoBox);
        runButton.addActionListener(e -> runSelected());
        row2.add(runButton);
        compareButton.addActionListener(e -> compareBoth());
        row2.add(compareButton);
        row2.add(snapBox);
        gridBox.addActionListener(e -> canvas.repaint());
        row2.add(gridBox);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.add(row1, BorderLayout.NORTH);
        toolbar.add(row2, BorderLayout.SOUTH);
        add(toolbar, BorderLayout.NORTH);

        // --- canvas
        add(canvas, BorderLayout.CENTER);

        // --- results list
        segmentList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        segmentList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        segmentList.addListSelectionListener(e -> {
            highlighted = segmentList.getSelectedIndex();
            canvas.repaint();
        });
        JPanel side = new JPanel(new BorderLayout());
        side.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        listTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        side.add(listTitle, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(segmentList);
        scroll.setPreferredSize(new Dimension(300, 400));
        side.add(scroll, BorderLayout.CENTER);
        add(side, BorderLayout.EAST);

        // --- status bar
        status.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        add(status, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
        updateStatus("Randomize or click on the canvas to add points, then press Find segments.");
    }

    // ================================================================ points

    private void randomize() {
        int n = (Integer) countSpinner.getValue();
        int latticeSize = LATTICE_MAX - LATTICE_MIN + 1;
        if (n > latticeSize * latticeSize) {
            // Too many for the lattice: use the full coordinate range.
            randomizeAnywhere(n);
            return;
        }
        Set<Long> used = new HashSet<>();
        List<int[]> result = new ArrayList<>();

        if (plantBox.isSelected() && n >= 4) {
            int lines = Math.max(1, n / 12);
            for (int t = 0; t < lines && result.size() <= n - 4; t++) {
                plantLine(result, used, Math.min(4 + random.nextInt(4), n - result.size()));
            }
        }
        while (result.size() < n) {
            int gx = LATTICE_MIN + random.nextInt(latticeSize);
            int gy = LATTICE_MIN + random.nextInt(latticeSize);
            addIfNew(result, used, gx * LATTICE, gy * LATTICE);
        }
        Collections.shuffle(result, random);
        points.clear();
        points.addAll(result);
        clearResults();
        updateStatus(n + " random points." + (plantBox.isSelected() ? " Some lines were planted." : ""));
    }

    private void randomizeAnywhere(int n) {
        Set<Long> used = new HashSet<>();
        List<int[]> result = new ArrayList<>();
        while (result.size() < n) {
            addIfNew(result, used, random.nextInt(MAX_COORD), random.nextInt(MAX_COORD));
        }
        points.clear();
        points.addAll(result);
        clearResults();
        updateStatus(n + " random points (anywhere in the plane).");
    }

    // Plants a line of `len` lattice points with a small integer direction.
    private void plantLine(List<int[]> result, Set<Long> used, int len) {
        for (int attempt = 0; attempt < 200; attempt++) {
            int dx = random.nextInt(7) - 3;
            int dy = random.nextInt(7) - 3;
            if (dx == 0 && dy == 0) continue;
            if (gcd(Math.abs(dx), Math.abs(dy)) != 1) continue;
            int sx = LATTICE_MIN + random.nextInt(LATTICE_MAX - LATTICE_MIN + 1);
            int sy = LATTICE_MIN + random.nextInt(LATTICE_MAX - LATTICE_MIN + 1);
            int ex = sx + dx * (len - 1);
            int ey = sy + dy * (len - 1);
            if (ex < LATTICE_MIN || ex > LATTICE_MAX || ey < LATTICE_MIN || ey > LATTICE_MAX) continue;
            boolean free = true;
            for (int i = 0; i < len; i++) {
                if (used.contains(key((sx + i * dx) * LATTICE, (sy + i * dy) * LATTICE))) { free = false; break; }
            }
            if (!free) continue;
            for (int i = 0; i < len; i++) {
                addIfNew(result, used, (sx + i * dx) * LATTICE, (sy + i * dy) * LATTICE);
            }
            return;
        }
    }

    private static int gcd(int a, int b) { return b == 0 ? a : gcd(b, a % b); }

    private static long key(int x, int y) { return ((long) x << 32) | (y & 0xffffffffL); }

    private static boolean addIfNew(List<int[]> list, Set<Long> used, int x, int y) {
        if (used.add(key(x, y))) {
            list.add(new int[] { x, y });
            return true;
        }
        return false;
    }

    private boolean hasPoint(int x, int y) {
        for (int[] p : points) if (p[0] == x && p[1] == y) return true;
        return false;
    }

    // ================================================================ files

    private void loadDialog() {
        JFileChooser chooser = new JFileChooser(dataDir());
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            loadFile(chooser.getSelectedFile());
        }
    }

    private void loadFile(File file) {
        try (Scanner in = new Scanner(file)) {
            int n = in.nextInt();
            List<int[]> loaded = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                loaded.add(new int[] { in.nextInt(), in.nextInt() });
            }
            points.clear();
            points.addAll(loaded);
            countSpinner.setValue(Math.min(n, 5000));
            clearResults();
            updateStatus("Loaded " + n + " points from " + file.getName() + ".");
        } catch (FileNotFoundException ex) {
            error("File not found: " + file);
        } catch (RuntimeException ex) {
            error("Could not read " + file.getName() + ". Expected: the number of points, then one \"x y\" pair per line.");
        }
    }

    private void saveDialog() {
        JFileChooser chooser = new JFileChooser(dataDir());
        chooser.setSelectedFile(new File(dataDir(), "my-points.txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        try (PrintWriter out = new PrintWriter(file)) {
            out.println(points.size());
            for (int[] p : points) out.println(p[0] + " " + p[1]);
            updateStatus("Saved " + points.size() + " points to " + file.getName() + ".");
        } catch (FileNotFoundException ex) {
            error("Could not save to " + file);
        }
    }

    private static File dataDir() {
        File d = new File("data");
        if (d.isDirectory()) return d;
        d = new File("../data");
        if (d.isDirectory()) return d;
        return new File(".");
    }

    // ================================================================ running student code

    private Point[] makePoints() {
        Point[] arr = new Point[points.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = new Point(points.get(i)[0], points.get(i)[1]);
        return arr;
    }

    private static final class RunResult {
        String name;
        LineSegment[] segs;
        int reportedCount;
        long millis;
        Throwable error;
        boolean mutated;
    }

    private static RunResult runAlgorithm(String algo, Point[] input) {
        RunResult r = new RunResult();
        r.name = algo.equals(BRUTE) ? "BruteCollinearPoints" : "FastCollinearPoints";
        Point[] copy = input.clone();
        long start = System.nanoTime();
        try {
            if (algo.equals(BRUTE)) {
                BruteCollinearPoints b = new BruteCollinearPoints(copy);
                r.segs = b.segments();
                r.reportedCount = b.numberOfSegments();
            } else {
                FastCollinearPoints f = new FastCollinearPoints(copy);
                r.segs = f.segments();
                r.reportedCount = f.numberOfSegments();
            }
        } catch (Throwable t) {
            r.error = t;
        }
        r.millis = (System.nanoTime() - start) / 1_000_000;
        for (int i = 0; i < input.length; i++) {
            if (copy[i] != input[i]) { r.mutated = true; break; }
        }
        return r;
    }

    private void runSelected() {
        if (running) return;
        String algo = (String) algoBox.getSelectedItem();
        if (algo.equals(BRUTE) && points.size() > BRUTE_WARN_N) {
            int ok = JOptionPane.showConfirmDialog(this,
                "Brute force on " + points.size() + " points may take a very long time.\nRun anyway?",
                "Large input", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;
        }
        Point[] input = makePoints();
        setRunning(true, "Running " + algo + " on " + input.length + " points...");
        new SwingWorker<RunResult, Void>() {
            @Override protected RunResult doInBackground() { return runAlgorithm(algo, input); }
            @Override protected void done() {
                setRunning(false, null);
                try { showResult(get()); } catch (Exception ex) { error("Unexpected error: " + ex); }
            }
        }.execute();
    }

    private void showResult(RunResult r) {
        clearResults();
        if (r.error != null) {
            error(r.name + " threw " + describe(r.error));
            r.error.printStackTrace();
            return;
        }
        if (r.segs == null) {
            error(r.name + ".segments() returned null. Return an array (it may be empty).");
            return;
        }
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < r.segs.length; i++) {
            if (r.segs[i] == null) { problems.add("segments() contains null at index " + i); continue; }
            String s = r.segs[i].toString();
            int[] seg = parseSegment(s);
            if (seg == null) { problems.add("could not read segment \"" + s + "\""); continue; }
            segments.add(seg);
            listModel.addElement(s);
        }
        if (r.reportedCount != r.segs.length) {
            problems.add("numberOfSegments() returned " + r.reportedCount + " but segments() has " + r.segs.length);
        }
        if (r.mutated) problems.add("the constructor changed the array it was given");
        listTitle.setText("Segments (" + r.segs.length + ")");
        canvas.repaint();

        String msg = r.name + " found " + r.segs.length + " segment" + (r.segs.length == 1 ? "" : "s")
            + " among " + points.size() + " points in " + r.millis + " ms.";
        if (problems.isEmpty()) updateStatus(msg);
        else error(msg + "  Problem: " + String.join("; ", problems));
    }

    private void compareBoth() {
        if (running) return;
        if (points.size() > BRUTE_WARN_N) {
            int ok = JOptionPane.showConfirmDialog(this,
                "Compare runs brute force, which may take a very long time on " + points.size() + " points.\nRun anyway?",
                "Large input", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;
        }
        Point[] input = makePoints();
        setRunning(true, "Running both algorithms on " + input.length + " points...");
        new SwingWorker<RunResult[], Void>() {
            @Override protected RunResult[] doInBackground() {
                return new RunResult[] { runAlgorithm(BRUTE, input), runAlgorithm(FAST, input) };
            }
            @Override protected void done() {
                setRunning(false, null);
                try {
                    RunResult[] rs = get();
                    showResult(rs[1]);   // draw Fast's segments
                    if (rs[0].error != null || rs[1].error != null || rs[0].segs == null || rs[1].segs == null) {
                        if (rs[0].error != null) error("Brute threw " + describe(rs[0].error));
                        else if (rs[1].error != null) error("Fast threw " + describe(rs[1].error));
                        else error("One of the algorithms returned null from segments().");
                        return;
                    }
                    Set<String> b = normalized(rs[0].segs), f = normalized(rs[1].segs);
                    String counts = "Brute: " + rs[0].segs.length + " (" + rs[0].millis + " ms)   Fast: "
                        + rs[1].segs.length + " (" + rs[1].millis + " ms)";
                    if (b.equals(f) && rs[0].segs.length == b.size() && rs[1].segs.length == f.size()) {
                        updateStatus("MATCH. " + counts + ".");
                    } else if (rs[1].segs.length == f.size() && onlyLongLinesDiffer(rs[0].segs, rs[1].segs)) {
                        updateStatus("MATCH on every line of exactly 4 points. " + counts
                            + ". The other differences are all on lines with 5+ points, which Brute is not required to handle.");
                    } else {
                        Set<String> onlyB = new TreeSet<>(b); onlyB.removeAll(f);
                        Set<String> onlyF = new TreeSet<>(f); onlyF.removeAll(b);
                        error("DIFFERENT. " + counts + ".  Only in Brute: " + onlyB.size()
                            + ", only in Fast: " + onlyF.size()
                            + ((rs[0].segs.length != b.size() || rs[1].segs.length != f.size()) ? ", duplicate segments found" : "")
                            + ". (Drawing Fast's result.)");
                    }
                } catch (Exception ex) {
                    error("Unexpected error: " + ex);
                }
            }
        }.execute();
    }

    // True if every disagreement between Brute and Fast (including Brute's
    // duplicates) lies on one of Fast's segments that contains 5 or more points.
    private boolean onlyLongLinesDiffer(LineSegment[] brute, LineSegment[] fast) {
        List<int[]> fastSegs = new ArrayList<>();
        for (LineSegment s : fast) {
            int[] v = parseSegment(s.toString());
            if (v == null) return false;
            fastSegs.add(v);
        }
        List<int[]> longLines = new ArrayList<>();
        for (int[] v : fastSegs) if (pointsOn(v) >= 5) longLines.add(v);

        Set<String> fastKeys = normalized(fast);
        Set<String> seen = new HashSet<>();
        Set<String> bruteKeys = new HashSet<>();
        for (LineSegment s : brute) {
            if (s == null) return false;
            int[] v = parseSegment(s.toString());
            if (v == null) return false;
            String k = normalized(new LineSegment[] { s }).iterator().next();
            bruteKeys.add(k);
            boolean differs = !fastKeys.contains(k) || !seen.add(k);
            if (differs && !insideAny(v, longLines)) return false;
        }
        for (int i = 0; i < fast.length; i++) {
            String k = normalized(new LineSegment[] { fast[i] }).iterator().next();
            if (!bruteKeys.contains(k) && !insideAny(fastSegs.get(i), longLines)) return false;
        }
        return true;
    }

    private static boolean insideAny(int[] seg, List<int[]> lines) {
        for (int[] line : lines) {
            if (onSegment(line, seg[0], seg[1]) && onSegment(line, seg[2], seg[3])) return true;
        }
        return false;
    }

    private int pointsOn(int[] seg) {
        int count = 0;
        for (int[] p : points) if (onSegment(seg, p[0], p[1])) count++;
        return count;
    }

    private static boolean onSegment(int[] s, int x, int y) {
        long cross = (long) (s[2] - s[0]) * (y - s[1]) - (long) (s[3] - s[1]) * (x - s[0]);
        return cross == 0
            && x >= Math.min(s[0], s[2]) && x <= Math.max(s[0], s[2])
            && y >= Math.min(s[1], s[3]) && y <= Math.max(s[1], s[3]);
    }

    // Segment strings with endpoints in a fixed order, so p->q and q->p compare equal.
    private static Set<String> normalized(LineSegment[] segs) {
        Set<String> set = new TreeSet<>();
        for (LineSegment s : segs) {
            if (s == null) { set.add("null"); continue; }
            int[] v = parseSegment(s.toString());
            if (v == null) { set.add(s.toString()); continue; }
            boolean swap = v[1] > v[3] || (v[1] == v[3] && v[0] > v[2]);
            set.add(swap ? v[2] + "," + v[3] + "-" + v[0] + "," + v[1] : v[0] + "," + v[1] + "-" + v[2] + "," + v[3]);
        }
        return set;
    }

    private static final Pattern SEGMENT =
        Pattern.compile("\\(\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*\\)\\s*->\\s*\\(\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*\\)");

    private static int[] parseSegment(String s) {
        Matcher m = SEGMENT.matcher(s);
        if (!m.matches()) return null;
        return new int[] {
            Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
            Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)),
        };
    }

    private static String describe(Throwable t) {
        String where = "";
        for (StackTraceElement e : t.getStackTrace()) {
            String c = e.getClassName();
            if (c.equals("Point") || c.equals("BruteCollinearPoints") || c.equals("FastCollinearPoints")) {
                where = " at " + e.getFileName() + " line " + e.getLineNumber();
                break;
            }
        }
        return t.getClass().getSimpleName() + (t.getMessage() != null ? ": " + t.getMessage() : "") + where
            + " (full stack trace in the console)";
    }

    // ================================================================ UI helpers

    private void setRunning(boolean on, String msg) {
        running = on;
        runButton.setEnabled(!on);
        compareButton.setEnabled(!on);
        canvas.setCursor(Cursor.getPredefinedCursor(on ? Cursor.WAIT_CURSOR : Cursor.CROSSHAIR_CURSOR));
        if (msg != null) updateStatus(msg);
    }

    private void clearResults() {
        segments.clear();
        listModel.clear();
        highlighted = -1;
        listTitle.setText("Segments");
        canvas.repaint();
    }

    private void updateStatus(String msg) {
        status.setForeground(UIManager.getColor("Label.foreground"));
        status.setText(msg);
    }

    private void error(String msg) {
        status.setForeground(new Color(0xB91C1C));
        status.setText(msg);
    }

    // ================================================================ canvas

    private final class Canvas extends JPanel {
        private static final int MARGIN = 24;

        Canvas() {
            setPreferredSize(new Dimension(720, 720));
            setBackground(Color.WHITE);
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { click(e); }
                @Override public void mouseMoved(MouseEvent e) {
                    hoverCoord = toCoord(e.getX(), e.getY(), snapBox.isSelected());
                    repaint();
                }
                @Override public void mouseExited(MouseEvent e) { hoverCoord = null; repaint(); }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        private int side() { return Math.min(getWidth(), getHeight()) - 2 * MARGIN; }
        private int offX() { return (getWidth() - side()) / 2; }
        private int offY() { return (getHeight() - side()) / 2; }

        private double px(int x) { return offX() + (double) x / MAX_COORD * side(); }
        private double py(int y) { return offY() + side() - (double) y / MAX_COORD * side(); }

        private int[] toCoord(int sx, int sy, boolean snap) {
            double x = (sx - offX()) / (double) side() * MAX_COORD;
            double y = (offY() + side() - sy) / (double) side() * MAX_COORD;
            int ix, iy;
            if (snap) {
                ix = (int) Math.round(x / LATTICE) * LATTICE;
                iy = (int) Math.round(y / LATTICE) * LATTICE;
            } else {
                ix = (int) Math.round(x);
                iy = (int) Math.round(y);
            }
            if (ix < 0 || iy < 0 || ix >= MAX_COORD || iy >= MAX_COORD) return null;
            return new int[] { ix, iy };
        }

        private void click(MouseEvent e) {
            if (running) return;
            boolean remove = SwingUtilities.isRightMouseButton(e) || e.isShiftDown();
            if (remove) {
                int best = -1;
                double bestD = 12 * 12;
                for (int i = 0; i < points.size(); i++) {
                    double dx = px(points.get(i)[0]) - e.getX(), dy = py(points.get(i)[1]) - e.getY();
                    if (dx * dx + dy * dy <= bestD) { bestD = dx * dx + dy * dy; best = i; }
                }
                if (best >= 0) {
                    int[] p = points.remove(best);
                    clearResults();
                    updateStatus("Removed (" + p[0] + ", " + p[1] + "). " + points.size() + " points.");
                }
                return;
            }
            int[] c = toCoord(e.getX(), e.getY(), snapBox.isSelected());
            if (c == null) return;
            if (hasPoint(c[0], c[1])) {
                updateStatus("(" + c[0] + ", " + c[1] + ") is already a point. Right-click to remove it.");
                return;
            }
            points.add(c);
            clearResults();
            updateStatus("Added (" + c[0] + ", " + c[1] + "). " + points.size() + " points.");
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = side(), ox = offX(), oy = offY();

            // grid
            if (gridBox.isSelected()) {
                for (int v = 0; v < MAX_COORD; v += LATTICE) {
                    g.setColor(v % 5000 == 0 ? new Color(0xE2E8F0) : new Color(0xF4F6F9));
                    int a = (int) Math.round(px(v)), b = (int) Math.round(py(v));
                    g.drawLine(a, oy, a, oy + s);
                    g.drawLine(ox, b, ox + s, b);
                }
            }
            g.setColor(new Color(0xCBD5E1));
            g.drawRect(ox, oy, s, s);

            // segments
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < segments.size(); i++) {
                if (i == highlighted) continue;
                int[] v = segments.get(i);
                Color c = PALETTE[i % PALETTE.length];
                g.setColor(highlighted >= 0 ? new Color(c.getRed(), c.getGreen(), c.getBlue(), 60) : c);
                g.drawLine((int) px(v[0]), (int) py(v[1]), (int) px(v[2]), (int) py(v[3]));
            }
            if (highlighted >= 0 && highlighted < segments.size()) {
                int[] v = segments.get(highlighted);
                g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(Color.BLACK);
                g.drawLine((int) px(v[0]), (int) py(v[1]), (int) px(v[2]), (int) py(v[3]));
            }

            // points
            int r = points.size() > 1000 ? 2 : (points.size() > 200 ? 3 : 4);
            g.setColor(new Color(0x0F172A));
            for (int[] p : points) {
                int x = (int) Math.round(px(p[0])), y = (int) Math.round(py(p[1]));
                g.fillOval(x - r, y - r, 2 * r, 2 * r);
            }

            // hover coordinate
            if (hoverCoord != null) {
                String label = "(" + hoverCoord[0] + ", " + hoverCoord[1] + ")";
                g.setFont(getFont().deriveFont(12f));
                g.setColor(new Color(0x64748B));
                g.drawString(label + "   points: " + points.size(), ox + 6, oy + s - 6);
                if (snapBox.isSelected()) {
                    int x = (int) Math.round(px(hoverCoord[0])), y = (int) Math.round(py(hoverCoord[1]));
                    g.setStroke(new BasicStroke(1f));
                    g.drawOval(x - 6, y - 6, 12, 12);
                }
            }
        }
    }

    // ================================================================ main

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            Visualizer v = new Visualizer();
            if (args.length > 0) v.loadFile(new File(args[0]));
            else v.randomize();
            v.setVisible(true);
        });
    }
}
