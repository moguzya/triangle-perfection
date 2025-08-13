/*
Triangle Area Calculator
By Mehmet Oguz 'Oz' Yardimci
For Entagile Coding Challenge

What it does?
-------------
Computes the area of a triangle from several common input descriptions:
  1) SSS: three sides (a, b, c)
  2) SAS: two sides and the included angle
  3) ASA / AAS: two angles and the side opposite one of them
  4) Right triangle (legs): two perpendicular legs
  5) Right triangle (hypotenuse + leg): hypotenuse and one leg
  6) Coordinates: (x1, y1), (x2, y2), (x3, y3)
  7) Base + height

How to run?
-----------
- Use the menu in the console:
    1..7  = compute area for a specific input style
    8     = run built-in tests
    0     = exit

Input & validation rules
------------------------
- All numeric inputs must be finite; sides and heights must be > 0.
- Triangle inequality is enforced for SSS.
- Angles must be in the open interval (0, pi) radians after conversion.
- Degree inputs are normalized to [0, 360) before converting to radians.
- Right-triangle (hypotenuse + leg): leg must be strictly less than hypotenuse.
- Degenerate configurations (area <= EPS) are rejected.
- Numeric tolerance: EPS = 1e-12.

Formulas used
-------------
Let:
- a, b, c = side lengths
- A, B, C = angles opposite a, b, c (in radians unless noted)
- h       = height
- For right triangles: legs l1, l2; hypotenuse h

1) SSS (three sides) — Heron’s formula
   s    = (a + b + c) / 2
   area = sqrt( s * (s - a) * (s - b) * (s - c) )

2) SAS (two sides and included angle)
   Given sides a, b and included angle C:
   area = (1/2) * a * b * sin(C)

3) ASA / AAS (two angles and one opposite side)
   Input: side a opposite angle A; angles A and B (C = pi - A - B)
   Law of sines:  b = a * sin(B) / sin(A),  c = a * sin(C) / sin(A)
   Then use SAS:
   area = (1/2) * b * c * sin(A)
   (Equivalent closed form used/derivable):
   area = (a^2 * sin(B) * sin(C)) / (2 * sin(A))

4) Right triangle — two legs
   Given legs l1 and l2:
   area = (1/2) * l1 * l2

5) Right triangle — hypotenuse and one leg
   Given hypotenuse h and leg l (0 < l < h):
   other_leg = sqrt( h^2 - l^2 )
   area      = (1/2) * l * other_leg

6) Coordinates (shoelace formula)
   Given points (x1, y1), (x2, y2), (x3, y3):
   area = 1/2 * | x1*(y2 - y3) + x2*(y3 - y1) + x3*(y1 - y2) |

7) Base + height
   Given base b and height h:
   area = (1/2) * b * h

Notes on robustness
-------------------
- Inputs are checked for finiteness and positivity.
- Angles are validated in radians after converting (degrees are normalized first).
- Tolerance EPS is used to avoid false positives/negatives from floating-point noise.
- Extremely skinny triangles that numerically collapse below EPS are treated as invalid.

TODOs
-----
- Support n dimensional inputs
- Support complex number math and geometry
*/
import java.util.Arrays;

/**
 * Command-line Triangle Area Calculator.
 *
 * Provides validated computations of triangle areas from multiple input forms:
 * SSS, SAS, ASA/AAS, right triangles (legs or hypotenuse+leg), coordinates, and base+height.
 * 
 */
public class Main {

    /**
     * Unit for interpreting angles supplied by the user or APIs.
     */
    public enum AngleUnit {
        DEGREES,
        RADIANS
    }

    /**
     * Strategy interface for computing the area of a specific triangle configuration.
     */
    @FunctionalInterface
    public interface TriangleArea {
        /**
         * Compute the area for the underlying triangle configuration.
         *
         * @return area in square units
         * @throws InvalidTriangleException if the configuration is invalid or degenerate
         */
        double area();
    }

    /**
     * Exception type used to signal invalid triangle inputs or degenerate results.
     */
    public static final class InvalidTriangleException extends IllegalArgumentException {
        /**
         * Create an exception with a descriptive message.
         *
         * @param message explanation of the validation failure
         */
        public InvalidTriangleException(String message) { super(message); }
    }

    /**
     * Factory methods for building validated {@link TriangleArea} calculators.
     */
    public static final class Triangles {
        private Triangles() {}

        /**
         * Create an SSS (three sides) triangle area calculator using Heron's formula.
         *
         * @param a side a, must be finite and > 0
         * @param b side b, must be finite and > 0
         * @param c side c, must be finite and > 0
         * @return a TriangleArea that computes area from sides a, b, c
         * @throws InvalidTriangleException if any side is invalid or triangle inequality fails
         */
        public static TriangleArea ofSSS(double a, double b, double c) {
            return new SSS(a, b, c);
        }

        /**
         * Create an SAS triangle area calculator from two sides and the included angle.
         *
         * @param side1 first side, > 0
         * @param side2 second side, > 0
         * @param includedAngle angle between side1 and side2, in the given unit
         * @param unit angle unit (degrees or radians)
         * @return a TriangleArea for SAS
         * @throws InvalidTriangleException if inputs are invalid or angle is not in (0, pi)
         */
        public static TriangleArea ofSAS(double side1, double side2, double includedAngle, AngleUnit unit) {
            return new SAS(side1, side2, includedAngle, unit);
        }

        /**
         * Create an ASA/AAS triangle area calculator from two angles and the opposite side a.
         *
         * @param aOppositeAlpha length of side a opposite angle alpha, > 0
         * @param alpha angle alpha
         * @param beta angle beta
         * @param unit angle unit (degrees or radians)
         * @return a TriangleArea for ASA/AAS
         * @throws InvalidTriangleException if inputs are invalid or angles are not consistent
         */
        public static TriangleArea ofTwoAnglesAndOppositeSide(double aOppositeAlpha, double alpha, double beta, AngleUnit unit) {
            return new TwoAnglesAndOppositeSide(aOppositeAlpha, alpha, beta, unit);
        }

        /**
         * Create a right-triangle area calculator from the two legs.
         *
         * @param legA length of leg a, > 0
         * @param legB length of leg b, > 0
         * @return a TriangleArea for a right triangle from two legs
         * @throws InvalidTriangleException if inputs are invalid
         */
        public static TriangleArea ofRightLegs(double legA, double legB) {
            return new RightTriangleLegs(legA, legB);
        }

        /**
         * Create a right-triangle area calculator from the hypotenuse and one leg.
         *
         * @param hypotenuse the hypotenuse length, > 0
         * @param leg one leg length, 0 < leg < hypotenuse
         * @return a TriangleArea for a right triangle from hypotenuse and a leg
         * @throws InvalidTriangleException if inputs are invalid or violate right-triangle constraints
         */
        public static TriangleArea ofRightHypotenuseAndLeg(double hypotenuse, double leg) {
            return new RightTriangleHypotenuseLeg(hypotenuse, leg);
        }

        /**
         * Create a triangle area calculator from base and height.
         *
         * @param base base length, > 0
         * @param height height, > 0
         * @return a TriangleArea for base-height
         * @throws InvalidTriangleException if inputs are invalid
         */
        public static TriangleArea ofBaseAndHeight(double base, double height) {
            return new BaseHeight(base, height);
        }

        /**
         * Create a triangle area calculator from the coordinates of three points.
         *
         * @param x1 x of first point
         * @param y1 y of first point
         * @param x2 x of second point
         * @param y2 y of second point
         * @param x3 x of third point
         * @param y3 y of third point
         * @return a TriangleArea using the shoelace formula
         * @throws InvalidTriangleException if computed area is not positive (points collinear or invalid)
         */
        public static TriangleArea ofCoordinates(double x1, double y1, double x2, double y2, double x3, double y3) {
            return new Coordinates(x1, y1, x2, y2, x3, y3);
        }
    }

    /**
     * Implementation of Heron's formula for SSS triangles.
     */
    private static final class SSS implements TriangleArea {
        private final double a, b, c;

        /**
         * Construct with three sides. Validates finiteness, positivity and triangle inequality.
         *
         * @param a side a, > 0
         * @param b side b, > 0
         * @param c side c, > 0
         * @throws InvalidTriangleException if validation fails
         */
        SSS(double a, double b, double c) {
            Validators.requireFinite("a", a);
            Validators.requireFinite("b", b);
            Validators.requireFinite("c", c);
            Validators.requirePositive("a", a);
            Validators.requirePositive("b", b);
            Validators.requirePositive("c", c);
            Validators.requireTriangleInequality(a, b, c);
            this.a = a; this.b = b; this.c = c;
        }

        /**
         * Compute area using Heron's formula with a numerically safe radicand.
         *
         * @return area in square units
         * @throws InvalidTriangleException if the resulting area is not positive
         */
        public double area() {
            double[] s = {a, b, c};
            Arrays.sort(s);
            double x = s[0], y = s[1], z = s[2];
            double semi = (x + y + z) / 2.0;
            double radicand = Math.max(0.0, semi * (semi - x) * (semi - y) * (semi - z));
            double area = Math.sqrt(radicand);
            Validators.requirePositiveArea(area);
            return area;
        }
    }

    /**
     * SAS triangle: two sides and the included angle.
     */
    private static final class SAS implements TriangleArea {
        private final double a, b, angleRad;

        /**
         * Construct from two sides and the included angle.
         *
         * @param a first side, > 0
         * @param b second side, > 0
         * @param includedAngle included angle between a and b
         * @param unit angle unit for the included angle
         * @throws InvalidTriangleException if inputs are invalid or angle not in (0, pi)
         */
        SAS(double a, double b, double includedAngle, AngleUnit unit) {
            Validators.requireFinite("side1", a);
            Validators.requireFinite("side2", b);
            Validators.requireFinite("includedAngle", includedAngle);
            Validators.requirePositive("side1", a);
            Validators.requirePositive("side2", b);
            double rad = Angles.toRadians(includedAngle, unit);
            Validators.requireAngleOpen("includedAngle", rad);
            this.a = a; this.b = b; this.angleRad = rad;
        }

        /**
         * Compute area via 0.5 * a * b * sin(C).
         *
         * @return area in square units
         * @throws InvalidTriangleException if the resulting area is not positive
         */
        public double area() {
            double area = 0.5 * a * b * Math.sin(angleRad);
            Validators.requirePositiveArea(area);
            return area;
        }
    }

    /**
     * ASA/AAS triangle: two angles and the side opposite one of them.
     */
    private static final class TwoAnglesAndOppositeSide implements TriangleArea {
        private final double a;
        private final double alphaRad;
        private final double betaRad;
        private final double gammaRad;

        /**
         * Construct from side a opposite alpha, plus two angles alpha and beta.
         * Gamma is derived as pi - alpha - beta.
         *
         * @param aOpp length of side a opposite alpha
         * @param alpha angle alpha
         * @param beta angle beta
         * @param unit unit of the provided angles
         * @throws InvalidTriangleException if any validation fails
         */
        TwoAnglesAndOppositeSide(double aOpp, double alpha, double beta, AngleUnit unit) {
            Validators.requireFinite("opposite side a", aOpp);
            Validators.requireFinite("alpha", alpha);
            Validators.requireFinite("beta", beta);
            Validators.requirePositive("opposite side a", aOpp);

            double aRad = Angles.toRadians(alpha, unit);
            double bRad = Angles.toRadians(beta, unit);
            Validators.requireAngleOpen("alpha", aRad);
            Validators.requireAngleOpen("beta", bRad);
            Validators.requireAnglesSumLessThanPi(aRad, bRad);

            double gRad = Math.PI - aRad - bRad;
            Validators.requireAngleOpen("gamma", gRad);

            this.a = aOpp;
            this.alphaRad = aRad;
            this.betaRad = bRad;
            this.gammaRad = gRad;
        }

        /**
         * Compute area using the law of sines to derive the other sides,
         * then the SAS formula.
         *
         * @return area in square units
         * @throws InvalidTriangleException if the configuration is invalid or degenerate
         */
        public double area() {
            double sinAlpha = Math.sin(alphaRad);
            if (Math.abs(sinAlpha) <= Numbers.EPS) {
                throw new InvalidTriangleException("Invalid configuration: sin(alpha) ~ 0");
            }
            // Law of sines to get the other sides, then SAS for area
            double b = a * Math.sin(betaRad)  / sinAlpha;
            double c = a * Math.sin(gammaRad) / sinAlpha;
            Validators.requirePositive("derived side b", b);
            Validators.requirePositive("derived side c", c);
            double area = 0.5 * b * c * Math.sin(alphaRad);
            Validators.requirePositiveArea(area);
            return area;
        }
    }

    /**
     * Right triangle specified by its two perpendicular legs.
     */
    private static final class RightTriangleLegs implements TriangleArea {
        private final double a, b;

        /**
         * Construct from two positive legs.
         *
         * @param a leg a, > 0
         * @param b leg b, > 0
         * @throws InvalidTriangleException if inputs are invalid
         */
        RightTriangleLegs(double a, double b) {
            Validators.requireFinite("leg a", a);
            Validators.requireFinite("leg b", b);
            Validators.requirePositive("leg a", a);
            Validators.requirePositive("leg b", b);
            this.a = a; this.b = b;
        }

        /**
         * Compute area via 0.5 * a * b.
         *
         * @return area in square units
         * @throws InvalidTriangleException if the resulting area is not positive
         */
        public double area() {
            double area = 0.5 * a * b;
            Validators.requirePositiveArea(area);
            return area;
        }
    }

    /**
     * Right triangle specified by hypotenuse and one leg.
     */
    private static final class RightTriangleHypotenuseLeg implements TriangleArea {
        private final double h, l;

        /**
         * Construct from hypotenuse and a leg. Requires leg < hypotenuse.
         *
         * @param hypotenuse hypotenuse, > 0
         * @param leg leg, 0 < leg < hypotenuse
         * @throws InvalidTriangleException if inputs are invalid or violate constraints
         */
        RightTriangleHypotenuseLeg(double hypotenuse, double leg) {
            Validators.requireFinite("hypotenuse", hypotenuse);
            Validators.requireFinite("leg", leg);
            Validators.requirePositive("hypotenuse", hypotenuse);
            Validators.requirePositive("leg", leg);
            if (!(leg + Numbers.EPS < hypotenuse)) {
                throw new InvalidTriangleException("For a right triangle, leg must be strictly less than hypotenuse");
            }
            this.h = hypotenuse;
            this.l = leg;
        }

        /**
         * Compute area by reconstructing the other leg using Pythagoras, then 0.5*l*otherLeg.
         *
         * @return area in square units
         * @throws InvalidTriangleException if inputs are invalid or degenerate
         */

        public double area() {
            double otherLegSq = h * h - l * l;
            if (otherLegSq <= Numbers.EPS) {
                throw new InvalidTriangleException("Invalid right triangle: leg must be strictly less than hypotenuse");
            }
            double otherLeg = Math.sqrt(otherLegSq);
            double area = 0.5 * l * otherLeg;
            Validators.requirePositiveArea(area);
            return area;
        }
    }

    /**
     * Triangle specified by base and corresponding height.
     */
    private static final class BaseHeight implements TriangleArea {
        private final double base, height;

        /**
         * Construct from base and height.
         *
         * @param base base length, > 0
         * @param height height, > 0
         * @throws InvalidTriangleException if inputs are invalid
         */
        BaseHeight(double base, double height) {
            Validators.requireFinite("base", base);
            Validators.requireFinite("height", height);
            Validators.requirePositive("base", base);
            Validators.requirePositive("height", height);
            this.base = base; this.height = height;
        }

        /**
         * Compute area via 0.5 * base * height.
         *
         * @return area in square units
         * @throws InvalidTriangleException if the resulting area is not positive
         */
        public double area() {
            double area = 0.5 * base * height;
            Validators.requirePositiveArea(area);
            return area;
        }
    }

    /**
     * Triangle specified by the coordinates of its three vertices (shoelace formula).
     */
    private static final class Coordinates implements TriangleArea {
        private final double x1, y1, x2, y2, x3, y3;

        /**
         * Construct from three points' coordinates.
         *
         * @param x1 x of first point
         * @param y1 y of first point
         * @param x2 x of second point
         * @param y2 y of second point
         * @param x3 x of third point
         * @param y3 y of third point
         * @throws InvalidTriangleException if any coordinate is non-finite
         */
        Coordinates(double x1, double y1, double x2, double y2, double x3, double y3) {
            Validators.requireFinite("x1", x1);
            Validators.requireFinite("y1", y1);
            Validators.requireFinite("x2", x2);
            Validators.requireFinite("y2", y2);
            Validators.requireFinite("x3", x3);
            Validators.requireFinite("y3", y3);
            this.x1 = x1; this.y1 = y1;
            this.x2 = x2; this.y2 = y2;
            this.x3 = x3; this.y3 = y3;
        }

        /**
         * Compute area via the shoelace determinant.
         *
         * @return area in square units
         * @throws InvalidTriangleException if the resulting area is not positive (collinear points)
         */
        public double area() {
            double area = Math.abs(
                x1 * (y2 - y3) +
                x2 * (y3 - y1) +
                x3 * (y1 - y2)
            ) * 0.5;
            Validators.requirePositiveArea(area);
            return area;
        }
    }

    /**
     * Numeric helpers and constants.
     */
    private static final class Numbers {
        /**
         * Tolerance used for floating-point comparisons and positive-area checks.
         */
        static final double EPS = 1e-12;

        /**
         * Relative comparison suitable for values near zero and large magnitudes.
         *
         * @param a first value
         * @param b second value
         * @param eps relative tolerance
         * @return true if a and b are approximately equal under the given tolerance
         */
        static boolean almostEqual(double a, double b, double eps) {
            return Math.abs(a - b) <= eps * Math.max(1.0, Math.max(Math.abs(a), Math.abs(b)));
        }
    }

    /**
     * Angle utilities.
     */
    private static final class Angles {
        /**
         * Convert an angle from the specified unit to radians. Degrees are normalized to [0, 360) first.
         *
         * @param angle the input angle in the given unit
         * @param unit the unit of the input angle
         * @return the angle in radians
         */
        static double toRadians(double angle, AngleUnit unit) {
            if (unit == AngleUnit.DEGREES) {
                double a = ((angle % 360) + 360) % 360; // [0,360)
                return Math.toRadians(a);
            }
            return angle;
        }
    }

    /**
     * Centralized validation routines used by the calculators.
     */
    private static final class Validators {
        /**
         * Ensure a value is finite.
         *
         * @param name parameter name for error messages
         * @param value the numeric value to check
         * @throws InvalidTriangleException if the value is not finite
         */
        static void requireFinite(String name, double value) {
            if (!Double.isFinite(value)) {
                throw new InvalidTriangleException(name + " must be finite");
            }
        }

        /**
         * Ensure a value is strictly positive.
         *
         * @param name parameter name for error messages
         * @param value the numeric value to check
         * @throws InvalidTriangleException if the value is not > 0
         */
        static void requirePositive(String name, double value) {
            if (!(value > 0.0)) {
                throw new InvalidTriangleException(name + " must be > 0");
            }
        }

        /**
         * Ensure an angle in radians is in the open interval (0, pi).
         *
         * @param name parameter name for error messages
         * @param angleRad angle in radians
         * @throws InvalidTriangleException if angle is not in (0, pi)
         */
        static void requireAngleOpen(String name, double angleRad) {
            if (!(angleRad > 0.0 && angleRad < Math.PI)) {
                throw new InvalidTriangleException(name + " (radians) must be in (0, pi)");
            }
        }

        /**
         * Ensure two angles sum to less than pi (i.e., the third angle is positive).
         *
         * @param aRad first angle (radians)
         * @param bRad second angle (radians)
         * @throws InvalidTriangleException if the sum is not < pi
         */
        static void requireAnglesSumLessThanPi(double aRad, double bRad) {
            if (!(aRad + bRad < Math.PI)) {
                throw new InvalidTriangleException("Sum of two angles must be < pi");
            }
        }

        /**
         * Ensure the triangle inequality holds for three sides.
         *
         * @param a side a
         * @param b side b
         * @param c side c
         * @throws InvalidTriangleException if the inequality is violated
         */
        static void requireTriangleInequality(double a, double b, double c) {
            double[] s = {a, b, c};
            Arrays.sort(s);
            if (!(s[0] + s[1] > s[2])) {
                throw new InvalidTriangleException("Triangle inequality violated");
            }
        }

        /**
         * Ensure a computed area is strictly positive within tolerance.
         *
         * @param area computed area
         * @throws InvalidTriangleException if area <= EPS
         */
        static void requirePositiveArea(double area) {
            if (!(area > Numbers.EPS)) {
                throw new InvalidTriangleException("Area must be > 0");
            }
        }
    }

    /**
     * Console utilities for robust input and formatted output.
     */
    private static final class Console {
        /**
         * Read an integer within the given inclusive range, re-prompting on invalid input.
         *
         * @param sc scanner to read from
         * @param prompt text to display before reading
         * @param min minimum acceptable value
         * @param max maximum acceptable value
         * @return the validated integer
         */
        static int readIntInRange(java.util.Scanner sc, String prompt, int min, int max) {
            while (true) {
                System.out.print(prompt);
                String line = sc.nextLine().trim();
                try {
                    int v = Integer.parseInt(line);
                    if (v < min || v > max) {
                        System.out.println("Enter an integer in [" + min + ", " + max + "].");
                        continue;
                    }
                    return v;
                } catch (NumberFormatException e) {
                    System.out.println("Enter a valid integer.");
                }
            }
        }

        /**
         * Read a finite double value, re-prompting as needed.
         *
         * @param sc scanner to read from
         * @param label label to display
         * @return the parsed finite double
         */
        static double readDouble(java.util.Scanner sc, String label) {
            while (true) {
                System.out.print(label + ": ");
                String line = sc.nextLine().trim();
                try {
                    double d = Double.parseDouble(line);
                    if (!Double.isFinite(d)) {
                        System.out.println("Enter a finite number.");
                        continue;
                    }
                    return d;
                } catch (NumberFormatException e) {
                    System.out.println("Enter a valid number.");
                }
            }
        }

        /**
         * Read a strictly positive double value.
         *
         * @param sc scanner
         * @param label label to display
         * @return the validated positive value
         */
        static double readPositive(java.util.Scanner sc, String label) {
            while (true) {
                double v = readDouble(sc, label);
                if (v > 0.0) return v;
                System.out.println(label + " must be > 0.");
            }
        }

        /**
         * Read the desired angle unit from the console.
         *
         * @param sc scanner
         * @return the selected {@link AngleUnit}
         */
        static AngleUnit readAngleUnit(java.util.Scanner sc) {
            System.out.println("Angle unit: 1) DEGREES  2) RADIANS");
            int v = readIntInRange(sc, "Choose 1 or 2: ", 1, 2);
            return v == 1 ? AngleUnit.DEGREES : AngleUnit.RADIANS;
        }

        /**
         * Compute and print an area, catching validation errors.
         *
         * @param label label to print with the area
         * @param t triangle area calculator
         */
        static void printArea(String label, TriangleArea t) {
            try {
                double area = t.area();
                System.out.printf("%s = %.9f%n", label, area);
            } catch (IllegalArgumentException ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    /**
     * Handle menu option 1: three sides (SSS).
     *
     * @param sc scanner
     */
    private static void handleSSS(java.util.Scanner sc) {
        double a = Console.readPositive(sc, "Side a");
        double b = Console.readPositive(sc, "Side b");
        double c = Console.readPositive(sc, "Side c");
        Console.printArea("Area", Triangles.ofSSS(a, b, c));
    }

    /**
     * Handle menu option 2: two sides and included angle (SAS).
     *
     * @param sc scanner
     */
    private static void handleSAS(java.util.Scanner sc) {
        double a = Console.readPositive(sc, "Side 1");
        double b = Console.readPositive(sc, "Side 2");
        AngleUnit unit = Console.readAngleUnit(sc);
        double angle = Console.readDouble(sc, "Included angle (" + (unit == AngleUnit.DEGREES ? "degrees" : "radians") + ")");
        Console.printArea("Area", Triangles.ofSAS(a, b, angle, unit));
    }

    /**
     * Handle menu option 3: two angles and opposite side (ASA/AAS).
     *
     * @param sc scanner
     */
    private static void handleTwoAnglesOppositeSide(java.util.Scanner sc) {
        double a = Console.readPositive(sc, "Side a (opposite alpha)");
        AngleUnit unit = Console.readAngleUnit(sc);
        double alpha = Console.readDouble(sc, "Alpha (" + (unit == AngleUnit.DEGREES ? "degrees" : "radians") + ")");
        double beta  = Console.readDouble(sc, "Beta ("  + (unit == AngleUnit.DEGREES ? "degrees" : "radians") + ")");
        Console.printArea("Area", Triangles.ofTwoAnglesAndOppositeSide(a, alpha, beta, unit));
    }

    /**
     * Handle menu option 4: right triangle via two legs.
     *
     * @param sc scanner
     */
    private static void handleRightLegs(java.util.Scanner sc) {
        double a = Console.readPositive(sc, "Leg a");
        double b = Console.readPositive(sc, "Leg b");
        Console.printArea("Area", Triangles.ofRightLegs(a, b));
    }

    /**
     * Handle menu option 5: right triangle via hypotenuse and one leg.
     *
     * @param sc scanner
     */
    private static void handleRightHypotenuseLeg(java.util.Scanner sc) {
        double h = Console.readPositive(sc, "Hypotenuse");
        double l = Console.readPositive(sc, "Leg");
        Console.printArea("Area", Triangles.ofRightHypotenuseAndLeg(h, l));
    }

    /**
     * Handle menu option 6: triangle from coordinates.
     *
     * @param sc scanner
     */
    private static void handleCoordinates(java.util.Scanner sc) {
        double x1 = Console.readDouble(sc, "x1");
        double y1 = Console.readDouble(sc, "y1");
        double x2 = Console.readDouble(sc, "x2");
        double y2 = Console.readDouble(sc, "y2");
        double x3 = Console.readDouble(sc, "x3");
        double y3 = Console.readDouble(sc, "y3");
        Console.printArea("Area", Triangles.ofCoordinates(x1, y1, x2, y2, x3, y3));
    }

    /**
     * Handle menu option 7: base and height.
     *
     * @param sc scanner
     */
    private static void handleBaseHeight(java.util.Scanner sc) {
        double base = Console.readPositive(sc, "Base");
        double height = Console.readPositive(sc, "Height");
        Console.printArea("Area", Triangles.ofBaseAndHeight(base, height));
    }

    /**
     * Run the interactive text menu until the user exits.
     */
    private static void runMenu() {
        try (java.util.Scanner sc = new java.util.Scanner(System.in)) {
            sc.useLocale(java.util.Locale.US);
            while (true) {
                System.out.println("Triangle Area Calculator");
                System.out.println("------------------------");
                System.out.println("1) Three sides (SSS)");
                System.out.println("2) Two sides + included angle (SAS)");
                System.out.println("3) Two angles + opposite side (ASA/AAS)");
                System.out.println("4) Right triangle: two legs");
                System.out.println("5) Right triangle: hypotenuse + one leg");
                System.out.println("6) Coordinates of three points");
                System.out.println("7) Base + height");
                System.out.println("8) Run tests");
                System.out.println("0) Exit");
                int choice = Console.readIntInRange(sc, "Select option [0-8]: ", 0, 8);
                switch (choice) {
                    case 1: handleSSS(sc); break;
                    case 2: handleSAS(sc); break;
                    case 3: handleTwoAnglesOppositeSide(sc); break;
                    case 4: handleRightLegs(sc); break;
                    case 5: handleRightHypotenuseLeg(sc); break;
                    case 6: handleCoordinates(sc); break;
                    case 7: handleBaseHeight(sc); break;
                    case 8: runSelfTests(); break;
                    case 0: return;
                }
                System.out.println();
            }
        }
    }

    /**
     * Minimal ad-hoc test harness printing PASS/FAIL lines and a summary.
     * (I didn't want to set up a full testing framework that might not work on the online compiler.)
     */
    private static final class Tests {
        private int run = 0;
        private int passed = 0;

        /**
         * Assert approximate floating-point equality.
         *
         * @param name test name
         * @param expected expected value
         * @param actual actual value
         * @param eps relative tolerance
         */
        void assertAlmostEquals(String name, double expected, double actual, double eps) {
            run++;
            if (Numbers.almostEqual(expected, actual, eps)) {
                passed++;
                System.out.println("PASS: " + name + "  expected=" + expected + " actual=" + actual);
            } else {
                System.out.println("FAIL: " + name + "  expected=" + expected + " actual=" + actual);
            }
        }

        /**
         * Assert that the given runnable throws an IllegalArgumentException.
         *
         * @param name test name
         * @param r runnable expected to throw
         */
        void assertThrows(String name, Runnable r) {
            run++;
            boolean thrown = false;
            try {
                r.run();
            } catch (IllegalArgumentException ex) {
                thrown = true;
            } catch (Throwable t) {
                System.out.println("FAIL: " + name + "  unexpected exception type: " + t);
                return;
            }
            if (thrown) {
                passed++;
                System.out.println("PASS: " + name + "  threw IllegalArgumentException as expected");
            } else {
                System.out.println("FAIL: " + name + "  expected IllegalArgumentException but none thrown");
            }
        }

        /**
         * Print a summary of test results.
         */
        void summary() {
            System.out.println("==================================================");
            System.out.println("Tests run: " + run + ", Passed: " + passed + ", Failed: " + (run - passed));
        }
    }

    /**
     * Run the self-tests and print a summary.
     */
    private static void runSelfTests() {
        final double EPS = 1e-9;
        Tests t = new Tests();

        t.assertAlmostEquals("SSS 3-4-5", 6.0, Triangles.ofSSS(3, 4, 5).area(), EPS);
        t.assertThrows("SSS degenerate 1,2,3", () -> Triangles.ofSSS(1, 2, 3).area());
        t.assertThrows("SSS invalid negative", () -> Triangles.ofSSS(-1, 2, 3).area());

        double sasExpected = 0.5 * 5 * 7 * Math.sin(Math.toRadians(60));
        t.assertAlmostEquals("SAS 5,7,60deg", sasExpected, Triangles.ofSAS(5, 7, 60, AngleUnit.DEGREES).area(), EPS);
        t.assertAlmostEquals("SAS 5,7,pi/3rad", sasExpected, Triangles.ofSAS(5, 7, Math.PI / 3.0, AngleUnit.RADIANS).area(), EPS);
        t.assertThrows("SAS angle 0", () -> Triangles.ofSAS(5, 7, 0, AngleUnit.DEGREES).area());
        t.assertThrows("SAS angle 180", () -> Triangles.ofSAS(5, 7, 180, AngleUnit.DEGREES).area());

        double asaExpected = 12.5 * Math.sqrt(3.0);
        t.assertAlmostEquals("ASA/AAS a=5, A=30°, B=60°", asaExpected,
                Triangles.ofTwoAnglesAndOppositeSide(5, 30, 60, AngleUnit.DEGREES).area(), EPS);
        t.assertThrows("ASA/AAS angles sum >= 180°",
                () -> Triangles.ofTwoAnglesAndOppositeSide(5, 100, 80, AngleUnit.DEGREES).area());

        t.assertAlmostEquals("Right legs 3,4", 6.0, Triangles.ofRightLegs(3, 4).area(), EPS);
        t.assertAlmostEquals("Right hyp=13,leg=5", 30.0, Triangles.ofRightHypotenuseAndLeg(13, 5).area(), EPS);
        t.assertThrows("Right hyp<=leg", () -> Triangles.ofRightHypotenuseAndLeg(5, 5).area());

        t.assertAlmostEquals("Coordinates (0,0),(4,0),(0,3)", 6.0,
                Triangles.ofCoordinates(0,0, 4,0, 0,3).area(), EPS);
        t.assertThrows("Coordinates collinear", () -> Triangles.ofCoordinates(0,0, 1,1, 2,2).area());

        t.assertAlmostEquals("BaseHeight 10,4", 20.0, Triangles.ofBaseAndHeight(10, 4).area(), EPS);
        t.assertThrows("BaseHeight invalid", () -> Triangles.ofBaseAndHeight(-10, 4).area());

        // Edge cases
        t.assertThrows("SSS near-degenerate 1,1e-9,1+1e-9", () -> Triangles.ofSSS(1.0, 1e-9, 1.0 + 1e-9).area());
        t.assertThrows("SAS tiny angle ~1e-13 rad", () -> Triangles.ofSAS(3, 4, 1e-13, AngleUnit.RADIANS).area());
        t.assertThrows("Right hyp approx equal leg (tolerance)", () -> Triangles.ofRightHypotenuseAndLeg(5.0 + 0.5e-12, 5.0).area());

        t.summary();
    }

    /**
     * Program entry point. Launches the interactive menu.
     *
     * @param args ignored
     */
    public static void main(String[] args) {
        runMenu();
    }
}
