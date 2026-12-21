package services;
import model.FacturaPdf;
import java.math.*;
import java.util.Set;
/** El total real es la fuente de stock, nunca el promedio redondeado. */
public final class PesoRecepcion {
 private PesoRecepcion(){}
 public static final String EXACTA="Factura exacta", APROX="Factura aprox.", REMITO="Remito exacto", MEDIDO="Medido";
 public static final String[] ORIGENES={"",EXACTA,APROX,REMITO,MEDIDO};
 public static BigDecimal referencia(FacturaPdf.Linea l){return PresentacionPdf.pesoIndividual(l.descripcion);}
 public static String origenFactura(FacturaPdf.Linea l){return referencia(l)==null?"":PresentacionPdf.pesoVariable(l.descripcion)?APROX:EXACTA;}
 public static boolean requiereKg(FacturaPdf.Linea l){return "KG".equals(PresentacionPdf.normalizar(l.unidad))||("KG".equals(PresentacionPdf.detectar(l.unidad,l.descripcion).unidad())&&(referencia(l)!=null||PresentacionPdf.pesoVariable(l.descripcion)));}
 public static boolean origenValido(FacturaPdf.Linea l,BigDecimal total,String origen){
  if(REMITO.equals(origen)||MEDIDO.equals(origen))return total!=null&&total.signum()>0;
  if(!EXACTA.equals(origen)&&!APROX.equals(origen))return false;
  try{return origen.equals(origenFactura(l))&&total.compareTo(total(l.cantidad,referencia(l),false))==0;}catch(Exception e){return false;}
 }
 public static String origenGuardado(FacturaPdf.Linea l,String stock){
  if(!"KG".equals(stock))return null;
  return variable(l,stock)?l.origenPeso:"KG".equals(PresentacionPdf.normalizar(l.unidad))?EXACTA:null;
 }
 public static BigDecimal pesoInformado(FacturaPdf.Linea l,String stock){
  if(!"KG".equals(stock))return null;
  if("KG".equals(PresentacionPdf.normalizar(l.unidad)))return l.cantidad;
  try{return total(l.cantidad,referencia(l),false);}catch(Exception ex){return null;}
 }
 public static boolean variable(FacturaPdf.Linea l,String stock){return "KG".equals(stock)&&! "KG".equals(PresentacionPdf.normalizar(l.unidad))&&(Set.of("HORMA","PIEZA").contains(PresentacionPdf.normalizar(l.unidad))||PresentacionPdf.pesoVariable(l.descripcion));}
 public static BigDecimal total(BigDecimal cantidad,BigDecimal contenido,boolean porTotal){
  if(cantidad==null||cantidad.signum()<=0||contenido==null||contenido.signum()<=0) throw new IllegalArgumentException("Ingresá el peso positivo.");
  contenido=contenido.setScale(3,RoundingMode.UNNECESSARY);
  return (porTotal?contenido:cantidad.multiply(contenido)).setScale(3,RoundingMode.UNNECESSARY);
 }
 public static BigDecimal promedio(BigDecimal cantidad,BigDecimal total){BigDecimal f=total.divide(cantidad,3,RoundingMode.HALF_UP);if(f.signum()<=0)throw new IllegalArgumentException("Peso medio demasiado pequeño");return f;}
 public static void verificar(FacturaPdf.Linea l,String stock){
  if(requiereKg(l)&&!"KG".equals(stock))throw new IllegalArgumentException("El producto se controla por KG: "+l.descripcion);
  if(variable(l,stock)){if(!origenValido(l,l.pesoTotalReal,l.origenPeso)||!l.pesoVerificado||l.pesoTotalReal==null||l.pesoTotalReal.signum()<=0||l.pesoTotalReal.stripTrailingZeros().scale()>3||promedio(l.cantidad,l.pesoTotalReal).compareTo(l.factor)!=0)throw new IllegalArgumentException("Falta aceptar peso y origen: "+l.descripcion+" ["+l.codigo+"]");}
  else if(l.pesoTotalReal!=null)throw new IllegalArgumentException("Peso real incompatible: "+l.descripcion);
 }
}
