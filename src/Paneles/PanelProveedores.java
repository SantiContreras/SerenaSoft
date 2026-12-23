package Paneles;
import Configuracion.conexion;
import Dao.ProveedorDao;
import Dialogos.DialogoEditarProveedor;
import Dialogos.DialogoFichaProveedor;
import Dialogos.DialogoNuevoProveedor;
import model.Proveedor;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.*;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.event.*;
import static util.CatalogoVisual.*;
import static Paneles.ComercialVisual.*;

/** RC66: conserva las operaciones de proveedores, optimiza la publicación del catálogo. */
public class PanelProveedores extends JPanel {
 private final ProveedorDao dao=new ProveedorDao();
 private final Callable<DatosProveedores> proveedor;
 final JTextField buscar=new JTextField();
 final JComboBox<String> estado=new JComboBox<>(new String[]{"Todos","Activos","Inactivos","Con deuda"});
 private final JLabel total=texto("—",22,Font.BOLD,INK),activos=texto("—",22,Font.BOLD,GREEN),deudores=texto("—",22,Font.BOLD,RED),inactivos=texto("—",22,Font.BOLD,GRAY),
 contador=texto("Consultando proveedores…",13,Font.BOLD,INK),carga=texto("Cargando…",12,Font.PLAIN,CYAN),seleccion=texto("Seleccioná un proveedor",12,Font.PLAIN,MUTED);
 private final Modelo modelo=new Modelo();
 final JTable tabla=new JTable(modelo){@Override public String getToolTipText(MouseEvent e){int r=rowAtPoint(e.getPoint()),c=columnAtPoint(e.getPoint());return r<0||c<0?null:String.valueOf(getValueAt(r,c));}};
 private final TableRowSorter<Modelo> sorter=new TableRowSorter<>(modelo);
 private static final DateTimeFormatter FECHA=DateTimeFormatter.ofPattern("dd/MM/yyyy");
 private final NumberFormat dinero=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
 private final JButton nuevo=boton("+ Nuevo proveedor",null,GREEN),editar=boton("Editar","guardar",BLUE),ficha=boton("Ver ficha","comprobantes",BLUE),baja=boton("Dar de baja",null,GRAY),imprimir=boton("Imprimir listado","impresion",GRAY);
 private final JButton buscarBtn=boton("Buscar",null,BLUE),actualizarBtn=boton("Actualizar","volver",GRAY);
 private final javax.swing.Timer debounce=new javax.swing.Timer(150,e->filtrar());
 private boolean cargando,valido,repetir;
 static class DatosProveedores {List<Proveedor> lista;Map<Integer,BigDecimal> saldos=new HashMap<>();Map<Integer,String> fechas=new HashMap<>();}
 private record Fila(Proveedor p,String cuit,String nombre,String contacto,String telefono,String estado,String fecha,BigDecimal saldo,String indice){}
 private record Datos(List<Fila> filas,int activos,int deudores){}
 private static class Modelo extends AbstractTableModel{
  private final String[] cols={"ID","CUIT","Razón social / Nombre","Contacto","Teléfono","Estado","Última compra","Saldo"};
  List<Fila> filas=List.of();void reemplazar(List<Fila> f){filas=f;fireTableDataChanged();}
  public int getRowCount(){return filas.size();}public int getColumnCount(){return cols.length;}public String getColumnName(int c){return cols[c];}
  public Class<?> getColumnClass(int c){return c==0?Integer.class:c==7?BigDecimal.class:String.class;}
  public Object getValueAt(int r,int c){Fila f=filas.get(r);return switch(c){case 0->f.p.getIdProveedor();case 1->f.cuit;case 2->f.nombre;case 3->f.contacto;case 4->f.telefono;case 5->f.estado;case 6->f.fecha;case 7->f.saldo;default->null;};}
 }
 public PanelProveedores(){this(null);}
 PanelProveedores(Callable<DatosProveedores> proveedor){
  this.proveedor=proveedor==null?this::consultar:proveedor;
  setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new EmptyBorder(10,14,10,14));
  JPanel top=new JPanel(new BorderLayout(0,9));top.setOpaque(false);top.add(encabezado("Gestión de proveedores","Datos comerciales, compras y cuentas de proveedores","empresa",carga),BorderLayout.NORTH);
  JPanel resumen=new JPanel(new GridLayout(1,4,9,0));resumen.setOpaque(false);
  resumen.add(metric("Total de proveedores",total,"empresa",BLUE,PALE_BLUE));resumen.add(metric("Activos",activos,"seguridad",GREEN,PALE_GREEN));resumen.add(metric("Con deuda",deudores,"pagos",RED,PALE_RED));resumen.add(metric("Inactivos",inactivos,"usuarios",GRAY,PALE_GRAY));resumen.setPreferredSize(new Dimension(0,65));
  JPanel filtros=card(10);filtros.setLayout(new BorderLayout(10,0));campo(buscar,"Buscar por nombre, CUIT, contacto o teléfono");combo(estado,153);
  filtros.add(campoConTitulo("Buscar proveedor",buscar),BorderLayout.CENTER);
  JPanel derecha=new JPanel(new BorderLayout(7,0));derecha.setOpaque(false);derecha.add(campoConTitulo("Estado",estado),BorderLayout.WEST);JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));buttons.setOpaque(false);buttons.add(buscarBtn);buttons.add(actualizarBtn);JPanel f=new JPanel(new BorderLayout());f.setOpaque(false);f.add(buttons,BorderLayout.SOUTH);derecha.add(f,BorderLayout.CENTER);filtros.add(derecha,BorderLayout.EAST);
  JPanel bloque=new JPanel(new BorderLayout(0,9));bloque.setOpaque(false);bloque.add(resumen,BorderLayout.NORTH);bloque.add(filtros,BorderLayout.CENTER);top.add(bloque,BorderLayout.CENTER);add(top,BorderLayout.NORTH);
  tabla(tabla,32);tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tabla.setRowSorter(sorter);widths(tabla,48,139,276,147,134,96,116,142);tabla.getColumnModel().getColumn(0).setMaxWidth(66);
  // Fecha visible en el mismo formato; orden cronológico en vez de alfabético.
  sorter.setComparator(6,(String a,String b)->{if(a.equals(b))return 0;if(a.equals("—"))return -1;if(b.equals("—"))return 1;return java.time.LocalDate.parse(a,FECHA).compareTo(java.time.LocalDate.parse(b,FECHA));});
  Icon empresa=icon("empresa",BLUE),ok=icon("seguridad",GREEN),off=icon("usuarios",GRAY);
  DefaultTableCellRenderer r=new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int col){
    super.getTableCellRendererComponent(t,v,sel,focus,row,col);colorFila(this,t,sel,row);setIcon(null);setHorizontalAlignment(col==0?CENTER:LEFT);
    if(col==2){setIcon(empresa);setIconTextGap(7);setFont(fuente(Font.BOLD,13));}
    if(col==5){boolean ac="Activo".equals(v);state(this,sel,ac?GREEN:GRAY,ac?PALE_GREEN:PALE_GRAY,ac?ok:off);}
    if(col==7&&v instanceof BigDecimal b){setText(dinero.format(b));setHorizontalAlignment(RIGHT);setFont(fuente(Font.BOLD,13));if(!sel)setForeground(b.signum()>0?RED:GREEN);}
    return this;}};
  tabla.setDefaultRenderer(Object.class,r);tabla.setDefaultRenderer(Integer.class,r);tabla.setDefaultRenderer(BigDecimal.class,r);tabla.setDefaultRenderer(String.class,r);
  JPanel lista=card(9);lista.setLayout(new BorderLayout(0,6));lista.add(contador,BorderLayout.NORTH);lista.add(scroll(tabla),BorderLayout.CENTER);add(lista,BorderLayout.CENTER);
  JPanel pie=card(9);pie.setLayout(new BorderLayout(8,0));pie.add(seleccion,BorderLayout.CENTER);
  JPanel acciones=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));acciones.setOpaque(false);for(JButton b:new JButton[]{nuevo,editar,ficha,baja,imprimir})acciones.add(b);pie.add(acciones,BorderLayout.EAST);add(pie,BorderLayout.SOUTH);
  debounce.setRepeats(false);buscar.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){debounce.restart();}public void removeUpdate(DocumentEvent e){debounce.restart();}public void changedUpdate(DocumentEvent e){debounce.restart();}});
  buscarBtn.addActionListener(e->filtrar());buscar.addActionListener(e->filtrar());estado.addActionListener(e->filtrar());actualizarBtn.addActionListener(e->cargar());
        nuevo.addActionListener(e->{DialogoNuevoProveedor d=new DialogoNuevoProveedor(SwingUtilities.getWindowAncestor(this));d.setVisible(true);cargar();});
        editar.addActionListener(e->{Proveedor p=seleccionado();if(p==null)return;DialogoEditarProveedor d=new DialogoEditarProveedor(SwingUtilities.getWindowAncestor(this),p.getIdProveedor(),p.getRazonSocial(),p.getCuit(),p.getTelefono(),p.isActivo()?"Activo":"Inactivo");d.setVisible(true);cargar();});
        ficha.addActionListener(e->abrirFicha());tabla.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)abrirFicha();}});
        baja.addActionListener(e->{Proveedor p=seleccionado();if(p==null)return;boolean activar=!p.isActivo();int respuesta=JOptionPane.showConfirmDialog(this,(activar?"¿Activar":"¿Dar de baja")+" al proveedor "+p.getRazonSocial()+"?","Confirmar estado",JOptionPane.YES_NO_OPTION);if(respuesta!=JOptionPane.YES_OPTION)return;try{dao.cambiarEstado(p.getIdProveedor(),activar);cargar();}catch(Exception ex){error(ex);}});
        imprimir.addActionListener(e->{if(debounce.isRunning())filtrar();if(!valido||cargando)return;try{tabla.print(JTable.PrintMode.FIT_WIDTH,new java.text.MessageFormat("SERENA SOFT - PROVEEDORES"),new java.text.MessageFormat("Página {0}"));}catch(Exception ex){error(ex);}});

  tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())habilitar();});habilitar();SwingUtilities.invokeLater(this::cargar);
 }
 private void abrirFicha(){Proveedor p=seleccionado();if(p==null)return;DialogoFichaProveedor d=new DialogoFichaProveedor(SwingUtilities.getWindowAncestor(this),p.getIdProveedor(),p.getRazonSocial(),p.getCuit(),p.getTelefono(),p.isActivo()?"Activo":"Inactivo");d.setVisible(true);cargar();}
 private Fila fila(){int r=tabla.getSelectedRow();if(r<0||r>=tabla.getRowCount())return null;int m=tabla.convertRowIndexToModel(r);return m>=0&&m<modelo.filas.size()?modelo.filas.get(m):null;}
 private Proveedor seleccionado(){if(debounce.isRunning())filtrar();Fila f=fila();return valido&&!cargando&&f!=null?f.p:null;}
 private void habilitar(){Fila f=fila();boolean ok=valido&&!cargando&&f!=null;editar.setEnabled(ok);ficha.setEnabled(ok);baja.setEnabled(ok);nuevo.setEnabled(!cargando);imprimir.setEnabled(valido&&!cargando);actualizarBtn.setEnabled(!cargando);baja.setText(f!=null&&!f.p.isActivo()?"Activar":"Dar de baja");String n=f==null?"Seleccioná un proveedor":f.nombre;seleccion.setText(n.length()>45?n.substring(0,42)+"…":n);seleccion.setToolTipText(n);}
 private DatosProveedores consultar()throws Exception{
  DatosProveedores datos=new DatosProveedores();datos.lista=dao.listarTodos();
  try(Connection cn=conexion.getConexion()){
            // Se usan las mismas compras confirmadas y pagos que la ficha del proveedor.
            String sql="SELECT p.id_proveedor, COALESCE(c.comprado,0)-COALESCE(g.pagado,0) AS saldo, c.ultima " +
                "FROM proveedor p LEFT JOIN (SELECT c.id_proveedor,SUM(COALESCE(f.total_comprobante,c.total)) comprado,MAX(c.fecha) ultima FROM compra c LEFT JOIN compra_fiscal f ON f.id_compra=c.id_compra WHERE c.estado='CONFIRMADA' GROUP BY c.id_proveedor)c ON c.id_proveedor=p.id_proveedor " +
                "LEFT JOIN (SELECT c.id_proveedor,SUM(cp.monto) pagado FROM compra_pago cp JOIN compra c ON c.id_compra=cp.id_compra WHERE c.estado='CONFIRMADA' GROUP BY c.id_proveedor)g ON g.id_proveedor=p.id_proveedor";
            try(PreparedStatement ps=cn.prepareStatement(sql);ResultSet rs=ps.executeQuery()){while(rs.next()){int id=rs.getInt(1);BigDecimal s=rs.getBigDecimal(2);datos.saldos.put(id,s==null?BigDecimal.ZERO:s.max(BigDecimal.ZERO));Timestamp f=rs.getTimestamp(3);datos.fechas.put(id,f==null?"—":f.toLocalDateTime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));}}

  }return datos;
 }
 private static Datos preparar(DatosProveedores d){
  List<Fila> lista=new ArrayList<>();int a=0,deudores=0;
  for(Proveedor p:d.lista){int id=p.getIdProveedor();String cuit=nn(p.getCuit()),n=nn(p.getRazonSocial()),contacto=nn(p.getPersonaContacto()),tel=nn(p.getTelefono());BigDecimal saldo=d.saldos.getOrDefault(id,BigDecimal.ZERO);
   lista.add(new Fila(p,cuit,n,contacto,tel,p.isActivo()?"Activo":"Inactivo",d.fechas.getOrDefault(id,"—"),saldo,(cuit+" "+n+" "+contacto+" "+tel).toLowerCase(Locale.ROOT)));if(p.isActivo())a++;if(saldo.signum()>0)deudores++;}
  return new Datos(List.copyOf(lista),a,deudores);
 }
 void cargar(){if(cargando){repetir=true;return;}Fila f=fila();int prev=f==null?-1:f.p.getIdProveedor();cargando=true;tabla.setEnabled(false);carga.setText("Consultando proveedores…");carga.setForeground(CYAN);habilitar();
  new SwingWorker<Datos,Void>(){protected Datos doInBackground()throws Exception{return preparar(proveedor.call());}
   protected void done(){try{Datos d=get();tabla.clearSelection();modelo.reemplazar(d.filas);valido=true;total.setText(numero(d.filas.size()));activos.setText(numero(d.activos));deudores.setText(numero(d.deudores));inactivos.setText(numero(d.filas.size()-d.activos));filtrar();if(prev>0)for(int i=0;i<modelo.getRowCount();i++)if(modelo.filas.get(i).p.getIdProveedor()==prev){int v=tabla.convertRowIndexToView(i);if(v>=0)tabla.setRowSelectionInterval(v,v);break;}carga.setText("Proveedores actualizados");}
    catch(Exception ex){valido=false;carga.setText("Error de carga · datos no actualizados");carga.setForeground(new Color(255,199,147));contador.setText("No se pudo actualizar el listado");System.err.println("Proveedores: "+ex.getMessage());}
    finally{cargando=false;tabla.setEnabled(true);habilitar();if(repetir){repetir=false;cargar();}}}
  }.execute();
 }
 private void filtrar(){debounce.stop();String q=buscar.getText().trim().toLowerCase(Locale.ROOT);String st=(String)estado.getSelectedItem();sorter.setRowFilter(new RowFilter<>(){public boolean include(Entry<? extends Modelo,? extends Integer> e){Fila f=modelo.filas.get(e.getIdentifier());return f.indice.contains(q)&&("Todos".equals(st)||("Activos".equals(st)&&"Activo".equals(f.estado))||("Inactivos".equals(st)&&"Inactivo".equals(f.estado))||("Con deuda".equals(st)&&f.saldo.signum()>0));}});contador.setText(String.format(Locale.forLanguageTag("es-AR"),"%,d visibles / %,d proveedores",tabla.getRowCount(),modelo.getRowCount()));habilitar();}
 private static String numero(int n){return String.format(Locale.forLanguageTag("es-AR"),"%,d",n);}
 private static String nn(String s){return s==null?"":s;}
 private void error(Exception ex){JOptionPane.showMessageDialog(this,"No se pudieron cargar o guardar los datos.\n"+ex.getMessage(),"Proveedores",JOptionPane.ERROR_MESSAGE);}
}
