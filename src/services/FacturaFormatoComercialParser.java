package services;
import model.FacturaPdf;
import java.math.*;
import java.time.*;
import java.time.format.*;
import java.util.regex.*;
import java.util.Locale;

/** Lector conservador de comprobantes tabulares argentinos con texto. */
public final class FacturaFormatoComercialParser {
 private static final String N="[0-9]+(?:\\.[0-9]{3})*(?:,[0-9]+)?";
 private static final String U="\\p{L}[\\p{L}.\\-]*(?:\\s+\\p{L}[\\p{L}.\\-]*){0,2}(?:\\h*[xX×]\\h*[0-9]+)?";
 private static BigDecimal n(String s){return new BigDecimal(s.replace(".","").replace(',','.'));}
 private static BigDecimal money(BigDecimal n){return n.setScale(2,RoundingMode.HALF_UP);}
 private static Matcher find(String p,String t){Matcher m=Pattern.compile(p,Pattern.CASE_INSENSITIVE|Pattern.MULTILINE).matcher(t);if(!m.find())throw new IllegalArgumentException("Formato no reconocido o campo ausente: "+p);return m;}
 public FacturaPdf parse(FacturaPdf f){
 String t=f.texto.replace('\u00a0',' ');
 f.letra=find("^\\s*([ABC])\\s*$",t).group(1).toUpperCase(Locale.ROOT);
 f.proveedor=find("^Raz.n Social:\\s*([^\\r\\n]+)",t).group(1).trim();
 f.cuit=find("^CUIT:\\s*([0-9-]+)",t).group(1);
 f.numero=find("Punto de Venta:\\s*(\\d+)",t).group(1)+"-"+find("Comp\\.\\s*Nro:\\s*(\\d+)",t).group(1);
 f.numero=NumeroComprobantePdf.normalizar(f.numero);
 f.fecha=LocalDate.parse(find("Fecha de Emisi.n:\\s*(\\d{2}/\\d{2}/\\d{4})",t).group(1),DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT));
 Matcher condicion=Pattern.compile("(?im)^Condici.n de venta:[\\h]*([^\\r\\n]+)").matcher(t);if(condicion.find())f.condicionVentaPdf=condicion.group(1).trim();
 Matcher vencimiento=Pattern.compile("(?i)Fecha de Vto\\. para el pago:[\\h]*(\\d{2}/\\d{2}/\\d{4})").matcher(t);if(vencimiento.find())f.vencimientoPagoPdf=LocalDate.parse(vencimiento.group(1),DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT));
 f.total=n(find("Importe Total:\\s*\\$?\\s*("+N+")",t).group(1));
 f.subtotal=n(find("^(?:Subtotal|Importe Neto Gravado):\\s*\\$?\\s*("+N+")",t).group(1));
 if(f.letra.equals("A")){
 f.netoGravado=f.subtotal;
 Matcher ex=Pattern.compile("(?im)^Importe Exento(?: / No Grav\\.)?:\\s*\\$?\\s*("+N+")").matcher(t);
 Matcher ng=Pattern.compile("(?im)^Importe No Gravado:\\s*\\$?\\s*("+N+")").matcher(t);
 if(ex.find())f.exento=n(ex.group(1)); if(ng.find())f.noGravado=n(ng.group(1));
 f.subtotal=f.netoGravado.add(f.exento).add(f.noGravado);
 }
 f.descuento=BigDecimal.ZERO;f.iva=BigDecimal.ZERO;
 Matcher iv=Pattern.compile("IVA Contenido en el Total:\\s*\\$?\\s*("+N+")",Pattern.CASE_INSENSITIVE).matcher(t);if(iv.find())f.ivaIncluido=n(iv.group(1));
 // No interpretar impuestos discriminados como IVA incluido.
 boolean aFiscal=f.letra.equals("A"); Matcher taxes=Pattern.compile("(?im)^IVA\\s+([0-9]+(?:[.,][0-9]+)?)%:\\s*\\$?\\s*("+N+")").matcher(t); while(taxes.find()){BigDecimal tasa=new BigDecimal(taxes.group(1).replace(',','.')).stripTrailingZeros(), valor=n(taxes.group(2));if(f.ivaPorTasaPdf.putIfAbsent(tasa,valor)!=null)f.alertas.add("IVA repetido para alícuota "+tasa);else f.iva=f.iva.add(valor);} Matcher otros=Pattern.compile("(?im)^Importe Otros Tributos:\\s*\\$?\\s*("+N+")").matcher(t); if(otros.find())f.otrosTributos=n(otros.group(1));
 String body;
 java.util.List<String> codigosNumerados=new java.util.ArrayList<>();
 java.util.List<String> filasNumeradas=new java.util.ArrayList<>();
 boolean numerado=Pattern.compile("(?im)^\\s*#\\s+C.digo\\s*/\\s*EAN[^\\r\\n]*Precio Unit\\.").matcher(t).find();
 if(numerado){
 Matcher h=find("^\\s*#\\s+C.digo[^\\r\\n]*Precio Unit\\.",t);
 String tail=t.substring(h.end());
 Matcher end=find("^Detalle de (?:Otros )?Tributos|^Importe Neto Gravado",tail);
 String raw=tail.substring(0,end.start());
 // Los encabezados repetidos de páginas no son parte de un artículo.
 raw=raw.replaceAll("(?im)^\\h*#\\h+C.digo[^\\r\\n]*Precio Unit\\.[^\\r\\n]*$", "");
 raw=raw.replaceAll("(?im)^\\h*(?:%\\h*Bonif\\h+Subtotal\\h+IVA\\h+Subt\\.\\h*c/IVA|%|Bonif|Subtotal|Subtotal IVA|Subtotal IVA Subt\\. c/IVA|Subt\\. c/|IVA)\\h*$","");
 Matcher first=find("^\\s*\\d{3,}\\s+[A-Za-z0-9][A-Za-z0-9._/-]*",raw);
 body=raw.substring(first.start());
 Matcher ordinal=Pattern.compile("(?m)^\\h*(\\d{3,})\\h+([A-Za-z0-9][A-Za-z0-9._/-]*)(?=\\h|$)").matcher(body);
 int esperado=1, inicio=-1;
 while(ordinal.find()){
  if(inicio>=0)filasNumeradas.add(body.substring(inicio,ordinal.start()).replaceAll("\\s+"," ").trim());
  if(!ordinal.group(1).equals(String.format(Locale.ROOT,"%0"+ordinal.group(1).length()+"d",esperado)))
   f.alertas.add("Secuencia de renglones inesperada: "+ordinal.group(1)+"; esperado "+esperado);
  codigosNumerados.add(ordinal.group(2));inicio=ordinal.start(2);esperado++;
 }
 if(inicio>=0)filasNumeradas.add(body.substring(inicio).replaceAll("\\s+"," ").trim());
 } else try {body=ExtractorColumnasPDF.detalle(f.original,aFiscal);} catch(Exception ex){body="";}
 if(body.isBlank()) {
 Matcher start=find("^C.digo[\\s\\S]*?Precio Unit\\.",t);int end=find("^Detalle de Otros Tributos|^R.gimen de Transparencia|^Subtotal:\\s*\\$",t.substring(start.end())).start()+start.end();
 body=t.substring(start.end(),end); }
 Pattern row=Pattern.compile("^([A-Za-z0-9][A-Za-z0-9._/-]*)\\s+(.+?)\\s+("+N+")\\s+("+U+")\\s+("+N+")\\s+(?:("+N+")\\s+)?("+N+")"+(aFiscal?"\\s+([0-9.,]+%|Exento|No\\s+gravado)\\s+("+N+")":"")+"$",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
 String pending="";BigDecimal sum=BigDecimal.ZERO;int filaNumero=0;
 for(String raw:numerado?filasNumeradas:java.util.Arrays.asList(body.split("\\R"))){
 int actual=filaNumero++;String line=raw.trim();if(line.isEmpty()||line.matches("(?i)%|Bonif|Subtotal|Subtotal IVA|Subtotal IVA Subt\\. c/IVA|Subt\\. c/|IVA"))continue;
 if(!pending.isBlank() && !numerado && line.matches("^\\d{8,14}\\s+.*")){f.alertas.add("Renglón no interpretado: "+pending);pending="";} pending=(pending+" "+line).trim();Matcher r=row.matcher(pending);if(!r.matches()){if(numerado){f.alertas.add("Renglón numerado no interpretado: "+line);pending="";}continue;}
 FacturaPdf.Linea a=new FacturaPdf.Linea();a.codigo=r.group(1);a.descripcion=r.group(2);String unidadOriginal=r.group(4).trim();Matcher embalaje=Pattern.compile("(?iu)^(.+?)\\h*[x×]\\h*([0-9]+)$").matcher(unidadOriginal);BigDecimal factorColumna=null;
 if(embalaje.matches()){a.unidad=PresentacionPdf.normalizar(embalaje.group(1));factorColumna=new BigDecimal(embalaje.group(2));}else a.unidad=PresentacionPdf.normalizar(unidadOriginal);if(a.unidad.matches("UN|UNIDAD|UNIDADES"))a.unidad="UN";if(a.unidad.matches("KILO|KILOS|KILOGRAMO|KILOGRAMOS"))a.unidad="KG";
 a.cantidad=n(r.group(3));BigDecimal bruto=n(r.group(5));a.precioBrutoPdf=bruto;a.bonificacion=r.group(6)==null?BigDecimal.ZERO:n(r.group(6));a.importe=n(r.group(7));
 if(a.cantidad.signum()<=0||bruto.signum()<=0||a.bonificacion.signum()<0||a.bonificacion.compareTo(BigDecimal.valueOf(100))>=0||money(a.cantidad.multiply(bruto).multiply(BigDecimal.ONE.subtract(a.bonificacion.movePointLeft(2)))).compareTo(a.importe)!=0)throw new IllegalArgumentException("Importe inconsistente: "+a.codigo);
 if(aFiscal){a.condicionFiscal=r.group(8).equalsIgnoreCase("Exento")?"EXENTO":r.group(8).endsWith("%")?"GRAVADO":"NO_GRAVADO";a.alicuota=(r.group(8).endsWith("%")?new BigDecimal(r.group(8).replace("%", "").replace(',','.')):BigDecimal.ZERO);a.totalConIva=n(r.group(9));if(!ConciliacionIvaPdf.lineaValida(a))f.alertas.add("IVA de línea inconsistente: "+a.codigo);} a.costo=a.importe.divide(a.cantidad,8,RoundingMode.HALF_UP).stripTrailingZeros();
 Matcher factor=Pattern.compile("(?iu)\\b"+a.unidad+"\\s*x\\s*(\\d+)").matcher(a.descripcion);
 a.factor=BigDecimal.ONE;a.revisarFactor=!a.unidad.equals("UN")&&!a.unidad.equals("KG");
 if(factor.find() && !a.descripcion.substring(factor.end()).matches("(?i)^\\s*(kg|g|ml|l)\\b.*"))a.factor=new BigDecimal(factor.group(1));
 if(factorColumna!=null){
  BigDecimal factorDesc=PresentacionPdf.factorPara(a.unidad,a.descripcion,"UN");
  if(factorColumna.signum()<=0||!PresentacionPdf.UNIDADES.containsKey(a.unidad)||a.unidad.equals("UN")||a.unidad.equals("KG")||(factorDesc!=null&&factorDesc.compareTo(factorColumna)!=0))f.alertas.add("Presentación contradictoria: "+a.codigo+" / "+unidadOriginal);
  else if(factorDesc==null){a.descripcion=a.descripcion+" ("+a.unidad+" x"+factorColumna.toPlainString()+")";}
  a.factor=factorColumna;
 }
 if(a.factor.signum()<=0)throw new IllegalArgumentException("Factor inválido: "+a.codigo);
 if(numerado&&(actual>=codigosNumerados.size()||!a.codigo.equals(codigosNumerados.get(actual))))f.alertas.add("Código de renglón numerado no coincide; revisar encabezado o salto de página: "+a.codigo);
 f.lineas.add(a);sum=sum.add(a.importe);pending="";
 }
 if(!pending.isBlank())f.alertas.add("Texto de detalle sin interpretar: "+pending); if(f.lineas.isEmpty())throw new IllegalArgumentException("No se detectaron artículos"); if(sum.compareTo(f.subtotal)!=0)f.alertas.add("Detalle $"+sum+" distinto del neto PDF $"+f.subtotal); if(f.subtotal.add(f.iva).add(f.otrosTributos).compareTo(f.total)!=0)f.alertas.add("Total fiscal no conciliado"); if(aFiscal){BigDecimal ex=BigDecimal.ZERO,ng=BigDecimal.ZERO,gr=BigDecimal.ZERO;for(var l:f.lineas){switch(l.condicionFiscal){case "EXENTO" -> ex=ex.add(l.importe);case "NO_GRAVADO" -> ng=ng.add(l.importe);default -> gr=gr.add(l.importe);}}if(ex.add(ng).compareTo(f.exento.add(f.noGravado))!=0||gr.compareTo(f.netoGravado)!=0)f.alertas.add("Bases fiscales por artículo no conciliadas");else {f.exento=ex;f.noGravado=ng;} BigDecimal ivaLineas=BigDecimal.ZERO;for(FacturaPdf.Linea l:f.lineas)ivaLineas=ivaLineas.add(l.totalConIva.subtract(l.importe));if(!ConciliacionIvaPdf.valida(f))f.alertas.add("IVA detalle $"+ivaLineas+" distinto de IVA PDF $"+f.iva);}
 if(numerado && codigosNumerados.size()!=f.lineas.size())f.alertas.add("Cantidad de filas numeradas no coincide con el detalle interpretado");
 if(numerado){Matcher count=Pattern.compile("(?im)^Total renglones:\\s*(\\d+)").matcher(t);if(count.find() && Integer.parseInt(count.group(1))!=f.lineas.size())f.alertas.add("Cantidad de renglones no conciliada");}
 return f;
 }
}
