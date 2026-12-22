package Paneles;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import util.ConfiguracionVisual;

/** Navegación local de configuración; cada solapa conserva su implementación. */
public class PanelConfiguracion extends JPanel {
    private record Seccion(String nombre,String titulo,String icono,Supplier<JPanel> crear){}
    private final CardLayout cards=new CardLayout();
    private final JPanel contenido=new JPanel(cards);
    private final Map<String,Seccion> secciones=new LinkedHashMap<>();
    private final Map<String,JButton> botones=new LinkedHashMap<>();
    private final Map<String,JComponent> vistas=new LinkedHashMap<>();
    private String seleccion;

    public PanelConfiguracion(){
        secciones.put("EMPRESA",new Seccion("Empresa","EMPRESA","empresa",PanelConfiguracionEmpresa::new));
        secciones.put("USUARIOS",new Seccion("Usuarios","USUARIOS","usuarios",PanelConfigUsuarios::new));
        secciones.put("SEGURIDAD",new Seccion("Seguridad","SEGURIDAD DEL SISTEMA","seguridad",PanelConfigSeguridad::new));
        secciones.put("COMPROBANTES",new Seccion("Comprobantes","COMPROBANTES · TICKETS INTERNOS","comprobantes",PanelConfigComprobantes::new));
        secciones.put("MEDIOS_PAGO",new Seccion("Medios de pago","MEDIOS DE PAGO","pagos",PanelConfigMediosPago::new));
        secciones.put("PRODUCTOS",new Seccion("Productos","PRODUCTOS · CONFIGURACIÓN SEGURA","productos",PanelConfigProductos::new));
        secciones.put("IMPRESION",new Seccion("Impresión","IMPRESIÓN","impresion",PanelConfigImpresion::new));
        secciones.put("BACKUP",new Seccion("Copias de seguridad","COPIAS DE SEGURIDAD","backup",PanelConfigBackup::new));
        secciones.put("APARIENCIA",new Seccion("Apariencia","APARIENCIA","apariencia",PanelConfigApariencia::new));
        secciones.put("SISTEMA",new Seccion("Sistema","SISTEMA","sistema",PanelConfigSistema::new));
        construir();
        mostrarPanel("EMPRESA");
    }
    private void construir(){
        setLayout(new BorderLayout());setBackground(ConfiguracionVisual.BG);
        JPanel header=new JPanel(new BorderLayout(13,0));
        header.setBackground(new Color(212,226,239));header.setBorder(new EmptyBorder(9,20,9,20));
        JLabel icon=new JLabel(ConfiguracionVisual.icono("sistema",30,ConfiguracionVisual.BLUE));header.add(icon,BorderLayout.WEST);
        JPanel titulos=new JPanel();titulos.setOpaque(false);titulos.setLayout(new BoxLayout(titulos,BoxLayout.Y_AXIS));
        JLabel titulo=new JLabel("Configuración");titulo.setFont(ConfiguracionVisual.font(Font.BOLD,25));titulo.setForeground(ConfiguracionVisual.NAVY);
        JLabel sub=new JLabel("Administración y parámetros del sistema");sub.setFont(ConfiguracionVisual.font(Font.PLAIN,13));sub.setForeground(ConfiguracionVisual.MUTED);
        titulos.add(titulo);titulos.add(sub);header.add(titulos,BorderLayout.CENTER);add(header,BorderLayout.NORTH);

        JPanel menu=new JPanel();menu.setLayout(new BoxLayout(menu,BoxLayout.Y_AXIS));menu.setBackground(ConfiguracionVisual.NAVY);
        menu.setBorder(new EmptyBorder(12,10,12,10));
        grupo(menu,"COMERCIO",new String[]{"EMPRESA","USUARIOS","SEGURIDAD","COMPROBANTES","MEDIOS_PAGO","PRODUCTOS"});
        menu.add(Box.createVerticalStrut(7));
        grupo(menu,"EQUIPO Y SISTEMA",new String[]{"IMPRESION","BACKUP","APARIENCIA","SISTEMA"});
        menu.add(Box.createVerticalGlue());
        JScrollPane scroll=new JScrollPane(menu,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);scroll.getViewport().setBackground(ConfiguracionVisual.NAVY);scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.setPreferredSize(new Dimension(226,0));add(scroll,BorderLayout.WEST);
        contenido.setBackground(ConfiguracionVisual.BG);contenido.setBorder(new EmptyBorder(11,12,11,12));add(contenido,BorderLayout.CENTER);
    }
    private void grupo(JPanel menu,String titulo,String[] keys){
        JLabel etiqueta=new JLabel(titulo);etiqueta.setFont(ConfiguracionVisual.font(Font.BOLD,10));etiqueta.setForeground(new Color(153,183,209));etiqueta.setBorder(new EmptyBorder(3,12,4,0));etiqueta.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(etiqueta);
        for(String k:keys){JButton b=crearBoton(k,secciones.get(k));botones.put(k,b);menu.add(b);menu.add(Box.createVerticalStrut(3));}
    }
    private JButton crearBoton(String key,Seccion s){
        JButton b=new JButton(s.nombre()){
            @Override protected void paintComponent(Graphics g){
                Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                boolean activo=key.equals(seleccion);
                if(activo||getModel().isRollover()||hasFocus()){
                    p.setColor(activo?new Color(34,85,133):new Color(31,60,91));p.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                }
                if(activo){p.setColor(ConfiguracionVisual.CYAN);p.fillRoundRect(0,5,4,getHeight()-10,4,4);}
                if(hasFocus()){p.setColor(ConfiguracionVisual.CYAN);p.drawRoundRect(1,1,getWidth()-3,getHeight()-3,9,9);}
                p.dispose();super.paintComponent(g);
            }
        };
        b.setIcon(ConfiguracionVisual.icono(s.icono(),19,new Color(170,206,230)));b.setIconTextGap(12);
        b.setFont(ConfiguracionVisual.font(Font.PLAIN,13));b.setForeground(new Color(221,233,244));
        b.setHorizontalAlignment(SwingConstants.LEFT);b.setBorder(new EmptyBorder(0,13,0,9));
        b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);b.setOpaque(false);b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setAlignmentX(LEFT_ALIGNMENT);
        b.setPreferredSize(new Dimension(204,36));b.setMinimumSize(new Dimension(185,36));b.setMaximumSize(new Dimension(Integer.MAX_VALUE,36));
        b.addActionListener(e->mostrarPanel(key));return b;
    }
    private void mostrarPanel(String key){
        Seccion s=secciones.get(key);if(s==null)return;
        if(!vistas.containsKey(key)){
            // Construcción bajo demanda: evita consultar diez secciones al entrar.
            JPanel panel=s.crear().get();
            ConfiguracionVisual.aplicar(panel,s.titulo(),s.icono());
            JComponent vista=panel;
            if(key.equals("EMPRESA")){
                JScrollPane scroll=new JScrollPane(new VistaAjustable(panel));
                scroll.setBorder(null);scroll.getViewport().setBackground(ConfiguracionVisual.BG);
                scroll.getVerticalScrollBar().setUnitIncrement(18);
                vista=scroll;
            }
            vistas.put(key,vista);contenido.add(vista,key);
        }
        seleccion=key;cards.show(contenido,key);
        botones.forEach((k,b)->{
            boolean activo=k.equals(key);
            b.setForeground(activo?Color.WHITE:new Color(221,233,244));b.setFont(ConfiguracionVisual.font(activo?Font.BOLD:Font.PLAIN,13));
            b.setIcon(ConfiguracionVisual.icono(secciones.get(k).icono(),19,activo?ConfiguracionVisual.CYAN:new Color(170,206,230)));b.repaint();
        });
        contenido.revalidate();contenido.repaint();
    }
    private static final class VistaAjustable extends JPanel implements Scrollable{
        VistaAjustable(JPanel panel){super(new BorderLayout());setOpaque(false);add(panel);}
        public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        public int getScrollableUnitIncrement(Rectangle r,int o,int d){return 18;}
        public int getScrollableBlockIncrement(Rectangle r,int o,int d){return Math.max(18,r.height-30);}
        public boolean getScrollableTracksViewportWidth(){return getParent() instanceof JViewport v && v.getWidth()>=820;}
        public boolean getScrollableTracksViewportHeight(){return getParent() instanceof JViewport v && v.getHeight()>=getPreferredSize().height;}
    }
}
