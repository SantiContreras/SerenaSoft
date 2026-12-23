package Paneles;

import model.Cliente;
import services.ClienteService;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import static util.CatalogoVisual.*;
import static util.CajaVisual.*;

/** RC68. Catálogo de clientes: lectura asíncrona, filtros locales y paginación. */
public class PanelClientes extends JPanel {
    private final ClienteService service=new ClienteService();
    @FunctionalInterface interface Consulta { List<Cliente> cargar() throws Exception; }
    private final Consulta consulta;
    final JTextField buscar=new JTextField();
    final JComboBox<String> estado=new JComboBox<>(new String[]{"Todos","Activos","Inactivos"});
    final JComboBox<String> tipo=new JComboBox<>(new String[]{"Todos","MINORISTA","MAYORISTA"});
    final JComboBox<String> iva=new JComboBox<>(new String[]{"Todas","CONSUMIDOR FINAL","RESPONSABLE INSCRIPTO","MONOTRIBUTISTA","EXENTO","NO RESPONSABLE"});
    private final JLabel total=texto("—",24,Font.BOLD,BLUE),activos=texto("—",24,Font.BOLD,GREEN),inactivos=texto("—",24,Font.BOLD,RED),corriente=texto("—",24,Font.BOLD,BLUE);
    final JLabel resultados=texto("Consultando clientes…",12,Font.BOLD,INK);
    private final JLabel carga=texto("Consultando…",12,Font.PLAIN,CYAN),seleccion=texto("Seleccioná un cliente para ver su ficha o modificarlo.",12,Font.PLAIN,MUTED);
    final DefaultTableModel model=new DefaultTableModel(new String[]{"ID","Documento","Razón social / Nombre","Tipo","Condición IVA","Teléfono","Localidad","Estado"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    final JTable tabla=new JTable(model){@Override public String getToolTipText(MouseEvent e){int row=rowAtPoint(e.getPoint()),col=columnAtPoint(e.getPoint());return row<0||col<0?null:String.valueOf(getValueAt(row,col));}};
    private record Entrada(Cliente cliente,String busqueda){}
    private List<Entrada> todos=List.of();
    private List<Cliente> visibles=new ArrayList<>();
    private int pagina=0,porPagina=20;
    private final JLabel paginaLabel=texto("1 / 1",12,Font.BOLD,INK);
    final JComboBox<Integer> selectorPaginas=new JComboBox<>(new Integer[]{10,20,50,100});
    private final JButton nuevo=boton("Nuevo cliente","usuarios",GREEN),modificar=boton("Modificar","guardar",BLUE),detalle=boton("Ver detalle","comprobantes",BLUE),desactivar=boton("Desactivar","seguridad",RED),activar=boton("Activar","seguridad",GREEN),actualizar=boton("Actualizar","volver",GRAY),imprimir=boton("Imprimir","impresion",GRAY);
    private final JPanel cambio=new JPanel(new CardLayout());
    final JButton primera=boton("«",null,GRAY),previa=boton("‹",null,GRAY),siguiente=boton("›",null,GRAY),ultima=boton("»",null,GRAY);
    private boolean cargando,valido,imprimiendo,limpiando;
    private final javax.swing.Timer debounce=new javax.swing.Timer(150,e->filtrar());

    public PanelClientes(){this(null);}
    PanelClientes(Consulta consulta){
        this.consulta=consulta==null?()->service.listar("",true):consulta;
        setLayout(new BorderLayout(0,8));setBackground(BG);setBorder(new javax.swing.border.EmptyBorder(10,14,10,14));
        JPanel top=new JPanel(new BorderLayout(0,8));top.setOpaque(false);
        JPanel header=encabezado("Gestión de clientes","Catálogo comercial · Datos fiscales y cuenta corriente","usuarios",carga);header.setPreferredSize(new Dimension(0,54));header.setBorder(new javax.swing.border.EmptyBorder(4,15,4,15));top.add(header,BorderLayout.NORTH);
        JPanel medio=new JPanel(new BorderLayout(0,8));medio.setOpaque(false);
        JPanel kpis=new JPanel(new GridLayout(1,4,8,0));kpis.setOpaque(false);kpis.setPreferredSize(new Dimension(0,59));
        kpis.add(metric("Clientes cargados",total,"usuarios",BLUE,PALE_BLUE,24));
        kpis.add(metric("Activos",activos,"seguridad",GREEN,PALE_GREEN,24));
        kpis.add(metric("Inactivos",inactivos,"usuarios",RED,PALE_RED,24));
        kpis.add(metric("Con cuenta corriente",corriente,"pagos",BLUE,Color.WHITE,24));
        medio.add(kpis,BorderLayout.NORTH);medio.add(filtros(),BorderLayout.CENTER);top.add(medio,BorderLayout.CENTER);
        add(top,BorderLayout.NORTH);add(tablaPanel(),BorderLayout.CENTER);
        cambio.setOpaque(false);cambio.add(desactivar,"off");cambio.add(activar,"on");
        JPanel actions=card(Color.WHITE,8);actions.setLayout(new BorderLayout(8,0));
        JPanel b=row();for(JComponent c:new JComponent[]{nuevo,modificar,detalle,cambio,actualizar,imprimir})b.add(c);
        actions.add(seleccion,BorderLayout.CENTER);actions.add(b,BorderLayout.EAST);add(actions,BorderLayout.SOUTH);
        nuevo.addActionListener(e->abrirDialogo(null,false));modificar.addActionListener(e->abrir(false));detalle.addActionListener(e->abrir(true));
        desactivar.addActionListener(e->cambiarEstado());activar.addActionListener(e->cambiarEstado());actualizar.addActionListener(e->cargar());imprimir.addActionListener(e->imprimirJasper());
        tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())actualizarAcciones();});
        tabla.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&tabla.rowAtPoint(e.getPoint())>=0)abrir(false);}});
        debounce.setRepeats(false);
        buscar.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){programar();}public void removeUpdate(DocumentEvent e){programar();}public void changedUpdate(DocumentEvent e){programar();}});
        buscar.addActionListener(e->filtrar());estado.addActionListener(e->{if(!limpiando)filtrar();});tipo.addActionListener(e->{if(!limpiando)filtrar();});iva.addActionListener(e->{if(!limpiando)filtrar();});
        actualizarAcciones();cargar();
    }
    private void programar(){if(!limpiando){debounce.restart();actualizarAcciones();}}
    private JPanel filtros(){
        JPanel p=card(Color.WHITE,5);p.setLayout(new BorderLayout(9,0));
        campo(buscar,"Nombre, razón social, documento, teléfono o correo");
        p.add(campoConTitulo("Buscar cliente · nombre, documento o teléfono",buscar),BorderLayout.CENTER);
        JPanel filtros=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));filtros.setOpaque(false);
        combo(estado,115);combo(tipo,135);combo(iva,183);
        filtros.add(campoConTitulo("Estado",estado));filtros.add(campoConTitulo("Tipo",tipo));filtros.add(campoConTitulo("Condición IVA",iva));
        JButton limpiar=boton("Limpiar",null,GRAY);JPanel wrapper=new JPanel(new BorderLayout());wrapper.setOpaque(false);wrapper.add(Box.createVerticalStrut(19),BorderLayout.NORTH);wrapper.add(limpiar,BorderLayout.SOUTH);filtros.add(wrapper);
        limpiar.addActionListener(e->{limpiando=true;try{buscar.setText("");estado.setSelectedIndex(0);tipo.setSelectedIndex(0);iva.setSelectedIndex(0);}finally{limpiando=false;}filtrar();});
        p.add(filtros,BorderLayout.EAST);return p;
    }
    private JPanel tablaPanel(){
        JPanel p=card(Color.WHITE,9);p.setLayout(new BorderLayout(0,7));
        JPanel title=new JPanel(new BorderLayout());title.setOpaque(false);title.add(texto("Directorio de clientes",15,Font.BOLD,INK),BorderLayout.WEST);title.add(resultados,BorderLayout.EAST);p.add(title,BorderLayout.NORTH);
        tabla(tabla,30);tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        Icon persona=util.ConfiguracionVisual.icono("usuarios",16,BLUE),empresa=util.ConfiguracionVisual.icono("empresa",16,BLUE);
        tabla.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int r,int col){
            super.getTableCellRendererComponent(t,v,sel,focus,r,col);colorFila(this,t,sel,r);if(sel){setBackground(new Color(210,232,247));setForeground(INK);}setIcon(null);setHorizontalAlignment(col==0?CENTER:LEFT);
            if(col==2){setIcon("MAYORISTA".equals(t.getValueAt(r,3))?empresa:persona);setIconTextGap(6);setFont(fuente(Font.BOLD,13));}
            if(col==3){boolean mayor="MAYORISTA".equals(v);setFont(fuente(Font.BOLD,12));if(!sel){setForeground(mayor?new Color(94,68,143):BLUE);setBackground(mayor?new Color(241,235,249):PALE_BLUE);}}
            if(col==7){boolean a="Activo".equals(v);setText("●  "+v);setFont(fuente(Font.BOLD,12));if(!sel){setBackground(a?PALE_GREEN:PALE_RED);setForeground(a?GREEN:RED);}}
            return this;
        }});
        int[] w={52,153,280,110,177,135,135,105};for(int i=0;i<w.length;i++){tabla.getColumnModel().getColumn(i).setPreferredWidth(w[i]);tabla.getColumnModel().getColumn(i).setMinWidth(i==0?42:i==2?145:70);}
        p.add(scroll(tabla),BorderLayout.CENTER);
        JPanel foot=new JPanel(new BorderLayout());foot.setOpaque(false);foot.add(texto("Doble clic para modificar la ficha",12,Font.PLAIN,MUTED),BorderLayout.WEST);
        JPanel nav=row();for(JButton b:new JButton[]{primera,previa,siguiente,ultima})b.setPreferredSize(new Dimension(34,32));nav.add(primera);nav.add(previa);nav.add(paginaLabel);nav.add(siguiente);nav.add(ultima);
        selectorPaginas.setSelectedItem(20);combo(selectorPaginas,75);selectorPaginas.setPreferredSize(new Dimension(75,32));nav.add(texto("Por página",12,Font.PLAIN,MUTED));nav.add(selectorPaginas);
        primera.setToolTipText("Primera página");previa.setToolTipText("Página anterior");siguiente.setToolTipText("Página siguiente");ultima.setToolTipText("Última página");
        primera.addActionListener(e->{pagina=0;llenarPagina();});previa.addActionListener(e->{pagina--;llenarPagina();});siguiente.addActionListener(e->{pagina++;llenarPagina();});ultima.addActionListener(e->{pagina=totalPaginas()-1;llenarPagina();});selectorPaginas.addActionListener(e->{porPagina=(Integer)selectorPaginas.getSelectedItem();pagina=0;llenarPagina();});
        foot.add(nav,BorderLayout.EAST);p.add(foot,BorderLayout.SOUTH);return p;
    }
    private int totalPaginas(){return Math.max(1,(visibles.size()+porPagina-1)/porPagina);}
    private void llenarPagina(){
        pagina=Math.max(0,Math.min(pagina,totalPaginas()-1));tabla.clearSelection();model.setRowCount(0);
        int inicio=pagina*porPagina,fin=Math.min(visibles.size(),inicio+porPagina);
        for(int j=inicio;j<fin;j++){Cliente c=visibles.get(j);model.addRow(new Object[]{c.getIdCliente(),(safe(c.getTipoDocumento())+" "+safe(c.getNroDocumento())).trim(),c.getNombreMostrar(),safe(c.getTipoCliente()),safe(c.getCondicionIva()),safe(c.getTelefono()),safe(c.getLocalidad()),c.isActivo()?"Activo":"Inactivo"});}
        paginaLabel.setText(" "+(pagina+1)+" / "+totalPaginas()+" ");primera.setEnabled(pagina>0);previa.setEnabled(pagina>0);siguiente.setEnabled(pagina<totalPaginas()-1);ultima.setEnabled(pagina<totalPaginas()-1);
        resultados.setText(!valido?(cargando?"Consultando clientes…":"No se pudieron consultar los clientes"):visibles.isEmpty()?"Sin resultados · revisá los filtros":String.format(Locale.forLanguageTag("es-AR"),"%,d–%,d de %,d clientes",inicio+1,fin,visibles.size()));
        actualizarAcciones();
    }
    void cargar(){
        if(cargando)return;cargando=true;valido=false;visibles=new ArrayList<>();llenarPagina();carga.setText("Consultando…");carga.setForeground(CYAN);
        new SwingWorker<List<Entrada>,Void>(){
            protected List<Entrada> doInBackground()throws Exception{
                List<Entrada> data=new ArrayList<>();for(Cliente c:consulta.cargar())data.add(new Entrada(c,(safe(c.getNombre())+" "+safe(c.getApellido())+" "+safe(c.getRazonSocial())+" "+safe(c.getNroDocumento())+" "+safe(c.getTelefono())+" "+safe(c.getEmail())).toLowerCase(Locale.ROOT)));return data;
            }
            protected void done(){try{todos=get();valido=true;carga.setToolTipText(null);carga.setText(todos.size()>=2000?"Límite de consulta: 2.000 clientes":"Catálogo actualizado");
                int a=0,cc=0;for(Entrada e:todos){if(e.cliente.isActivo())a++;if(e.cliente.isPermiteCuentaCorriente())cc++;}total.setText(String.valueOf(todos.size()));activos.setText(String.valueOf(a));inactivos.setText(String.valueOf(todos.size()-a));corriente.setText(String.valueOf(cc));
            }catch(Exception ex){todos=List.of();valido=false;carga.setText("Error de consulta · actualizá");carga.setForeground(new Color(255,200,170));carga.setToolTipText(mensaje(ex));for(JLabel l:new JLabel[]{total,activos,inactivos,corriente})l.setText("—");}
            finally{cargando=false;filtrar();}}
        }.execute();
    }
    void filtrar(){
        debounce.stop();String q=buscar.getText().trim().toLowerCase(Locale.ROOT);visibles=new ArrayList<>();
        if(valido)for(Entrada e:todos){Cliente c=e.cliente;if(estado.getSelectedIndex()==1&&!c.isActivo()||estado.getSelectedIndex()==2&&c.isActivo())continue;if(tipo.getSelectedIndex()>0&&!Objects.equals(tipo.getSelectedItem(),c.getTipoCliente()))continue;if(iva.getSelectedIndex()>0&&!Objects.equals(iva.getSelectedItem(),c.getCondicionIva()))continue;if(e.busqueda.contains(q))visibles.add(c);}
        pagina=0;llenarPagina();
    }
    static String safe(String s){return s==null?"":s;}
    private Cliente selected(){int row=tabla.getSelectedRow();int i=row<0?-1:pagina*porPagina+tabla.convertRowIndexToModel(row);return i>=0&&i<visibles.size()?visibles.get(i):null;}
    private void actualizarAcciones(){
        boolean listo=valido&&!cargando&&!debounce.isRunning();Cliente c=listo?selected():null;
        nuevo.setEnabled(listo);modificar.setEnabled(c!=null);detalle.setEnabled(c!=null);activar.setEnabled(c!=null);desactivar.setEnabled(c!=null);actualizar.setEnabled(!cargando);imprimir.setEnabled(listo&&!imprimiendo&&!visibles.isEmpty());
        ((CardLayout)cambio.getLayout()).show(cambio,c!=null&&!c.isActivo()?"on":"off");
        seleccion.setText(c!=null?"Seleccionado · "+c.getNombreMostrar():cargando?"Consultando el catálogo…":!valido?"Actualizá para recuperar el catálogo.":"Seleccioná un cliente para operar.");
        seleccion.setToolTipText(seleccion.getText());
    }
    private void abrir(boolean lectura){if(!valido||cargando||debounce.isRunning())return;Cliente c=selected();if(c!=null)abrirDialogo(c,lectura);}
    private void abrirDialogo(Cliente c,boolean lectura){
        if(!valido||cargando||debounce.isRunning())return;
        Window w=SwingUtilities.getWindowAncestor(this);JDialog d=new JDialog(w,lectura?"Serena Soft · Detalle":c==null?"Serena Soft · Nuevo cliente":"Serena Soft · Modificar cliente",Dialog.ModalityType.APPLICATION_MODAL);
        boolean[] guardado={false};
        ClienteFicha ficha=new ClienteFicha(c,lectura,d::dispose,datos->{if(c==null)service.crear(datos);else service.modificar(datos);guardado[0]=true;d.dispose();});
        d.setContentPane(ficha);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);d.setIconImages(util.ConfiguracionVisual.iconosVentana());d.setSize(1000,650);d.setMinimumSize(new Dimension(750,500));d.setLocationRelativeTo(w);d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE,0),JComponent.WHEN_IN_FOCUSED_WINDOW);if(!lectura)d.getRootPane().setDefaultButton(ficha.guardar);
        d.setVisible(true);if(guardado[0]){cargar();exito(this,c==null?"Cliente registrado":"Cliente actualizado","Datos guardados correctamente",null);}
    }
    private void cambiarEstado(){if(!valido||cargando||debounce.isRunning())return;Cliente c=selected();if(c==null)return;boolean next=!c.isActivo();if(!confirmar(this,next?"Activar cliente":"Desactivar cliente","Confirmá el cambio de estado",next?"Activar":"Desactivar",new String[]{c.getNombreMostrar(),"No se elimina la ficha ni sus datos."},next?GREEN:RED,next?"Activar":"Desactivar"))return;try{service.cambiarActivo(c.getIdCliente(),next);cargar();exito(this,next?"Cliente activado":"Cliente desactivado",c.getNombreMostrar(),null);}catch(Exception e){error(e);}}
    private static String mensaje(Exception e){Throwable t=e;while(t instanceof java.util.concurrent.ExecutionException&&t.getCause()!=null)t=t.getCause();return t.getMessage()==null?t.toString():t.getMessage();}
    private void error(Exception e){JOptionPane.showMessageDialog(this,mensaje(e),"Serena Soft · Clientes",JOptionPane.ERROR_MESSAGE);}
    private static volatile net.sf.jasperreports.engine.JasperReport reporteClientesCache;
    private static synchronized net.sf.jasperreports.engine.JasperReport obtenerReporteClientes() throws Exception{
        if(reporteClientesCache!=null)return reporteClientesCache;
        for(String ruta:new String[]{"/Reportes/ReporteClientes.jrxml","/reportes/ReporteClientes.jrxml"}){
            try(java.io.InputStream in=PanelClientes.class.getResourceAsStream(ruta)){if(in!=null)return reporteClientesCache=net.sf.jasperreports.engine.JasperCompileManager.compileReport(in);}
            java.io.File archivo=new java.io.File("src"+ruta);if(archivo.isFile())return reporteClientesCache=net.sf.jasperreports.engine.JasperCompileManager.compileReport(archivo.getPath());
        }
        throw new java.io.FileNotFoundException("No se encontró ReporteClientes.jrxml");
    }
    private void imprimirJasper(){
        if(imprimiendo||!valido||cargando||debounce.isRunning()||visibles.isEmpty())return;
        List<Cliente> snapshot=List.copyOf(visibles);String filtros="Estado: "+estado.getSelectedItem()+"   |   Tipo: "+tipo.getSelectedItem()+"   |   IVA: "+iva.getSelectedItem();
        imprimiendo=true;imprimir.setText("Generando…");actualizarAcciones();
        new SwingWorker<net.sf.jasperreports.engine.JasperPrint,Void>(){
            protected net.sf.jasperreports.engine.JasperPrint doInBackground()throws Exception{
                java.util.List<java.util.Map<String,?>> filas=new ArrayList<>();
                for(Cliente c:snapshot){Map<String,Object> f=new HashMap<>();f.put("id",String.valueOf(c.getIdCliente()));f.put("documento",(safe(c.getTipoDocumento())+" "+safe(c.getNroDocumento())).trim());f.put("cliente",safe(c.getNombreMostrar()));f.put("tipo",safe(c.getTipoCliente()));f.put("iva",safe(c.getCondicionIva()));f.put("telefono",safe(c.getTelefono()));f.put("localidad",safe(c.getLocalidad()));f.put("estado",c.isActivo()?"Activo":"Inactivo");filas.add(f);}
                Map<String,Object> parametros=new HashMap<>();parametros.put("TITULO","SERENA SOFT");parametros.put("SUBTITULO","Sistema de Gestión de Ventas");parametros.put("USUARIO",System.getProperty("serenasoft.usuario","No especificado"));parametros.put("FECHA",new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm").format(new java.util.Date()));parametros.put("TOTAL",String.valueOf(snapshot.size()));parametros.put("FILTROS",filtros);
                return net.sf.jasperreports.engine.JasperFillManager.fillReport(obtenerReporteClientes(),parametros,new net.sf.jasperreports.engine.data.JRMapCollectionDataSource(filas));
            }
            protected void done(){try{net.sf.jasperreports.view.JasperViewer.viewReport(get(),false);}catch(Exception e){error(e);}finally{imprimiendo=false;imprimir.setText("Imprimir");actualizarAcciones();}}
        }.execute();
    }
}
