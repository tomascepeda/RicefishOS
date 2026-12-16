package ar.ricefish.bridge;
/** Approximate net active energy from reference METs, not measured expenditure.
 * 2024 Adult Compendium codes 17190 and 12030. Adult reference assumptions only.
 */
public final class EnergyEstimate {
    private EnergyEstimate(){}
    public static boolean validWeight(double kg){return Double.isFinite(kg)&&kg>=30&&kg<=250;}
    public static int kcal(String kind,double kg,long activeSeconds){
        if(!validWeight(kg)||activeSeconds<1||activeSeconds>3600)return -1;
        double met="walking".equals(kind)?3.8:"running".equals(kind)?8.5:0;
        if(met==0)return -1;
        return (int)Math.round((met-1)*3.5*kg/200*activeSeconds/60.0);
    }
}
