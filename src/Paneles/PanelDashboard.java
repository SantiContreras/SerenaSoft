package Paneles;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.*;
import sesion.SesionUsuario;
import util.ConfiguracionVisual;

/** Inicio comercial RC63. Toda consulta se ejecuta fuera del EDT. */
public class PanelDashboard extends JPanel {
    private static final Color NAVY=ConfiguracionVisual.NAVY, NAVY2=ConfiguracionVisual.NAVY2,
        BLUE=ConfiguracionVisual.BLUE, CYAN=ConfiguracionVisual.CYAN, BG=ConfiguracionVisual.BG,
        INK=ConfiguracionVisual.INK, MUTED=ConfiguracionVisual.MUTED, GREEN=ConfiguracionVisual.GREEN,
        BORDER=ConfiguracionVisual.BORDER, RED=new Color(169,47,54), AMBER=new Color(152,90,15);
    private static final Color STRIPE=new Color(242,247,251), LINE=new Color(229,236,243);
    private static final Color RED_BG=new Color(250,229,229), AMBER_BG=new Color(255,242,216);
    private final NumberFormat moneda=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private final NumberFormat cantidad=NumberFormat.getNumberInstance(Locale.forLanguageTag("es-AR"));
    private final JLabel estado=label("Preparando datos…",12,Font.PLAIN,new Color(207,228,243));
    private final JLabel resumen=label("Todos los depósitos · consultando existencias",12,Font.PLAIN,MUTED);
    private final JLabel estadoVentas=label("Consultando operaciones…",11,Font.PLAIN,MUTED);
    private final JLabel estadoRanking=label("Consultando productos…",11,Font.PLAIN,MUTED);
    private final JLabel hoy=new Valor(GREEN), mes=new Valor(BLUE), caja=new Valor(INK), stock=new Valor(AMBER);
    private final JLabel detHoy=label("Consultando…",12,Font.PLAIN,MUTED),detMes=label("Consultando…",12,Font.PLAIN,MUTED),
        detCaja=label("Consultando…",12,Font.PLAIN,MUTED),detStock=label("Consultando…",12,Font.PLAIN,MUTED);
    private final JButton actualizar=boton("Actualizar","volver",BLUE,Color.WHITE);
    private final Modelo mStock=new Modelo(new String[]{"Código","Producto","Stock","Mín.","Estado"},new Class<?>[]{String.class,String.class,BigDecimal.class,BigDecimal.class,String.class});
    private final Modelo mVentas=new Modelo(new String[]{"Venta","Fecha/hora","Cliente","Pago","Total"},new Class<?>[]{String.class,String.class,String.class,String.class,BigDecimal.class});
    private final Modelo mRanking=new Modelo(new String[]{"Producto","Cantidad","Total"},new Class<?>[]{String.class,BigDecimal.class,BigDecimal.class});
    private final JTable tStock=tabla(mStock,29,88,228,66,58,100);
    private final JTable tVentas=tabla(mVentas,26,81,100,115,90,112);
    private final JTable tRanking=tabla(mRanking,26,230,75,108);
    private final Callable<DashboardDatos> proveedor;
    private SwingWorker<DashboardDatos,Void> trabajo;
    private boolean huboDatos, refrescarAlFinal;
    private boolean primeraVista=true;

    public PanelDashboard(){this(DashboardDatos::consultar);}
    /** Inyección de lecturas para las pruebas; producción usa el servicio JDBC. */
    PanelDashboard(Callable<DashboardDatos> proveedor){
        this.proveedor=proveedor;
        cantidad.setMaximumFractionDigits(10);
        setLayout(new BorderLayout());setBackground(BG);
        construir();
        actualizar.addActionListener(e->actualizarDatos());
        tStock.setAutoCreateRowSorter(true);
        tStock.addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&tStock.rowAtPoint(e.getPoint())>=0&&SesionUsuario.tienePermiso("STOCK_VER"))abrir("STOCK");}
        });
        // Una única vía automática al mostrar/volver. No hay timer ni consulta en el constructor.
        addHierarchyListener(e->{
            if((e.getChangeFlags()&HierarchyEvent.SHOWING_CHANGED)!=0&&isShowing()){
                if(trabajo!=null&&!primeraVista)refrescarAlFinal=true;
                else actualizarDatos();
                primeraVista=false;
            }
        });
    }

    private void construir(){
        Contenido contenido=new Contenido();
        contenido.setLayout(new BorderLayout(0,8));contenido.setBackground(BG);
        contenido.setBorder(new EmptyBorder(10,14,10,14));
        JPanel arriba=new JPanel(new BorderLayout(0,8));arriba.setOpaque(false);
        arriba.add(cabecera(),BorderLayout.NORTH);
        JPanel indicadores=new JPanel(new GridLayout(1,4,10,0));indicadores.setOpaque(false);
        indicadores.add(indicador("Ventas de hoy","comprobantes",hoy,detHoy,GREEN));
        indicadores.add(indicador("Ventas del mes","apariencia",mes,detMes,BLUE));
        indicadores.add(indicador("Caja actual","pagos",caja,detCaja,NAVY2));
        indicadores.add(indicador("Sin stock","productos",stock,detStock,AMBER));
        indicadores.setPreferredSize(new Dimension(900,88));
        arriba.add(indicadores,BorderLayout.CENTER);
        JPanel atajos=new JPanel(new GridLayout(1,4,10,0));atajos.setOpaque(false);
        agregarAtajo(atajos,"Nueva venta","comprobantes","VENTAS","VENTA_CREAR",GREEN);
        agregarAtajo(atajos,"Gestionar stock","productos","STOCK","STOCK_VER",BLUE);
        agregarAtajo(atajos,"Clientes","usuarios","CLIENTES","CLIENTE_VER",NAVY2);
        agregarAtajo(atajos,"Administrar caja","pagos","CAJA","CAJA_VER",NAVY2);
        atajos.setPreferredSize(new Dimension(900,38));arriba.add(atajos,BorderLayout.SOUTH);
        contenido.add(arriba,BorderLayout.NORTH);

        JPanel stockCard=seccion("Reposición prioritaria","productos",resumen,
            tStock,botonStock());
        JPanel ventasCard=seccion("Últimas operaciones","comprobantes",estadoVentas,tVentas,null);
        JPanel rankingCard=seccion("Más vendidos del mes","apariencia",estadoRanking,tRanking,null);
        JPanel derecha=new JPanel(new GridLayout(2,1,0,10));derecha.setOpaque(false);
        derecha.add(ventasCard);derecha.add(rankingCard);
        JPanel area=new JPanel(new GridBagLayout());area.setOpaque(false);
        GridBagConstraints c=new GridBagConstraints();
        c.gridy=0;c.weighty=1;c.fill=GridBagConstraints.BOTH;c.gridx=0;c.weightx=.52;c.insets=new Insets(0,0,0,5);
        area.add(stockCard,c);c.gridx=1;c.weightx=.48;c.insets=new Insets(0,5,0,0);area.add(derecha,c);
        contenido.add(area,BorderLayout.CENTER);
        JScrollPane scroll=new JScrollPane(contenido);
        scroll.setBorder(null);scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(20);scroll.getViewport().setBackground(BG);
        add(scroll,BorderLayout.CENTER);
    }

    private JPanel cabecera(){
        JPanel p=new Tarjeta(NAVY,null,16);
        p.setLayout(new BorderLayout(12,0));p.setBorder(new EmptyBorder(7,15,7,12));
        JPanel titulos=new JPanel(new GridLayout(2,1,0,2));titulos.setOpaque(false);
        JLabel titulo=label("Centro de control",22,Font.BOLD,Color.WHITE);
        titulo.setIcon(ConfiguracionVisual.icono("apariencia",22,CYAN));titulo.setIconTextGap(9);
        String n=SesionUsuario.getNombreUsuario();
        int h=LocalTime.now().getHour();String saludo=h<12?"Buenos días":h<20?"Buenas tardes":"Buenas noches";
        titulos.add(titulo);
        titulos.add(label(saludo+(n==null||n.isBlank()?"":", "+n.trim().split("\\s+")[0]),13,Font.PLAIN,new Color(207,228,243)));
        p.add(titulos,BorderLayout.CENTER);
        JPanel lado=new JPanel(new FlowLayout(FlowLayout.RIGHT,12,8));lado.setOpaque(false);
        lado.add(estado);lado.add(actualizar);p.add(lado,BorderLayout.EAST);
        p.setPreferredSize(new Dimension(900,59));return p;
    }
    private JPanel indicador(String titulo,String icon,JLabel valor,JLabel detalle,Color acento){
        JPanel card=new Tarjeta(Color.WHITE,BORDER,14);
        card.setLayout(new BorderLayout(0,2));card.setBorder(new EmptyBorder(7,13,7,13));
        JLabel nombre=label(titulo,13,Font.BOLD,INK);
        nombre.setIcon(ConfiguracionVisual.icono(icon,18,acento));nombre.setIconTextGap(8);
        card.add(nombre,BorderLayout.NORTH);
        card.add(valor,BorderLayout.CENTER);card.add(detalle,BorderLayout.SOUTH);
        return card;
    }
    private void agregarAtajo(JPanel p,String texto,String icon,String destino,String permiso,Color fondo){
        JButton b=boton(texto,icon,fondo,Color.WHITE);
        b.setEnabled(SesionUsuario.tienePermiso(permiso));
        if(!b.isEnabled())b.setToolTipText("No tenés permiso para "+texto.toLowerCase(Locale.ROOT));
        b.addActionListener(e->abrir(destino));p.add(b);
    }
    private JButton botonStock(){
        JButton b=boton("Ver stock","productos",BLUE,Color.WHITE);
        b.setEnabled(SesionUsuario.tienePermiso("STOCK_VER"));b.addActionListener(e->abrir("STOCK"));return b;
    }
    private JPanel seccion(String nombre,String icon,JLabel detalle,JTable table,JButton accion){
        JPanel p=new Tarjeta(Color.WHITE,BORDER,14);
        p.setLayout(new BorderLayout(0,5));p.setBorder(new EmptyBorder(8,10,8,10));
        JPanel encabezado=new JPanel(new BorderLayout(10,0));encabezado.setOpaque(false);
        JPanel textos=new JPanel(new GridLayout(2,1,0,0));textos.setOpaque(false);
        JLabel titulo=label(nombre,15,Font.BOLD,INK);titulo.setIcon(ConfiguracionVisual.icono(icon,18,BLUE));titulo.setIconTextGap(7);
        textos.add(titulo);textos.add(detalle);encabezado.add(textos,BorderLayout.CENTER);
        if(accion!=null){JPanel a=new JPanel(new GridBagLayout());a.setOpaque(false);a.add(accion);encabezado.add(a,BorderLayout.EAST);}
        p.add(encabezado,BorderLayout.NORTH);
        JScrollPane sc=new JScrollPane(table);sc.setColumnHeaderView(table.getTableHeader());sc.setBorder(BorderFactory.createLineBorder(LINE));
        sc.getViewport().setBackground(Color.WHITE);sc.getVerticalScrollBar().setUnitIncrement(table.getRowHeight());
        sc.setMinimumSize(new Dimension(0,0));p.add(sc,BorderLayout.CENTER);
        p.setMinimumSize(new Dimension(0,0));return p;
    }

    public final void actualizarDatos(){
        if(!SwingUtilities.isEventDispatchThread()){SwingUtilities.invokeLater(this::actualizarDatos);return;}
        if(trabajo!=null)return;
        estado.setText(huboDatos?"Actualizando…":"Cargando datos…");estado.setForeground(new Color(207,228,243));
        actualizar.setEnabled(false);
        trabajo=new SwingWorker<>(){
            @Override protected DashboardDatos doInBackground()throws Exception{return proveedor.call();}
            @Override protected void done(){
                try{
                    aplicar(get());huboDatos=true;
                    estado.setText("Actualizado "+LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
                    estado.setForeground(CYAN);
                }catch(Exception e){
                    estado.setText(huboDatos?"No actualizado · datos anteriores":"No se pudieron cargar los datos");
                    estado.setForeground(new Color(255,198,148));
                    if(!huboDatos){
                        for(JLabel l:new JLabel[]{detHoy,detMes,detCaja,detStock})l.setText("No disponible");
                        resumen.setText("No se pudo consultar el stock");
                        estadoVentas.setText("No disponible");estadoRanking.setText("No disponible");
                    }
                    System.err.println("Dashboard: "+e.getMessage());
                }finally{
                    trabajo=null;actualizar.setEnabled(true);
                    if(refrescarAlFinal){refrescarAlFinal=false;if(isShowing())actualizarDatos();}
                }
            }
        };trabajo.execute();
    }
    private void aplicar(DashboardDatos d){
        hoy.setText(moneda.format(d.hoy));detHoy.setText(d.cantidadHoy+" ventas hoy");
        mes.setText(moneda.format(d.mes));detMes.setText(d.cantidadMes+" ventas este mes");
        stock.setText(String.valueOf(d.sinStock));detStock.setText(d.bajo+" con stock bajo");
        boolean abierta=d.caja!=null&&d.caja.idSesion>0;
        caja.setText(d.errorCaja?"—":moneda.format(abierta?d.caja.efectivoEsperado:BigDecimal.ZERO));
        detCaja.setText(d.errorCaja?"Caja no disponible":abierta?"Caja abierta #"+d.caja.idSesion:"Sin caja abierta");
        detCaja.setForeground(d.errorCaja?RED:abierta?GREEN:MUTED);
        celdas(mStock,d.reposicion);celdas(mVentas,d.ventas);celdas(mRanking,d.productos);
        resumen.setText("Todos los depósitos · "+d.requierenReposicion+" por reponer"+(d.requierenReposicion>d.reposicion.size()?" (hasta "+d.reposicion.size()+" visibles)":""));
        estadoVentas.setText(d.ventas.isEmpty()?"Sin operaciones registradas":"Últimas "+d.ventas.size()+" operaciones");
        estadoRanking.setText(d.productos.isEmpty()?"Sin ventas registradas este mes":"Ranking por cantidad vendida");
    }
    private static void celdas(Modelo m,List<Object[]> filas){
        m.reemplazar(filas);
    }
    private void abrir(String destino){
        Window win=SwingUtilities.getWindowAncestor(this);
        if(!(win instanceof Principal.PanelPrincipal p))return;
        // Reusa el mismo control de permisos que el menú; bloquear incluso doble clic.
        String permiso=switch(destino){case "VENTAS"->"VENTA_CREAR";case "STOCK"->"STOCK_VER";case "CLIENTES"->"CLIENTE_VER";case "CAJA"->"CAJA_VER";default->null;};
        if(permiso==null||!SesionUsuario.tienePermiso(permiso)){
            JOptionPane.showMessageDialog(this,"No tenés autorización para esta operación.","Acceso restringido",JOptionPane.WARNING_MESSAGE);return;
        }
        switch(destino){case "VENTAS"->p.mostrarVentas();case "STOCK"->p.mostrarPanel(new PanelStock());
            case "CLIENTES"->p.mostrarPanel(new PanelClientes());case "CAJA"->p.mostrarPanel(new PanelCaja());default->{}}
    }

    private JTable tabla(Modelo modelo,int altura,int... anchos){
        JTable t=new JTable(modelo){
            @Override public String getToolTipText(MouseEvent e){
                int r=rowAtPoint(e.getPoint()),c=columnAtPoint(e.getPoint());
                if(r<0||c<0)return null;
                Object v=getValueAt(r,c);return v==null?null:mostrar(v,this,c);
            }
        };
        t.setFont(font(Font.PLAIN,12));t.setRowHeight(altura);t.setBackground(Color.WHITE);t.setForeground(INK);
        t.setShowGrid(false);t.setIntercellSpacing(new Dimension(0,0));t.setFillsViewportHeight(true);
        t.setSelectionBackground(new Color(212,232,245));t.setSelectionForeground(INK);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false);t.getTableHeader().setPreferredSize(new Dimension(0,29));
        for(int i=0;i<anchos.length;i++){
            TableColumn col=t.getColumnModel().getColumn(i);col.setPreferredWidth(anchos[i]);
            int[] min = modelo==mVentas?new int[]{76,89,82,72,98}:modelo==mStock?new int[]{76,100,57,49,92}:new int[]{120,62,95};
            col.setMinWidth(min[i]);
            col.setHeaderRenderer(new DefaultTableCellRenderer(){
                @Override public Component getTableCellRendererComponent(JTable a,Object o,boolean s,boolean f,int r,int c){
                    super.getTableCellRendererComponent(a,o,s,f,r,c);setOpaque(true);setBackground(NAVY2);setForeground(Color.WHITE);
                    setFont(font(Font.BOLD,11));setBorder(new EmptyBorder(0,8,0,5));
                    setHorizontalAlignment(a.getColumnClass(c)==BigDecimal.class?RIGHT:LEFT);
                    if(a.getRowSorter()!=null){
                        String titulo=String.valueOf(o);for(var key:a.getRowSorter().getSortKeys())if(key.getColumn()==a.convertColumnIndexToModel(c)){titulo+=key.getSortOrder()==SortOrder.ASCENDING?" ▲":" ▼";break;}setText(titulo);
                    }
                    return this;
                }
            });
        }
        DefaultTableCellRenderer renderer=new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable a,Object o,boolean s,boolean f,int r,int c){
                super.getTableCellRendererComponent(a,o,s,f,r,c);
                int mc=a.convertColumnIndexToModel(c);boolean esEstado=a.getModel()==mStock&&mc==4;
                setText(mostrar(o,a,c));setBorder(new EmptyBorder(0,8,0,8));
                setFont(font(esEstado?Font.BOLD:Font.PLAIN,12));
                setHorizontalAlignment(esEstado?CENTER:o instanceof BigDecimal?RIGHT:LEFT);
                if(!s){
                    if(esEstado){boolean sin="SIN STOCK".equals(o);setBackground(sin?RED_BG:AMBER_BG);setForeground(sin?RED:AMBER);}
                    else{setBackground(r%2==0?Color.WHITE:STRIPE);setForeground(INK);}
                }
                return this;
            }
        };
        t.setDefaultRenderer(Object.class,renderer);t.setDefaultRenderer(String.class,renderer);t.setDefaultRenderer(BigDecimal.class,renderer);
        return t;
    }
    private String mostrar(Object v,JTable t,int c){
        if(v==null)return "";
        if(v instanceof BigDecimal b){
            int col=t.convertColumnIndexToModel(c);
            return (t.getModel()==mVentas&&col==4||t.getModel()==mRanking&&col==2)?moneda.format(b):cantidad.format(b);
        }
        return String.valueOf(v);
    }
    private static class Modelo extends AbstractTableModel{
        final String[] columnas;final Class<?>[] clases;List<Object[]> filas=List.of();
        Modelo(String[] c,Class<?>[] tipos){columnas=c;clases=tipos;}
        void reemplazar(List<Object[]> datos){filas=List.copyOf(datos);fireTableDataChanged();}
        @Override public int getRowCount(){return filas.size();}
        @Override public int getColumnCount(){return columnas.length;}
        @Override public String getColumnName(int c){return columnas[c];}
        @Override public Class<?> getColumnClass(int c){return clases[c];}
        @Override public Object getValueAt(int r,int c){return filas.get(r)[c];}
    }
    private static Font font(int style,int size){return ConfiguracionVisual.font(style,size);}
    private static JLabel label(String s,int size,int style,Color c){JLabel l=new JLabel(s);l.setFont(font(style,size));l.setForeground(c);return l;}
    private static class Valor extends JLabel{
        Valor(Color c){super("—");setForeground(c);setFont(font(Font.BOLD,24));}
        @Override public Dimension getMinimumSize(){return new Dimension(0,29);}
        @Override public Dimension getPreferredSize(){return new Dimension(0,32);}
        @Override protected void paintComponent(Graphics g){
            Font f=font(Font.BOLD,24);while(f.getSize()>13&&g.getFontMetrics(f).stringWidth(getText())>getWidth())f=f.deriveFont((float)(f.getSize()-1));
            Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            p.setFont(f);p.setColor(getForeground());FontMetrics fm=p.getFontMetrics();p.drawString(getText(),0,(getHeight()-fm.getHeight())/2+fm.getAscent());p.dispose();
        }
    }
    private static JButton boton(String texto,String icon,Color bg,Color fg){
        JButton b=new JButton(texto,ConfiguracionVisual.icono(icon,17,fg)){
            @Override protected void paintComponent(Graphics g){
                Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                p.setColor(!isEnabled()?new Color(138,155,171):getModel().isPressed()?bg.darker():getModel().isRollover()?bg.brighter():bg);
                p.fillRoundRect(0,0,getWidth(),getHeight(),11,11);
                if(hasFocus()){p.setColor(CYAN);p.setStroke(new BasicStroke(2));p.drawRoundRect(2,2,getWidth()-5,getHeight()-5,8,8);}p.dispose();
                super.paintComponent(g);
            }
        };
        b.setUI(new BasicButtonUI());b.setOpaque(false);b.setContentAreaFilled(false);b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(7,11,7,11));b.setForeground(fg);b.setFont(font(Font.BOLD,12));b.setIconTextGap(7);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setRolloverEnabled(true);return b;
    }
    private static class Tarjeta extends JPanel{
        final Color fondo,borde;final int radio;
        Tarjeta(Color f,Color b,int r){fondo=f;borde=b;radio=r;setOpaque(false);}
        @Override protected void paintComponent(Graphics g){
            super.paintComponent(g);Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            p.setColor(fondo);p.fillRoundRect(0,0,getWidth(),getHeight(),radio,radio);
            if(borde!=null){p.setColor(borde);p.drawRoundRect(0,0,getWidth()-1,getHeight()-1,radio,radio);}p.dispose();
        }
    }
    private static class Contenido extends JPanel implements Scrollable{
        @Override public Dimension getPreferredSize(){return new Dimension(1060,555);}
        @Override public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        @Override public boolean getScrollableTracksViewportWidth(){return true;}
        @Override public boolean getScrollableTracksViewportHeight(){return getParent()!=null&&getParent().getHeight()>=getPreferredSize().height;}
        @Override public int getScrollableUnitIncrement(Rectangle r,int o,int d){return 20;}
        @Override public int getScrollableBlockIncrement(Rectangle r,int o,int d){return Math.max(20,r.height-30);}
    }
}
