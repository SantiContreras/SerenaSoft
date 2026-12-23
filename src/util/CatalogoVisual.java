package util;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.*;

/** Recursos visuales locales de catálogo y etiquetas, sin alterar el LookAndFeel global. */
public final class CatalogoVisual {
    public static final Color NAVY=ConfiguracionVisual.NAVY,NAVY2=ConfiguracionVisual.NAVY2,
        BLUE=ConfiguracionVisual.BLUE,CYAN=ConfiguracionVisual.CYAN,BG=ConfiguracionVisual.BG,
        INK=ConfiguracionVisual.INK,MUTED=ConfiguracionVisual.MUTED,GREEN=ConfiguracionVisual.GREEN,
        BORDER=ConfiguracionVisual.BORDER,RED=new Color(169,47,54),GRAY=new Color(89,109,130),
        STRIPE=new Color(242,247,251),LINE=new Color(229,236,243);
    private CatalogoVisual(){}
    public static Font fuente(int estilo,int tam){return ConfiguracionVisual.font(estilo,tam);}
    public static JLabel texto(String texto,int tam,int estilo,Color color){
        JLabel l=new JLabel(texto);l.setForeground(color);l.setFont(fuente(estilo,tam));return l;
    }
    public static JPanel tarjeta(Color fondo,Color borde,int radio){
        return new JPanel(){
            {setOpaque(false);}
            @Override protected void paintComponent(Graphics g){
                super.paintComponent(g);Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                p.setColor(fondo);p.fillRoundRect(0,0,getWidth(),getHeight(),radio,radio);
                if(borde!=null){p.setColor(borde);p.drawRoundRect(0,0,getWidth()-1,getHeight()-1,radio,radio);}p.dispose();
            }
        };
    }
    public static JPanel encabezado(String titulo,String detalle,String icon,JComponent derecha){
        JPanel p=tarjeta(NAVY,null,15);p.setLayout(new BorderLayout(10,0));p.setBorder(new EmptyBorder(9,15,9,15));
        JPanel textos=new JPanel(new GridLayout(2,1,0,2));textos.setOpaque(false);
        JLabel t=texto(titulo,22,Font.BOLD,Color.WHITE);t.setIcon(ConfiguracionVisual.icono(icon,22,CYAN));t.setIconTextGap(9);
        textos.add(t);textos.add(texto(detalle,12,Font.PLAIN,new Color(207,228,243)));p.add(textos,BorderLayout.CENTER);
        if(derecha!=null)p.add(derecha,BorderLayout.EAST);p.setPreferredSize(new Dimension(0,65));return p;
    }
    public static JButton boton(String texto,String icon,Color fondo){
        JButton b=new JButton(texto,icon==null?null:ConfiguracionVisual.icono(icon,17,Color.WHITE)){
            @Override protected void paintComponent(Graphics g){
                Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                p.setColor(!isEnabled()?new Color(164,178,191):getModel().isPressed()?fondo.darker():getModel().isRollover()?fondo.brighter():fondo);
                p.fillRoundRect(0,0,getWidth(),getHeight(),11,11);
                if(hasFocus()){p.setColor(CYAN);p.setStroke(new BasicStroke(2));p.drawRoundRect(2,2,getWidth()-5,getHeight()-5,8,8);}p.dispose();super.paintComponent(g);
            }
        };
        b.setUI(new BasicButtonUI());b.setOpaque(false);b.setContentAreaFilled(false);b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(8,12,8,12));b.setForeground(Color.WHITE);b.setFont(fuente(Font.BOLD,12));b.setIconTextGap(7);
        b.setRolloverEnabled(true);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setPreferredSize(new Dimension(b.getPreferredSize().width,37));return b;
    }
    public static void campo(JTextField f,String ayuda){
        f.setFont(fuente(Font.PLAIN,14));f.setForeground(INK);f.setBackground(Color.WHITE);f.setCaretColor(BLUE);
        f.setToolTipText(ayuda);f.getAccessibleContext().setAccessibleName(ayuda);
        f.setPreferredSize(new Dimension(180,37));
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),new EmptyBorder(5,10,5,10)));
        f.addFocusListener(new FocusAdapter(){
            @Override public void focusGained(FocusEvent e){f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BLUE),new EmptyBorder(5,10,5,10)));}
            @Override public void focusLost(FocusEvent e){f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),new EmptyBorder(5,10,5,10)));}
        });
    }
    public static JPanel campoConTitulo(String titulo,JComponent campo){
        JPanel p=new JPanel(new BorderLayout(0,4));p.setOpaque(false);
        JLabel l=texto(titulo,12,Font.BOLD,INK);l.setLabelFor(campo);p.add(l,BorderLayout.NORTH);p.add(campo,BorderLayout.CENTER);return p;
    }
    public static void combo(JComboBox<?> c,int width){
        c.setPreferredSize(new Dimension(width,37));c.setFont(fuente(Font.PLAIN,13));c.setForeground(INK);c.setBackground(Color.WHITE);
    }
    public static void tabla(JTable t,int rowHeight){
        t.setFont(fuente(Font.PLAIN,13));t.setRowHeight(rowHeight);t.setForeground(INK);t.setBackground(Color.WHITE);
        t.setFillsViewportHeight(true);t.setSelectionBackground(new Color(211,232,245));t.setSelectionForeground(INK);
        t.setShowGrid(false);t.setIntercellSpacing(new Dimension(0,0));t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setPreferredSize(new Dimension(0,35));
        t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable a,Object o,boolean s,boolean f,int r,int c){
                super.getTableCellRendererComponent(a,o,s,f,r,c);setOpaque(true);setBackground(NAVY2);setForeground(Color.WHITE);
                setFont(fuente(Font.BOLD,12));setBorder(new EmptyBorder(0,10,0,8));setHorizontalAlignment(a.getColumnClass(c)==Boolean.class?CENTER:Number.class.isAssignableFrom(a.getColumnClass(c))?RIGHT:LEFT);
                if(a.getRowSorter()!=null){String nombre=String.valueOf(o);for(var key:a.getRowSorter().getSortKeys())if(key.getColumn()==a.convertColumnIndexToModel(c)){nombre+=key.getSortOrder()==SortOrder.ASCENDING?" ▲":" ▼";break;}setText(nombre);}
                return this;
            }
        });
    }
    public static JScrollPane scroll(JTable t){
        JScrollPane s=new JScrollPane(t);s.setColumnHeaderView(t.getTableHeader());s.setBorder(BorderFactory.createLineBorder(BORDER));
        s.getViewport().setBackground(Color.WHITE);s.getVerticalScrollBar().setUnitIncrement(t.getRowHeight());return s;
    }
    public static void colorFila(DefaultTableCellRenderer l,JTable t,boolean sel,int row){
        l.setBorder(new EmptyBorder(0,10,0,10));l.setFont(fuente(Font.PLAIN,13));
        if(!sel){l.setBackground(row%2==0?Color.WHITE:STRIPE);l.setForeground(INK);}
    }
}
