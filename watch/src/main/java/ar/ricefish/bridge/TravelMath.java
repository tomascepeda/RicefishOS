package ar.ricefish.bridge;
import java.math.*;
import java.time.*;
public final class TravelMath {
    private TravelMath(){}
    public static BigDecimal amount(String value){
        if(value==null||!value.matches("[0-9]{1,9}([.,][0-9]{1,4})?"))throw new IllegalArgumentException("importe");
        return new BigDecimal(value.replace(',','.'));
    }
    public static BigDecimal tip(BigDecimal total,BigDecimal pct){
        if(total.signum()<0||pct.signum()<0||pct.compareTo(new BigDecimal("100"))>0)throw new IllegalArgumentException("propina");
        return total.multiply(pct).movePointLeft(2).setScale(2,RoundingMode.HALF_UP);
    }
    public static BigDecimal split(BigDecimal total,int people){if(people<1||people>100)throw new IllegalArgumentException("personas");return total.divide(BigDecimal.valueOf(people),2,RoundingMode.HALF_UP);}
    public static double unit(int kind,double n){
        if(!Double.isFinite(n)||Math.abs(n)>1e12)throw new IllegalArgumentException("valor");
        return switch(kind){
            case 0->n*9/5+32;case 1->(n-32)*5/9;case 2->n/1.609344;case 3->n*1.609344;
            case 4->n/0.45359237;case 5->n*0.45359237;case 6->n/2.54;case 7->n*2.54;
            case 8->n/1.609344;case 9->n*1.609344;case 10->n/3.785411784;case 11->n*3.785411784;
            default->throw new IllegalArgumentException("unidad");
        };
    }
    public static ZonedDateTime localAt(String date,String time,String zone){
        LocalDateTime local=LocalDateTime.of(LocalDate.parse(date),LocalTime.parse(time));ZoneId z=ZoneId.of(zone);
        if(z.getRules().getValidOffsets(local).size()!=1)throw new IllegalArgumentException("Hora ambigua o inexistente por cambio horario");
        return ZonedDateTime.of(local,z);
    }
}
