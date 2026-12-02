package ru.rsreu.ecdh;

import java.math.BigInteger;

/** Проверка кривой и три математические операции над её точками. */
public class EllipticCurve {
    private static final BigInteger TWO = BigInteger.valueOf(2);
    private static final BigInteger THREE = BigInteger.valueOf(3);
    private static final BigInteger FOUR = BigInteger.valueOf(4);
    private static final BigInteger TWENTY_SEVEN = BigInteger.valueOf(27);

    private final BigInteger a;
    private final BigInteger b;
    private final BigInteger p;

    public EllipticCurve(BigInteger a, BigInteger b, BigInteger p) {
        if (a == null || b == null || p == null || p.compareTo(THREE) <= 0
                || !p.isProbablePrime(40)) {
            throw new IllegalArgumentException("p должно быть простым числом больше 3.");
        }
        this.a = a.mod(p);
        this.b = b.mod(p);
        this.p = p;

        // 4a^3 + 27b^2 != 0 (mod p) - кривая не должна быть вырожденной.
        BigInteger discriminant = FOUR.multiply(this.a.pow(3))
                .add(TWENTY_SEVEN.multiply(this.b.pow(2))).mod(p);
        if (discriminant.signum() == 0) {
            throw new IllegalArgumentException("Кривая вырождена: (4a^3 + 27b^2) mod p = 0.");
        }
    }

    public BigInteger getDiscriminant() {
        return FOUR.multiply(a.pow(3)).add(TWENTY_SEVEN.multiply(b.pow(2))).mod(p);
    }

    public boolean isOnCurve(ECPoint point) {
        if (point == null) return false;
        if (point.isInfinity()) return true;
        BigInteger left = point.y().pow(2).mod(p);
        BigInteger right = point.x().pow(3).add(a.multiply(point.x()))
                .add(b).mod(p);
        return left.equals(right);
    }

    /** P + Q; отдельно обрабатывает O, противоположные точки и случай P = Q. */
    public ECPoint addPoints(ECPoint first, ECPoint second, StringBuilder steps) {
        checkPoint(first);
        checkPoint(second);

        if (first.isInfinity()) {
            log(steps, "O + " + second + " = " + second + "\n");
            return second;
        }
        if (second.isInfinity()) {
            log(steps, first + " + O = " + first + "\n");
            return first;
        }
        if (first.equals(second)) {
            return doublePoint(first, steps);
        }
        if (first.x().equals(second.x())) {
            log(steps, first + " + " + second + " = O (противоположные точки)\n");
            return ECPoint.INFINITY;
        }

        // lambda = (y2 - y1) * (x2 - x1)^(-1) mod p.
        BigInteger numerator = second.y().subtract(first.y()).mod(p);
        BigInteger denominator = second.x().subtract(first.x()).mod(p);
        BigInteger inverse = denominator.modInverse(p);
        BigInteger lambda = numerator.multiply(inverse).mod(p);

        log(steps, "Сложение " + first + " + " + second + "\n");
        log(steps, "  Числитель: (" + second.y() + " - " + first.y() + ") mod " + p + " = " + numerator + "\n");
        log(steps, "  Знаменатель: (" + second.x() + " - " + first.x() + ") mod " + p + " = " + denominator + "\n");
        log(steps, "  Обратное к " + denominator + " по mod " + p + " = " + inverse + "\n");
        log(steps, "  lambda = (" + numerator + " * " + inverse + ") mod " + p + " = " + lambda + "\n");
        return calculateResult(first, second, lambda, steps);
    }

    /** 2P; использует формулу наклона касательной. */
    public ECPoint doublePoint(ECPoint point, StringBuilder steps) {
        checkPoint(point);
        if (point.isInfinity()) {
            log(steps, "2O = O\n");
            return ECPoint.INFINITY;
        }
        if (point.y().mod(p).signum() == 0) {
            log(steps, "2" + point + " = O, поскольку y = 0\n");
            return ECPoint.INFINITY;
        }

        // lambda = (3x2 + a) * (2y)^(-1) mod p.
        BigInteger numerator = THREE.multiply(point.x().pow(2)).add(a).mod(p);
        BigInteger denominator = TWO.multiply(point.y()).mod(p);
        BigInteger inverse = denominator.modInverse(p);
        BigInteger lambda = numerator.multiply(inverse).mod(p);

        log(steps, "Удвоение 2 * " + point + "\n");
        log(steps, "  Числитель: (3 * " + point.x() + "2 + " + a + ") mod " + p + " = " + numerator + "\n");
        log(steps, "  Знаменатель: (2 * " + point.y() + ") mod " + p + " = " + denominator + "\n");
        log(steps, "  Обратное к " + denominator + " по mod " + p + " = " + inverse + "\n");
        log(steps, "  lambda = (" + numerator + " × " + inverse + ") mod " + p + " = " + lambda + "\n");
        return calculateResult(point, point, lambda, steps);
    }

    private ECPoint calculateResult(ECPoint first, ECPoint second,
                                    BigInteger lambda, StringBuilder steps) {
        BigInteger x = lambda.pow(2).subtract(first.x()).subtract(second.x()).mod(p);
        BigInteger y = lambda.multiply(first.x().subtract(x)).subtract(first.y()).mod(p);
        ECPoint result = new ECPoint(x, y);
        log(steps, "  x3 = (" + lambda + "^2 - " + first.x() + " - " + second.x() + ") mod " + p + " = " + x + "\n");
        log(steps, "  y3 = (" + lambda + " * (" + first.x() + " - " + x + ") - " + first.y() + ") mod " + p + " = " + y + "\n");
        log(steps, "  Результат: " + result + "\n");
        return result;
    }

    /** kP по алгоритму Double-and-Add (биты слева направо). */
    public ECPoint multiplyPoint(ECPoint point, BigInteger scalar, StringBuilder steps) {
        checkPoint(point);
        if (scalar == null || scalar.signum() <= 0) {
            throw new IllegalArgumentException("Секретное число должно быть положительным.");
        }
        ECPoint result = ECPoint.INFINITY;
        String bits = scalar.toString(2);
        log(steps, "Вычисляем " + scalar + " × " + point + "\n");
        log(steps, "Двоичное представление " + scalar + ": " + bits + "\n\n");

        for (int i = 0; i < bits.length(); i++) {
            char bit = bits.charAt(i);
            log(steps, "Шаг " + (i + 1) + ": бит " + bit + "\n");
            result = doublePoint(result, steps);
            if (bit == '1') {
                result = addPoints(result, point, steps);
            } else {
                log(steps, "  Бит 0: прибавление исходной точки не выполняется\n");
            }
            log(steps, "  Накопленная точка: " + result + "\n\n");
        }
        log(steps, "Ответ: " + result + "\n");
        return result;
    }

    private void checkPoint(ECPoint point) {
        if (!isOnCurve(point)) {
            throw new IllegalArgumentException("Точка " + point + " не принадлежит кривой.");
        }
        if (!point.isInfinity() && (point.x().signum() < 0 || point.x().compareTo(p) >= 0
                || point.y().signum() < 0 || point.y().compareTo(p) >= 0)) {
            throw new IllegalArgumentException("Координаты точки должны быть от 0 до p - 1.");
        }
    }

    private static void log(StringBuilder steps, String message) {
        if (steps != null) steps.append(message);
    }
}
