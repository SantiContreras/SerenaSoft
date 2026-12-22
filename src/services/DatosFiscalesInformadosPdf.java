package services;
import model.FacturaPdf;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;
/** Extracts only uniquely declared values; no authorization or tax-credit inference. */
public final class DatosFiscalesInformadosPdf {
 private DatosFiscalesInformadosPdf(){}
 public record Datos(String cae,LocalDate vencimiento,BigDecimal iibb){}
 private static String unico(String texto,String patron){
  var m=Pattern.compile(patron,Pattern.CASE_INSENSITIVE|Pattern.MULTILINE|Pattern.UNICODE_CASE).matcher(texto);String valor=null;
  while(m.find()){if(valor!=null&&!valor.equals(m.group(1)))return null;valor=m.group(1);}
  return valor;
 }
 public static Datos leer(FacturaPdf f){
  String t=f.texto==null?"":f.texto;
  String cae=unico(t,"\\bCAE\\h*(?:N[°ºo.]?\\h*)?:\\s*(\\d{14})(?!\\d)");
  String v=unico(t,"Fecha de Vto\\. de CAE:\\s*(\\d{2}/\\d{2}/\\d{4})");LocalDate fecha=null;
  if(cae!=null&&v!=null)try{fecha=LocalDate.parse(v,DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT));}catch(java.time.DateTimeException ignored){}
  var m=Pattern.compile("(?im)^\\h*(?:Percep\\.?|Percepci[oó]n)\\h+IIBB[^:\\r\\n]*:\\h*\\$?\\h*([0-9]+(?:\\.[0-9]{3})*(?:,[0-9]{2})?)\\h*$").matcher(t);
  BigDecimal iibb=BigDecimal.ZERO;int n=0;while(m.find()){n++;iibb=iibb.add(new BigDecimal(m.group(1).replace(".","").replace(',','.')));}
  if(n!=1||f.otrosTributos==null||iibb.signum()<0||iibb.compareTo(f.otrosTributos)>0)iibb=BigDecimal.ZERO;
  return new Datos(cae,fecha,iibb);
 }
}
