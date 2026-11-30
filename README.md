# Collinear Points

Given a set of *n* distinct points in the plane, find every **line segment that connects 4 or more of the points**.

You will write a brute-force solution and a much faster sorting-based solution, then watch both run in an interactive visualizer.

![The visualizer showing a finished solution](docs/visualizer.png)

*What the Visualizer looks like once your code works. Until then it finds 0 segments.*

---

## What you need to do

You complete **three files** in `src/`. Everything else is provided.

| File | Status | Your job |
|---|---|---|
| `Point.java` | **TODO** | `slopeTo()`, `compareTo()`, `slopeOrder()` (and optional tests in `main()`) |
| `BruteCollinearPoints.java` | **TODO** | Find all 4-point segments by checking every group of 4 points |
| `FastCollinearPoints.java` | **TODO** | Find all maximal segments of 4+ points using sorting |
| `LineSegment.java` | provided | Do not modify |
| `Visualizer.java` | provided | Interactive tool for testing your code |
| `Checker.java` | provided | Self-check tests |
| `CollinearClient.java` | provided | Prints and draws (with StdDraw) the segments your code finds for a file |

**`Point.java` will not compile until its three methods return a value**, so nothing in the project runs until you start there. `BruteCollinearPoints` and `FastCollinearPoints` compile as-is and return 0 segments until you finish them. Work in this order:

1. **`Point`** (run **Checker - Point** until it passes)
2. **`BruteCollinearPoints`** (run **Checker - Brute**)
3. **`FastCollinearPoints`** (run **Checker - Fast**)

---

## Getting started

You need a **Java JDK, version 11 or newer**. No other libraries are needed.

This is an **IntelliJ IDEA** project (the free Community Edition works).

1. **Clone or download** this repository.
2. Make sure **`lib/algs4.jar`** is there (Princeton's standard library, which `Point` uses for `StdDraw`). If it's missing, download it from <https://algs4.cs.princeton.edu/code/algs4.jar> and put it in the `lib` folder.
3. In IntelliJ, choose **File → Open** and select this folder (the one with `README.md` in it).
4. If a yellow bar says **Project JDK is not defined**, click **Setup SDK** and choose any JDK 11 or newer. If you don't have one, choose **Download JDK**.
5. Pick a run configuration from the drop-down at the top right, then press the green ▶:

| Run configuration | What it does |
|---|---|
| **Visualizer** | Opens the interactive Visualizer |
| **Checker (all tests)** | Runs every self-check test |
| **Checker - Point** / **- Brute** / **- Fast** | Tests just one class |
| **CollinearClient (input8)** | Prints and draws the segments your Fast code finds in `data/input8.txt` |

To run `CollinearClient` on another file, or with Brute, go to **Run → Edit Configurations…** and change **Program arguments** to something like `data/grid4x4.txt` or `data/input8.txt brute`.

---

## The Visualizer

| Action | How |
|---|---|
| Random points | Set **Points**, then press **Randomize**. **Plant lines** hides lines of 4-7 collinear points among them. |
| Add a point | Left-click on the canvas. **Snap clicks to grid** makes it easy to line points up. |
| Remove a point | Right-click it (or Shift+click). |
| Load / save | Load any file in `data/`, or save your own points to build test cases. |
| Run your code | Choose **Fast** or **Brute**, then press **Find segments**. |
| Check against each other | **Compare both** runs Brute and Fast and tells you whether they agree. |
| Inspect a segment | Click it in the list on the right to highlight it. |

If your code throws an exception, the status bar shows which exception and the line number, and the full stack trace prints in IntelliJ's Run window.

---

## Specification

### Point data type

Points have integer coordinates between 0 and 32,767.

```java
public class Point implements Comparable<Point> {
    public Point(int x, int y)                          // provided
    public void draw()                                  // provided
    public void drawTo(Point that)                      // provided
    public String toString()                            // provided
    public double slopeTo(Point that)                   // TODO
    public int compareTo(Point that)                    // TODO
    public Comparator<Point> slopeOrder()               // TODO
}
```

- **`slopeTo()`** returns the slope between the invoking point (x0, y0) and the argument point (x1, y1), which is (y1 − y0) / (x1 − x0).
  - A **horizontal** segment has slope **+0.0**. Make sure it is not −0.0.
  - A **vertical** segment has slope **`Double.POSITIVE_INFINITY`**.
  - The slope of a point with itself is **`Double.NEGATIVE_INFINITY`**.
- **`compareTo()`** compares by **y-coordinate, breaking ties by x-coordinate**. Point (x0, y0) is less than (x1, y1) if and only if y0 < y1, or y0 = y1 and x0 < x1.
- **`slopeOrder()`** returns a `Comparator<Point>` that compares two points by the slope each one makes with the invoking point.

Do not add public methods to `Point`. Your other classes must use points only through `compareTo()`, `slopeTo()` and `slopeOrder()`.

### Line segment data type (provided)

```java
public class LineSegment {
    public LineSegment(Point p, Point q)    // segment between p and q
    public void draw()                      // draws this segment with StdDraw
    public String toString()                // e.g. "(1000, 2000) -> (4000, 8000)"
}
```
You may not call `equals()` or `hashCode()` on a `LineSegment`.

### Brute force

Examine 4 points at a time and check whether they are all on the same line. Points p, q, r and s are collinear if the slopes p→q, p→r and p→s are all equal.

```java
public class BruteCollinearPoints {
    public BruteCollinearPoints(Point[] points)    // finds all segments containing 4 points
    public int numberOfSegments()                   // the number of segments
    public LineSegment[] segments()                 // the segments
}
```

- Include each 4-point segment **exactly once**. If the points appear as p → q → r → s, include either p → s or s → p, but not both, and no sub-segments like p → r.
- You may assume the input has **no 5 or more collinear points**.
- **Performance:** time proportional to *n*⁴ in the worst case, and space proportional to *n* plus the number of segments.

### A faster, sorting-based solution

For each point p:

1. Think of p as the origin.
2. For each other point q, find the slope it makes with p.
3. Sort the other points by that slope.
4. Check whether any **3 or more adjacent** points in the sorted order have equal slopes with p. If so, those points together with p are collinear.

Doing this for every point p finds all sets of 4 or more collinear points.

```java
public class FastCollinearPoints {
    public FastCollinearPoints(Point[] points)     // finds all segments containing 4 or more points
    public int numberOfSegments()                   // the number of segments
    public LineSegment[] segments()                 // the segments
}
```

- Include each **maximal** segment **exactly once**. If 5 points appear as p → q → r → s → t, include either p → t or t → p, but not both, and no sub-segments like p → s or q → t.
- The input **may** contain 5 or more collinear points.
- **Performance:** time proportional to *n*² log *n* in the worst case, and space proportional to *n* plus the number of segments.

### Requirements for both classes

- Throw an **`IllegalArgumentException`** if the argument to the constructor is `null`, if any point in the array is `null`, or if the argument contains a **repeated point**.
- **Do not change the array** passed to the constructor. Make a copy before sorting.
- `segments()` must return a **copy**, so a caller who changes the returned array cannot change your results.
- You may use `java.util.Arrays` and `java.util.ArrayList`.

---

## Hints

- **Integer division:** in `slopeTo()`, `(y1 - y0) / (x1 - x0)` with `int`s throws away the fraction. Cast to `double` first.
- **−0.0 is not +0.0:** `0.0 / -5` is `-0.0`. Return `+0.0` for horizontal segments yourself.
- **Stable sorting is your friend:** `Arrays.sort()` on an array of objects is stable. If you sort points by natural order (`compareTo`) first and then by slope, points with equal slopes stay in natural order. Each group of collinear points then appears smallest to largest.
- **Avoiding duplicates in Fast:** when processing point p, only add a segment if p is the **smallest** point in it. The segment is then added only once, when you process its first endpoint.
- **Endpoints in Brute:** if you sort a copy of the points first, then for i < j < k < l the endpoints are simply `points[i]` and `points[l]`.
- **Why Brute fails on 5+ collinear points:** try it in the Visualizer. Load `data/input6.txt` and press **Compare both**.

---

## Test data (`data/`)

Each file holds the number of points *n*, followed by *n* lines of `x y`. The correct answers are in `data/expected/`, and the Checker uses them automatically.

| File | Points | Segments | Good for |
|---|---:|---:|---|
| `input8.txt` | 8 | 2 | your first test |
| `input6.txt` | 6 | 1 | 5 collinear points (Fast only) |
| `grid4x4.txt` | 16 | 10 | rows, columns and diagonals |
| `grid5x5.txt` | 25 | 16 | lines of 4 and 5 points (Fast only) |
| `horizontal5.txt`, `vertical5.txt` | 25 | 6 | +0.0 and +∞ slopes (Fast only) |
| `brute20.txt`, `brute60.txt` | 20, 60 | 3, 6 | Brute: lines of exactly 4 |
| `noise100.txt` | 100 | 0 | no false positives |
| `random50.txt`, `random200.txt` | 50, 200 | 16, 372 | many overlapping lines (Fast only) |
| `random1000.txt`, `random2000.txt` | 1000, 2000 | 15, 20 | performance (Fast only) |

The Checker gives each test 10 seconds. A correct `FastCollinearPoints` handles `random2000.txt` in about a second.

---

*Based on the Collinear Points assignment from Princeton's COS 226 (Sedgewick and Wayne).*
