package services;
import java.sql.*;
import java.math.BigDecimal;
import model.*;
public final class ConsolidacionProductoService {
 private static final String[] DEP={"ajuste_stock_detalle","compra_detalle","comprobante_detalle","devolucion_venta_detalle","factura_pdf_equivalencia","historial_precio","movimiento_stock","producto_baja","producto_proveedor","promocion_2x1","salida_stock_detalle","stock_producto","transferencia_stock_detalle","venta_detalle","venta_retorno_destino"};
 private static int exec(Connection c,String sql,Object... args)throws SQLException{try(PreparedStatement q=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)q.setObject(i+1,args[i]);return q.executeUpdate();}}
 private static void require(boolean b,String m)throws SQLException{if(!b)throw new SQLException(m);}
 public static void consolidar(FacturaPdf f,Proveedor proveedor,FacturaPdf.Linea l,int origen,int destino,BigDecimal factor)throws SQLException{
 require(origen!=destino && MemoriaFacturaPdfService.mismoProveedor(f,proveedor)&&f.alertas.isEmpty()&&factor!=null&&factor.signum()>0&&factor.scale()<=4,"Datos de consolidación inválidos");
 try(Connection c=Configuracion.conexion.getConexion()){c.setAutoCommit(false);try{
 int unidad=0,compra=0;String codigo=null,unidadStock=null;BigDecimal original=null;
 try(PreparedStatement q=c.prepareStatement("SELECT p.*,u.codigo AS unidad_stock FROM producto p JOIN unidad_medida u ON u.id_unidad=p.id_unidad_venta WHERE p.id_producto IN (?,?) ORDER BY p.id_producto FOR UPDATE")){q.setInt(1,origen);q.setInt(2,destino);try(ResultSet r=q.executeQuery()){int n=0;while(r.next()){n++;require(r.getBoolean("activo")&&r.getBoolean("controla_stock"),"Ambos productos deben estar activos y controlar stock");int u=r.getInt("id_unidad_venta");require(unidad==0||unidad==u,"Unidades de stock diferentes");unidad=u;unidadStock=r.getString("unidad_stock");if(r.getInt("id_producto")==origen){codigo=r.getString("codigo");compra=r.getInt("id_unidad_compra");original=r.getBigDecimal("factor_conversion");require(r.getString("observaciones")!=null&&r.getString("observaciones").startsWith("Alta PDF"),"Origen no es alta PDF");}}require(n==2,"Productos inexistentes");}}
 require(l.codigo!=null&&l.unidad!=null&&l.descripcion!=null&&l.cantidad!=null&&l.cantidad.signum()>0&&l.codigo.equals(codigo)&&factor.compareTo(original)==0,"Código o factor distinto del alta original");
 // Consultar todas las referencias declaradas, incluso las añadidas después de esta versión.
 try(PreparedStatement q=c.prepareStatement("SELECT TABLE_NAME,COLUMN_NAME FROM information_schema.KEY_COLUMN_USAGE WHERE REFERENCED_TABLE_SCHEMA=DATABASE() AND REFERENCED_TABLE_NAME='producto' AND TABLE_SCHEMA=DATABASE()" );ResultSet r=q.executeQuery()){while(r.next()){String t=r.getString(1),col=r.getString(2);if(t.equals("producto_presentacion")||t.equals("producto_consolidacion"))continue;require(t.matches("[a-zA-Z0-9_]+")&&col.matches("[a-zA-Z0-9_]+"),"Referencia desconocida");try(PreparedStatement p=c.prepareStatement("SELECT 1 FROM `"+t+"` WHERE `"+col+"`=? LIMIT 1 FOR UPDATE")){p.setInt(1,origen);try(ResultSet x=p.executeQuery()){require(!x.next(),"Origen tiene referencias en "+t);}}}}
 try(PreparedStatement q=c.prepareStatement("SELECT id_presentacion,id_unidad_compra,factor_conversion,activo FROM producto_presentacion WHERE id_producto=? FOR UPDATE")){q.setInt(1,origen);try(ResultSet r=q.executeQuery()){require(r.next(),"Sin presentación de origen");int id=r.getInt(1);require(r.getInt(2)==compra&&r.getBigDecimal(3).compareTo(factor)==0&&r.getBoolean(4)&&!r.next(),"Presentación de origen ambigua");String nombre=l.unidad+" x"+factor.stripTrailingZeros().toPlainString();require(exec(c,"UPDATE producto_presentacion SET id_producto=?,nombre=?,es_predeterminada=0 WHERE id_presentacion=?",destino,nombre,id)==1,"No se trasladó presentación");}}
 require(new Dao.ProductoPresentacionDao().existeActiva(destino,l.unidad,factor,c),"Presentación no compatible con PDF");
 exec(c,"INSERT INTO factura_pdf_equivalencia(id_proveedor,codigo_pdf,unidad_pdf,descripcion_pdf,id_producto,factor,unidad_stock) VALUES(?,?,?,?,?,?,?)",proveedor.getIdProveedor(),l.codigo,l.unidad,l.descripcion,destino,factor,unidadStock);
 exec(c,"INSERT INTO producto_consolidacion(id_origen,id_destino,codigo_pdf,id_proveedor,factor) VALUES(?,?,?,?,?)",origen,destino,l.codigo,proveedor.getIdProveedor(),factor);
 require(exec(c,"UPDATE producto SET activo=0,observaciones=? WHERE id_producto=? AND activo=1","CONSOLIDADO en producto "+destino,origen)==1,"No se inhabilitó origen");c.commit();
 }catch(SQLException|RuntimeException e){c.rollback();throw e;}}
 }
}
