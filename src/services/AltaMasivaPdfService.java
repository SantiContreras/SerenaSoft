package services;
import Configuracion.conexion;
import model.*;
import java.sql.*;
import java.math.*;
import java.util.*;
public class AltaMasivaPdfService {
 public record Alta(FacturaPdf.Linea linea,String nombre,String unidadStock,BigDecimal factor,BigDecimal precio,int iva,ClasificacionCatalogo.Datos clasificacion){ public Alta(FacturaPdf.Linea l,String n,String u,BigDecimal f,BigDecimal p,int i){this(l,n,u,f,p,i,new ClasificacionCatalogo.Datos("","",""));}}
 public void crear(FacturaPdf f,Proveedor p,List<Alta> altas,Set<FacturaPdf.Linea> autorizadas)throws SQLException{
 if(!MemoriaFacturaPdfService.mismoProveedor(f,p)||!f.alertas.isEmpty()||altas.isEmpty())throw new IllegalArgumentException("Proveedor o conciliación pendiente");
 var ids=new LinkedHashMap<FacturaPdf.Linea,Integer>();
 try(Connection c=conexion.getConexion()){c.setAutoCommit(false);try{ids.putAll(crearEnTransaccion(c,f,p,altas,autorizadas));c.commit();}catch(SQLException|RuntimeException e){c.rollback();throw e;} }
 for(var entry:ids.entrySet()){entry.getKey().producto=new Dao.ProductoDao().buscarPorId(entry.getValue());}
 }
 public Map<FacturaPdf.Linea,Integer> crearEnTransaccion(Connection c,FacturaPdf f,Proveedor p,List<Alta> altas,Set<FacturaPdf.Linea> autorizadas)throws SQLException{return crearEnTransaccion(c,f,p,altas,autorizadas,ProgresoRecepcion.NULO); }
 public Map<FacturaPdf.Linea,Integer> crearEnTransaccion(Connection c,FacturaPdf f,Proveedor p,List<Alta> altas,Set<FacturaPdf.Linea> autorizadas,ProgresoRecepcion progreso)throws SQLException{
 if(!MemoriaFacturaPdfService.mismoProveedor(f,p)||!f.alertas.isEmpty())throw new IllegalArgumentException("Proveedor o conciliación pendiente");
 var ids=new LinkedHashMap<FacturaPdf.Linea,Integer>();
 var tasas=ControlIvaVentaPdf.tasas(c); for(Alta a:altas)ControlIvaVentaPdf.validar(f,a,tasas);
 var unidades=new HashMap<String,Integer>();var clasificaciones=new HashMap<ClasificacionCatalogo.Datos,ClasificacionCatalogo.Ids>();
 progreso.actualizar("Validando altas nuevas",0,0);
 Long repetida=ControlFacturaPdf.buscar(c,f,p);if(repetida!=null)throw new SQLException("Factura ya registrada: compra "+repetida);
 var indice=new IdentidadPdfService.Indice(IdentidadPdfService.cargar(c));
 var claves=new HashSet<String>();var nombres=new HashSet<String>();var conflictos=new ArrayList<String>();
 var pesables=new HashSet<String>();try(var q=c.prepareStatement("SELECT p.nombre FROM producto p JOIN unidad_medida u ON u.id_unidad=p.id_unidad_venta WHERE u.codigo='KG' AND (p.observaciones IS NULL OR p.observaciones NOT LIKE 'CONSOLIDADO en producto %')");var r=q.executeQuery()){while(r.next())pesables.add(IdentidadPdfService.claveComercial(r.getString(1),"KG"));}

 for(Alta a:altas){String k=IdentidadPdfService.claveComercial(a.nombre(),a.unidadStock());if("KG".equals(a.unidadStock())&&pesables.contains(k))conflictos.add("Ya existe un pesable con la identidad: "+a.nombre());if(!nombres.add(k))conflictos.add("Repetido en esta factura: "+a.nombre());if(indice.buscar(a.linea().codigo,a.nombre(),0).stream().anyMatch(x->IdentidadPdfService.mismaDescripcion(a.nombre(),x.nombre())))conflictos.add("Ya existe: "+a.nombre());}if(!conflictos.isEmpty())throw new IllegalArgumentException("No se registró ningún producto. Revisá estas coincidencias:\n"+String.join("\n",conflictos));
 for(Alta a:altas){var l=a.linea();if(!claves.add(l.codigo+"\u0000"+l.unidad+"\u0000"+l.descripcion))throw new IllegalArgumentException("La factura repite el código "+l.codigo+" en la misma presentación. Revisá las filas antes de registrar.");}
 for(Alta a:altas){try{var l=a.linea();if((l.producto!=null&&l.producto.getIdProducto()>0)||l.codigo==null||l.codigo.isBlank()||a.nombre().isBlank()||a.factor().signum()<=0||a.factor().stripTrailingZeros().scale()>3||a.precio().signum()<=0||l.cantidad.signum()<=0||l.importe.signum()<0)throw new IllegalArgumentException("Datos inválidos: "+a.nombre());
 if(a.nombre().length()>180||!IdentidadPdfService.mismaDescripcion(a.nombre(),l.descripcion,a.unidadStock())||!a.nombre().equals(NombreComercialPdf.sugerir(a.nombre(),l.unidad,a.unidadStock(),a.factor())))throw new IllegalArgumentException("Nombre incompatible con el producto de factura: "+a.nombre());
 var similares=indice.buscar(l.codigo,l.descripcion,0); if(similares.isEmpty()) similares=indice.buscar(l.codigo,a.nombre(),0); if(!similares.isEmpty()&&(!autorizadas.contains(l)))throw new IllegalArgumentException("Revisión obligatoria: "+a.nombre()+" / "+similares.get(0).nombre());
 if(!Set.of("UN","KG").contains(a.unidadStock()))throw new IllegalArgumentException("Unidad de stock inválida"); if("KG".equals(PresentacionPdf.normalizar(l.unidad))&&(!"KG".equals(a.unidadStock())||a.factor().compareTo(BigDecimal.ONE)!=0))throw new IllegalArgumentException("Compra por KG requiere stock KG y factor 1");
 if(!IdentificacionComercialService.rolPermitido(l,a.unidadStock(),a.factor(),l.rolCodigo))throw new IllegalArgumentException("Rol de código incompatible: "+a.nombre());
 PesoRecepcion.verificar(l,a.unidadStock()); boolean variable=PesoRecepcion.variable(l,a.unidadStock()); int compra=unidadCache(c,unidades,variable?"KG":l.unidad),venta=unidadCache(c,unidades,a.unidadStock());BigDecimal stock=l.pesoTotalReal!=null?l.pesoTotalReal:l.cantidad.multiply(a.factor()); BigDecimal factorCatalogo=variable?BigDecimal.ONE:a.factor();if(stock.stripTrailingZeros().scale()>3||(!a.unidadStock().equals("KG")&&stock.stripTrailingZeros().scale()>0))throw new IllegalArgumentException("Cantidad incompatible: "+a.nombre());
 // El código del proveedor no es un código comercial global.
 String codigoInterno="TMP-"+UUID.randomUUID().toString();
 try(PreparedStatement q=c.prepareStatement("SELECT id_producto FROM producto WHERE nombre=?")){q.setString(1,a.nombre());try(ResultSet r=q.executeQuery()){if(r.next())throw new IllegalArgumentException("Ya existe un artículo con ese nombre: "+a.nombre()+". Elegí el existente o diferenciá el nombre del nuevo.");}}

 BigDecimal costo=l.importe.divide(stock,2,RoundingMode.HALF_UP);int id; var cl=clasificaciones.get(a.clasificacion());if(cl==null){cl=ClasificacionCatalogo.guardar(c,a.clasificacion());clasificaciones.put(a.clasificacion(),cl);}
 try(PreparedStatement q=c.prepareStatement("INSERT INTO producto(codigo,nombre,id_unidad_compra,id_unidad_venta,factor_conversion,precio_compra,precio_venta,id_iva,es_pesable,activo,observaciones,id_marca,id_categoria,id_rubro,descripcion) VALUES(?,?,?,?,?,?,?,?,?,1,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){q.setString(1,codigoInterno);q.setString(2,a.nombre());q.setInt(3,compra);q.setInt(4,venta);q.setBigDecimal(5,factorCatalogo);q.setBigDecimal(6,costo);q.setBigDecimal(7,a.precio());q.setInt(8,a.iva());q.setBoolean(9,a.unidadStock().equals("KG"));q.setString(10,"Alta PDF RC56");q.setObject(11,cl.marca());q.setObject(12,cl.categoria());q.setObject(13,cl.rubro());q.setString(14,a.nombre());q.executeUpdate();try(ResultSet r=q.getGeneratedKeys()){if(!r.next())throw new SQLException("Sin ID");id=r.getInt(1);}}
 // Código estable derivado del ID, sin atribuir un GTIN no verificado.
 String comercial="ART-"+String.format(java.util.Locale.ROOT,"%08d",id);
 String ssp="SSP-"+id;
 String etiqueta=ssp;
 String candidato=IdentificacionComercialService.candidatoUnidad(l,a.unidadStock(),a.factor());
 if(candidato!=null){if(!IdentificacionComercialService.libre(c,candidato))throw new SQLException("EAN ocupado: "+candidato); etiqueta=candidato;}
 if(!IdentificacionComercialService.libre(c,ssp))throw new SQLException("SSP en conflicto: "+ssp);
 if(!etiqueta.equals(ssp))try(PreparedStatement q=c.prepareStatement("INSERT INTO producto_codigo_alterno(codigo,id_producto) VALUES(?,?)")){q.setString(1,ssp);q.setInt(2,id);q.executeUpdate();}
 try(PreparedStatement q=c.prepareStatement("SELECT id_producto FROM producto WHERE id_producto<>? AND (codigo=? OR codigo_barra=?)")){q.setInt(1,id);q.setString(2,etiqueta);q.setString(3,etiqueta);try(ResultSet r=q.executeQuery()){if(r.next())throw new SQLException("Código propio en conflicto: "+etiqueta);}}
 try(PreparedStatement q=c.prepareStatement("UPDATE producto SET codigo=?, codigo_interno=?, codigo_barra=? WHERE id_producto=?")){q.setString(1,comercial);q.setString(2,comercial);q.setString(3,etiqueta);q.setInt(4,id);q.executeUpdate();}
 codigoInterno=comercial;
 try(PreparedStatement q=c.prepareStatement("INSERT INTO producto_presentacion(id_producto,nombre,id_unidad_compra,factor_conversion,es_predeterminada,activo) VALUES(?,?,?,?,1,1)")){q.setInt(1,id);q.setString(2,variable?"KG":l.unidad);q.setInt(3,compra);q.setBigDecimal(4,factorCatalogo);q.executeUpdate();}
 try(PreparedStatement q=c.prepareStatement("INSERT INTO factura_pdf_equivalencia(id_proveedor,codigo_pdf,unidad_pdf,descripcion_pdf,id_producto,factor,unidad_stock) VALUES(?,?,?,?,?,?,?)")){q.setInt(1,p.getIdProveedor());q.setString(2,l.codigo);q.setString(3,l.unidad);q.setString(4,l.descripcion);q.setInt(5,id);q.setBigDecimal(6,factorCatalogo);q.setString(7,a.unidadStock());q.executeUpdate();}
 if("PRESENTACION".equals(l.rolCodigo))IdentificacionComercialService.aplicar(c,l,id,a.unidadStock(),a.factor());
 indice.agregar(new IdentidadPdfService.Entrada(id,codigoInterno,etiqueta,a.nombre(),true));ids.put(l,id);progreso.actualizar("Registrando productos nuevos",ids.size(),altas.size());
 }catch(SQLException ex){throw new SQLException("Producto: "+a.nombre()+" | Código PDF: "+a.linea().codigo+" | "+ex.getMessage(),ex.getSQLState(),ex.getErrorCode(),ex);}
 }return ids;
 }
 public static Producto borrador(Alta a,int id){
 var p=new Producto();p.setIdProducto(id);p.setNombre(a.nombre());p.setDescripcion(a.nombre());p.setCodigo("BORRADOR-"+(-id));p.setCodigoBarra("UNIDAD".equals(a.linea().rolCodigo)?a.linea().codigo:"BORRADOR-"+(-id));p.setActivo(true);p.setControlaStock(true);p.setPesable("KG".equals(a.unidadStock()));
 var u=new UnidadMedida();u.setCodigo(a.unidadStock());u.setPermiteDecimales(p.isPesable());u.setActivo(true);p.setUnidadVenta(u);p.setUnidadCompra(u);p.setFactorConversion(a.factor());p.setPrecioCompra(a.linea().importe.divide(a.linea().stock(),2,RoundingMode.HALF_UP));p.setPrecioVenta(a.precio());return p;
 }
 private static int unidadCache(Connection c,Map<String,Integer> cache,String codigo)throws SQLException{String k=PresentacionPdf.normalizar(codigo);Integer id=cache.get(k);if(id==null){id=unidad(c,k);cache.put(k,id);}return id;}
 static int unidad(Connection c,String codigo)throws SQLException{
 String u=PresentacionPdf.normalizar(codigo);
 Map<String,String> conocidas=PresentacionPdf.UNIDADES;
 if(conocidas.containsKey(u))try(PreparedStatement q=c.prepareStatement("INSERT INTO unidad_medida(codigo,nombre,permite_decimales,activo) VALUES(?,?,?,1) ON DUPLICATE KEY UPDATE permite_decimales=IF(codigo='KG',1,permite_decimales)")){q.setString(1,u);q.setString(2,conocidas.get(u));q.setBoolean(3,u.equals("KG"));q.executeUpdate();}
 try(PreparedStatement q=c.prepareStatement("SELECT id_unidad,activo FROM unidad_medida WHERE codigo=?")){q.setString(1,u);try(ResultSet r=q.executeQuery()){if(r.next()){if(!r.getBoolean("activo"))throw new IllegalArgumentException("Unidad desactivada: "+u);return r.getInt("id_unidad");}}}
 throw new IllegalArgumentException("Unidad desconocida: "+u+". Requiere configuración.");
 }
}
