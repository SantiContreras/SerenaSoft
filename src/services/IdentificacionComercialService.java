package services;
import java.sql.*;
public final class IdentificacionComercialService {
 private IdentificacionComercialService() {}
 public static boolean gtin(String s){if(s==null||!s.matches("[0-9]{8}|[0-9]{12,14}"))return false;int sum=0,w=3;for(int i=s.length()-2;i>=0;i--){sum+=(s.charAt(i)-'0')*w;w=4-w;}return (10-sum%10)%10==s.charAt(s.length()-1)-'0'&&!s.matches("0+");}
 public static String sugerir(model.FacturaPdf.Linea l){
 return sugerir(l,l.producto!=null&&l.producto.getUnidadVenta()!=null?PresentacionPdf.normalizar(l.producto.getUnidadVenta().getCodigo()):PresentacionPdf.detectar(l.unidad,l.descripcion).unidad());
 }
 public static String sugerir(model.FacturaPdf.Linea l,String stock){
 if(!gtin(l.codigo)||!"UN".equals(stock))return "REFERENCIA";
 if(l.codigo.length()==14)return "PRESENTACION";
 if(!"UN".equals(PresentacionPdf.normalizar(l.unidad)))return "REFERENCIA";
 return "UNIDAD";
 }
 public static boolean rolPermitido(model.FacturaPdf.Linea l,String stock,java.math.BigDecimal factor,String rol){
 if("REFERENCIA".equals(rol))return true;
 if(!gtin(l.codigo)||!"UN".equals(stock))return false;
 if("UNIDAD".equals(rol))return l.codigo.length()!=14;
 return "PRESENTACION".equals(rol)&&factor!=null&&factor.compareTo(java.math.BigDecimal.ONE)>0&&factor.stripTrailingZeros().scale()<=0;
 }
 public static boolean libre(Connection c,String code)throws SQLException{
 String sql="SELECT id_producto FROM producto WHERE codigo=? OR codigo_barra=? OR codigo_interno=? UNION ALL SELECT id_producto FROM producto_codigo_alterno WHERE codigo=? UNION ALL SELECT id_producto FROM producto_presentacion WHERE codigo_barra=?";
 try(PreparedStatement q=c.prepareStatement(sql)){for(int i=1;i<=5;i++)q.setString(i,code);try(ResultSet rs=q.executeQuery()){return !rs.next();}}
 }
 public static String candidatoUnidad(model.FacturaPdf.Linea l,String stock,java.math.BigDecimal factor){return gtin(l.codigo)&&l.codigo.length()!=14&&"UN".equals(stock)&&"UNIDAD".equals(l.rolCodigo)?l.codigo:null;}
 public static void aplicar(Connection c,model.FacturaPdf.Linea l,int id,String stock,java.math.BigDecimal factor)throws SQLException{
 if(!gtin(l.codigo)||!"UN".equals(stock))return;
 String code=l.codigo;
 if("UNIDAD".equals(l.rolCodigo)&&code.length()!=14){
 String anterior;try(var q=c.prepareStatement("SELECT codigo_barra FROM producto WHERE id_producto=? FOR UPDATE")){q.setInt(1,id);try(var r=q.executeQuery()){if(!r.next())throw new SQLException("Producto inexistente");anterior=r.getString(1);}}
 if(code.equals(anterior))return;
 if(!libre(c,code))throw new SQLException("Código comercial ocupado: "+code);
 if(gtin(anterior))throw new SQLException("El producto ya tiene otro GTIN válido; revisar identidad: "+code);
 if(anterior!=null&&!anterior.isBlank()){
 try(var q=c.prepareStatement("SELECT id_producto FROM producto_codigo_alterno WHERE codigo=?")){q.setString(1,anterior);try(var r=q.executeQuery()){if(r.next()){if(r.getInt(1)!=id)throw new SQLException("Alias ocupado: "+anterior);}else try(var a=c.prepareStatement("INSERT INTO producto_codigo_alterno(codigo,id_producto) VALUES(?,?)")){a.setString(1,anterior);a.setInt(2,id);a.executeUpdate();}}}}
 try(var q=c.prepareStatement("UPDATE producto SET codigo_barra=? WHERE id_producto=?")){q.setString(1,code);q.setInt(2,id);q.executeUpdate();}
 }else if("PRESENTACION".equals(l.rolCodigo)){
 if(factor.compareTo(java.math.BigDecimal.ONE)<=0||factor.stripTrailingZeros().scale()>0)throw new SQLException("Factor de embalaje inválido: "+code);
 int pres;String actual;try(var q=c.prepareStatement("SELECT pp.id_presentacion,pp.codigo_barra FROM producto_presentacion pp JOIN unidad_medida u ON u.id_unidad=pp.id_unidad_compra WHERE pp.id_producto=? AND u.codigo=? AND pp.factor_conversion=? AND pp.activo=1 ORDER BY pp.id_presentacion FOR UPDATE")){q.setInt(1,id);q.setString(2,PresentacionPdf.normalizar(l.unidad));q.setBigDecimal(3,factor);try(var r=q.executeQuery()){if(!r.next())throw new SQLException("Presentación inexistente");pres=r.getInt(1);actual=r.getString(2);if(r.next())throw new SQLException("Presentaciones duplicadas: revisar "+code);}}
 if(code.equals(actual))return;if(actual!=null&&!actual.isBlank()||!libre(c,code))throw new SQLException("Código de presentación en conflicto: "+code);
 try(var q=c.prepareStatement("UPDATE producto_presentacion SET codigo_barra=? WHERE id_presentacion=?")){q.setString(1,code);q.setInt(2,pres);q.executeUpdate();}
 }
 }
}
