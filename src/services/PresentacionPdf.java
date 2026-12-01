package services;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.*;
public final class PresentacionPdf {
 private PresentacionPdf(){}
 public record Propuesta(String unidad, BigDecimal factor, boolean revisar){}
 public static String normalizar(String s){String u=Normalizer.normalize(s==null?"":s.trim(),Normalizer.Form.NFD).replaceAll("\\p{M}","").toUpperCase(Locale.ROOT);return switch(u){case "UNIDAD","UNIDADES","U","UND"->"UN";case "KILO","KILOS","KGS","KILOGRAMO","KILOGRAMOS"->"KG";case "CAJAS"->"CAJA";case "PIEZAS"->"PIEZA";case "HORMAS"->"HORMA";case "CAJONES"->"CAJON";case "BOLSAS"->"BOLSA";case "BULTOS"->"BULTO";case "PACKS"->"PACK";case "CARTONES"->"CARTON";case "BANDEJAS"->"BANDEJA";case "PAQUETES"->"PAQUETE";default->u;};}
 public static Propuesta detectar(String unidad,String descripcion){String u=normalizar(unidad),d=normalizar(descripcion);if(u.equals("KG"))return new Propuesta("KG",BigDecimal.ONE,false);if(u.equals("UN"))return new Propuesta("UN",BigDecimal.ONE,false);if(u.equals("PIEZA")||u.equals("HORMA"))return new Propuesta("UN",BigDecimal.ONE,true);if(!u.matches("CAJA|PACK|BULTO|DISPLAY|BOLSA|PAQUETE|BANDEJA|CAJON|JAULA|CARTON|MAPLE|DOCENA|ROLLO|FRASCO|BIDON|BOTELLA|LATA|SOBRE"))return new Propuesta("UN",null,true);
 Matcher m=Pattern.compile("\\b"+Pattern.quote(u)+"\\s*X\\s*(\\d+(?:[.,]\\d+)?)\\s*(KG\\b|KILOS?\\b|UNIDADES\\b|UN\\b|(?=\\)|$))").matcher(d);BigDecimal f=null;String stock="UN";while(m.find()){f=new BigDecimal(m.group(1).replace(',','.'));stock=m.group(2).startsWith("K")?"KG":"UN";}boolean peso=d.matches(".*\\b(?:PIEZA|HORMA)\\b.*")||d.contains("APROX");return new Propuesta(stock,f,f==null||peso||stock.equals("KG"));}
 public static BigDecimal pesoIndividual(String descripcion){Matcher m=Pattern.compile("\\b(?:PIEZA|HORMA)\\s*X\\s*(\\d+(?:[.,]\\d+)?)\\s*KG\\b").matcher(normalizar(descripcion));return m.find()?new BigDecimal(m.group(1).replace(',','.')):null;}
 public static BigDecimal factorPara(String compra,String descripcion,String stock){Propuesta p=detectar(compra,descripcion);if(stock.equals(p.unidad()))return p.factor();if(stock.equals("KG")&&p.factor()!=null){BigDecimal peso=pesoIndividual(descripcion);if(peso!=null)return p.factor().multiply(peso);}return null;}
}
