package Dialogos;

import model.*;import Dao.*;import services.*;
import javax.swing.*;import javax.swing.table.*;import javax.swing.event.*;
import java.awt.*;import java.math.*;import java.util.*;
import java.util.List;

/** Una ventana de revisión del alta, con dos vistas del mismo modelo. */
public final class DialogoAltaMasivaProductos extends JDialog {
 private static final Color BLUE=new Color(42,82,118),INK=new Color(22,48,76),GREEN=new Color(10,119,106),EDIT=new Color(227,239,250),WARN=new Color(255,231,187);
 private static final int SEL=0,COD=1,NAME=2,BUY=3,UNIT=4,FACTOR=5,COST=6,IVA=7,PRICE=8,STATUS=9,BRAND=10,CAT=11,RUB=12,ROLE=13,IN=14,MODE=15,CHECK=16,REF=17,SOURCE=18,IVA_COMPRA=19;
 private final List<FacturaPdf.Linea> filas;
 private final List<TipoIva> ivas;
 private final List<ClasificacionCatalogo.Opcion> marcas,cats,rubros;
 private final DefaultTableModel m=new DefaultTableModel(new String[]{"Crear","Código PDF","Nombre comercial","Compra","Stock en","Contenido / kg","Costo base","IVA venta","Venta","Estado","Marca","Categoría","Rubro","Código identifica","Ingreso stock","Modo","Aceptado","Ref. PDF","Origen peso","IVA compra"},0){
  public Class<?> getColumnClass(int c){return c==SEL||c==CHECK?Boolean.class:Object.class;}
  public boolean isCellEditable(int r,int c){return c==SOURCE?variable(r):(c==MODE||c==CHECK)?(c==MODE?variable(r):requiereCheck(r)&&numeroOpcional(r,FACTOR)!=null):(c==IVA?sesion.SesionUsuario.esAdministrador():Set.of(SEL,NAME,UNIT,FACTOR,PRICE,BRAND,CAT,RUB,ROLE).contains(c));}
 };
 private final JTable cantidades=new JTable(m),catalogo=new JTable(m);
 private final JTabbedPane tabs=new JTabbedPane();
 private final JTextField recargo=new JTextField("40",4),buscar=new JTextField(18);
 private final JCheckBox pendientes=new JCheckBox("Solo pendientes"),verificado=new JCheckBox("Verifiqué contenidos, nombres y códigos; acepto dejar marca o clasificación pendiente.");
 private final JComboBox<String> tipoPendiente=new JComboBox<>(new String[]{"Todos","Obligatorios","IVA pendiente","Datos de catálogo","Pesables"});
 private final JLabel estado=new JLabel(" "),ayuda=new JLabel("Celeste: editable. Naranja: pendiente. Pesables: aceptá el dato del PDF o elegí remito/balanza. Nada se guarda hasta confirmar la compra.");
 private boolean actualizando,guardado;
 private final javax.swing.Timer retrasarResumen=new javax.swing.Timer(100,e->resumir());
 private final JLabel contadorIva=new JLabel();
 private List<AltaMasivaPdfService.Alta> registradas=List.of();
 public record Preparacion(List<FacturaPdf.Linea> filas,List<TipoIva> ivas,List<ClasificacionCatalogo.Opcion> marcas,List<ClasificacionCatalogo.Opcion> cats,List<ClasificacionCatalogo.Opcion> rubros,List<Object[]> datos){}
 public static Preparacion preparar(FacturaPdf factura,List<FacturaPdf.Linea> filas)throws java.sql.SQLException{
  var ivas=new TipoIvaDao().listarActivos();var marcas=ClasificacionCatalogo.opciones("marca");var cats=ClasificacionCatalogo.opciones("categoria");var rubros=ClasificacionCatalogo.opciones("rubro");
  List<Object[]> datos=new ArrayList<>();
  for(var l:filas){
   var p=PresentacionPdf.detectar(l.unidad,l.descripcion);
   String n=NombreComercialPdf.sugerir(l.descripcion,l.unidad,p.unidad(),p.factor());
   String marca=ClasificacionCatalogoUI.canon(ClasificacionCatalogo.marcaSugerida(l.descripcion,marcas),marcas);
   String cat=ClasificacionCatalogoUI.canon(ClasificacionCatalogo.categoriaSugerida(n),cats),rub=ClasificacionCatalogoUI.rubro(cat,cats,rubros);
   String rol=IdentificacionComercialService.sugerir(l,p.unidad());if(l.producto==null&&!"UN".equals(l.unidad))rol="REFERENCIA";
   if(!IdentificacionComercialService.rolPermitido(l,p.unidad(),p.factor(),rol))rol="REFERENCIA";
   TipoIva iva=ivas.stream().filter(v->!ControlIvaVentaPdf.requiereAutorizacion(factura.letra,l,v.getPorcentaje())).findFirst().orElse(null);
   datos.add(new Object[]{true,l.codigo,n,l.cantidad+" "+l.unidad,p.unidad(),contenidoInicial(l,p.unidad(),p.factor()),"",iva,"","",marca,cat,rub,rol,"","Por envase",false,referencia(l,p.unidad()),PesoRecepcion.variable(l,p.unidad())?PesoRecepcion.origenFactura(l):"","A".equals(factura.letra)?("GRAVADO".equals(l.condicionFiscal)?l.alicuota.stripTrailingZeros().toPlainString()+"%":l.condicionFiscal):"No discriminado"});
  }
  return new Preparacion(filas,ivas,marcas,cats,rubros,datos);
 }
 public DialogoAltaMasivaProductos(Window owner,Preparacion preparado){
  super(owner,"Serena Soft | Revisar productos",ModalityType.APPLICATION_MODAL);
  retrasarResumen.setRepeats(false);filas=preparado.filas();ivas=preparado.ivas();marcas=preparado.marcas();cats=preparado.cats();rubros=preparado.rubros();
  for(Object[] datos:preparado.datos())m.addRow(datos);
  configurar(cantidades,new int[]{SEL,NAME,BUY,UNIT,REF,FACTOR,IN,IVA_COMPRA,IVA,STATUS,COST,PRICE,SOURCE,MODE,CHECK},new int[]{44,185,73,54,85,90,80,85,90,132,85,85,110,90,65});
  configurar(catalogo,new int[]{SEL,COD,NAME,BRAND,CAT,RUB,ROLE,STATUS},new int[]{45,125,260,120,115,110,150,130});
  editor(cantidades,UNIT,new String[]{"UN","KG"},false);editor(cantidades,SOURCE,PesoRecepcion.ORIGENES,false);editor(cantidades,MODE,new String[]{"Por envase","Peso total"},false);
  cantidades.getColumnModel().getColumn(cantidades.convertColumnIndexToView(IVA)).setCellEditor(new DefaultCellEditor(new JComboBox<>(ivas.toArray(TipoIva[]::new))));
  editor(catalogo,BRAND,java.util.stream.Stream.concat(marcas.stream().map(ClasificacionCatalogo.Opcion::nombre),java.util.stream.Stream.of("Marca pendiente","Sin marca verificada")).distinct().toArray(String[]::new),true);
  editor(catalogo,CAT,cats.stream().map(ClasificacionCatalogo.Opcion::nombre).toArray(String[]::new),true);
  editor(catalogo,RUB,rubros.stream().map(ClasificacionCatalogo.Opcion::nombre).toArray(String[]::new),true);
  editor(catalogo,ROLE,new String[]{"UNIDAD","PRESENTACION","REFERENCIA"},false);
  tabs.addTab("Cantidades y costos",new JScrollPane(cantidades));tabs.addTab("Catálogo y códigos",new JScrollPane(catalogo));
  JPanel root=new JPanel(new BorderLayout(8,8));root.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));root.setBackground(new Color(244,248,251));setContentPane(root);
  JPanel top=new JPanel(new BorderLayout(4,4));JLabel titulo=new JLabel("Preparar "+filas.size()+" productos nuevos");titulo.setOpaque(true);titulo.setBackground(BLUE);titulo.setForeground(Color.WHITE);titulo.setFont(new Font("Segoe UI",Font.BOLD,19));titulo.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));top.add(titulo,BorderLayout.NORTH);
  JPanel tools=new JPanel(new FlowLayout(FlowLayout.LEFT,5,3));tools.add(new JLabel("Buscar"));tools.add(buscar);tools.add(pendientes);tools.add(tipoPendiente);tools.add(new JLabel("Recargo %"));tools.add(recargo);tools.add(contadorIva);
  JButton calc=RecepcionUI.boton("Calcular venta",BLUE),todos=RecepcionUI.boton("Marcar visibles",BLUE),ninguno=RecepcionUI.boton("Desmarcar visibles",BLUE);JButton aceptarPdf=RecepcionUI.boton("Aceptar pesos PDF",GREEN);JPanel acciones=new JPanel(new FlowLayout(FlowLayout.LEFT,5,3));acciones.add(aceptarPdf);JButton ivaPendiente=RecepcionUI.boton("IVA venta pendiente",BLUE);acciones.add(ivaPendiente);ivaPendiente.addActionListener(e->completarIvaVenta());ivaPendiente.setToolTipText("Mostrar IVA pendientes; asignación reservada al administrador");acciones.add(calc);acciones.add(todos);acciones.add(ninguno);JButton lote=RecepcionUI.boton("Editar catálogo por lote",BLUE);acciones.add(lote);lote.addActionListener(e->editarCatalogoLote());JPanel controles=new JPanel(new GridLayout(2,1));controles.add(tools);controles.add(acciones);top.add(controles);top.add(ayuda,BorderLayout.SOUTH);root.add(top,BorderLayout.NORTH);root.add(tabs);
  JPanel foot=new JPanel(new BorderLayout(4,4));JPanel notes=new JPanel(new GridLayout(2,1));notes.add(estado);notes.add(verificado);foot.add(notes,BorderLayout.CENTER);JPanel botones=new JPanel(new FlowLayout(FlowLayout.RIGHT));JButton cancelar=RecepcionUI.boton("Cancelar",Color.GRAY),guardar=RecepcionUI.boton("Preparar seleccionados",GREEN);botones.add(cancelar);botones.add(guardar);foot.add(botones,BorderLayout.SOUTH);root.add(foot,BorderLayout.SOUTH);
  cancelar.addActionListener(e->dispose());
  aceptarPdf.addActionListener(e->aceptarPesosPdf());
  calc.addActionListener(e->{if(fin())try{recalcular(true);}catch(Exception ex){error(ex);}});
  todos.addActionListener(e->seleccionar(true));ninguno.addActionListener(e->seleccionar(false));
  buscar.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){filtrar();}public void removeUpdate(DocumentEvent e){filtrar();}public void changedUpdate(DocumentEvent e){filtrar();}});
  pendientes.addActionListener(e->filtrar());tipoPendiente.addActionListener(e->filtrar());tabs.addChangeListener(e->fin());
  m.addTableModelListener(e->{if(actualizando||e.getFirstRow()<0)return;verificado.setSelected(false);int r=e.getFirstRow(),c=e.getColumn();actualizando=true;try{
   if(c==UNIT){String u=txt(r,UNIT);var l=filas.get(r);BigDecimal f=PresentacionPdf.factorPara(l.unidad,l.descripcion,u);m.setValueAt("Por envase",r,MODE);m.setValueAt(referencia(l,u),r,REF);m.setValueAt(f==null?"":f.toPlainString(),r,FACTOR);if(!IdentificacionComercialService.rolPermitido(l,u,numeroOpcional(r,FACTOR),txt(r,ROLE)))m.setValueAt("REFERENCIA",r,ROLE);}
   if(c==SOURCE){m.setValueAt(false,r,CHECK);if(Set.of(PesoRecepcion.EXACTA,PesoRecepcion.APROX).contains(txt(r,SOURCE))){var l=filas.get(r);m.setValueAt("Por envase",r,MODE);m.setValueAt(contenidoInicial(l,txt(r,UNIT),null),r,FACTOR);}if(!precioManual.contains(r))m.setValueAt("",r,PRICE);}
   if(c==UNIT||c==MODE||c==FACTOR){m.setValueAt("",r,SOURCE);m.setValueAt(false,r,CHECK);if(c==MODE)m.setValueAt("",r,FACTOR);if(!precioManual.contains(r))m.setValueAt("",r,PRICE);}
   if(c==PRICE)precioManual.add(r);
   if(c==CAT)m.setValueAt(ClasificacionCatalogoUI.rubro(txt(r,CAT),cats,rubros),r,RUB);
  }finally{actualizando=false;}try{recalcularFila(r,false);retrasarResumen.restart();}catch(Exception ex){estado.setText(ex.getMessage());}});
  guardar.addActionListener(e->{if(!fin())return;try{
   if(!verificado.isSelected())throw new IllegalArgumentException("Marcá la verificación general antes de registrar.");
   var altas=new ArrayList<AltaMasivaPdfService.Alta>();var roles=new ArrayList<String>();var indices=new ArrayList<Integer>();int incompletos=0;
   for(int i=0;i<filas.size();i++)if(Boolean.TRUE.equals(m.getValueAt(i,SEL))){
    String problema=problema(i);if(problema!=null){mostrarFila(i,problema);return;}
    var l=filas.get(i);String u=txt(i,UNIT),n=txt(i,NAME),rol=txt(i,ROLE);
    String marca=ClasificacionCatalogoUI.canon(txt(i,BRAND),marcas),cat=ClasificacionCatalogoUI.canon(txt(i,CAT),cats),rub=ClasificacionCatalogoUI.canon(txt(i,RUB),rubros);
    if(ClasificacionCatalogo.marcaPendiente(marca))marca=ClasificacionCatalogo.MARCA_PENDIENTE;
    if(cat.isBlank())cat="Sin clasificar";if(rub.isBlank())rub="Sin clasificar";
    var datos=new ClasificacionCatalogo.Datos(marca,cat,rub);if(ClasificacionCatalogo.provisional(datos))incompletos++;
    altas.add(new AltaMasivaPdfService.Alta(l,n,u,factor(i),num(txt(i,PRICE)),((TipoIva)m.getValueAt(i,IVA)).getIdIva(),datos));roles.add(rol);indices.add(i);
   }
   if(altas.isEmpty())throw new IllegalArgumentException("Seleccioná al menos un producto.");
   for(int j=0;j<altas.size();j++){var a=altas.get(j);int i=indices.get(j);a.linea().rolCodigo=roles.get(j);a.linea().factor=a.factor();a.linea().pesoTotalReal=variable(i)?stock(i):null;a.linea().pesoVerificado=variable(i)&&Boolean.TRUE.equals(m.getValueAt(i,CHECK));a.linea().origenPeso=variable(i)?txt(i,SOURCE):"";}
   registradas=List.copyOf(altas);guardado=true;dispose();
  }catch(Exception ex){error(ex);}});
  recalcular(true);if(java.util.stream.IntStream.range(0,filas.size()).anyMatch(i->m.getValueAt(i,IVA)==null))tipoPendiente.setSelectedItem("IVA pendiente");else if(java.util.stream.IntStream.range(0,filas.size()).anyMatch(i->obligatorio(i)))tipoPendiente.setSelectedItem("Obligatorios");guardar.setEnabled(!filas.isEmpty());RecepcionUI.estilo(root);Rectangle a=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();setSize(Math.min(1240,a.width-30),Math.min(690,a.height-30));setLocationRelativeTo(owner);setDefaultCloseOperation(DISPOSE_ON_CLOSE);
 }
 public List<AltaMasivaPdfService.Alta> getRegistradas(){return registradas;}
 public boolean isGuardado(){return guardado;}
 private String txt(int r,int c){Object v=m.getValueAt(r,c);return v==null?"":v.toString().trim();}
 private static BigDecimal num(String s){return new BigDecimal(s.replace(',','.'));}
 private BigDecimal numeroOpcional(int r,int c){try{return num(txt(r,c));}catch(Exception e){return null;}}
 private boolean fin(){for(JTable t:List.of(cantidades,catalogo))if(t.isEditing()&&!t.getCellEditor().stopCellEditing())return false;return true;}
 private void error(Exception e){e.printStackTrace();Throwable x=e;while(x.getCause()!=null&&x.getCause()!=x)x=x.getCause();RecepcionUI.mensaje(this,x.getMessage(),"Revisar datos",JOptionPane.WARNING_MESSAGE);}
 private final Set<Integer> precioManual=new HashSet<>();
 private static String referencia(FacturaPdf.Linea l,String u){BigDecimal f=PresentacionPdf.pesoIndividual(l.descripcion);if("KG".equals(u)&&f!=null)return f.stripTrailingZeros().toPlainString()+" kg"+(PresentacionPdf.pesoVariable(l.descripcion)?" aprox.":" / env.");f=PresentacionPdf.factorPara(l.unidad,l.descripcion,u);return f==null?"No informado":f.stripTrailingZeros().toPlainString()+" "+u;}
 private boolean requiereCheck(int i){var l=filas.get(i);if(variable(i)||PresentacionPdf.detectar(l.unidad,l.descripcion).revisar())return true;BigDecimal propuesto=PresentacionPdf.factorPara(l.unidad,l.descripcion,txt(i,UNIT));BigDecimal ingresado=numeroOpcional(i,FACTOR);return propuesto==null||ingresado==null||propuesto.compareTo(ingresado)!=0;}
 private static String contenidoInicial(FacturaPdf.Linea l,String u,BigDecimal f){if(PesoRecepcion.variable(l,u)&&PesoRecepcion.referencia(l)!=null)f=PesoRecepcion.referencia(l);return f==null?"":f.toPlainString();}
 private void aceptarPesosPdf(){if(!fin())return;var rs=new ArrayList<Integer>();int aprox=0;for(int v=0;v<cantidades.getRowCount();v++){int i=cantidades.convertRowIndexToModel(v);if(Boolean.TRUE.equals(m.getValueAt(i,SEL))&&variable(i)&&!Boolean.TRUE.equals(m.getValueAt(i,CHECK))&&!PesoRecepcion.origenFactura(filas.get(i)).isBlank()){rs.add(i);if(PesoRecepcion.APROX.equals(PesoRecepcion.origenFactura(filas.get(i))))aprox++;}}
 if(rs.isEmpty()){RecepcionUI.mensaje(this,"No hay pesos PDF pendientes en filas visibles seleccionadas.");return;}
 if(RecepcionUI.confirmar(this,"Aceptar "+rs.size()+" pesos informados por factura ("+aprox+" aproximados). Se ingresarán al stock como declarados por el proveedor, no medidos. Los pesos ausentes siguen pendientes.","Aceptar peso informado",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
 actualizando=true;try{for(int i:rs){var l=filas.get(i);m.setValueAt(PesoRecepcion.origenFactura(l),i,SOURCE);m.setValueAt("Por envase",i,MODE);m.setValueAt(PesoRecepcion.referencia(l).toPlainString(),i,FACTOR);m.setValueAt(true,i,CHECK);if(!precioManual.contains(i))m.setValueAt("",i,PRICE);}}finally{actualizando=false;}verificado.setSelected(false);recalcular(false);}
 private void completarIvaVenta(){
  if(!fin())return;tabs.setSelectedIndex(0);tipoPendiente.setSelectedItem("IVA pendiente");if(!sesion.SesionUsuario.esAdministrador()){RecepcionUI.mensaje(this,"El IVA de venta pendiente debe completarlo un administrador. No se modificará el IVA de compra.");return;}var lista=new ArrayList<Integer>();
  for(int v=0;v<cantidades.getRowCount();v++){int i=cantidades.convertRowIndexToModel(v);if(Boolean.TRUE.equals(m.getValueAt(i,SEL))&&m.getValueAt(i,IVA)==null)lista.add(i);}
  if(lista.isEmpty()){RecepcionUI.mensaje(this,"No hay IVA de venta pendiente en las filas visibles y marcadas.");return;}
  if(ivas.isEmpty()){RecepcionUI.mensaje(this,"No hay tipos de IVA de venta activos. Revisá su configuración.");return;}
  Object opcion=JOptionPane.showInputDialog(this,"Elegí el IVA de VENTA para "+lista.size()+" filas visibles y marcadas sin IVA asignado. No modifica el IVA de la factura de compra.","Completar IVA de venta",JOptionPane.QUESTION_MESSAGE,null,ivas.toArray(TipoIva[]::new),null);
  if(!(opcion instanceof TipoIva tipo))return;
  if(RecepcionUI.confirmar(this,"Aplicar "+tipo+" como IVA de venta a "+lista.size()+" productos. Confirmá que corresponde a todos ellos.","Confirmar IVA de venta",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
  actualizando=true;try{for(int i:lista)m.setValueAt(tipo,i,IVA);}finally{actualizando=false;}verificado.setSelected(false);recalcular(false);
 }
 private void editarCatalogoLote(){
  if(!fin())return;
  JTable t=tabs.getSelectedIndex()==0?cantidades:catalogo;var rs=new ArrayList<Integer>();
  for(int v=0;v<t.getRowCount();v++){int i=t.convertRowIndexToModel(v);if(Boolean.TRUE.equals(m.getValueAt(i,SEL)))rs.add(i);}
  if(rs.isEmpty()){RecepcionUI.mensaje(this,"No hay filas visibles y marcadas.");return;}
  String[] campos={"Marca","Categoría y rubro","Ubicación del código de barras"};
  Object campo=JOptionPane.showInputDialog(this,"Editar "+rs.size()+" filas visibles y marcadas. Usá el buscador para acotar el grupo.","Edición por lote",JOptionPane.QUESTION_MESSAGE,null,campos,campos[0]);if(campo==null)return;
  int col;Object valor;
  if(campos[0].equals(campo)){col=BRAND;valor=JOptionPane.showInputDialog(this,"Marca comprobada (no inventar; dejar Marca pendiente si falta):");if(valor==null||valor.toString().isBlank())return;}
  else if(campos[1].equals(campo)){col=CAT;valor=JOptionPane.showInputDialog(this,"Elegí una categoría existente:","Categoría",JOptionPane.QUESTION_MESSAGE,null,cats.toArray(),null);if(valor==null)return;valor=valor.toString();}
  else{col=ROLE;String[] opciones={"REFERENCIA","UNIDAD","PRESENTACION"};valor=JOptionPane.showInputDialog(this,"REFERENCIA: solo proveedor. UNIDAD: escaneado en la unidad. PRESENTACION: envase exterior. Verificá físicamente o con el proveedor.","Códigos",JOptionPane.QUESTION_MESSAGE,null,opciones,opciones[0]);if(valor==null)return;for(int i:rs)if(!IdentificacionComercialService.rolPermitido(filas.get(i),txt(i,UNIT),numeroOpcional(i,FACTOR),valor.toString())){RecepcionUI.mensaje(this,"El rol no es válido para "+txt(i,NAME)+". Filtrá un grupo compatible.");return;}}
  if(RecepcionUI.confirmar(this,"Aplicar "+valor+" a "+rs.size()+" filas visibles y marcadas. ¿Confirmás los datos?","Confirmar edición",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
  actualizando=true;try{for(int i:rs){m.setValueAt(valor.toString().trim(),i,col);if(col==CAT)m.setValueAt(ClasificacionCatalogoUI.rubro(txt(i,CAT),cats,rubros),i,RUB);}}finally{actualizando=false;}verificado.setSelected(false);recalcular(false);
 }
 private boolean variable(int i){return PesoRecepcion.variable(filas.get(i),txt(i,UNIT));}
 private BigDecimal stock(int i){return variable(i)?PesoRecepcion.total(filas.get(i).cantidad,num(txt(i,FACTOR)),"Peso total".equals(txt(i,MODE))):filas.get(i).cantidad.multiply(num(txt(i,FACTOR)));}
 private BigDecimal factor(int i){return variable(i)?PesoRecepcion.promedio(filas.get(i).cantidad,stock(i)):num(txt(i,FACTOR));}
 private String problema(int i){
  var l=filas.get(i);String u=txt(i,UNIT),n=txt(i,NAME);BigDecimal f,p=numeroOpcional(i,PRICE),q;try{f=factor(i);q=stock(i);}catch(Exception ex){return "Completar contenido";}
  if(f==null||f.signum()<=0||f.stripTrailingZeros().scale()>3||q.stripTrailingZeros().scale()>("KG".equals(u)?3:0)||("KG".equals(PresentacionPdf.normalizar(l.unidad))&&(!"KG".equals(u)||f.compareTo(BigDecimal.ONE)!=0)))return "Completar contenido";
  if(PesoRecepcion.requiereKg(l)&&!"KG".equals(u))return "Stock debe ser KG";
  if(variable(i)&&!PesoRecepcion.origenValido(l,q,txt(i,SOURCE)))return "Revisar origen peso";
  if(requiereCheck(i)&&!Boolean.TRUE.equals(m.getValueAt(i,CHECK)))return variable(i)?"Aceptar peso":"Verificar contenido";
  if(!(m.getValueAt(i,IVA) instanceof TipoIva))return "Completar IVA venta";
  if(!Set.of("UN","KG").contains(u)||p==null||p.signum()<=0||p.compareTo(l.importe.divide(q,2,RoundingMode.HALF_UP))<0)return "Revisar IVA/venta";
  if(n.isBlank()||n.length()>180||!IdentidadPdfService.mismaDescripcion(n,l.descripcion,u)||!n.equals(NombreComercialPdf.sugerir(n,l.unidad,u,f)))return "Revisar nombre";
  if(!IdentificacionComercialService.rolPermitido(l,u,f,txt(i,ROLE)))return "Revisar código";
  String cat=txt(i,CAT),rub=txt(i,RUB);if(txt(i,BRAND).length()>100||cat.length()>100||rub.length()>100||(!ClasificacionCatalogo.clasificacionPendiente(cat)&&ClasificacionCatalogo.clasificacionPendiente(rub)))return "Revisar clasificación";
  return null;
 }
 private boolean metadataPendiente(int i){return ClasificacionCatalogo.provisional(new ClasificacionCatalogo.Datos(txt(i,BRAND),txt(i,CAT),txt(i,RUB)));}
 private boolean obligatorio(int i){String st=txt(i,STATUS);return !st.equals("Listo")&&!st.equals("Datos de catálogo");}
 private boolean requiere(int i){return obligatorio(i)||metadataPendiente(i);}
 private void recalcularFila(int i,boolean precios){BigDecimal rec=num(recargo.getText());if(rec.signum()<0)throw new IllegalArgumentException("Recargo negativo");actualizando=true;try{var l=filas.get(i);try{BigDecimal stock=stock(i);BigDecimal costo=l.importe.divide(stock,2,RoundingMode.HALF_UP);m.setValueAt(stock.stripTrailingZeros().toPlainString()+" "+txt(i,UNIT),i,IN);m.setValueAt(costo.toPlainString(),i,COST);if(precios||txt(i,PRICE).isBlank())m.setValueAt(costo.multiply(BigDecimal.ONE.add(rec.movePointLeft(2))).setScale(2,RoundingMode.HALF_UP).toPlainString(),i,PRICE);}catch(Exception ex){m.setValueAt("—",i,IN);m.setValueAt("",i,COST);if(!precioManual.contains(i))m.setValueAt("",i,PRICE);}String problema=problema(i);m.setValueAt(problema!=null?problema:metadataPendiente(i)?"Datos de catálogo":"Listo",i,STATUS);}finally{actualizando=false;}}
 private void recalcular(boolean precios){retrasarResumen.stop();if(precios)precioManual.clear();for(int i=0;i<filas.size();i++)recalcularFila(i,precios);resumir();}
 private void resumir(){int n=0,bad=0,meta=0;for(int i=0;i<filas.size();i++)if(Boolean.TRUE.equals(m.getValueAt(i,SEL))){n++;String st=txt(i,STATUS);if(!st.equals("Listo")&&!st.equals("Datos de catálogo"))bad++;if(metadataPendiente(i))meta++;}int iva=0;for(int i=0;i<filas.size();i++)if(Boolean.TRUE.equals(m.getValueAt(i,SEL))&&m.getValueAt(i,IVA)==null)iva++;contadorIva.setText("IVA pendientes: "+iva);estado.setText(n+" seleccionados | "+(n-bad)+" listos | "+bad+" obligatorios pendientes | "+meta+" con datos de catálogo pendientes");estado.setForeground(bad>0?new Color(135,80,16):GREEN);filtrar();}
 private void configurar(JTable t,int[] cols,int[] widths){t.setAutoCreateColumnsFromModel(false);while(t.getColumnCount()>0)t.removeColumn(t.getColumnModel().getColumn(0));for(int i=0;i<cols.length;i++){var c=new TableColumn(cols[i]);c.setHeaderValue(m.getColumnName(cols[i]));c.setPreferredWidth(widths[i]);t.addColumn(c);}t.setAutoCreateRowSorter(true);t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);t.setRowHeight(34);t.setFont(new Font("Segoe UI",Font.PLAIN,13));t.putClientProperty("terminateEditOnFocusLost",true);t.getTableHeader().setReorderingAllowed(false);t.setFillsViewportHeight(true);t.getTableHeader().setDefaultRenderer((a,v,s,f,r,c)->{JLabel l=new JLabel("  "+v);l.setOpaque(true);l.setBackground(BLUE);l.setForeground(Color.WHITE);l.setFont(t.getFont().deriveFont(Font.BOLD));return l;});
  if(t.convertColumnIndexToView(CHECK)>=0)t.getColumnModel().getColumn(t.convertColumnIndexToView(CHECK)).setCellRenderer((a,v,sel,fo,row,col)->{int i=a.convertRowIndexToModel(row);if(!requiereCheck(i)){JLabel dash=new JLabel("—",SwingConstants.CENTER);dash.setOpaque(true);dash.setBackground(sel?new Color(206,224,244):new Color(244,248,251));return dash;}JCheckBox ck=new JCheckBox();ck.setHorizontalAlignment(SwingConstants.CENTER);ck.setSelected(Boolean.TRUE.equals(v));ck.setOpaque(true);ck.setBackground(ck.isSelected()?new Color(230,244,235):WARN);return ck;});
  t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable a,Object v,boolean s,boolean f,int row,int col){int r=a.convertRowIndexToModel(row),c=a.convertColumnIndexToModel(col);super.getTableCellRendererComponent(a,v,s,f,row,col);boolean alerta=obligatorio(r)&&(c==NAME||c==STATUS)||(c==IVA&&m.getValueAt(r,IVA)==null)||((c==SOURCE||c==FACTOR)&&requiereCheck(r)&&!Boolean.TRUE.equals(m.getValueAt(r,CHECK)))||(c==BRAND&&ClasificacionCatalogo.marcaPendiente(txt(r,BRAND)))||(c==STATUS&&requiere(r))||(c==FACTOR&&numeroOpcional(r,FACTOR)==null)||(c==ROLE&&!IdentificacionComercialService.rolPermitido(filas.get(r),txt(r,UNIT),numeroOpcional(r,FACTOR),txt(r,ROLE)));setBackground(s?new Color(206,224,244):alerta?WARN:obligatorio(r)?new Color(255,247,230):m.isCellEditable(r,c)?EDIT:r%2==0?Color.WHITE:new Color(245,248,251));setForeground(INK);setBorder(BorderFactory.createEmptyBorder(0,6,0,4));if(c==ROLE)setText(rolTexto(txt(r,c)));else if(txt(r,c).isBlank()&&m.isCellEditable(r,c))setText("Completar");setToolTipText(c==NAME||c==FACTOR||c==REF?filas.get(r).descripcion+" | Cantidad facturada: "+filas.get(r).cantidad+" "+filas.get(r).unidad:c==ROLE?"UNIDAD: código del artículo; PRESENTACION: código de caja/pack; REFERENCIA: solo proveedor":String.valueOf(v));return this;}});
 }
 private void editor(JTable t,int c,String[] valores,boolean editable){JComboBox<String> b=new JComboBox<>(valores);b.setEditable(editable);if(c==ROLE)b.setRenderer(new DefaultListCellRenderer(){public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean s,boolean f){return super.getListCellRendererComponent(l,rolTexto(String.valueOf(v)),i,s,f);}});t.getColumnModel().getColumn(t.convertColumnIndexToView(c)).setCellEditor(new DefaultCellEditor(b));}
 private static String rolTexto(String rol){return switch(rol){case "UNIDAD"->"Producto individual";case "PRESENTACION"->"Caja / pack";case "REFERENCIA"->"Solo proveedor";default->rol;};}
 private void filtrar(){String q=ClasificacionCatalogo.normal(buscar.getText());for(JTable t:List.of(cantidades,catalogo)){@SuppressWarnings("unchecked") TableRowSorter<DefaultTableModel> s=(TableRowSorter<DefaultTableModel>)t.getRowSorter();s.setRowFilter(new RowFilter<>(){public boolean include(Entry<? extends DefaultTableModel,? extends Integer> e){int i=e.getIdentifier();if(pendientes.isSelected()&&"Listo".equals(txt(i,STATUS)))return false;String filtro=String.valueOf(tipoPendiente.getSelectedItem()),st=txt(i,STATUS);if(filtro.equals("IVA pendiente")&&m.getValueAt(i,IVA)!=null)return false;if(filtro.equals("Obligatorios")&&(st.equals("Listo")||st.equals("Datos de catálogo")))return false;if(filtro.equals("Datos de catálogo")&&!metadataPendiente(i))return false;if(filtro.equals("Pesables")&&!"KG".equals(txt(i,UNIT)))return false;return ClasificacionCatalogo.normal(txt(i,NAME)+" "+txt(i,COD)+" "+txt(i,BRAND)+" "+txt(i,CAT)).contains(q);}});}}
 private void seleccionar(boolean v){if(!fin())return;JTable t=tabs.getSelectedIndex()==0?cantidades:catalogo;int[] rows=java.util.stream.IntStream.range(0,t.getRowCount()).map(t::convertRowIndexToModel).toArray();actualizando=true;try{for(int r:rows)m.setValueAt(v,r,SEL);}finally{actualizando=false;}verificado.setSelected(false);recalcular(false);}
 private void mostrarFila(int i,String mensaje){pendientes.setSelected(false);tipoPendiente.setSelectedIndex(0);buscar.setText("");filtrar();boolean cat=mensaje.contains("nombre")||mensaje.contains("código")||mensaje.contains("clasificación");tabs.setSelectedIndex(cat?1:0);JTable t=cat?catalogo:cantidades;int r=t.convertRowIndexToView(i);if(r>=0){int campo=cat?NAME:mensaje.contains("IVA")?IVA:mensaje.contains("origen")?SOURCE:mensaje.contains("peso")?CHECK:FACTOR;int col=t.convertColumnIndexToView(campo);if(col<0)col=1;t.changeSelection(r,col,false,false);t.scrollRectToVisible(t.getCellRect(r,col,true));}estado.setText(mensaje+": "+txt(i,NAME));}
}
