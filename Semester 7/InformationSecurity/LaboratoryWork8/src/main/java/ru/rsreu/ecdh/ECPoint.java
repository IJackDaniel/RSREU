package ru.rsreu.ecdh;

import java.math.BigInteger;

/** Точка эллиптической кривой или специальная точка O. */
public record ECPoint(BigInteger x, BigInteger y) {
    public static final ECPoint INFINITY = new ECPoint(null, null);

    public ECPoint {
        if ((x == null) != (y == null)) {
            throw new IllegalArgumentException("Обе координаты должны быть заданы либо обе отсутствовать.");
        }
    }

    public boolean isInfinity() {
        return x == null;
    }

    @Override
    public String toString() {
        return isInfinity() ? "O (точка на бесконечности)" : "(" + x + ", " + y + ")";
    }
}
