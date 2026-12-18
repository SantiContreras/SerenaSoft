package services;
import Configuracion.conexion;
import Dao.*;
import model.*;
import java.sql.*;
import java.math.*;
import java.util.*;
public class MemoriaFacturaPdfService {
 public static String cuit(String s){return s==null?"":s.replaceAll("[^0-9]", "");}
 public static String nombreNormalizado(String s){return s==null?"":java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]","");}
 public static boolean razonCoincide(FacturaPdf f,Proveedor p){return f!=null&&p!=null&&!nombreNormalizado(f.proveedor).isEmpty()&&nombreNormalizado(f.proveedor).equals(nombreNormalizado(p.getRazonSocial()));}
 public static boolean mismoProveedor(FacturaPdf f,Proveedor p){return f!=null&&p!=null&&cuit(f.cuit).length()==11&&cuit(f.cuit).equals(cuit(p.getCuit()))&&p.isActivo();}
 private String unidad(Producto p){return p.getUnidadVenta()==null?"":p.getUnidadVenta().getCodigo();}
 public static boolean clasificacionValida(Producto p){return p!=null&&p.getUnidadVenta()!=null&&(p.isPesable()=="KG".equalsIgnoreCase(p.getUnidadVenta().getCodigo()));}
 private boolean valida(Producto p,FacturaPdf.Linea l,BigDecimal factor,Connection cn)throws SQLException{
 return p!=null&&p.isActivo()&&p.isControlaStock()&&factor!=null&&factor.signum()>0&&p.getUnidadVenta()!=null&&clasificacionValida(p)&&(!"KG".equals(PresentacionPdf.normalizar(l.unidad))||("KG".equalsIgnoreCase(unidad(p))&&factor.compareTo(BigDecimal.ONE)==0))&&(p.getUnidadVenta().isPermiteDecimales()||l.cantidad.multiply(factor).stripTrailingZeros().scale()<=0)&&new ProductoPresentacionDao().existeActiva(p.getIdProducto(),PresentacionPdf.normalizar(l.unidad),factor,cn);
 }
 public void configurar(FacturaPdf.Linea l,Producto p,BigDecimal factor)throws SQLException{try(Connection c=conexion.getConexion()){c.setAutoCommit(false);try{configurar(c,l,p,factor);c.commit();}catch(SQLException|RuntimeException e){c.rollback();throw e;}}}
 void configurar(Connection c,FacturaPdf.Linea l,Producto p,BigDecimal factor)throws SQLException{
 if(p==null||!p.isActivo()||!p.isControlaStock()||p.getUnidadVenta()==null||factor==null||factor.signum()<=0)throw new IllegalArgumentException("Producto o factor inválido");
 if(!clasificacionValida(p))throw new IllegalArgumentException("Ficha incompatible: "+p.getNombre()+". Revisá unidad de venta y clasificación pesable en Artículos antes de continuar.");
 factor=factor.setScale(3,RoundingMode.UNNECESSARY);l.cantidad.multiply(factor).setScale(3,RoundingMode.UNNECESSARY);
 if(!p.getUnidadVenta().isPermiteDecimales()&&l.cantidad.multiply(factor).stripTrailingZeros().scale()>0)throw new IllegalArgumentException("Stock fraccionario incompatible");
 if("KG".equals(PresentacionPdf.normalizar(l.unidad))&&(!"KG".equalsIgnoreCase(unidad(p))||factor.compareTo(BigDecimal.ONE)!=0))throw new IllegalArgumentException("Factura por KG: factor debe ser 1 y stock KG");
 try(var q=c.prepareStatement("SELECT p.id_producto FROM producto p JOIN unidad_medida u ON u.id_unidad=p.id_unidad_venta WHERE p.id_producto=? AND p.activo=1 AND p.controla_stock=1 AND u.activo=1 AND u.codigo=? FOR UPDATE")){q.setInt(1,p.getIdProducto());q.setString(2,unidad(p));try(var r=q.executeQuery()){if(!r.next())throw new SQLException("Producto inexistente");}}
 int idUnidad=AltaMasivaPdfService.unidad(c,l.unidad);
 if(!new ProductoPresentacionDao().existeActiva(p.getIdProducto(),PresentacionPdf.normalizar(l.unidad),factor,c)){
 try(var q=c.prepareStatement("INSERT INTO producto_presentacion(id_producto,nombre,id_unidad_compra,factor_conversion,es_predeterminada,activo) SELECT ?,?,id_unidad,?,0,1 FROM unidad_medida WHERE id_unidad=? AND activo=1")){q.setInt(1,p.getIdProducto());q.setString(2,l.unidad+" x "+factor.stripTrailingZeros().toPlainString());q.setBigDecimal(3,factor);q.setInt(4,idUnidad);if(q.executeUpdate()!=1)throw new SQLException("Unidad no configurada: "+l.unidad);}}
 if(!valida(p,l,factor,c))throw new SQLException("Presentación incompatible");
 }
 public void recuperar(FacturaPdf f,Proveedor p)throws SQLException{
 if(!mismoProveedor(f,p))return;
 try(Connection cn=conexion.getConexion();PreparedStatement ps=cn.prepareStatement("SELECT * FROM factura_pdf_equivalencia WHERE id_proveedor=? AND codigo_pdf=? AND unidad_pdf=? AND BINARY descripcion_pdf=BINARY ?")){
 for(FacturaPdf.Linea l:f.lineas){if(l.producto!=null&&!l.revisarFactor)continue;if(l.codigo==null||l.codigo.trim().isEmpty()||l.unidad==null)continue;ps.setInt(1,p.getIdProveedor());ps.setString(2,l.codigo);ps.setString(3,l.unidad);ps.setString(4,l.descripcion);try(ResultSet r=ps.executeQuery()){if(!r.next())continue;int id=r.getInt("id_producto");BigDecimal factor=r.getBigDecimal("factor");String unidadGuardada=r.getString("unidad_stock");if(r.next())continue;Producto prod=new ProductoDao().buscarPorId(id);if(prod==null||!IdentidadPdfService.mismaDescripcion(l.descripcion,prod)||!valida(prod,l,factor,cn)||!unidad(prod).equals(unidadGuardada))continue;l.producto=prod;/* Recuperar factor confirmado solo si el PDF no indica uno contradictorio. */BigDecimal sugerido=PresentacionPdf.factorPara(l.unidad,l.descripcion,PresentacionPdf.normalizar(unidad(prod))); if(!PresentacionPdf.pesoVariable(l.descripcion)&&!PresentacionPdf.normalizar(l.descripcion).matches(".*\\b(?:APROX|VARIABLE|PIEZA|HORMA)\\b.*")&&sugerido!=null&&sugerido.compareTo(factor)==0){l.factor=factor;l.revisarFactor=false;}else{l.revisarFactor=true;}}}
 }
 }

 public void guardar(FacturaPdf f,Proveedor p,FacturaPdf.Linea l,Producto prod,BigDecimal factor)throws SQLException{try(Connection cn=conexion.getConexion()){guardar(cn,f,p,l,prod,factor);}}
 void guardar(Connection cn,FacturaPdf f,Proveedor p,FacturaPdf.Linea l,Producto prod,BigDecimal factor)throws SQLException{
 if(!mismoProveedor(f,p))throw new IllegalArgumentException("El CUIT del proveedor debe coincidir con el PDF");
 if(l.codigo==null||l.codigo.trim().isEmpty()||l.descripcion==null||l.unidad==null)throw new IllegalArgumentException("Artículo sin identificación suficiente");
 if(!IdentidadPdfService.mismaDescripcion(l.descripcion,prod))throw new IllegalArgumentException("Identidad incompatible: "+l.descripcion+" / "+prod.getNombre());
 if(!valida(prod,l,factor,cn))throw new IllegalArgumentException("Configure primero una presentación activa compatible con la unidad de stock");
 try(PreparedStatement ps=cn.prepareStatement("INSERT INTO factura_pdf_equivalencia(id_proveedor,codigo_pdf,unidad_pdf,descripcion_pdf,id_producto,factor,unidad_stock) VALUES(?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE id_producto=id_producto")){
 ps.setInt(1,p.getIdProveedor());ps.setString(2,l.codigo);ps.setString(3,l.unidad);ps.setString(4,l.descripcion);ps.setInt(5,prod.getIdProducto());ps.setBigDecimal(6,factor);ps.setString(7,unidad(prod));ps.executeUpdate();}
 // El peso variable es específico de cada recepción. La equivalencia conserva la identidad
 // y el último factor verificado; los detalles históricos y el stock no se modifican aquí.
 // No sobreescribir identidades, unidades ni factores fijos.
 if(PresentacionPdf.pesoVariable(l.descripcion)&&"KG".equalsIgnoreCase(unidad(prod))&&!"KG".equals(PresentacionPdf.normalizar(l.unidad))){
  try(var q=cn.prepareStatement("UPDATE factura_pdf_equivalencia SET factor=? WHERE id_proveedor=? AND codigo_pdf=? AND unidad_pdf=? AND BINARY descripcion_pdf=BINARY ? AND id_producto=? AND unidad_stock=?")){
   q.setBigDecimal(1,factor);q.setInt(2,p.getIdProveedor());q.setString(3,l.codigo);q.setString(4,l.unidad);q.setString(5,l.descripcion);q.setInt(6,prod.getIdProducto());q.setString(7,unidad(prod));q.executeUpdate();
  }
 }
 try(var q=cn.prepareStatement("SELECT id_producto,factor,unidad_stock,descripcion_pdf FROM factura_pdf_equivalencia WHERE id_proveedor=? AND codigo_pdf=? AND unidad_pdf=? AND BINARY descripcion_pdf=BINARY ? AND factor=? FOR UPDATE")){
 q.setInt(1,p.getIdProveedor());q.setString(2,l.codigo);q.setString(3,l.unidad);q.setString(4,l.descripcion);q.setBigDecimal(5,factor);
 try(var r=q.executeQuery()){if(!r.next()||r.getInt(1)!=prod.getIdProducto()||r.getBigDecimal(2).compareTo(factor)!=0||!unidad(prod).equals(r.getString(3)))throw new SQLException("Equivalencia existente incompatible: "+l.codigo+". Requiere revisión explícita.");}}
 }
 public void guardarLote(FacturaPdf f,Proveedor p,List<FacturaPdf.Linea> lineas,List<Producto> productos,List<BigDecimal> factores)throws SQLException{
 guardarLote(f,p,lineas,productos,factores,Map.of());
 }
 public void guardarLote(FacturaPdf f,Proveedor p,List<FacturaPdf.Linea> lineas,List<Producto> productos,List<BigDecimal> factores,Map<Integer,String> renombres)throws SQLException{
 if(lineas.size()!=productos.size()||lineas.size()!=factores.size())throw new IllegalArgumentException("Lote inconsistente");
 try(Connection c=conexion.getConexion()){c.setAutoCommit(false);try{
 var orden=new ArrayList<Integer>();for(int i=0;i<lineas.size();i++)orden.add(i);orden.sort(Comparator.comparingInt(i->productos.get(i).getIdProducto()));
 Map<Producto,String> anteriores=new IdentityHashMap<>();
 try{for(int i:orden){Producto prod=productos.get(i);String nuevo=renombres.get(prod.getIdProducto());if(nuevo!=null){if(nuevo.length()>180||!IdentidadPdfService.mismaDescripcion(nuevo,lineas.get(i).descripcion,unidad(prod)))throw new SQLException("Nombre inválido");
 try(var q=c.prepareStatement("SELECT id_producto,nombre FROM producto WHERE activo=1 FOR UPDATE");var r=q.executeQuery()){while(r.next())if(r.getInt(1)!=prod.getIdProducto()&&IdentidadPdfService.mismaDescripcion(nuevo,r.getString(2)))throw new SQLException("Ya existe otro producto con esa identidad: "+nuevo);}
 try(var q=c.prepareStatement("UPDATE producto SET nombre=? WHERE id_producto=? AND BINARY nombre=BINARY ? AND activo=1")){q.setString(1,nuevo);q.setInt(2,prod.getIdProducto());q.setString(3,prod.getNombre());if(q.executeUpdate()!=1)throw new SQLException("Ficha modificada por otro usuario");}anteriores.put(prod,prod.getNombre());prod.setNombre(nuevo);}
 configurar(c,lineas.get(i),prod,factores.get(i));guardar(c,f,p,lineas.get(i),prod,factores.get(i));}c.commit();}catch(SQLException|RuntimeException ex){anteriores.forEach(Producto::setNombre);throw ex;}
 }catch(SQLException|RuntimeException e){c.rollback();throw e;}}
 }
 public void validar(FacturaPdf.Linea l,Producto p,BigDecimal factor)throws SQLException{try(Connection cn=conexion.getConexion()){if(!valida(p,l,factor,cn))throw new IllegalArgumentException("Presentación incompatible o no configurada en el producto");}}
}
