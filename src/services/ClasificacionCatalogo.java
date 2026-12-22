package services;
import java.sql.*;
import java.text.Normalizer;
import java.util.*;
import Configuracion.conexion;
public final class ClasificacionCatalogo {
 public record Opcion(int id,String nombre,Integer rubro){public String toString(){return nombre;}}
 public record Datos(String marca,String categoria,String rubro){}
 public record Ids(Integer marca,Integer categoria,Integer rubro){}
 public static final String MARCA_PENDIENTE="Marca pendiente";
 public static boolean marcaPendiente(String s){String n=normal(s);return n.isEmpty()||n.equals("sin marca")||n.equals(normal(MARCA_PENDIENTE));}
 public static boolean clasificacionPendiente(String s){return normal(s).isEmpty()||normal(s).equals("sin clasificar");}
 public static boolean provisional(Datos d){return d==null||marcaPendiente(d.marca())||clasificacionPendiente(d.categoria())||clasificacionPendiente(d.rubro());}

 private static final java.util.regex.Pattern ACENTOS=java.util.regex.Pattern.compile("\\p{M}"), SEPARADORES=java.util.regex.Pattern.compile("[^a-z0-9]+");
 public static String normal(String s){return SEPARADORES.matcher(ACENTOS.matcher(Normalizer.normalize(s==null?"":s,Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT)).replaceAll(" ").trim();}
 public static boolean contiene(String texto,String palabra){return !normal(palabra).isEmpty()&&(" "+normal(texto)+" ").contains(" "+normal(palabra)+" ");}
 public static List<Opcion> opciones(String tabla)throws SQLException{validarTabla(tabla);try(Connection c=conexion.getConexion();Statement q=c.createStatement();ResultSet r=q.executeQuery("SELECT id_"+tabla+",nombre,"+(tabla.equals("categoria")?"id_rubro":"NULL")+" FROM "+tabla+" WHERE activo=1 ORDER BY nombre")){List<Opcion> a=new ArrayList<>();while(r.next())a.add(new Opcion(r.getInt(1),r.getString(2),(Integer)r.getObject(3)));return a;}}
 private static void validarTabla(String t){if(!Set.of("marca","categoria","rubro").contains(t))throw new IllegalArgumentException("Clasificación inválida");}
 private static final String[] MARCAS={"Cindor","Royal","Barraza","Nido","Danica","Dánica","Finlandia","Serenito","Milkaut","Las Dinas","Pomarola","Cada Día","Tandilero","Estancias","Mamá Cocina","Exquisita","Sugus","Nesquik","Savora","Nescafé","Nesquik","Duracell","Bic","Prestobarba","Dog Chow","Cat Chow","Colgate","Consorcio","Mortimer","Pampers","Higienol","Sussex","Siempre Libre","Plusbelle","Dove","Levex","Alicante","Quick","Blancaflor","Ledesma","Mañanita","Dos Hermanos","Sprite","Fanta","Pepsi","Celusal","Porta","Estrella","La Anónima","Arcor","Hellmann's","Knorr","La Virginia","Taragüi","Presto Pronta","Molto","Hileret","Preferido","Don Satur","La Paulina","Santa Rosa","Emperador","Tregar","Lario","Campo Austral","Calchaquí","Fox","Swift","Nucete","Sancor","Cepita","La Campagnola","Marlboro","Philip Morris","Camel","Águila","Lay's","Pehuamar","Beldent","Halls","Clipper","Prime","Coca-Cola","Manaos","Villavicencio","Gallo","Lucchetti","Bagley","Ayudín","Ala","Amanda","Tres Patitos","Playadito","Cocinero","Natura","Pureza","Matarazzo","La Serenísima","Ilolay","Tonadita","Paladini","Bocatti","Cagnoli","Paty","Skip","Sedal","Rexona","Elite","Tang"};
 private static final Map<String,String> MARCAS_NORMALIZADAS=marcasNormalizadas();
 private static Map<String,String> marcasNormalizadas(){var m=new LinkedHashMap<String,String>();for(String marca:MARCAS)m.putIfAbsent(normal(marca),marca);return Collections.unmodifiableMap(m);}
 private record MarcaClave(String normal,String nombre,String palabra){}
 private static List<MarcaClave> clavesMarcas(List<Opcion> opciones){
  var conocidas=new LinkedHashMap<String,String>();
  for(var o:opciones){String n=normal(o.nombre());if(!n.isEmpty()&&!n.equals("sin marca")&&!n.equals(normal(MARCA_PENDIENTE))&&!n.equals("sin marca verificada"))conocidas.put(n,o.nombre());}
  MARCAS_NORMALIZADAS.forEach(conocidas::putIfAbsent);
  return conocidas.entrySet().stream().map(e->new MarcaClave(e.getKey(),e.getValue()," "+e.getKey()+" ")).sorted(Comparator.comparingInt((MarcaClave m)->m.nombre().length()).reversed()).toList();
 }
 private static final List<MarcaClave> CLAVES_BASE=clavesMarcas(List.of());
 public static java.util.function.Function<String,String> sugeridorMarcas(List<Opcion> opciones){
  List<MarcaClave> claves=opciones.isEmpty()?CLAVES_BASE:clavesMarcas(opciones);
  return texto->buscarMarca(texto,claves);
 }
 public static String marcaSugerida(String texto,List<Opcion> opciones){return buscarMarca(texto,opciones.isEmpty()?CLAVES_BASE:clavesMarcas(opciones));}
 private static String buscarMarca(String texto,List<MarcaClave> claves){
  String n=" "+normal(texto)+" ";boolean excluir=n.contains(" salame ")&&!n.contains(" marca tandilero ");
  MarcaClave primera=null;
  for(var m:claves){
   if(excluir&&m.normal().equals("tandilero"))continue;
   if(!n.contains(m.palabra())&&!(m.normal().equals("la serenisima")&&n.contains(" serenisima ")))continue;
   if(primera==null)primera=m;else if(!primera.palabra().contains(m.palabra()))return "";
  }
  return primera==null?(n.contains(" serenisima ")?"La Serenísima":""):primera.nombre();
 }
 public static boolean sinMarcaSugerida(String texto){String n=normal(texto);return n.matches("^(papa|cebolla|tomate|banana|manzana|naranja|zanahoria|lechuga|huevos)\\b.*");}
 private static final String[][] REGLAS={
 {"Jabones para ropa","Limpieza","jabon liquido ropa","jabon liquido para ropa"},
 {"Suavizantes","Limpieza","suavizante"},
 {"Limpiadores de pisos","Limpieza","limpiador pisos","limpiador liquido para pisos"},
 {"Desinfectantes","Limpieza","desinfectante aerosol","desinfectante en aerosol"},
 {"Jabones","Higiene Personal","jabon tocador"},
 {"Higiene bucal","Higiene Personal","crema dental"},
 {"Iluminación","Ferretería","lampara led"},
 {"Cintas aisladoras","Ferretería","cinta aisladora"},
 {"Adhesivos","Ferretería","pegamento gel"},
 {"Cerraduras","Ferretería","cerradura seguridad"},
 {"Termos","Bazar","termo acero"},
 {"Cubiertos","Bazar","cubiertos"},
 {"Sartenes","Bazar","sarten"},
 {"Baldes","Bazar","balde plastico"},
 {"Electricidad","Ferretería","extension 5 tomas"},
 {"Chocolates","Kiosco","chocolate block"},
 {"Golosinas","Kiosco","oblea rellena"},
 {"Snacks","Kiosco","chizitos"},

 {"Cremas","Lácteos","crema de leche"},{"Leches chocolatadas","Lácteos","leche chocolatada"},{"Ricotas","Lácteos","ricota"},{"Postres","Lácteos","postre","flan"},{"Margarinas","Lácteos","margarina"},{"Fiambres por Peso","Fiambres","paleta cocida","lomito ahumado","pechuga pavo","pechuga de pavo"},{"Carnes","Carnicería","roast beef"},
 {"Salsas de tomate","Almacén","pure de tomate","salsa de tomate","salsa fileto","salsa filetto","tomate triturado","pomarola"},{"Galletitas","Almacén","galletas"},{"Pilas","Artículos varios","baterias aa","baterias aaa"},{"Jabones","Higiene Personal","jabon neutro","jabon dove","jabon rexona","jabon corporal","jabon de tocador"},{"Shampoo","Higiene Personal","champu"},{"Rollos de cocina","Limpieza","papel cocina","papel de cocina"},{"Toallas húmedas","Higiene Personal","toallas humedas"},
 {"Rebozadores","Almacén","rebozador"},{"Premezclas","Almacén","bizcochuelo","premezcla"},{"Aceitunas","Almacén","aceitunas"},
 {"Purés instantáneos","Almacén","pure de papas","pure instantaneo"},{"Conservas","Almacén","caballa","choclo amarillo","lentejas remojadas","lentejas secas remojadas","garbanzos en lata","tomate triturado"},{"Aceites","Almacén","aceite girasol","aceite de girasol","aceite mezcla","aceite de oliva"},{"Harinas","Almacén","harina"},{"Azúcar","Almacén","azucar"},{"Café","Almacén","cafe"},{"Chocolatadas","Almacén","cacao en polvo","chocolatada"},{"Dulces","Almacén","dulce de batata","dulce de membrillo","mermelada"},{"Tostadas","Panadería","tostadas"},{"Sal","Almacén","sal fina","sal gruesa"},{"Sopas","Almacén","sopa instantanea"},{"Condimentos","Almacén","esencia de vainilla","oregano","pimienta"},{"Levaduras","Almacén","levadura"},{"Pilas","Artículos varios","pilas","pila alcalina"},{"Afeitado","Higiene Personal","maquina de afeitar"},{"Higiene bucal","Higiene Personal","cepillo dental","pasta dental"},{"Alimento para mascotas","Mascotas","alimento para perros","alimento para gatos"},{"Bolsas de residuos","Limpieza","bolsas de residuo","bolsas de residuos"},{"Esponjas","Limpieza","esponja"},{"Papel higiénico","Higiene Personal","papel higienico"},{"Rollos de cocina","Limpieza","rollo de cocina"},{"Servilletas","Almacén","servilletas"},{"Pañales","Higiene Personal","panales"},{"Higiene femenina","Higiene Personal","toallas femeninas"},{"Acondicionadores","Higiene Personal","acondicionador"},{"Jabones","Higiene Personal","jabon de tocador"},{"Algodón","Higiene Personal","algodon hidrofilo"},{"Alcohol","Higiene Personal","alcohol etilico"},{"Golosinas","Kiosco","chupetines"},{"Sin clasificar","Sin clasificar"},

 {"Prepizzas","Panadería","prepizza","prepizzas"},{"Tapas de masa","Panadería","tapas para empanadas","tapas para pascualina"},{"Panificados","Panadería","pan lactal","pan para hamburguesa","pan para pancho","grisines"},{"Facturas de panadería","Panadería","facturas surtidas"},{"Budines","Panadería","budin","budines"},{"Dulce de leche","Lácteos","dulce de leche"},{"Mantecas","Lácteos","manteca"},
 {"Quesos","Lácteos","queso"},{"Fiambres por Peso","Fiambres","jamon","bondiola","mortadela","panceta","longaniza","chorizo","salame"},
 {"Infusiones","Almacén","mate cocido","te negro","te verde","te en saquitos"},{"Yerbas","Almacén","yerba"},{"Arroz","Almacén","arroz"},{"Pastas","Almacén","fideos","tallarines"},
 {"Jugos","Bebidas","jugo"},{"GASEOSAS","Bebidas","gaseosa"},{"Aguas","Bebidas","agua mineral"},{"Leches","Lácteos","leche"},{"Yogures","Lácteos","yogur"},
 {"Conservas","Almacén","atun","arvejas","aceitunas","duraznos en mitades"},{"Aderezos","Almacén","mayonesa","mostaza","ketchup"},{"Caldos","Almacén","caldo"},{"Polentas","Almacén","polenta"},{"Edulcorantes","Almacén","edulcorante"},{"Pan rallado","Almacén","pan rallado"},{"Galletitas","Almacén","galletitas","bizcochos"},
 {"Snacks","Kiosco","papas fritas","palitos salados"},{"Verduras","Frutas y verduras","papa","cebolla","tomate","zanahoria","lechuga"},{"Frutas","Frutas y verduras","banana","manzana","naranja"},{"Huevos","Almacén","huevos"},{"Golosinas","Kiosco","caramelos","chicles","alfajor","turron"},{"Cigarrillos","Kiosco","cigarrillos"},{"Snacks","Kiosco","papas fritas","palitos salados"},{"Encendedores","Kiosco","encendedor"},{"Velas","Almacén","velas"},{"Fósforos","Almacén","fosforos"},{"Lavandinas","Limpieza","lavandina"},{"Detergentes","Limpieza","detergente"},{"Shampoo","Higiene Personal","shampoo"},{"Desodorantes","Higiene Personal","desodorante"},{"Preservativos","Higiene Personal","preservativos"}};
 private static final String[][] REGLAS_N=Arrays.stream(REGLAS).map(r->Arrays.stream(r).map(ClasificacionCatalogo::normal).toArray(String[]::new)).toArray(String[][]::new);
 public static String categoriaSugerida(String texto){String n=normal(texto);if(n.startsWith("naranja "))return "Frutas";String frase=" "+n+" ";for(int j=0;j<REGLAS_N.length;j++)for(int i=2;i<REGLAS_N[j].length;i++)if(frase.contains(" "+REGLAS_N[j][i]+" "))return REGLAS[j][0];return "Sin clasificar";}
 public static String rubroSugerido(String cat){String n=normal(cat);for(int i=0;i<REGLAS.length;i++)if(REGLAS_N[i][0].equals(n))return REGLAS[i][1];return "";}
 private static Integer resolver(Connection c,String tabla,String nombre,Integer rubro)throws SQLException{validarTabla(tabla);if(nombre==null||nombre.isBlank())return null;nombre=nombre.trim();if(nombre.length()>100)throw new IllegalArgumentException("Nombre de clasificación demasiado largo");String extra=tabla.equals("categoria")?",id_rubro":"";try(PreparedStatement q=c.prepareStatement("INSERT INTO "+tabla+"(nombre,activo"+extra+") VALUES(?,1"+(extra.isEmpty()?"":",?")+") ON DUPLICATE KEY UPDATE nombre=nombre")){q.setString(1,nombre);if(!extra.isEmpty())q.setObject(2,rubro);q.executeUpdate();}try(PreparedStatement q=c.prepareStatement("SELECT id_"+tabla+",activo"+extra+" FROM "+tabla+" WHERE nombre=? FOR UPDATE")){q.setString(1,nombre);try(ResultSet r=q.executeQuery()){if(!r.next()||!r.getBoolean(2))throw new IllegalArgumentException("Clasificación inactiva: "+nombre);if(!extra.isEmpty()&&!Objects.equals(r.getObject(3),rubro))throw new IllegalArgumentException("La categoría "+nombre+" pertenece a otro rubro");return r.getInt(1);}}}
 public static Ids guardar(Connection c,Datos d)throws SQLException{if(d==null||d.marca().isBlank()||d.categoria().isBlank()||d.rubro().isBlank())throw new IllegalArgumentException("Clasificación incompleta");Integer rubro=resolver(c,"rubro",d.rubro(),null);if(!d.categoria().isBlank()&&rubro==null)throw new IllegalArgumentException("Seleccione rubro para la categoría");return new Ids(resolver(c,"marca",normal(d.marca()).equals("sin marca")?MARCA_PENDIENTE:d.marca(),null),resolver(c,"categoria",d.categoria(),rubro),rubro);}
}
