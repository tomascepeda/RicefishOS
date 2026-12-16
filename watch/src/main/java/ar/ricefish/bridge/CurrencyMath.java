package ar.ricefish.bridge;
import java.math.*;
public final class CurrencyMath {
    private CurrencyMath(){}
    public static BigDecimal convert(BigDecimal amount,BigDecimal from,BigDecimal to){
        if(amount.signum()<0||amount.compareTo(new BigDecimal("1000000000000"))>0||!validRate(from)||!validRate(to))throw new IllegalArgumentException("range");
        return amount.multiply(to,MathContext.DECIMAL128).divide(from,MathContext.DECIMAL128);
    }
    public static boolean validRate(BigDecimal r){return r!=null&&r.signum()>0&&r.compareTo(new BigDecimal("0.000000000001"))>=0&&r.compareTo(new BigDecimal("1000000000000"))<=0;}
}
