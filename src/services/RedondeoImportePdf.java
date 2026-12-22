package services;
import java.math.*;
import model.FacturaPdf;
/** No tolerancia global: las dos reglas solo difieren ante un empate exacto de medio centavo. */
public final class RedondeoImportePdf {
 private RedondeoImportePdf(){}
 public static final class ImporteInconsistente extends IllegalArgumentException {
  public ImporteInconsistente(String mensaje){super(mensaje);}
 }
 public static boolean valido(BigDecimal exacto,BigDecimal informado){
  if(exacto==null||informado==null||exacto.signum()<0||informado.signum()<0)return false;
  return exacto.setScale(2,RoundingMode.HALF_UP).compareTo(informado)==0 ||
         exacto.setScale(2,RoundingMode.HALF_DOWN).compareTo(informado)==0;
 }
 public static boolean importeValido(FacturaPdf.Linea l){
  if(l==null||l.cantidad==null||l.cantidad.signum()<=0||l.precioBrutoPdf==null||l.precioBrutoPdf.signum()<=0||
     l.bonificacion==null||l.bonificacion.signum()<0||l.bonificacion.compareTo(new BigDecimal("100"))>=0)return false;
  return valido(l.cantidad.multiply(l.precioBrutoPdf).multiply(BigDecimal.ONE.subtract(l.bonificacion.movePointLeft(2))),l.importe);
 }
 /** El subtotal PDF es la autoridad. Validar el costo preciso, no el campo legado de 2 decimales. */
 public static boolean costoConciliado(FacturaPdf.Linea l){
  if(l==null||l.cantidad==null||l.cantidad.signum()<=0||l.costo==null||l.costo.signum()<0||l.importe==null||l.importe.signum()<0)return false;
  if(l.precioBrutoPdf!=null&&!importeValido(l))return false;
  return l.costo.multiply(l.cantidad).setScale(2,RoundingMode.HALF_UP).compareTo(l.importe)==0;
 }
}
