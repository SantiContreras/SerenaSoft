package services;
import java.sql.*;
import java.util.*;
import java.text.Normalizer;
public final class IdentidadPdfService {
 private static final java.util.regex.Pattern EMBALAJE_FINAL=java.util.regex.Pattern.compile("(?iu)\\s*\\((?:pack|caja|bulto|paquete|bandeja|cart[oó]n|display|disp|bl[ií]ster|caj[oó]n|jaula)\\s*x\\s*\\d+\\s*(?:paquetes|unidades|maples)?\\s*\\)\\s*$");
 private static final java.util.regex.Pattern UNIDAD_FINAL=java.util.regex.Pattern.compile("(?iu)\\s*\\(unidad(?:es)?\\)\\s*$");
 private static final java.util.regex.Pattern VARIEDAD=java.util.regex.Pattern.compile("\\bvariedad (\\d+)\\b");
 private static final java.util.regex.Pattern MEDIDA=java.util.regex.Pattern.compile("(?i)(\\d+(?:[.,]\\d+)?)\\s*(kg|ml|gr|g|l)\\b");
 public record Candidato(int id,String codigo,String nombre,boolean activo,String motivo){}
 public static String normalizar(String s){return ClasificacionCatalogo.normal(s);}
 static String identidad(String s){return normalizar((s==null?"":s).replaceAll("(?iu)\\b(?:pack|caja|bulto|bolsa|paquete|bandeja|caj[oó]n|jaula|display)\\s*x\\s*\\d+\\b", " ").replaceAll("(?iu)(\\d+(?:[.,]\\d+)?)\\s*(kg|ml|gr|g|l)\\b", " "));}
 static Set<String> palabras(String s){Set<String> r=new HashSet<>(Arrays.asList(identidad(s).split(" ")));r.removeIf(x->x.length()<3||x.matches(".*\\d.*")||Set.of("pack","caja","bulto","bolsa","paquete","unidad","tradicional","producto","botella","lata","clasica","clasico","original","sabor","con","sin","para","tipo").contains(x));return r;}
 static String medida(String s){var m=MEDIDA.matcher(s==null?"":s);if(!m.find())return "";var v=new java.math.BigDecimal(m.group(1).replace(',','.'));String u=m.group(2).toLowerCase(Locale.ROOT);if(u.equals("kg")||u.equals("l"))v=v.multiply(java.math.BigDecimal.valueOf(1000));return (u.equals("l")||u.equals("ml")?"ml":"g")+v.stripTrailingZeros().toPlainString();}
 private record Perfil(String clave,String nombre,String medida,String marca,String variedad,Set<String> palabras){}
 private static Perfil perfil(String nombre){String n=normalizar(nombre);var v=VARIEDAD.matcher(n);return new Perfil(claveComercial(nombre),n,medida(nombre),ClasificacionCatalogo.marcaSugerida(nombre,List.of()),v.find()?v.group(1):"",Set.of());}
 private static String sinEmbalajeExterior(String s){return EMBALAJE_FINAL.matcher(UNIDAD_FINAL.matcher(s==null?"":s).replaceFirst("")).replaceAll("");}
 public static String claveComercial(String s){return normalizar(sinEmbalajeExterior(s).replaceAll("(?<=\\d),(?=\\d)", "."));}
 public static String claveComercial(String s,String stock){
  return claveComercial("KG".equalsIgnoreCase(stock)?NombreComercialPdf.nombreKg(sinEmbalajeExterior(s)).replaceFirst("(?iu)\\s+x\\s*kg$",""):s);
 }
 public static boolean mismaDescripcion(String a,String b,String stock){
  String k=claveComercial(a,stock);return !k.isBlank()&&k.equals(claveComercial(b,stock));
 }
 public static boolean mismaDescripcion(String a,model.Producto p){
  return p!=null&&p.getUnidadVenta()!=null&&mismaDescripcion(a,p.getNombre(),p.getUnidadVenta().getCodigo());
 }
 public static boolean mismaDescripcion(String a,String b){return !claveComercial(a).isBlank()&&claveComercial(a).equals(claveComercial(b));}
 private static String comparar(Perfil a,Perfil b){if(a.nombre.isEmpty()||b.nombre.isEmpty())return null;if(!a.medida.isEmpty()&&!b.medida.isEmpty()&&!a.medida.equals(b.medida))return null;if(!a.marca.isBlank()&&!b.marca.isBlank()&&!a.marca.equalsIgnoreCase(b.marca))return null;if(!a.variedad.equals(b.variedad))return null;if(a.nombre.equals(b.nombre))return "Descripción exacta";return null;}
 private static boolean codigoIgual(String a,String b,String barra){return a!=null&&!a.isBlank()&&(a.equalsIgnoreCase(b)||a.equalsIgnoreCase(barra));}
 public static String motivo(String codigo,String nombre,String otroCodigo,String barra,String otroNombre){return codigoIgual(codigo,otroCodigo,barra)?"Código coincidente: verificar identidad":mismaDescripcion(nombre,otroNombre)?"Mismo nombre comercial":comparar(perfil(nombre),perfil(otroNombre));}
 public static final class Indice {
  private record Ficha(int orden,Entrada entrada,Perfil perfil){}
  private final Map<String,List<Ficha>> porCodigo=new HashMap<>(),porClave=new HashMap<>(),porNombre=new HashMap<>();
  private int orden;
  public Indice(List<Entrada> lista){lista.forEach(this::agregar);}
  private static String codigo(String s){return s==null?"":s.toUpperCase(Locale.ROOT);}
  private static void poner(Map<String,List<Ficha>> m,String k,Ficha f){if(!k.isBlank())m.computeIfAbsent(k,x->new ArrayList<>()).add(f);}
  public void agregar(Entrada e){Perfil p=perfil(e.nombre());Ficha f=new Ficha(orden++,e,p);poner(porCodigo,codigo(e.codigo()),f);poner(porCodigo,codigo(e.barra()),f);poner(porClave,p.clave,f);poner(porNombre,p.nombre,f);}
  public List<Candidato> buscar(String codigo,String nombre,int excluir){
   Perfil p=perfil(nombre);var candidatos=new TreeMap<Integer,Ficha>();
   for(var lista:List.of(porCodigo.getOrDefault(codigo(codigo),List.of()),porClave.getOrDefault(p.clave,List.of()),porNombre.getOrDefault(p.nombre,List.of())))for(Ficha f:lista)candidatos.put(f.orden,f);
   List<Candidato> resultado=new ArrayList<>();for(Ficha f:candidatos.values()){Entrada e=f.entrada;if(e.id()==excluir)continue;String m=codigoIgual(codigo,e.codigo(),e.barra())?"Código coincidente: verificar identidad":!p.clave.isBlank()&&p.clave.equals(f.perfil.clave)?"Mismo nombre comercial":comparar(p,f.perfil);if(m!=null)resultado.add(new Candidato(e.id(),e.codigo(),e.nombre(),e.activo(),m));}return deduplicar(resultado);
  }
 }
 public record Entrada(int id,String codigo,String barra,String nombre,boolean activo){}
 public static List<Entrada> cargar(Connection c)throws SQLException{List<Entrada> lista=new ArrayList<>();try(PreparedStatement q=c.prepareStatement("SELECT p.id_producto,p.codigo,p.codigo_barra,p.nombre,p.activo FROM producto p WHERE (p.observaciones IS NULL OR p.observaciones NOT LIKE 'CONSOLIDADO en producto %') UNION ALL SELECT d.id_producto,d.codigo,o.codigo,o.nombre,d.activo FROM producto o JOIN producto d ON o.observaciones=CONCAT('CONSOLIDADO en producto ',d.id_producto) WHERE o.activo=0 AND d.activo=1 UNION ALL SELECT d.id_producto,d.codigo,o.codigo_barra,o.nombre,d.activo FROM producto o JOIN producto d ON o.observaciones=CONCAT('CONSOLIDADO en producto ',d.id_producto) WHERE o.activo=0 AND d.activo=1 AND o.codigo_barra IS NOT NULL");ResultSet r=q.executeQuery()){while(r.next())lista.add(new Entrada(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getBoolean(5)));}return lista;}
 public static List<Candidato> buscar(List<Entrada> catalogo,String codigo,String nombre,int excluir){List<Candidato> lista=new ArrayList<>();for(var r:catalogo){if(r.id()==excluir)continue;String m=motivo(codigo,nombre,r.codigo(),r.barra(),r.nombre());if(m!=null)lista.add(new Candidato(r.id(),r.codigo(),r.nombre(),r.activo(),m));}return deduplicar(lista);}
 private static List<Candidato> deduplicar(List<Candidato> xs){Map<Integer,Candidato> m=new LinkedHashMap<>();for(var x:xs)m.merge(x.id(),x,(a,b)->a.motivo().equals("Mismo nombre comercial")?a:b.motivo().equals("Mismo nombre comercial")?b:a);return new ArrayList<>(m.values());}
 public static List<Candidato> buscar(Connection c,String codigo,String nombre,int excluir)throws SQLException{return buscar(cargar(c),codigo,nombre,excluir);}
 public static List<Candidato> buscar(String codigo,String nombre,int excluir)throws SQLException{try(Connection c=Configuracion.conexion.getConexion()){return buscar(c,codigo,nombre,excluir);}}
}
