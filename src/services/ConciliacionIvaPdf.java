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
  // Si el comprobante informa el IVA por tasa, cotejar cada grupo completo:
  // aceptar suma de renglones, redondeo sobre base agrupada, o la suma
  // de redondeos HALF_UP/HALF_DOWN comprobados línea por línea.
  if(!f.ivaPorTasaPdf.isEmpty()){
   Map<BigDecimal,BigDecimal[]> grupos=new TreeMap<>();
   for(var l:f.lineas)if("GRAVADO".equals(l.condicionFiscal)){
    var a=grupos.computeIfAbsent(l.alicuota.stripTrailingZeros(),k->new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO});
    BigDecimal e=exacto(l);a[0]=a[0].add(e);a[1]=a[1].add(l.totalConIva.subtract(l.importe));a[2]=a[2].add(money(e,RoundingMode.HALF_UP));a[3]=a[3].add(money(e,RoundingMode.HALF_DOWN));
   }
   if(!grupos.keySet().equals(f.ivaPorTasaPdf.keySet()))return false;
   BigDecimal total=BigDecimal.ZERO;
   for(var e:grupos.entrySet()){BigDecimal informado=f.ivaPorTasaPdf.get(e.getKey());var a=e.getValue();
    if(informado.compareTo(a[1])!=0&&informado.compareTo(money(a[0],RoundingMode.HALF_UP))!=0&&informado.compareTo(money(a[0],RoundingMode.HALF_DOWN))!=0&&informado.compareTo(a[2])!=0&&informado.compareTo(a[3])!=0)return false;
    total=total.add(informado);
   }
   return total.compareTo(f.iva)==0;
  }
  if(desviacion.compareTo(CENTAVO)>0)return false;
  if(delta.signum()==0)return true;
  return tasas.size()==1 && delta.abs().compareTo(CENTAVO)<=0 &&
   (f.iva.compareTo(redondeado)==0 || f.iva.compareTo(money(exacto,RoundingMode.HALF_UP))==0);
 }
 private ConciliacionIvaPdf(){}
}
