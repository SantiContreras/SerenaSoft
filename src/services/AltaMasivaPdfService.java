package services;
import Configuracion.conexion;
import model.*;
import java.sql.*;
import java.math.*;
import java.util.*;
public class AltaMasivaPdfService {
 public record Alta(FacturaPdf.Linea linea,String nombre,String unidadStock,BigDecimal factor,BigDecimal precio,int iva){}
 public void crear(FacturaPdf f,Proveedor p,List<Alta> altas,Set<FacturaPdf.Linea> autorizadas)throws SQLException{
 if(!MemoriaFacturaPdfService.mismoProveedor(f,p)||!f.alertas.isEmpty()||altas.isEmpty())throw new IllegalArgumentException("Proveedor o conciliación pendiente");
 try(Connection c=conexion.getConexion()){c.setAutoCommit(false);try{
 for(Alta a:altas){var l=a.linea();if(l.producto!=null||l.codigo==null||l.codigo.isBlank()||a.nombre().isBlank()||a.factor().signum()<=0||a.factor().scale()>4||a.precio().signum()<=0||l.cantidad.signum()<=0||l.importe.signum()<0)throw new IllegalArgumentException("Datos inválidos: "+a.nombre());
 var similares=IdentidadPdfService.buscar(c,l.codigo,l.descripcion,0); if(similares.isEmpty()) similares=IdentidadPdfService.buscar(c,l.codigo,a.nombre(),0); if(!similares.isEmpty()&&(!autorizadas.contains(l)||similares.stream().anyMatch(x->x.motivo().startsWith("Código"))))throw new IllegalArgumentException("Revisión obligatoria: "+a.nombre()+" / "+similares.get(0).nombre());
 int compra=unidad(c,l.unidad),venta=unidad(c,a.unidadStock());BigDecimal stock=l.cantidad.multiply(a.factor());if(stock.stripTrailingZeros().scale()>3||(!a.unidadStock().equals("KG")&&stock.stripTrailingZeros().scale()>0))throw new IllegalArgumentException("Cantidad incompatible: "+a.nombre());
 try(PreparedStatement q=c.prepareStatement("SELECT id_producto FROM producto WHERE codigo=? OR codigo_barra=? OR nombre=?")){q.setString(1,l.codigo);q.setString(2,l.codigo);q.setString(3,a.nombre());try(ResultSet r=q.executeQuery()){if(r.next())throw new IllegalArgumentException("Posible duplicado: "+a.nombre()+". Vincule manualmente.");}}
 BigDecimal costo=l.importe.divide(stock,2,RoundingMode.HALF_UP);int id;
 try(PreparedStatement q=c.prepareStatement("INSERT INTO producto(codigo,nombre,id_unidad_compra,id_unidad_venta,factor_conversion,precio_compra,precio_venta,id_iva,es_pesable,activo,observaciones) VALUES(?,?,?,?,?,?,?,?,?,1,?)",Statement.RETURN_GENERATED_KEYS)){q.setString(1,l.codigo);q.setString(2,a.nombre());q.setInt(3,compra);q.setInt(4,venta);q.setBigDecimal(5,a.factor());q.setBigDecimal(6,costo);q.setBigDecimal(7,a.precio());q.setInt(8,a.iva());q.setBoolean(9,a.unidadStock().equals("KG"));q.setString(10,"Alta PDF validada; sin ingreso de stock");q.executeUpdate();try(ResultSet r=q.getGeneratedKeys()){if(!r.next())throw new SQLException("Sin ID");id=r.getInt(1);}}
 try(PreparedStatement q=c.prepareStatement("INSERT INTO producto_presentacion(id_producto,nombre,id_unidad_compra,factor_conversion,es_predeterminada,activo) VALUES(?,?,?,?,1,1)")){q.setInt(1,id);q.setString(2,l.unidad);q.setInt(3,compra);q.setBigDecimal(4,a.factor());q.executeUpdate();}
 try(PreparedStatement q=c.prepareStatement("INSERT INTO factura_pdf_equivalencia(id_proveedor,codigo_pdf,unidad_pdf,descripcion_pdf,id_producto,factor,unidad_stock) VALUES(?,?,?,?,?,?,?)")){q.setInt(1,p.getIdProveedor());q.setString(2,l.codigo);q.setString(3,l.unidad);q.setString(4,l.descripcion);q.setInt(5,id);q.setBigDecimal(6,a.factor());q.setString(7,a.unidadStock());q.executeUpdate();}
 }c.commit();}catch(SQLException|RuntimeException e){c.rollback();throw e;}}
 }
 private int unidad(Connection c,String codigo)throws SQLException{
 String u=PresentacionPdf.normalizar(codigo);
 Map<String,String> conocidas=Map.ofEntries(Map.entry("UN","Unidad"),Map.entry("KG","Kilogramo"),Map.entry("CAJA","Caja"),Map.entry("PACK","Pack"),Map.entry("BULTO","Bulto"),Map.entry("BOLSA","Bolsa"),Map.entry("PAQUETE","Paquete"),Map.entry("BANDEJA","Bandeja"),Map.entry("CARTÓN","Cartón"),Map.entry("CARTON","Cartón"),Map.entry("DISPLAY","Display"),Map.entry("DOCENA","Docena"),Map.entry("CAJÓN","Cajón"),Map.entry("CAJON","Cajón"),Map.entry("JAULA","Jaula"),Map.entry("MAPLE","Maple"),Map.entry("PIEZA","Pieza"),Map.entry("HORMA","Horma"),Map.entry("ROLLO","Rollo"),Map.entry("FRASCO","Frasco"),Map.entry("BIDON","Bidón"),Map.entry("BOTELLA","Botella"),Map.entry("LATA","Lata"),Map.entry("SOBRE","Sobre"));
 if(conocidas.containsKey(u))try(PreparedStatement q=c.prepareStatement("INSERT INTO unidad_medida(codigo,nombre,permite_decimales,activo) VALUES(?,?,?,1) ON DUPLICATE KEY UPDATE id_unidad=id_unidad")){q.setString(1,u);q.setString(2,conocidas.get(u));q.setBoolean(3,u.equals("KG"));q.executeUpdate();}
 try(PreparedStatement q=c.prepareStatement("SELECT id_unidad,activo FROM unidad_medida WHERE codigo=?")){q.setString(1,u);try(ResultSet r=q.executeQuery()){if(r.next()){if(!r.getBoolean("activo"))throw new IllegalArgumentException("Unidad desactivada: "+u);return r.getInt("id_unidad");}}}
 throw new IllegalArgumentException("Unidad desconocida: "+u+". Requiere configuración.");
 }
}
