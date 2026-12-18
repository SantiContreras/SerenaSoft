package services;

import Configuracion.conexion;
import model.*;
import java.sql.*;
import java.util.*;

/** Actualiza únicamente la ficha comercial, con confirmación explícita y control concurrente. */
public final class RevisionCatalogoPdfService {
 private RevisionCatalogoPdfService(){}
 public record Ficha(int id,String nombre,Integer marca,Integer categoria,Integer rubro,String stock){}
 public record Cambio(FacturaPdf.Linea linea,Ficha anterior,String nombre,ClasificacionCatalogo.Datos datos){}
 public static Ficha ficha(Producto p){
  return new Ficha(p.getIdProducto(),p.getNombre(),p.getMarca()==null?null:p.getMarca().getIdMarca(),
   p.getCategoria()==null?null:p.getCategoria().getIdCategoria(),p.getRubro()==null?null:p.getRubro().getIdRubro(),p.getUnidadVenta().getCodigo());
 }
 public static ClasificacionCatalogo.Datos datos(Producto p){
  return new ClasificacionCatalogo.Datos(p.getMarca()==null?"":p.getMarca().getNombre(),
   p.getCategoria()==null?"":p.getCategoria().getNombre(),p.getRubro()==null?"":p.getRubro().getNombre());
 }
 public static String sugerirNombre(FacturaPdf.Linea l,Producto p){
  String original=p.getNombre();String stock=p.getUnidadVenta().getCodigo();
  String sugerido=NombreComercialPdf.sugerir(l.descripcion,l.unidad,stock,l.factor);
  // Solo corregimos un nombre existente si la identidad sigue siendo exactamente la misma.
  if(!IdentidadPdfService.mismaDescripcion(l.descripcion,p))return original;
  if(!IdentidadPdfService.mismaDescripcion(sugerido,original,stock))return original;
  // No reemplazar arbitrariamente nombres que ya están limpios.
  if(!IdentidadPdfService.claveComercial(original,stock).equals(IdentidadPdfService.normalizar(original))
    && IdentidadPdfService.claveComercial(sugerido,stock).equals(IdentidadPdfService.normalizar(sugerido)))return sugerido;
  return original;
 }
 public static boolean necesitaRevision(FacturaPdf.Linea l){
  Producto p=l.producto;if(p==null||p.getUnidadVenta()==null||l.revisarFactor)return false;
  var d=datos(p);
  return !sugerirNombre(l,p).equals(p.getNombre())||ClasificacionCatalogo.marcaPendiente(d.marca())||
   ClasificacionCatalogo.clasificacionPendiente(d.categoria())||ClasificacionCatalogo.clasificacionPendiente(d.rubro());
 }
 public static void guardar(List<Cambio> cambios)throws SQLException{
  if(cambios.isEmpty())return;
  try(Connection c=conexion.getConexion()){c.setAutoCommit(false);
   try{
    // Una lectura bloqueante y estable, evitando consultas por cada comparación.
    Map<Integer,Ficha> actuales=new LinkedHashMap<>();
    try(var q=c.prepareStatement("SELECT p.id_producto,p.nombre,p.id_marca,p.id_categoria,p.id_rubro,u.codigo FROM producto p JOIN unidad_medida u ON u.id_unidad=p.id_unidad_venta WHERE p.activo=1 ORDER BY p.id_producto FOR UPDATE");var r=q.executeQuery()){
     while(r.next())actuales.put(r.getInt(1),new Ficha(r.getInt(1),r.getString(2),(Integer)r.getObject(3),(Integer)r.getObject(4),(Integer)r.getObject(5),r.getString(6)));
    }
    Set<Integer> vistos=new HashSet<>();
    for(Cambio cambio:cambios){
     Ficha a=cambio.anterior();String n=cambio.nombre().strip();
     if(!vistos.add(a.id())||!a.equals(actuales.get(a.id())))throw new SQLException("Ficha modificada o duplicada: "+a.nombre());
     if(n.isBlank()||n.length()>180||!IdentidadPdfService.mismaDescripcion(n,a.nombre(),a.stock())||!IdentidadPdfService.mismaDescripcion(n,cambio.linea().descripcion,a.stock()))
      throw new IllegalArgumentException("El nombre debe conservar la identidad comercial: "+a.nombre());
     if(!n.equals(a.nombre()))for(Ficha otra:actuales.values())if(otra.id()!=a.id()&&(IdentidadPdfService.normalizar(n).equals(IdentidadPdfService.normalizar(otra.nombre()))||
       (a.stock().equals(otra.stock())&&IdentidadPdfService.mismaDescripcion(n,otra.nombre(),a.stock()))))throw new SQLException("Ya existe otra ficha con esa identidad: "+otra.nombre());
     var ids=ClasificacionCatalogo.guardar(c,cambio.datos());
     try(var q=c.prepareStatement("UPDATE producto SET nombre=?,id_marca=?,id_categoria=?,id_rubro=? WHERE id_producto=? AND activo=1")){
      q.setString(1,n);q.setObject(2,ids.marca());q.setObject(3,ids.categoria());q.setObject(4,ids.rubro());q.setInt(5,a.id());q.executeUpdate();
     }
     actuales.put(a.id(),new Ficha(a.id(),n,ids.marca(),ids.categoria(),ids.rubro(),a.stock()));
    }
    c.commit();
   }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
  }
 }
}
