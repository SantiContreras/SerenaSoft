package services;
import model.*; import Dao.*; import Configuracion.conexion; import sesion.SesionUsuario;
import java.sql.*; import java.math.*; import java.util.*;
public class ImportacionCompraService {
 private static void verificarLote(int[] resultados)throws SQLException{for(int n:resultados)if(n==Statement.EXECUTE_FAILED||n==0)throw new SQLException("Escritura incompleta en lote");}
 private static BigDecimal money(BigDecimal n){return n.setScale(2,RoundingMode.HALF_UP);}
 private static PreparedStatement stmt(Connection c,String sql,Object... args)throws SQLException{PreparedStatement p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p;}
 private static void exec(Connection c,String sql,Object... args)throws SQLException{try(var p=stmt(c,sql,args)){p.executeUpdate();}}
 private static long insert(Connection c,String sql,Object... args)throws SQLException{try(var p=stmt(c,sql,args)){p.executeUpdate();try(var r=p.getGeneratedKeys()){if(!r.next())throw new SQLException("Sin ID generado");return r.getLong(1);}}}
 public static void validarIdentidades(FacturaPdf f){
 Map<Integer,FacturaPdf.Linea> vistos=new HashMap<>();
 for(var l:f.lineas){if(l.producto==null)throw new IllegalArgumentException("Falta vincular: "+l.descripcion+" ("+l.codigo+")");
 if(!IdentidadConfirmadaPdf.valida(l,l.producto))throw new IllegalArgumentException("Producto incompatible: "+l.descripcion+" / "+l.producto.getNombre()+". Revisá la vinculación.");
 var anterior=vistos.putIfAbsent(l.producto.getIdProducto(),l);if(anterior!=null)throw new IllegalArgumentException("Dos renglones apuntan al mismo producto: "+anterior.descripcion+" / "+l.descripcion+". Revisá ambas vinculaciones antes de continuar.");}
 }
 public long confirmar(FacturaPdf f,Proveedor p,Deposito d, Map<Integer,DecisionPrecio> precios)throws Exception{
 return confirmar(f,p,d,precios,List.of(),Set.of(),List.of(),Map.of());
 }
 public long confirmar(FacturaPdf f,Proveedor p,Deposito d,Map<Integer,DecisionPrecio> precios,List<AltaMasivaPdfService.Alta> altas,Set<FacturaPdf.Linea> autorizadas,List<RevisionCatalogoPdfService.Cambio> cambios,Map<Integer,String> renombres)throws Exception{return confirmar(f,p,d,precios,altas,autorizadas,cambios,renombres,ProgresoRecepcion.NULO); }
 public long confirmar(FacturaPdf f,Proveedor p,Deposito d,Map<Integer,DecisionPrecio> precios,List<AltaMasivaPdfService.Alta> altas,Set<FacturaPdf.Linea> autorizadas,List<RevisionCatalogoPdfService.Cambio> cambios,Map<Integer,String> renombres,ProgresoRecepcion progreso)throws Exception{
 if(!SesionUsuario.haySesion()||!MemoriaFacturaPdfService.mismoProveedor(f,p)||d==null||!d.isActivo()||!f.alertas.isEmpty()||f.lineas.isEmpty())throw new IllegalArgumentException("Revise sesión, proveedor, depósito y alertas");
 progreso.actualizar("Validando comprobante e identidades",0,0);
 NumeroComprobantePdf.validar(f);
 if(f.descuento.signum()!=0)throw new IllegalArgumentException("Descuento global requiere distribución antes de recibir");
 validarIdentidades(f);
 BigDecimal sum=BigDecimal.ZERO,iva=BigDecimal.ZERO;Set<Integer> ids=new HashSet<>();
 for(var l:f.lineas){if(l.producto==null||l.revisarFactor||l.factor==null||l.factor.signum()<=0||l.cantidad.signum()<=0||l.importe.signum()<0||!ids.add(l.producto.getIdProducto()))throw new IllegalArgumentException("Revise artículo "+l.codigo);PesoRecepcion.verificar(l,l.producto.getUnidadVenta().getCodigo());l.factor.setScale(3,RoundingMode.UNNECESSARY);l.cantidad.setScale(3,RoundingMode.UNNECESSARY);l.stock().setScale(3,RoundingMode.UNNECESSARY);if(!RedondeoImportePdf.costoConciliado(l))throw new IllegalArgumentException("Costo por presentación no conciliado: "+l.codigo);sum=sum.add(l.importe);if(f.letra.equals("A"))iva=iva.add(l.totalConIva.subtract(l.importe));}
 if(sum.compareTo(f.subtotal)!=0||sum.add(f.iva).add(f.otrosTributos).compareTo(f.total)!=0||(f.letra.equals("A")?!ConciliacionIvaPdf.valida(f):iva.compareTo(f.iva)!=0))throw new IllegalArgumentException("Importes no conciliados");
 int usuario=SesionUsuario.getUsuarioActual().getIdUsuario(), dep=d.getIdDeposito(), prov=p.getIdProveedor();String numero=f.letra+" "+f.numero;
 progreso.actualizar("Esperando acceso a la base de datos",0,0);
 try(Connection c=conexion.getConexion()){
 try(var q=stmt(c,"SELECT GET_LOCK('serena_importacion_pdf',10)");var r=q.executeQuery()){if(!r.next()||r.getInt(1)!=1)throw new SQLException("Otra recepción en curso");}
 Map<FacturaPdf.Linea,Integer> temporales=new IdentityHashMap<>();Map<Integer,DecisionPrecio> decisiones=new HashMap<>(precios);
 try{c.setAutoCommit(false);
 try(var q=stmt(c,"SELECT cuit,activo,razon_social FROM proveedor WHERE id_proveedor=? FOR UPDATE",prov);var r=q.executeQuery()){if(!r.next()||!r.getBoolean(2)||!MemoriaFacturaPdfService.cuit(r.getString(1)).equals(MemoriaFacturaPdfService.cuit(f.cuit)))throw new SQLException("Proveedor modificado");}
 try(var q=stmt(c,"SELECT activo FROM deposito WHERE id_deposito=? FOR UPDATE",dep);var r=q.executeQuery()){if(!r.next()||!r.getBoolean(1))throw new SQLException("Depósito inactivo");}
 try(var q=stmt(c,"SELECT id_detalle FROM compra_detalle_pdf_snapshot WHERE 1=0");var r=q.executeQuery()){}catch(SQLException ex){throw new SQLException("Falta instalar SQL RC54: 01_RC54_historial_recepcion.sql",ex.getSQLState(),ex.getErrorCode());}
 try(var q=stmt(c,"SELECT id_detalle FROM compra_detalle_pdf_peso WHERE 1=0");var r=q.executeQuery()){}catch(SQLException ex){throw new SQLException("Falta instalar SQL RC55: 01_RC55_control_peso.sql",ex.getSQLState(),ex.getErrorCode());}
 try(var q=stmt(c,"SELECT id_detalle FROM compra_detalle_pdf_fiscal_rc56 WHERE 1=0");var r=q.executeQuery()){}catch(SQLException ex){throw new SQLException("Instale 01_RC56_trazabilidad.sql antes de confirmar",ex.getSQLState(),ex.getErrorCode());}
 try(var q=stmt(c,"SELECT id_compra FROM compra_pdf_condicion_rc56 WHERE 1=0");var r=q.executeQuery()){}catch(SQLException ex){throw new SQLException("Instale 01_RC56_trazabilidad.sql antes de confirmar",ex.getSQLState(),ex.getErrorCode());}
 Long repetida=ControlFacturaPdf.buscar(c,f,p);if(repetida!=null)throw new SQLException("Factura ya registrada: compra "+repetida);
 try(var q=stmt(c,"SELECT id_producto FROM factura_pdf_identidad_rc57 WHERE 1=0");var rr=q.executeQuery()){}
 if(!renombres.isEmpty())throw new SQLException("No se permite renombrar desde recepción; use Artículos.");
 RevisionCatalogoPdfService.guardar(c,cambios);
 for(var entry:renombres.entrySet()){var l=f.lineas.stream().filter(x->x.producto.getIdProducto()==entry.getKey()).findFirst().orElseThrow();String[] partes=entry.getValue().split("\u0000",2);if(partes.length!=2)throw new SQLException("Renombre no verificado");String n=partes[1];if(!IdentidadPdfService.mismaDescripcion(l.descripcion,n,l.producto.getUnidadVenta().getCodigo()))throw new SQLException("Nombre incompatible: "+n);try(var q=stmt(c,"SELECT id_producto,nombre FROM producto WHERE activo=1 ORDER BY id_producto FOR UPDATE");var rr=q.executeQuery()){while(rr.next())if(rr.getInt(1)!=entry.getKey()&&IdentidadPdfService.mismaDescripcion(n,rr.getString(2)))throw new SQLException("Ya existe otra ficha con esa identidad: "+n);}
 try(var q=stmt(c,"UPDATE producto SET nombre=?,descripcion=? WHERE id_producto=? AND activo=1 AND BINARY nombre=BINARY ?",n,n,entry.getKey(),partes[0])){if(q.executeUpdate()!=1)throw new SQLException("Ficha modificada: "+partes[0]);}}
 if(!altas.isEmpty()){for(var a:altas)temporales.put(a.linea(),a.linea().producto.getIdProducto());var nuevos=new AltaMasivaPdfService().crearEnTransaccion(c,f,p,altas,autorizadas,progreso);for(var e:nuevos.entrySet()){int anterior=temporales.get(e.getKey());e.getKey().producto.setIdProducto(e.getValue());decisiones.put(e.getValue(),precios.get(anterior));}}
 long id=insert(c,"INSERT INTO compra(id_proveedor,id_usuario,id_deposito,numero_comprobante,origen_carga,subtotal,descuento,total,estado,observaciones) VALUES(?,?,?,?,'PDF',?,0,?,'CONFIRMADA',?)",prov,usuario,dep,numero,sum,sum,"Recepción PDF | total comprobante "+f.total);
 var lineas=new ArrayList<>(f.lineas);lineas.sort(Comparator.comparingInt(l->l.producto.getIdProducto()));
 int procesados=0;
 try(var fiscal=c.prepareStatement("INSERT INTO compra_detalle_pdf_fiscal_rc56(id_detalle,condicion_compra,alicuota_compra,precio_bruto_presentacion,bonificacion_pct,importe_con_iva,costo_neto_stock_preciso,iva_venta_pct,iva_venta_excepcion_usuario) VALUES(?,?,?,?,?,?,?,?,?)");var mov=c.prepareStatement("INSERT INTO movimiento_stock(id_producto,id_deposito,id_usuario,tipo_movimiento,id_detalle_origen,cantidad,stock_anterior,stock_posterior,observaciones) VALUES(?,?,?,'COMPRA',?,?,?,?,?)")){
 progreso.actualizar("Ingresando stock y costos",0,lineas.size());
 for(var l:lineas){int prod=l.producto.getIdProducto();BigDecimal stock=l.stock();String unidad;BigDecimal costoPrevio,ventaPrevia,tasaVenta;
 try(var q=stmt(c,"SELECT p.activo,p.controla_stock,u.codigo,u.permite_decimales,p.es_pesable,p.precio_compra,p.precio_venta,iv.porcentaje FROM producto p JOIN unidad_medida u ON u.id_unidad=p.id_unidad_venta JOIN tipo_iva iv ON iv.id_iva=p.id_iva AND iv.activo=1 WHERE p.id_producto=? AND u.activo=1 FOR UPDATE",prod);var r=q.executeQuery()){if(!r.next()||!r.getBoolean(1)||!r.getBoolean(2)||(!r.getBoolean(4)&&stock.stripTrailingZeros().scale()>0))throw new SQLException("Producto incompatible: "+l.codigo);unidad=r.getString(3);costoPrevio=r.getBigDecimal(6);ventaPrevia=r.getBigDecimal(7);tasaVenta=r.getBigDecimal(8);if(r.getBoolean(5)!="KG".equalsIgnoreCase(unidad))throw new SQLException("Clasificación pesable incompatible: "+l.codigo);}
 if(!unidad.equalsIgnoreCase(l.producto.getUnidadVenta().getCodigo()))throw new SQLException("Unidad modificada: "+l.codigo);
 if(!temporales.containsKey(l)){
 new MemoriaFacturaPdfService().configurar(c,l,l.producto,l.factor);
 if(!unidad.equalsIgnoreCase(l.producto.getUnidadVenta().getCodigo())||(!PesoRecepcion.variable(l,unidad)&&!new ProductoPresentacionDao().existeActiva(prod,l.unidad,l.factor,c)))throw new SQLException("Presentación no configurada: "+l.codigo);
 IdentidadConfirmadaPdf.verificarYGuardar(c,prov,l,usuario);
 new MemoriaFacturaPdfService().guardar(c,f,p,l,l.producto,l.factor);
 IdentificacionComercialService.aplicar(c,l,prod,unidad,l.factor);
 }
 long det=insert(c,"INSERT INTO compra_detalle(id_compra,id_producto,unidad_compra,factor_conversion,cantidad,cantidad_stock,costo_unitario,subtotal) VALUES(?,?,?,?,?,?,?,?)",id,prod,l.unidad,l.factor,l.cantidad,stock,money(l.costo),l.importe);
 try(var q=stmt(c,"SELECT nombre,codigo,codigo_barra FROM producto WHERE id_producto=?",prod);var rr=q.executeQuery()){if(!rr.next())throw new SQLException("Ficha inexistente");
 exec(c,"INSERT INTO compra_detalle_pdf_snapshot(id_detalle,nombre_comercial,descripcion_pdf,codigo_pdf,codigo_interno,codigo_barra,rol_codigo,peso_total_real) VALUES(?,?,?,?,?,?,?,?)",det,rr.getString(1),l.descripcion,l.codigo,rr.getString(2),rr.getString(3),l.rolCodigo,l.pesoTotalReal);}
 boolean aFiscal="A".equals(f.letra);boolean excepcion=temporales.containsKey(l)&&ControlIvaVentaPdf.requiereAutorizacion(f.letra,l,tasaVenta);
 fiscal.setLong(1,det);fiscal.setObject(2,aFiscal?l.condicionFiscal:null);fiscal.setObject(3,aFiscal?l.alicuota:null);fiscal.setObject(4,l.precioBrutoPdf);fiscal.setObject(5,l.precioBrutoPdf!=null?l.bonificacion:null);fiscal.setObject(6,aFiscal?l.totalConIva:null);fiscal.setBigDecimal(7,l.importe.divide(stock,8,RoundingMode.HALF_UP));fiscal.setBigDecimal(8,tasaVenta);fiscal.setObject(9,excepcion?usuario:null);fiscal.addBatch();
 String origen=PesoRecepcion.origenGuardado(l,unidad);if(origen!=null)exec(c,"INSERT INTO compra_detalle_pdf_peso(id_detalle,origen,peso_informado,peso_aceptado,id_usuario) VALUES(?,?,?,?,?)",det,origen,PesoRecepcion.pesoInformado(l,unidad),stock,usuario);
 exec(c,"INSERT INTO stock_producto(id_producto,id_deposito,cantidad) VALUES(?,?,0) ON DUPLICATE KEY UPDATE id_stock=id_stock",prod,dep);BigDecimal anterior;
 try(var q=stmt(c,"SELECT cantidad FROM stock_producto WHERE id_producto=? AND id_deposito=? FOR UPDATE",prod,dep);var r=q.executeQuery()){if(!r.next())throw new SQLException("Stock inexistente");anterior=r.getBigDecimal(1);}
 exec(c,"UPDATE stock_producto SET cantidad=? WHERE id_producto=? AND id_deposito=?",anterior.add(stock),prod,dep);
 mov.setInt(1,prod);mov.setInt(2,dep);mov.setInt(3,usuario);mov.setLong(4,det);mov.setBigDecimal(5,stock);mov.setBigDecimal(6,anterior);mov.setBigDecimal(7,anterior.add(stock));mov.setString(8,"Recepción PDF "+numero);mov.addBatch();
 BigDecimal costo=l.importe.divide(stock,2,RoundingMode.HALF_UP);DecisionPrecio decision=decisiones.get(prod);if(decision==null)throw new SQLException("Falta decisión de precio");
 if(costoPrevio.compareTo(decision.costoAnterior())!=0||ventaPrevia.compareTo(decision.ventaAnterior())!=0)throw new SQLException("Precios cambiaron: vuelva a revisar");
 BigDecimal venta=decision.ventaNueva();if(venta.signum()<=0||venta.compareTo(costo)<0)throw new SQLException("Venta inválida");
 exec(c,"UPDATE producto SET precio_compra=?,precio_venta=?,margen_porcentaje=CASE WHEN ?>0 THEN ROUND((?-?)/?*100,2) ELSE 0 END WHERE id_producto=?",costo,venta,costo,venta,costo,costo,prod);
 if(temporales.containsKey(l)||costo.compareTo(decision.costoAnterior())!=0||venta.compareTo(decision.ventaAnterior())!=0)exec(c,"INSERT INTO producto_precio_historial(id_producto,id_compra,id_usuario,costo_anterior,costo_nuevo,venta_anterior,venta_nueva,origen) VALUES(?,?,?,?,?,?,?,'PDF')",prod,id,usuario,temporales.containsKey(l)?BigDecimal.ZERO:decision.costoAnterior(),costo,temporales.containsKey(l)?BigDecimal.ZERO:decision.ventaAnterior(),venta);
 if(++procesados%100==0){verificarLote(fiscal.executeBatch());fiscal.clearBatch();verificarLote(mov.executeBatch());mov.clearBatch();}
 progreso.actualizar("Ingresando stock y costos",procesados,lineas.size());
 }
 if(procesados%100!=0){verificarLote(fiscal.executeBatch());fiscal.clearBatch();verificarLote(mov.executeBatch());mov.clearBatch();}
 }
 progreso.actualizar("Guardando PDF y resumen fiscal",0,0);
 exec(c,"INSERT INTO compra_adjunto(id_compra,nombre_archivo,tipo_mime,contenido) VALUES(?,?,?,?)",id,f.nombreArchivo,"application/pdf",f.original);
 exec(c,"INSERT INTO compra_fiscal(id_compra,tipo_comprobante,letra,punto_venta,numero,fecha_emision,cuit_emisor,neto_gravado,importe_exento,neto_no_gravado,iva_discriminado,otros_tributos,total_comprobante,diferencia_con_compra,observaciones_fiscales) VALUES(?,'FACTURA',?,?,?,?,?,?,?,?,?,?,?,?,?)",id,f.letra,f.numero.substring(0,5),f.numero.substring(6),java.sql.Date.valueOf(f.fecha),MemoriaFacturaPdfService.cuit(f.cuit),f.netoGravado,f.exento,f.noGravado,f.iva,f.otrosTributos,f.total,f.total.subtract(sum),"PDF: crédito fiscal no computado; IVA incluido informado: "+f.ivaIncluido+(f.letra.equals("A")?"; ajuste IVA detalle: "+ConciliacionIvaPdf.ajuste(f):""));
 var datosFiscales=DatosFiscalesInformadosPdf.leer(f);
 exec(c,"UPDATE compra_fiscal SET cae=?,vencimiento_cae=?,percepciones_iibb=?,otros_tributos=? WHERE id_compra=?",datosFiscales.cae(),datosFiscales.vencimiento()==null?null:java.sql.Date.valueOf(datosFiscales.vencimiento()),datosFiscales.iibb(),f.otrosTributos.subtract(datosFiscales.iibb()),id);
 if(f.letra.equals("A")){Map<BigDecimal,BigDecimal[]> grupos=new TreeMap<>();for(var l:lineas){if(!l.condicionFiscal.equals("GRAVADO"))continue;var a=grupos.computeIfAbsent(l.alicuota,k->new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO});a[0]=a[0].add(l.importe);a[1]=a[1].add(l.totalConIva.subtract(l.importe));}if(!f.ivaPorTasaPdf.isEmpty()){for(var g:grupos.entrySet())g.getValue()[1]=f.ivaPorTasaPdf.get(g.getKey().stripTrailingZeros());}else if(grupos.size()==1)grupos.values().iterator().next()[1]=grupos.values().iterator().next()[1].add(ConciliacionIvaPdf.ajuste(f));for(var e:grupos.entrySet())exec(c,"INSERT INTO compra_fiscal_iva(id_compra,alicuota,base_imponible,importe_iva) VALUES(?,?,?,?)",id,e.getKey(),e.getValue()[0],e.getValue()[1]);}
 if(f.condicionVentaPdf!=null||f.vencimientoPagoPdf!=null)exec(c,"INSERT INTO compra_pdf_condicion_rc56(id_compra,condicion_informada,vencimiento_informado) VALUES(?,?,?)",id,f.condicionVentaPdf,f.vencimientoPagoPdf==null?null:java.sql.Date.valueOf(f.vencimientoPagoPdf));
 progreso.actualizar("Confirmando transacción; no cerrar",0,0);
 c.commit();return id;
 }catch(Exception e){try{c.rollback();}catch(SQLException rollback){e.addSuppressed(rollback);}finally{temporales.forEach((l,idTemp)->l.producto.setIdProducto(idTemp));}throw e;}finally{try(var q=c.createStatement()){q.execute("SELECT RELEASE_LOCK('serena_importacion_pdf')");}catch(SQLException release){System.err.println("RC56: no se pudo liberar lock: "+release.getMessage());}}
 }
 }
}
