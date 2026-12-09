package services;
import java.sql.*;import model.*;import Configuracion.conexion;
public final class ControlFacturaPdf {
 public static Long buscar(FacturaPdf f, Proveedor p)throws SQLException {try(Connection c=conexion.getConexion()){return buscar(c,f,p);}}
 public static Long buscar(Connection c,FacturaPdf f,Proveedor p)throws SQLException {
 if(f==null||f.numero==null||!f.numero.matches("[0-9]{5}-[0-9]{8}")||MemoriaFacturaPdfService.cuit(f.cuit).length()!=11)return null;
 String sql="SELECT c.id_compra FROM compra c LEFT JOIN compra_fiscal cf ON cf.id_compra=c.id_compra WHERE c.estado<>'ANULADA' AND ((REPLACE(REPLACE(cf.cuit_emisor,'-',''),' ','')=? OR ((cf.cuit_emisor IS NULL OR TRIM(cf.cuit_emisor)='') AND c.id_proveedor=?)) AND cf.tipo_comprobante='FACTURA' AND cf.letra=? AND cf.punto_venta REGEXP '^[0-9]+$' AND cf.numero REGEXP '^[0-9]+$' AND CAST(cf.punto_venta AS UNSIGNED)=? AND CAST(cf.numero AS UNSIGNED)=? OR cf.id_compra IS NULL AND c.id_proveedor=? AND c.numero_comprobante IN (?,?,?)) LIMIT 1";
 try(PreparedStatement q=c.prepareStatement(sql)){int id=p==null?-1:p.getIdProveedor();q.setString(1,MemoriaFacturaPdfService.cuit(f.cuit));q.setInt(2,id);q.setString(3,f.letra);q.setInt(4,Integer.parseInt(f.numero.substring(0,5)));q.setLong(5,Long.parseLong(f.numero.substring(6)));q.setInt(6,id);q.setString(7,f.letra+" "+f.numero);q.setString(8,"DEMO "+f.letra+" "+f.numero);q.setString(9,f.numero);try(ResultSet r=q.executeQuery()){return r.next()?r.getLong(1):null;}}
 }
}
