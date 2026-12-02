package ru.rsreu.ecdh;

import java.math.BigInteger;

/** Выполняет все четыре скалярных умножения протокола ECDH. */
public class DiffieHellmanService {
    public ExchangeResult exchange(EllipticCurve curve, ECPoint basePoint,
                                   BigInteger aliceSecret, BigInteger bobSecret) {
        if (!curve.isOnCurve(basePoint) || basePoint.isInfinity()) {
            throw new IllegalArgumentException("Базовая точка G должна принадлежать кривой и отличаться от O.");
        }
        if (aliceSecret.signum() <= 0 || bobSecret.signum() <= 0) {
            throw new IllegalArgumentException("Секретные числа должны быть положительными.");
        }
        StringBuilder alicePublicSteps = new StringBuilder();
        StringBuilder bobPublicSteps = new StringBuilder();
        StringBuilder aliceSharedSteps = new StringBuilder();
        StringBuilder bobSharedSteps = new StringBuilder();

        ECPoint alicePublic = curve.multiplyPoint(basePoint, aliceSecret, alicePublicSteps);
        ECPoint bobPublic = curve.multiplyPoint(basePoint, bobSecret, bobPublicSteps);
        if (alicePublic.isInfinity() || bobPublic.isInfinity()) {
            throw new IllegalArgumentException("Открытая точка стала O. Выберите другие секретные числа.");
        }

        // Алиса использует свой секрет и открытую точку Боба.
        ECPoint aliceShared = curve.multiplyPoint(bobPublic, aliceSecret, aliceSharedSteps);
        // Боб использует свой секрет и открытую точку Алисы.
        ECPoint bobShared = curve.multiplyPoint(alicePublic, bobSecret, bobSharedSteps);
        if (!aliceShared.equals(bobShared)) {
            throw new IllegalStateException("Общие секреты участников не совпали.");
        }
        if (aliceShared.isInfinity()) {
            throw new IllegalArgumentException("Получен общий секрет O. Выберите другие секретные числа.");
        }

        return new ExchangeResult(alicePublic, bobPublic, aliceShared, bobShared,
                alicePublicSteps.toString(), bobPublicSteps.toString(),
                aliceSharedSteps.toString(), bobSharedSteps.toString());
    }

    public record ExchangeResult(ECPoint alicePublic, ECPoint bobPublic,
                                 ECPoint aliceShared, ECPoint bobShared,
                                 String alicePublicSteps, String bobPublicSteps,
                                 String aliceSharedSteps, String bobSharedSteps) {
    }
}
