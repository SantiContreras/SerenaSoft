package services;
import model.*; import Dao.*; import Configuracion.conexion; import sesion.SesionUsuario;
import java.sql.*; import java.math.*; import java.util.*;
public class ImportacionCompraService {
 private static BigDecimal money(BigDecimal n){return n.setScale(2,RoundingMode.HALF_UP);}
 private static PreparedStatement stmt(Connection c,String sql,Object... args)throws SQLException{PreparedStatement p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p;}
 private static void exec(Connection c,String sql,Object... args)throws SQLException{try(var p=stmt(c,sql,args)){p.executeUpdate();}}
 private static long insert(Connection c,String sql,Object... args)throws SQLException{try(var p=stmt(c,sql,args)){p.executeUpdate();try(var r=p.getGeneratedKeys()){if(!r.next())throw new SQLException("Sin ID generado");return r.getLong(1);}}}
 public static void validarIdentidades(FacturaPdf f){
 Map<Integer,FacturaPdf.Linea> vistos=new HashMap<>();
 for(var l:f.lineas){if(l.producto==null)throw new IllegalArgumentException("Falta vincular: "+l.descripcion+" ("+l.codigo+")");
 if(!IdentidadPdfService.mismaDescripcion(l.descripcion,l.producto.getNombre()))throw new IllegalArgumentException("Producto incompatible: "+l.descripcion+" / "+l.producto.getNombre()+". Revisá la vinculación.");
 var anterior=vistos.putIfAbsent(l.producto.getIdProducto(),l);if(anterior!=null)throw new IllegalArgumentException("Dos renglones apuntan al mismo producto: "+anterior.descripcion+" / "+l.descripcion+". Revisá ambas vinculaciones antes de continuar.");}
 }
 public long confirmar(FacturaPdf f,Proveedor p,Deposito d, Map<Integer,DecisionPrecio> precios)throws Exception{
 if(!SesionUsuario.haySesion()||!MemoriaFacturaPdfService.mismoProveedor(f,p)||d==null||!d.isActivo()||!f.alertas.isEmpty()||f.lineas.isEmpty())throw new IllegalArgumentException("Revise sesión, proveedor, depósito y alertas");
 if(f.original==null||f.fecha==null||f.numero==null||!f.numero.matches("[0-9]{5}-[0-9]{8}")||!f.letra.matches("[ABC]"))throw new IllegalArgumentException("Comprobante incompleto");
 if(f.descuento.signum()!=0)throw new IllegalArgumentException("Descuento global requiere distribución antes de recibir");
 validarIdentidades(f);
 BigDecimal sum=BigDecimal.ZERO,iva=BigDecimal.ZERO;Set<Integer> ids=new HashSet<>();
 for(var l:f.lineas){if(l.producto==null||l.revisarFactor||l.factor==null||l.factor.signum()<=0||l.cantidad.signum()<=0||l.importe.signum()<0||!ids.add(l.producto.getIdProducto()))throw new IllegalArgumentException("Revise artículo "+l.codigo);l.factor.setScale(3,RoundingMode.UNNECESSARY);l.cantidad.setScale(3,RoundingMode.UNNECESSARY);l.stock().setScale(3,RoundingMode.UNNECESSARY);if(money(money(l.costo).multiply(l.cantidad)).compareTo(l.importe)!=0)throw new IllegalArgumentException("Costo por presentación no representable: "+l.codigo);sum=sum.add(l.importe);if(f.letra.equals("A"))iva=iva.add(l.totalConIva.subtract(l.importe));}
 if(sum.compareTo(f.subtotal)!=0||sum.add(f.iva).add(f.otrosTributos).compareTo(f.total)!=0||(f.letra.equals("A")?!ConciliacionIvaPdf.valida(f):iva.compareTo(f.iva)!=0))throw new IllegalArgumentException("Importes no conciliados");
 int usuario=SesionUsuario.getUsuarioActual().getIdUsuario(), dep=d.getIdDeposito(), prov=p.getIdProveedor();String numero=f.letra+" "+f.numero;
 try(Connection c=conexion.getConexion()){
 try(var q=stmt(c,"SELECT GET_LOCK('serena_importacion_pdf',10)");var r=q.executeQuery()){if(!r.next()||r.getInt(1)!=1)throw new SQLException("Otra recepción en curso");}
 try{c.setAutoCommit(false);
 try(var q=stmt(c,"SELECT cuit,activo,razon_social FROM proveedor WHERE id_proveedor=? FOR UPDATE",prov);var r=q.executeQuery()){if(!r.next()||!r.getBoolean(2)||!MemoriaFacturaPdfService.cuit(r.getString(1)).equals(MemoriaFacturaPdfService.cuit(f.cuit)))throw new SQLException("Proveedor modificado");}
 try(var q=stmt(c,"SELECT activo FROM deposito WHERE id_deposito=? FOR UPDATE",dep);var r=q.executeQuery()){if(!r.next()||!r.getBoolean(1))throw new SQLException("Depósito inactivo");}
 Long repetida=ControlFacturaPdf.buscar(c,f,p);if(repetida!=null)throw new SQLException("Factura ya registrada: compra "+repetida);
 long id=insert(c,"INSERT INTO compra(id_proveedor,id_usuario,id_deposito,numero_comprobante,origen_carga,subtotal,descuento,total,estado,observaciones) VALUES(?,?,?,?,'PDF',?,0,?,'CONFIRMADA',?)",prov,usuario,dep,numero,sum,sum,"Recepción PDF | total comprobante "+f.total);
 var lineas=new ArrayList<>(f.lineas);lineas.sort(Comparator.comparingInt(l->l.producto.getIdProducto()));
 for(var l:lineas){int prod=l.producto.getIdProducto();BigDecimal stock=l.stock();String unidad;
 try(var q=stmt(c,"SELECT p.activo,p.controla_stock,u.codigo,u.permite_decimales,p.es_pesable FROM producto p JOIN unidad_medida u ON u.id_unidad=p.id_unidad_venta WHERE p.id_producto=? AND u.activo=1 FOR UPDATE",prod);var r=q.executeQuery()){if(!r.next()||!r.getBoolean(1)||!r.getBoolean(2)||(!r.getBoolean(4)&&stock.stripTrailingZeros().scale()>0))throw new SQLException("Producto incompatible: "+l.codigo);unidad=r.getString(3);if(r.getBoolean(5)!="KG".equalsIgnoreCase(unidad))throw new SQLException("Clasificación pesable incompatible: "+l.codigo);}
 new MemoriaFacturaPdfService().configurar(c,l,l.producto,l.factor);
 if(!unidad.equalsIgnoreCase(l.producto.getUnidadVenta().getCodigo())||!new ProductoPresentacionDao().existeActiva(prod,l.unidad,l.factor,c))throw new SQLException("Presentación no configurada: "+l.codigo);
 new MemoriaFacturaPdfService().guardar(c,f,p,l,l.producto,l.factor);
 IdentificacionComercialService.aplicar(c,l,prod,unidad,l.factor);
 long det=insert(c,"INSERT INTO compra_detalle(id_compra,id_producto,unidad_compra,factor_conversion,cantidad,cantidad_stock,costo_unitario,subtotal) VALUES(?,?,?,?,?,?,?,?)",id,prod,l.unidad,l.factor,l.cantidad,stock,money(l.costo),l.importe);
 exec(c,"INSERT INTO stock_producto(id_producto,id_deposito,cantidad) VALUES(?,?,0) ON DUPLICATE KEY UPDATE id_stock=id_stock",prod,dep);BigDecimal anterior;
 try(var q=stmt(c,"SELECT cantidad FROM stock_producto WHERE id_producto=? AND id_deposito=? FOR UPDATE",prod,dep);var r=q.executeQuery()){if(!r.next())throw new SQLException("Stock inexistente");anterior=r.getBigDecimal(1);}
 exec(c,"UPDATE stock_producto SET cantidad=? WHERE id_producto=? AND id_deposito=?",anterior.add(stock),prod,dep);
 exec(c,"INSERT INTO movimiento_stock(id_producto,id_deposito,id_usuario,tipo_movimiento,id_detalle_origen,cantidad,stock_anterior,stock_posterior,observaciones) VALUES(?,?,?,'COMPRA',?,?,?,?,?)",prod,dep,usuario,det,stock,anterior,anterior.add(stock),"Recepción PDF "+numero);
 BigDecimal costo=l.importe.divide(stock,2,RoundingMode.HALF_UP);DecisionPrecio decision=precios.get(prod);if(decision==null)throw new SQLException("Falta decisión de precio");
 try(var q=stmt(c,"SELECT precio_compra,precio_venta FROM producto WHERE id_producto=? FOR UPDATE",prod);var r=q.executeQuery()){if(!r.next()||r.getBigDecimal(1).compareTo(decision.costoAnterior())!=0||r.getBigDecimal(2).compareTo(decision.ventaAnterior())!=0)throw new SQLException("Precios cambiaron: vuelva a revisar");}
 BigDecimal venta=decision.ventaNueva();if(venta.signum()<=0||venta.compareTo(costo)<0)throw new SQLException("Venta inválida");
 exec(c,"UPDATE producto SET precio_compra=?,precio_venta=?,margen_porcentaje=CASE WHEN ?>0 THEN ROUND((?-?)/?*100,2) ELSE 0 END WHERE id_producto=?",costo,venta,costo,venta,costo,costo,prod);
 if(costo.compareTo(decision.costoAnterior())!=0||venta.compareTo(decision.ventaAnterior())!=0)exec(c,"INSERT INTO producto_precio_historial(id_producto,id_compra,id_usuario,costo_anterior,costo_nuevo,venta_anterior,venta_nueva,origen) VALUES(?,?,?,?,?,?,?,'PDF')",prod,id,usuario,decision.costoAnterior(),costo,decision.ventaAnterior(),venta);
 }
 exec(c,"INSERT INTO compra_adjunto(id_compra,nombre_archivo,tipo_mime,contenido) VALUES(?,?,?,?)",id,f.nombreArchivo,"application/pdf",f.original);
 exec(c,"INSERT INTO compra_fiscal(id_compra,tipo_comprobante,letra,punto_venta,numero,fecha_emision,cuit_emisor,neto_gravado,importe_exento,neto_no_gravado,iva_discriminado,otros_tributos,total_comprobante,diferencia_con_compra,observaciones_fiscales) VALUES(?,'FACTURA',?,?,?,?,?,?,?,?,?,?,?,?,?)",id,f.letra,f.numero.substring(0,5),f.numero.substring(6),java.sql.Date.valueOf(f.fecha),MemoriaFacturaPdfService.cuit(f.cuit),f.netoGravado,f.exento,f.noGravado,f.iva,f.otrosTributos,f.total,f.total.subtract(sum),"PDF: crédito fiscal no computado; IVA incluido informado: "+f.ivaIncluido+(f.letra.equals("A")?"; ajuste IVA detalle: "+ConciliacionIvaPdf.ajuste(f):""));
 if(f.letra.equals("A")){Map<BigDecimal,BigDecimal[]> grupos=new TreeMap<>();for(var l:lineas){if(!l.condicionFiscal.equals("GRAVADO"))continue;var a=grupos.computeIfAbsent(l.alicuota,k->new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO});a[0]=a[0].add(l.importe);a[1]=a[1].add(l.totalConIva.subtract(l.importe));}if(grupos.size()==1)grupos.values().iterator().next()[1]=grupos.values().iterator().next()[1].add(ConciliacionIvaPdf.ajuste(f));for(var e:grupos.entrySet())exec(c,"INSERT INTO compra_fiscal_iva(id_compra,alicuota,base_imponible,importe_iva) VALUES(?,?,?,?)",id,e.getKey(),e.getValue()[0],e.getValue()[1]);}
 c.commit();return id;
 }catch(Exception e){c.rollback();throw e;}finally{c.setAutoCommit(true);try(var q=c.createStatement()){q.execute("SELECT RELEASE_LOCK('serena_importacion_pdf')");}}
 }
 }
}
