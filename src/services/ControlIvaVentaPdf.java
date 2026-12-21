package services;
import java.sql.*;
import java.math.*;
import java.util.*;
import sesion.SesionUsuario;
/** No decide impuestos: exige autorización para usar una tasa distinta a la informada. */
public final class ControlIvaVentaPdf {
 private ControlIvaVentaPdf(){}
 public static boolean requiereAutorizacion(String letra, model.FacturaPdf.Linea l, BigDecimal tasa){
  return !"A".equalsIgnoreCase(letra)||!"GRAVADO".equals(l.condicionFiscal)||l.alicuota==null||l.alicuota.compareTo(tasa)!=0;
 }
 public static Map<Integer,BigDecimal> tasas(Connection c)throws SQLException{
  var m=new HashMap<Integer,BigDecimal>();
  try(var q=c.prepareStatement("SELECT id_iva,porcentaje FROM tipo_iva WHERE activo=1 FOR UPDATE");var r=q.executeQuery()){while(r.next())m.put(r.getInt(1),r.getBigDecimal(2));}
  return m;
 }
 public static void validar(model.FacturaPdf f,AltaMasivaPdfService.Alta a,Map<Integer,BigDecimal> tasas){
  BigDecimal tasa=tasas.get(a.iva());if(tasa==null)throw new IllegalArgumentException("IVA de venta inactivo: "+a.nombre());
  if(requiereAutorizacion(f.letra,a.linea(),tasa)&&!SesionUsuario.esAdministrador())throw new IllegalArgumentException("IVA de venta requiere autorización de administrador: "+a.nombre());
 }
}
