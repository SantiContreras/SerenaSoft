package Paneles;

import Dao.HistorialComprasDao;
import Configuracion.conexion;
import Dialogos.DialogoRegistrarPagoProveedor;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.nio.charset.StandardCharsets;
import java.io.FileOutputStream;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.view.JasperViewer;
import Dao.HistorialComprasDao.CompraFila;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.nio.file.Files;
import java.sql.SQLException;
import java.text.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import static util.CatalogoVisual.*;
import static Paneles.ComercialVisual.*;
import java.util.concurrent.Callable;

/** Historial y detalle de compras. Solo lectura, salvo la carga explícita de adjuntos. */
public class PanelHistorialCompras extends JPanel {
    private static final Color AZUL=NAVY, AZUL_BOTON=BLUE, FONDO=BG, TEXTO=INK;
    private static final Color BORDE=BORDER, FRANJA=STRIPE;
    private final HistorialComprasDao dao;
    private final Callable<List<ProveedorOpcion>> opciones;
    private final DefaultTableModel modelo=new DefaultTableModel(new Object[]{"ID","Fecha","Proveedor","Comprobante","Letra","Estado","Total comprobante","Depósito"},0){@Override public boolean isCellEditable(int r,int c){return false;} @Override public Class<?> getColumnClass(int c){return c==0?Long.class:c==1?Timestamp.class:c==6?java.math.BigDecimal.class:String.class;}};
    final JTable tabla=new JTable(modelo){@Override public String getToolTipText(MouseEvent e){int r=rowAtPoint(e.getPoint()),c=columnAtPoint(e.getPoint());return r<0||c<0?null:String.valueOf(getValueAt(r,c));}};
    final JTextField buscar=new JTextField();
    final JComboBox<ProveedorOpcion> proveedorFiltro=new JComboBox<>();
    final JComboBox<String> periodo=new JComboBox<>(new String[]{"Todas las fechas","Hoy","Esta semana","Este mes","Personalizado"});
    private final JTextField desde=new JTextField(10), hasta=new JTextField(10);
    private final JButton calendarioDesde=botonCalendario(), calendarioHasta=botonCalendario();
    private static JasperReport reporteCompilado;
    private final JLabel carga=texto("Preparando filtros…",12,Font.PLAIN,CYAN),cantidad=texto("—",22,Font.BOLD,INK),totalListado=texto("—",22,Font.BOLD,INK),estadoFiltro=texto("Confirmadas",14,Font.BOLD,INK);
    final JCheckBox confirmadas=new JCheckBox("Solo confirmadas",true);
    private final JLabel resumen=new JLabel("Cargando compras...");
    private Map<Long,CompraFila> compras=Map.of();
    private final DecimalFormat dinero=new DecimalFormat("$ #,##0.00",DecimalFormatSymbols.getInstance(new Locale("es","AR")));
    private final SimpleDateFormat fecha=new SimpleDateFormat("dd/MM/yyyy HH:mm");

    private final JButton aplicar=boton("Aplicar filtros",null,BLUE),refrescar=boton("Actualizar","volver",GRAY),ver=boton("Ver detalle","comprobantes",BLUE),pagar=boton("Pagar compra","pagos",GREEN),pdf=boton("Reporte PDF","impresion",GRAY),csv=boton("Exportar Excel","guardar",GRAY);
    private final javax.swing.Timer debounce=new javax.swing.Timer(300,e->cargar());
    private boolean ajustando,opcionesListas,ocupado,vigente;
    private long revision;
    private Pedido pendiente;
    private record Pedido(long rev,String filtro,boolean solo,int proveedor,LocalDate desde,LocalDate hasta){}
    private record Datos(Map<Long,CompraFila> compras,List<Object[]> filas,java.math.BigDecimal total){}
    public PanelHistorialCompras(){this(new HistorialComprasDao(),PanelHistorialCompras::consultarProveedores);}
    PanelHistorialCompras(HistorialComprasDao dao,Callable<List<ProveedorOpcion>> opciones){
        this.dao=dao;this.opciones=opciones;
        setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new EmptyBorder(10,14,10,14));
        JPanel superior=new JPanel(new BorderLayout(0,9));superior.setOpaque(false);
        superior.add(encabezado("Historial de compras","Comprobantes, recepción y seguimiento de proveedores","comprobantes",carga),BorderLayout.NORTH);
        JPanel metrics=new JPanel(new GridLayout(1,3,9,0));metrics.setOpaque(false);
        metrics.add(metric("Compras del listado",cantidad,"comprobantes",BLUE,PALE_BLUE));
        metrics.add(metric("Total comprobantes del listado",totalListado,"pagos",GREEN,PALE_GREEN));
        metrics.add(metric("Estado consultado",estadoFiltro,"seguridad",GRAY,PALE_GRAY));estadoFiltro.setFont(fuente(Font.BOLD,18));metrics.setPreferredSize(new Dimension(0,65));
        JPanel filtros=card(10);filtros.setLayout(new BorderLayout(8,6));
        campo(buscar,"Buscar por proveedor, comprobante o ID de compra");combo(proveedorFiltro,190);combo(periodo,142);
        JPanel linea=new JPanel(new GridBagLayout());linea.setOpaque(false);GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(0,0,0,8);
        g.gridx=0;g.weightx=1;linea.add(campoConTitulo("Buscar compra",buscar),g);g.gridx++;g.weightx=0;linea.add(campoConTitulo("Proveedor",proveedorFiltro),g);g.gridx++;linea.add(campoConTitulo("Período",periodo),g);g.gridx++;linea.add(campoConTitulo("Desde",campoFecha(desde,calendarioDesde)),g);g.gridx++;g.insets=new Insets(0,0,0,0);linea.add(campoConTitulo("Hasta",campoFecha(hasta,calendarioHasta)),g);filtros.add(linea,BorderLayout.CENTER);
        JPanel barra=new JPanel(new BorderLayout());barra.setOpaque(false);
        confirmadas.setOpaque(false);confirmadas.setFont(fuente(Font.PLAIN,13));confirmadas.setForeground(INK);barra.add(confirmadas,BorderLayout.WEST);
        JPanel acc=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));acc.setOpaque(false);acc.add(aplicar);acc.add(refrescar);barra.add(acc,BorderLayout.EAST);
        JPanel medio=new JPanel(new BorderLayout(0,9));medio.setOpaque(false);medio.add(metrics,BorderLayout.NORTH);medio.add(filtros,BorderLayout.CENTER);superior.add(medio,BorderLayout.CENTER);add(superior,BorderLayout.NORTH);
        estilizar(tabla);tabla.setAutoCreateRowSorter(true);tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);widths(tabla,48,151,225,151,62,145,167,140);tabla.getColumnModel().getColumn(4).setMinWidth(60);tabla.getColumnModel().getColumn(5).setMinWidth(132);tabla.getColumnModel().getColumn(0).setMaxWidth(70);tabla.getColumnModel().getColumn(4).setMaxWidth(65);
        Icon doc=icon("comprobantes",BLUE),confirmado=icon("seguridad",GREEN),otro=icon("comprobantes",GRAY);
        DefaultTableCellRenderer r=new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean f,int row,int col){
          super.getTableCellRendererComponent(t,v,sel,f,row,col);colorFila(this,t,sel,row);setIcon(null);setHorizontalAlignment(col==0||col==4?CENTER:LEFT);
          if(col==1&&v instanceof Timestamp d)setText(fecha.format(d));
          if(col==3){setText(comprobante(v==null?null:v.toString()));setIcon(doc);setIconTextGap(6);}
          if(col==5){String st=String.valueOf(v);boolean ok="CONFIRMADA".equals(st);boolean cancel=st.contains("ANUL")||st.contains("CANCEL");state(this,sel,ok?GREEN:cancel?RED:GRAY,ok?PALE_GREEN:cancel?PALE_RED:PALE_GRAY,ok?confirmado:otro);}
          if(col==6&&v instanceof java.math.BigDecimal b){setText(dinero.format(b));setHorizontalAlignment(RIGHT);setFont(fuente(Font.BOLD,13));}
          return this;
        }};
        for(Class<?> c:new Class<?>[]{Object.class,String.class,Long.class,Timestamp.class,java.math.BigDecimal.class})tabla.setDefaultRenderer(c,r);
        JPanel lista=card(9);lista.setLayout(new BorderLayout(0,6));resumen.setFont(fuente(Font.BOLD,13));resumen.setForeground(INK);JPanel cabLista=new JPanel(new BorderLayout(8,0));cabLista.setOpaque(false);cabLista.add(resumen,BorderLayout.CENTER);cabLista.add(barra,BorderLayout.EAST);lista.add(cabLista,BorderLayout.NORTH);lista.add(scroll(tabla),BorderLayout.CENTER);add(lista,BorderLayout.CENTER);
        JPanel pie=card(9);pie.setLayout(new BorderLayout(8,0));JLabel seleccion=texto("Seleccioná una compra para consultar el detalle",12,Font.PLAIN,MUTED);pie.add(seleccion,BorderLayout.CENTER);
        JPanel operaciones=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));operaciones.setOpaque(false);for(JButton b:new JButton[]{ver,pagar,pdf,csv})operaciones.add(b);pie.add(operaciones,BorderLayout.EAST);add(pie,BorderLayout.SOUTH);
        calendarioDesde.addActionListener(e->mostrarCalendario(desde,calendarioDesde));calendarioHasta.addActionListener(e->mostrarCalendario(hasta,calendarioHasta));desde.setEditable(false);hasta.setEditable(false);
        desde.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){mostrarCalendario(desde,calendarioDesde);}});hasta.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){mostrarCalendario(hasta,calendarioHasta);}});
        debounce.setRepeats(false);buscar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){programar();}public void removeUpdate(javax.swing.event.DocumentEvent e){programar();}public void changedUpdate(javax.swing.event.DocumentEvent e){programar();}});
        buscar.addActionListener(e->cargar());periodo.addActionListener(e->actualizarPeriodo());proveedorFiltro.addActionListener(e->{if(!ajustando)cargar();});confirmadas.addActionListener(e->cargar());aplicar.addActionListener(e->cargar());refrescar.addActionListener(e->cargar());ver.addActionListener(e->abrirDetalle());pagar.addActionListener(e->pagarCompra());pdf.addActionListener(e->reportePdf());csv.addActionListener(e->exportarCsv());
        tabla.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)abrirDetalle();}});tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()){CompraFila c=seleccionada();seleccion.setText(c==null?"Seleccioná una compra para consultar el detalle":"Compra #"+c.id+" · "+comprobante(c.comprobante));habilitar();}});
        habilitar();cargarProveedores();
    }
    private CompraFila seleccionada(){int row=tabla.getSelectedRow();if(row<0||row>=tabla.getRowCount())return null;Object id=tabla.getValueAt(row,0);return id instanceof Number n?compras.get(n.longValue()):null;}
    private void habilitar(){CompraFila c=seleccionada();ver.setEnabled(vigente&&c!=null);pagar.setEnabled(vigente&&c!=null&&"CONFIRMADA".equals(c.estado));pdf.setEnabled(vigente);csv.setEnabled(vigente);aplicar.setEnabled(opcionesListas);refrescar.setEnabled(opcionesListas);proveedorFiltro.setEnabled(opcionesListas);}
    private static void estilizar(JTable t){tabla(t,32);DefaultTableCellRenderer r=new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean f,int row,int col){super.getTableCellRendererComponent(t,v,sel,f,row,col);colorFila(this,t,sel,row);setHorizontalAlignment(v instanceof Number?RIGHT:LEFT);return this;}};t.setDefaultRenderer(Object.class,r);}
    private static JScrollPane scrollTabla(JTable t){return scroll(t);}
    private static JButton botonCalendario(){
        JButton b=util.CatalogoVisual.boton("", "comprobantes", BLUE);b.setToolTipText("Elegir fecha en calendario");
        b.setFont(new Font("Segoe UI Symbol",Font.BOLD,17));b.setForeground(Color.WHITE);b.setBackground(AZUL_BOTON);
        b.setFocusPainted(false);b.setBorderPainted(false);b.setPreferredSize(new Dimension(32,34));return b;
    }
    private static JPanel campoFecha(JTextField campo,JButton calendario){
        JPanel p=new JPanel(new BorderLayout(0,0));p.setOpaque(false);p.setPreferredSize(new Dimension(130,35));
        campo.setFont(new Font("Segoe UI",Font.PLAIN,12));campo.setForeground(TEXTO);
        campo.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE),new EmptyBorder(3,7,3,3)));
        campo.setToolTipText("dd/MM/yyyy");p.add(campo,BorderLayout.CENTER);p.add(calendario,BorderLayout.EAST);return p;
    }
    private void mostrarCalendario(JTextField destino,JButton boton){
        // El calendario siempre se puede abrir, incluso desde un período predefinido.
        LocalDate base;
        try{base=LocalDate.parse(destino.getText().trim(),FORMATO);}catch(Exception ex){base=LocalDate.now();}
        JDialog dialogo=new JDialog(SwingUtilities.getWindowAncestor(this),"Seleccionar fecha",Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setIconImages(util.ConfiguracionVisual.iconosVentana());dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel raiz=new JPanel(new BorderLayout(0,10));raiz.setBackground(Color.WHITE);raiz.setBorder(new EmptyBorder(12,12,12,12));
        JPanel cab=new JPanel(new BorderLayout());cab.setOpaque(false);
        JButton anterior=new JButton("◀"),siguiente=new JButton("▶");
        JLabel mes=new JLabel("",SwingConstants.CENTER);mes.setFont(new Font("Segoe UI",Font.BOLD,15));mes.setForeground(AZUL);
        cab.add(anterior,BorderLayout.WEST);cab.add(mes,BorderLayout.CENTER);cab.add(siguiente,BorderLayout.EAST);raiz.add(cab,BorderLayout.NORTH);
        JPanel dias=new JPanel(new GridLayout(0,7,3,3));dias.setOpaque(false);raiz.add(dias,BorderLayout.CENTER);
        final java.time.YearMonth[] actual={java.time.YearMonth.from(base)};
        Runnable dibujar=()->{
            dias.removeAll();mes.setText(actual[0].getMonth().getDisplayName(java.time.format.TextStyle.FULL,new Locale("es","AR"))+" "+actual[0].getYear());
            for(String nombre:new String[]{"Lu","Ma","Mi","Ju","Vi","Sa","Do"}){
                JLabel d=new JLabel(nombre,SwingConstants.CENTER);d.setForeground(AZUL);d.setFont(new Font("Segoe UI",Font.BOLD,12));dias.add(d);
            }
            int inicio=actual[0].atDay(1).getDayOfWeek().getValue();
            for(int i=1;i<inicio;i++)dias.add(new JLabel(""));
            for(int dia=1;dia<=actual[0].lengthOfMonth();dia++){
                final int numero=dia;JButton d=new JButton(String.valueOf(dia));d.setFocusPainted(false);
                d.setFont(new Font("Segoe UI",Font.PLAIN,12));d.setBackground(Color.WHITE);d.setForeground(TEXTO);
                if(actual[0].atDay(dia).equals(LocalDate.now())){d.setBackground(new Color(216,232,252));d.setForeground(AZUL);}
                d.addActionListener(e->{seleccionarFecha(destino,actual[0].atDay(numero));dialogo.dispose();});dias.add(d);
            }
            dias.revalidate();dias.repaint();dialogo.pack();
        };
        anterior.addActionListener(e->{actual[0]=actual[0].minusMonths(1);dibujar.run();});
        siguiente.addActionListener(e->{actual[0]=actual[0].plusMonths(1);dibujar.run();});
        JPanel pie=new JPanel(new FlowLayout(FlowLayout.RIGHT));pie.setOpaque(false);
        JButton limpiar=new JButton("Sin fecha");limpiar.addActionListener(e->{seleccionarFecha(destino,null);dialogo.dispose();});pie.add(limpiar);
        JButton hoy=new JButton("Hoy");hoy.addActionListener(e->{seleccionarFecha(destino,LocalDate.now());dialogo.dispose();});pie.add(hoy);
        raiz.add(pie,BorderLayout.SOUTH);dialogo.setContentPane(raiz);dibujar.run();dialogo.setLocationRelativeTo(this);dialogo.setVisible(true);
    }
    private void seleccionarFecha(JTextField destino,LocalDate valor){
        if(periodo.getSelectedIndex()!=4){
            ajustando=true;try{periodo.setSelectedIndex(4);}finally{ajustando=false;}
        }
        destino.setText(valor==null?"":valor.format(FORMATO));
        cargar();
    }
    private static String numero(Object o){
        if(o==null)return "-";
        if(o instanceof java.math.BigDecimal){
            return new DecimalFormat("#,##0.###",DecimalFormatSymbols.getInstance(new Locale("es","AR"))).format(o);
        }
        return String.valueOf(o);
    }
    private static String importe(Object o){
        if(o==null)return "-";
        return new DecimalFormat("$ #,##0.00",DecimalFormatSymbols.getInstance(new Locale("es","AR"))).format(o);
    }
    private static String comprobante(String s){return s==null||s.isBlank()?"Sin numero":s;}
    private static void anchos(JTable t,int... anchos){
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for(int i=0;i<anchos.length&&i<t.getColumnCount();i++){
            t.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
    }
    private void programar(){revision++;pendiente=null;vigente=false;habilitar();carga.setText("Preparando consulta…");resumen.setText("Filtros pendientes de actualizar");debounce.restart();}
    void cargar(){
        debounce.stop();long rev=++revision;pendiente=null;vigente=false;habilitar();
        if(!opcionesListas)return;
        LocalDate[] rango;try{rango=rangoFechas();}catch(Exception ex){carga.setText("Rango inválido");resumen.setText("Revisá las fechas: Desde debe ser anterior o igual a Hasta");return;}
        ProveedorOpcion opt=(ProveedorOpcion)proveedorFiltro.getSelectedItem();
        pendiente=new Pedido(rev,buscar.getText(),confirmadas.isSelected(),opt==null?0:opt.id,rango[0],rango[1]);
        carga.setText("Consultando compras…");carga.setForeground(CYAN);resumen.setText("Consultando filtros seleccionados…");iniciarPendiente();
    }
    private void iniciarPendiente(){if(ocupado||pendiente==null)return;Pedido p=pendiente;pendiente=null;ocupado=true;
      new SwingWorker<Datos,Void>(){
        protected Datos doInBackground()throws Exception{
          List<CompraFila> lista=dao.listarReporte(p.filtro,p.solo,p.proveedor,p.desde,p.hasta);
          Map<Long,CompraFila> ids=new HashMap<>();List<Object[]> filas=new ArrayList<>(lista.size());java.math.BigDecimal total=java.math.BigDecimal.ZERO;
          for(CompraFila c:lista){ids.put(c.id,c);filas.add(new Object[]{c.id,c.fecha,c.proveedor,comprobante(c.comprobante),c.letra,c.estado,c.total,c.deposito});total=total.add(c.total);}
          return new Datos(ids,filas,total);
        }
        protected void done(){try{Datos d=get();if(p.rev!=revision)return;
          tabla.clearSelection();compras=d.compras;java.util.Vector<java.util.Vector> v=modelo.getDataVector();v.clear();for(Object[] fila:d.filas)v.add(new java.util.Vector<>(Arrays.asList(fila)));modelo.fireTableDataChanged();
          cantidad.setText(String.format(Locale.forLanguageTag("es-AR"),"%,d",d.filas.size()));totalListado.setText(dinero.format(d.total));estadoFiltro.setText(p.solo?"Confirmadas":"Todos los estados");
          resumen.setText(String.format(Locale.forLanguageTag("es-AR"),"%,d compras encontradas",d.filas.size()));carga.setText("Historial actualizado");vigente=true;
        }catch(Exception ex){if(p.rev==revision){carga.setText("No se pudo actualizar");carga.setForeground(new Color(255,199,147));resumen.setText("Error de consulta · datos anteriores");System.err.println("Historial: "+ex.getMessage());}}
        finally{ocupado=false;habilitar();iniciarPendiente();}}
      }.execute();
    }
    private static final DateTimeFormatter FORMATO=DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
    static final class ProveedorOpcion{final int id;final String nombre;ProveedorOpcion(int id,String nombre){this.id=id;this.nombre=nombre;}public String toString(){return nombre;}}
    private static List<ProveedorOpcion> consultarProveedores()throws SQLException{
      List<ProveedorOpcion> lista=new ArrayList<>();lista.add(new ProveedorOpcion(0,"Todos los proveedores"));
      try(Connection c=conexion.getConexion();PreparedStatement ps=c.prepareStatement("SELECT id_proveedor,razon_social FROM proveedor ORDER BY razon_social");ResultSet r=ps.executeQuery()){while(r.next())lista.add(new ProveedorOpcion(r.getInt(1),r.getString(2)));}return lista;
    }
    private void cargarProveedores(){
      new SwingWorker<List<ProveedorOpcion>,Void>(){protected List<ProveedorOpcion> doInBackground()throws Exception{return opciones.call();}
        protected void done(){try{List<ProveedorOpcion> l=get();ajustando=true;proveedorFiltro.setModel(new DefaultComboBoxModel<>(l.toArray(ProveedorOpcion[]::new)));opcionesListas=true;}
        catch(Exception ex){carga.setText("Error de proveedores");carga.setForeground(new Color(255,199,147));resumen.setText("No se pudo cargar el filtro de proveedores. Cerrá y volvé a intentar.");System.err.println("Historial proveedores: "+ex.getMessage());}
        finally{ajustando=false;habilitar();if(opcionesListas)actualizarPeriodo();}}
      }.execute();
    }
    private void actualizarPeriodo(){
        if(ajustando)return;LocalDate hoy=LocalDate.now();int p=periodo.getSelectedIndex();
        LocalDate inicio=null,fin=null;
        if(p==1){inicio=hoy;fin=hoy;}
        if(p==2){inicio=hoy.with(java.time.DayOfWeek.MONDAY);fin=inicio.plusDays(6);}
        if(p==3){inicio=hoy.withDayOfMonth(1);fin=hoy.withDayOfMonth(hoy.lengthOfMonth());}
        if(p!=4){desde.setText(inicio==null?"":inicio.format(FORMATO));hasta.setText(fin==null?"":fin.format(FORMATO));}
        desde.setEditable(false);hasta.setEditable(false);calendarioDesde.setEnabled(true);calendarioHasta.setEnabled(true);
        cargar();
    }
    private LocalDate[] rangoFechas(){
        LocalDate a=desde.getText().trim().isEmpty()?null:LocalDate.parse(desde.getText().trim(),FORMATO);
        LocalDate b=hasta.getText().trim().isEmpty()?null:LocalDate.parse(hasta.getText().trim(),FORMATO);
        if(a!=null&&b!=null&&a.isAfter(b))throw new IllegalArgumentException("Desde es posterior a Hasta");
        return new LocalDate[]{a,b};
    }
    private List<CompraFila> datosReporte() throws Exception {
        if(!vigente)throw new IllegalStateException("Esperá a que se actualicen los filtros.");
        LocalDate[] r=rangoFechas();ProveedorOpcion o=(ProveedorOpcion)proveedorFiltro.getSelectedItem();
        return dao.listarReporte(buscar.getText(),confirmadas.isSelected(),o==null?0:o.id,r[0],r[1]);
    }
    private void exportarCsv(){
        JFileChooser fc=new JFileChooser();fc.setSelectedFile(new File("SerenaSoft_Compras.csv"));
        if(fc.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        try{
            List<CompraFila> filas=datosReporte();
            try(java.io.Writer w=new java.io.OutputStreamWriter(new FileOutputStream(fc.getSelectedFile()),StandardCharsets.UTF_8)){
                w.write('\ufeff');w.write("ID;Fecha;Proveedor;Comprobante;Letra;Estado;Total\n");
                for(CompraFila c:filas){w.write(c.id+";"+csv(c.fecha==null?"":fecha.format(c.fecha))+";"+csv(c.proveedor)+";"+csv(c.comprobante)+";"+csv(c.letra)+";"+csv(c.estado)+";"+c.total.toPlainString().replace('.',',')+"\n");}
            }
            JOptionPane.showMessageDialog(this,"Archivo CSV compatible con Excel generado correctamente.\n"+fc.getSelectedFile());
        }catch(Exception ex){error(ex);}
    }
    private static String csv(String s){return "\""+(s==null?"":s).replace("\"","\"\"")+"\"";}
    private void reportePdf(){
        try{
            LocalDate[] r=rangoFechas();ProveedorOpcion o=(ProveedorOpcion)proveedorFiltro.getSelectedItem();
            List<CompraFila> filas=datosReporte();
            if(filas.isEmpty()){JOptionPane.showMessageDialog(this,"No hay compras para los filtros seleccionados.");return;}
            try(java.io.InputStream in=getClass().getResourceAsStream("/reportes/reporte_compras_proveedores.jrxml")){
                if(in==null)throw new IllegalStateException("Falta src/reportes/reporte_compras_proveedores.jrxml");
                if(reporteCompilado==null){reporteCompilado=JasperCompileManager.compileReport(in);}
                JasperReport jr=reporteCompilado;
                java.util.Map<String,Object> pars=new java.util.HashMap<>();
                pars.put("PROVEEDOR",o==null?"Todos":o.nombre);
                pars.put("DESDE",r[0]==null?"Sin límite":r[0].format(FORMATO));
                pars.put("HASTA",r[1]==null?"Sin límite":r[1].format(FORMATO));
                pars.put("ESTADO",confirmadas.isSelected()?"Solo confirmadas":"Todos los estados");
                java.util.List<java.util.Map<String,?>> registros=new java.util.ArrayList<>();
                for(CompraFila f:filas){java.util.Map<String,Object> m=new java.util.HashMap<>();
                    m.put("id",String.valueOf(f.id));m.put("fecha",f.fecha==null?"":fecha.format(f.fecha));
                    m.put("proveedor",f.proveedor);m.put("comprobante",comprobante(f.comprobante));
                    m.put("estado",f.estado);m.put("total",f.total);registros.add(m);}
                JasperPrint jp=JasperFillManager.fillReport(jr,pars,new net.sf.jasperreports.engine.data.JRMapCollectionDataSource(registros));
                JasperViewer.viewReport(jp,false);
            }
        }catch(Exception ex){error(ex);}
    }

    private void pagarCompra(){
        if(!vigente)return;
        int fila=tabla.getSelectedRow();
        if(fila<0){JOptionPane.showMessageDialog(this,"Seleccioná primero una compra de la tabla.");return;}
        long id=((Number)modelo.getValueAt(tabla.convertRowIndexToModel(fila),0)).longValue();
        try(Connection c=conexion.getConexion();PreparedStatement p=c.prepareStatement(
                "SELECT c.id_proveedor,p.razon_social,c.estado FROM compra c JOIN proveedor p ON p.id_proveedor=c.id_proveedor WHERE c.id_compra=?")){
            p.setLong(1,id);
            try(ResultSet r=p.executeQuery()){
                if(!r.next())throw new SQLException("La compra no existe.");
                if(!"CONFIRMADA".equals(r.getString(3))){JOptionPane.showMessageDialog(this,"Solo se pueden pagar compras confirmadas.");return;}
                new DialogoRegistrarPagoProveedor(SwingUtilities.getWindowAncestor(this),r.getInt(1),r.getString(2),0,id).setVisible(true);
                cargar();
            }
        }catch(SQLException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Error consultando compra",JOptionPane.ERROR_MESSAGE);}
    }
    private void abrirDetalle(){
        if(!vigente)return;
        int fila=tabla.getSelectedRow();if(fila<0){JOptionPane.showMessageDialog(this,"Seleccioná una compra de la tabla.");return;}
        long id=((Number)modelo.getValueAt(tabla.convertRowIndexToModel(fila),0)).longValue();
        CompraFila seleccion=compras.get(id);
        if(seleccion!=null)new DialogoDetalleCompra(SwingUtilities.getWindowAncestor(this),seleccion,dao).setVisible(true);
    }
    private void error(Exception ex){Throwable t=ex;while(t.getCause()!=null)t=t.getCause();JOptionPane.showMessageDialog(this,t.getMessage(),"Error de compras",JOptionPane.ERROR_MESSAGE);}
    private static class DialogoDetalleCompra extends JDialog{
        private final CompraFila compra;private final HistorialComprasDao dao;
        private final DefaultTableModel adjuntos=new DefaultTableModel(new Object[]{"ID","Archivo","Fecha","Bytes"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
        private final JTable tablaAdjuntos=new JTable(adjuntos);
        DialogoDetalleCompra(Window owner,CompraFila compra,HistorialComprasDao dao){
            super(owner,"Detalle de compra #"+compra.id,ModalityType.APPLICATION_MODAL);this.compra=compra;this.dao=dao;
            setIconImages(util.ConfiguracionVisual.iconosVentana());setDefaultCloseOperation(DISPOSE_ON_CLOSE);setSize(1040,660);setMinimumSize(new Dimension(820,520));setLocationRelativeTo(owner);
            JPanel root=new JPanel(new BorderLayout(0,14));root.setBackground(FONDO);root.setBorder(new EmptyBorder(18,20,18,20));setContentPane(root);
            JLabel titulo=new JLabel("Compra #"+compra.id+"  ·  "+compra.proveedor+"  ·  "+compra.deposito);titulo.setFont(new Font("Segoe UI",Font.BOLD,21));titulo.setForeground(AZUL);
            JLabel datos=new JLabel("Comprobante: "+comprobante(compra.comprobante)+"   |   Estado: "+compra.estado+"   |   Base: "+importe(compra.base)+"   |   Total comprobante: "+new DecimalFormat("$ #,##0.00",DecimalFormatSymbols.getInstance(new Locale("es","AR"))).format(compra.total));
            datos.setFont(new Font("Segoe UI",Font.PLAIN,13));datos.setForeground(TEXTO);
            JPanel cab=new JPanel(new BorderLayout(0,7));cab.setOpaque(false);cab.add(encabezado("Compra #"+compra.id,compra.proveedor+" · "+compra.deposito,"comprobantes",null),BorderLayout.NORTH);JPanel tarjeta=card(9);tarjeta.setLayout(new BorderLayout());tarjeta.add(datos,BorderLayout.CENTER);cab.add(tarjeta,BorderLayout.SOUTH);root.add(cab,BorderLayout.NORTH);
            JTabbedPane tabs=new JTabbedPane();tabs.setFont(new Font("Segoe UI",Font.BOLD,13));tabs.setBackground(Color.WHITE);tabs.setForeground(AZUL);tabs.setOpaque(true);
            DefaultTableModel detalles=new DefaultTableModel(new Object[]{"Producto","Código de factura","Código barras al comprar","Presentación","Cantidad","Factor/prom.","Ingreso stock","Costo presentación","Subtotal","Código interno","Origen peso","KG factura","KG aceptados"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
            JTable tablaDetalle=new JTable(detalles);estilizar(tablaDetalle);anchos(tablaDetalle,280,170,160,110,90,80,110,120,130,210,120,100,100);tabs.addTab("Productos comprados",scrollTabla(tablaDetalle));
            DefaultTableModel impuestos=new DefaultTableModel(new Object[]{"Alícuota %","Base imponible","IVA","Crédito computable"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
            JTable tablaIva=new JTable(impuestos);estilizar(tablaIva);anchos(tablaIva,160,210,190,210);tabs.addTab("Impuestos",scrollTabla(tablaIva));
            estilizar(tablaAdjuntos);tablaAdjuntos.setAutoCreateRowSorter(true);
            JPanel panelAdjuntos=new JPanel(new BorderLayout(0,10));panelAdjuntos.setBackground(Color.WHITE);anchos(tablaAdjuntos,75,550,185,120);panelAdjuntos.add(scrollTabla(tablaAdjuntos),BorderLayout.CENTER);
            JPanel botones=new JPanel(new FlowLayout(FlowLayout.RIGHT));botones.setOpaque(false);
            JButton agregar=boton("Adjuntar PDF / imagen","comprobantes",GREEN);agregar.addActionListener(e->adjuntar());botones.add(agregar);
            JButton abrir=boton("Abrir adjunto","comprobantes",BLUE);abrir.addActionListener(e->abrir());botones.add(abrir);
            panelAdjuntos.add(botones,BorderLayout.SOUTH);tabs.addTab("Facturas adjuntas",panelAdjuntos);root.add(tabs,BorderLayout.CENTER);
            JButton cerrar=boton("Cerrar",null,GRAY);cerrar.addActionListener(e->dispose());JPanel pie=new JPanel(new FlowLayout(FlowLayout.RIGHT));pie.setOpaque(false);pie.add(cerrar);root.add(pie,BorderLayout.SOUTH);
            agregar.setEnabled(false);abrir.setEnabled(false);
            JLabel progreso=texto("Consultando detalle de compra…",12,Font.PLAIN,MUTED);pie.add(progreso,0);
            new SwingWorker<DetalleDatos,Void>(){
                protected DetalleDatos doInBackground()throws Exception{
                    List<Object[]> d=new ArrayList<>(),i=new ArrayList<>();
                    for(Object[] r:dao.detalles(compra.id))d.add(new Object[]{r[1],r[9],r[8],r[2],numero(r[3]),numero(r[4]),numero(r[5]),importe(r[6]),importe(r[7]),r[0],r[10],r[11]==null?"—":numero(r[11]),r[12]==null?"—":numero(r[12])});
                    String aviso=null;List<Object[]> a=List.of();boolean adjuntosOk=false;
                    try{for(Object[] r:dao.impuestos(compra.id))i.add(new Object[]{numero(r[0]),importe(r[1]),importe(r[2]),importe(r[3])});}catch(SQLException ex){aviso="No se pudieron consultar impuestos: "+ex.getMessage();}
                    try{a=dao.listarAdjuntos(compra.id);adjuntosOk=true;}catch(SQLException ex){aviso=(aviso==null?"":aviso+" | ")+"No se pudieron consultar adjuntos: "+ex.getMessage();}
                    return new DetalleDatos(d,i,a,adjuntosOk,aviso);
                }
                protected void done(){if(!isDisplayable())return;try{
                    DetalleDatos d=get();lote(detalles,d.detalles);lote(impuestos,d.impuestos);lote(adjuntos,d.adjuntos);
                    progreso.setText(d.detalles.size()+" renglones · "+(d.adjuntosOk?d.adjuntos.size()+" adjuntos":"adjuntos no disponibles"));agregar.setEnabled(d.adjuntosOk);abrir.setEnabled(d.adjuntosOk);if(d.aviso!=null)JOptionPane.showMessageDialog(DialogoDetalleCompra.this,d.aviso,"Consulta incompleta",JOptionPane.WARNING_MESSAGE);
                }catch(Exception ex){progreso.setText("No se pudo consultar el detalle");JOptionPane.showMessageDialog(DialogoDetalleCompra.this,"Error consultando compra: "+ex.getMessage(),"Error",JOptionPane.ERROR_MESSAGE);}}
            }.execute();
        }
        private record DetalleDatos(List<Object[]> detalles,List<Object[]> impuestos,List<Object[]> adjuntos,boolean adjuntosOk,String aviso){}
        private static void lote(DefaultTableModel m,List<Object[]> filas){
          java.util.Vector<java.util.Vector> v=m.getDataVector();v.clear();for(Object[] r:filas)v.add(new java.util.Vector<>(Arrays.asList(r)));m.fireTableDataChanged();
        }
        private void cargarAdjuntos(){try{lote(adjuntos,dao.listarAdjuntos(compra.id));}catch(SQLException ex){JOptionPane.showMessageDialog(this,"No se pudieron leer los adjuntos. Ejecutá primero el SQL de instalación.\n"+ex.getMessage());}}
        private void adjuntar(){
            JFileChooser chooser=new JFileChooser();chooser.setDialogTitle("Seleccionar factura PDF o imagen");
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("PDF, JPG, JPEG, PNG","pdf","jpg","jpeg","png"));
            if(chooser.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
            File f=chooser.getSelectedFile();String n=f.getName().toLowerCase(Locale.ROOT);
            if(!(n.endsWith(".pdf")||n.endsWith(".jpg")||n.endsWith(".jpeg")||n.endsWith(".png"))){JOptionPane.showMessageDialog(this,"Solo PDF, JPG o PNG.");return;}
            if(f.length()>10L*1024*1024){JOptionPane.showMessageDialog(this,"Máximo 10 MB por archivo.");return;}
            try{String mime=n.endsWith(".pdf")?"application/pdf":n.endsWith(".png")?"image/png":"image/jpeg";
                dao.guardarAdjunto(compra.id,f.getName(),mime,Files.readAllBytes(f.toPath()));cargarAdjuntos();
                JOptionPane.showMessageDialog(this,"Factura adjuntada a la compra #"+compra.id);
            }catch(Exception ex){JOptionPane.showMessageDialog(this,"No se pudo adjuntar: "+ex.getMessage());}
        }
        private void abrir(){
            int fila=tablaAdjuntos.getSelectedRow();if(fila<0){JOptionPane.showMessageDialog(this,"Seleccioná un archivo.");return;}
            int i=tablaAdjuntos.convertRowIndexToModel(fila);long id=((Number)adjuntos.getValueAt(i,0)).longValue();String nombre=String.valueOf(adjuntos.getValueAt(i,1));
            String extension=nombre.toLowerCase(Locale.ROOT).endsWith(".pdf")?".pdf":nombre.toLowerCase(Locale.ROOT).endsWith(".png")?".png":".jpg";
            try{File temp=File.createTempFile("serena_factura_"+id+"_",extension);temp.deleteOnExit();Files.write(temp.toPath(),dao.leerAdjunto(id,compra.id));
                if(!Desktop.isDesktopSupported())throw new IllegalStateException("No hay visor de archivos disponible.");
                try{Desktop.getDesktop().open(temp);}
                catch(Exception visor){
                    // El problema puede ser Adobe Acrobat, no el archivo almacenado.
                    JFileChooser destino=new JFileChooser();
                    destino.setDialogTitle("El visor predeterminado fallo. Guardar una copia para abrir con otro programa");
                    destino.setSelectedFile(new File(nombre));
                    if(destino.showSaveDialog(this)==JFileChooser.APPROVE_OPTION){
                        File elegido=destino.getSelectedFile();
                        Files.copy(temp.toPath(),elegido.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        JOptionPane.showMessageDialog(this,"Archivo guardado en:\n"+elegido.getAbsolutePath()+"\nAbrilo con Chrome, Edge u otro visor PDF.");
                    }else{
                        JOptionPane.showMessageDialog(this,"No se pudo abrir con el visor predeterminado: "+visor.getMessage());
                    }
                }
            }catch(Exception ex){JOptionPane.showMessageDialog(this,"No se pudo abrir: "+ex.getMessage());}
        }
    }
}
