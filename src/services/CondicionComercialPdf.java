package services;
import model.FacturaPdf;
public final class CondicionComercialPdf{
 private CondicionComercialPdf(){}
 public static String aviso(FacturaPdf f){
  if(f.condicionVentaPdf==null||f.fecha==null||f.vencimientoPagoPdf==null)return "";
  var m=java.util.regex.Pattern.compile("(?iu)\\b(\\d{1,3})\\s*d[ií]as\\b").matcher(f.condicionVentaPdf);
  if(!m.find())return "";
  var esperado=f.fecha.plusDays(Integer.parseInt(m.group(1)));
  return esperado.equals(f.vencimientoPagoPdf)?"":"La condición informada indica vencimiento "+esperado+", pero el PDF declara "+f.vencimientoPagoPdf+". Verificá con el proveedor.";
 }
}
