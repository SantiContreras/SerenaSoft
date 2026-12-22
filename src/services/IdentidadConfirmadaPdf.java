package services;
import model.*;
import java.sql.*;
import java.util.Objects;
import sesion.SesionUsuario;
/** A verified exception is scoped to supplier, exact PDF text/code and unchanged commercial ficha. */
public final class IdentidadConfirmadaPdf {
 private IdentidadConfirmadaPdf(){}
 public static boolean codigoCompatible(FacturaPdf.Linea l,Producto p){
  return l!=null&&p!=null&&p.getIdProducto()>0&&p.isActivo()&&p.isControlaStock()&&p.getUnidadVenta()!=null
   &&"UN".equals(p.getUnidadVenta().getCodigo())&&IdentificacionComercialService.gtin(l.codigo)
   &&Objects.equals(l.codigo,p.getCodigoBarra())&&l.codigo.length()!=14;
 }
 public static boolean compatible(FacturaPdf.Linea l,Producto p){
  if(!codigoCompatible(l,p))return false;
  String a=IdentidadPdfService.medida(l.descripcion), b=IdentidadPdfService.medida(p.getNombre());
  if(!a.isEmpty()&&!b.isEmpty()&&!a.equals(b))return false;
  String ma=ClasificacionCatalogo.marcaSugerida(l.descripcion,java.util.List.of()),mb=p.getMarca()==null?"":p.getMarca().getNombre();
  return ma.isBlank()||ClasificacionCatalogo.marcaPendiente(mb)||ClasificacionCatalogo.normal(ma).equals(ClasificacionCatalogo.normal(mb));
 }
 public static boolean valida(FacturaPdf.Linea l,Producto p){
  return IdentidadPdfService.mismaDescripcion(l.descripcion,p)||(compatible(l,p)&&Objects.equals(l.fichaIdentidadConfirmada,p.getNombre())&&(l.identidadMemorizada||SesionUsuario.esAdministrador()));
 }
 public static boolean recordada(Connection c,int proveedor,FacturaPdf.Linea l,Producto p)throws SQLException{
  if(!compatible(l,p))return false;
  try(var q=c.prepareStatement("SELECT 1 FROM factura_pdf_identidad_rc57 WHERE id_proveedor=? AND codigo_pdf=? AND descripcion_hash=UNHEX(SHA2(?,256)) AND BINARY descripcion_pdf=BINARY ? AND id_producto=? AND BINARY nombre_verificado=BINARY ? AND unidad_pdf=?")){
   q.setInt(1,proveedor);q.setString(2,l.codigo);q.setString(3,l.descripcion);q.setString(4,l.descripcion);q.setInt(5,p.getIdProducto());q.setString(6,p.getNombre());q.setString(7,l.unidad);try(var rr=q.executeQuery()){return rr.next();}
  }
 }
 public static void verificarYGuardar(Connection c,int proveedor,FacturaPdf.Linea l,int usuario)throws SQLException{
  Producto p=l.producto;
  if(IdentidadPdfService.mismaDescripcion(l.descripcion,p))return;
  if(!valida(l,p))throw new SQLException("Identidad no autorizada: "+l.descripcion);
  try(var q=c.prepareStatement("SELECT nombre,codigo_barra FROM producto WHERE id_producto=? AND activo=1 FOR UPDATE")){q.setInt(1,p.getIdProducto());try(var rr=q.executeQuery()){if(!rr.next()||!Objects.equals(rr.getString(1),p.getNombre())||!Objects.equals(rr.getString(2),l.codigo))throw new SQLException("Ficha modificada: "+p.getNombre());}}
  if(l.identidadMemorizada){if(!recordada(c,proveedor,l,p))throw new SQLException("Equivalencia verificada ya no vigente");return;}
  if(!SesionUsuario.esAdministrador())throw new SQLException("Requiere administrador");
  try(var q=c.prepareStatement("INSERT INTO factura_pdf_identidad_rc57(id_proveedor,codigo_pdf,descripcion_hash,descripcion_pdf,unidad_pdf,id_producto,nombre_verificado,id_usuario) VALUES(?,?,UNHEX(SHA2(?,256)),?,?,?,?,?) ON DUPLICATE KEY UPDATE id_producto=id_producto")){
   q.setInt(1,proveedor);q.setString(2,l.codigo);q.setString(3,l.descripcion);q.setString(4,l.descripcion);q.setString(5,l.unidad);q.setInt(6,p.getIdProducto());q.setString(7,p.getNombre());q.setInt(8,usuario);q.executeUpdate();}
  if(!recordada(c,proveedor,l,p))throw new SQLException("Otra identidad ya confirmada para esta referencia");
 }
}
