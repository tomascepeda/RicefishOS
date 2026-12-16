package ar.ricefish.bridge;
import java.math.*;
/** Bounded decimal arithmetic; no expression evaluation engine or floating point rounding. */
public final class CalculatorMath {
    private static final MathContext MC=new MathContext(16,RoundingMode.HALF_EVEN);
    private CalculatorMath(){}
    public static BigDecimal apply(BigDecimal a,String op,BigDecimal b){
        BigDecimal v=switch(op){case "+"->a.add(b,MC);case "-"->a.subtract(b,MC);case "×"->a.multiply(b,MC);case "÷"->a.divide(b,MC);default->throw new IllegalArgumentException("operator");};
        return bounded(v);
    }
    public static BigDecimal percent(BigDecimal n){return bounded(n.movePointLeft(2));}
    private static BigDecimal bounded(BigDecimal n){
        if(n.abs().compareTo(new BigDecimal("9999999999999999"))>0)throw new ArithmeticException("range");
        return n.setScale(Math.min(12,Math.max(0,n.scale())),RoundingMode.HALF_EVEN).stripTrailingZeros();
    }
    public static String display(BigDecimal n){return bounded(n).toPlainString();}
}
