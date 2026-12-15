package services;
import java.math.*;
import java.util.*;
import model.FacturaPdf;

/** Acepta exclusivamente diferencias justificadas por redondeo monetario. */
public final class ConciliacionIvaPdf {
 private static final BigDecimal CENTAVO=new BigDecimal("0.01");
 private static BigDecimal exacto(FacturaPdf.Linea l){return l.importe.multiply(l.alicuota.movePointLeft(2));}
 private static BigDecimal money(BigDecimal v,RoundingMode modo){return v.setScale(2,modo);}
 public static boolean lineaValida(FacturaPdf.Linea l){
  BigDecimal informado=l.totalConIva.subtract(l.importe), exacto=exacto(l);
  return informado.compareTo(money(exacto,RoundingMode.HALF_UP))==0 || informado.compareTo(money(exacto,RoundingMode.HALF_DOWN))==0;
 }
 public static BigDecimal ajuste(FacturaPdf f){
  BigDecimal detalle=BigDecimal.ZERO;
  for(var l:f.lineas)detalle=detalle.add(l.totalConIva.subtract(l.importe));
  return f.iva.subtract(detalle);
 }
 public static boolean valida(FacturaPdf f){
  BigDecimal exacto=BigDecimal.ZERO, redondeado=BigDecimal.ZERO, desviacion=BigDecimal.ZERO;
  Set<BigDecimal> tasas=new HashSet<>();
  for(var l:f.lineas){
   if(!lineaValida(l))return false;
   BigDecimal e=exacto(l), r=money(e,RoundingMode.HALF_UP);
   exacto=exacto.add(e);redondeado=redondeado.add(r);
   desviacion=desviacion.add(r.subtract(l.totalConIva.subtract(l.importe)).abs());
   if("GRAVADO".equals(l.condicionFiscal))tasas.add(l.alicuota.stripTrailingZeros());
  }
  BigDecimal delta=ajuste(f);
  if(desviacion.compareTo(CENTAVO)>0)return false;
  if(delta.signum()==0)return true;
  return tasas.size()==1 && delta.abs().compareTo(CENTAVO)<=0 &&
   (f.iva.compareTo(redondeado)==0 || f.iva.compareTo(money(exacto,RoundingMode.HALF_UP))==0);
 }
 private ConciliacionIvaPdf(){}
}
