package util;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.text.JTextComponent;

/** Identidad visual local de Configuración. No modifica UIManager, permisos, modelos ni datos. */
public final class ConfiguracionVisual {
    public static final Color NAVY=new Color(18,40,66), NAVY2=new Color(25,53,85);
    public static final Color BLUE=new Color(34,90,145), CYAN=new Color(100,211,237);
    public static final Color BG=new Color(230,238,245), SURFACE=new Color(248,251,254);
    public static final Color BORDER=new Color(190,207,222), INK=new Color(32,53,75);
    public static final Color MUTED=new Color(83,107,130), GREEN=new Color(10,116,94);
    private ConfiguracionVisual(){}
    public static Font font(int style,int size){return new Font("Segoe UI",style,size);}

    /** Iconos lineales vectoriales dibujados a escala; independientes de emojis/fuentes. */
    public static Icon icono(String tipo,int tam,Color color){
        return new Icon(){
            public int getIconWidth(){return tam;} public int getIconHeight(){return tam;}
            public void paintIcon(Component c,Graphics g,int x,int y){
                Graphics2D p=(Graphics2D)g.create();
                p.translate(x,y);p.scale(tam/24.0,tam/24.0);
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                p.setColor(color);p.setStroke(new BasicStroke(1.65f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                switch(tipo){
                    case "empresa" -> {p.drawRoundRect(3,4,18,17,2,2);p.drawLine(3,10,21,10);p.drawRect(10,15,4,6);for(int i=6;i<=18;i+=6)p.drawLine(i,7,i+1,7);}
                    case "usuarios" -> {p.drawOval(8,3,7,7);p.drawArc(4,12,15,13,0,180);p.drawArc(17,5,5,5,-100,210);p.drawArc(17,13,6,10,0,90);}
                    case "seguridad" -> {Path2D s=new Path2D.Float();s.moveTo(12,2);s.lineTo(21,6);s.lineTo(20,13);s.quadTo(18,19,12,22);s.quadTo(6,19,4,13);s.lineTo(3,6);s.closePath();p.draw(s);p.drawLine(8,12,11,15);p.drawLine(11,15,16,9);}
                    case "comprobantes" -> {p.drawRoundRect(5,2,14,20,2,2);p.drawLine(8,7,16,7);p.drawLine(8,11,16,11);p.drawLine(8,15,13,15);}
                    case "pagos" -> {p.drawRoundRect(2,5,20,14,3,3);p.drawLine(2,10,22,10);p.drawLine(5,15,10,15);p.drawLine(16,15,19,15);}
                    case "productos" -> {p.drawLine(12,2,22,7);p.drawLine(22,7,22,17);p.drawLine(22,17,12,22);p.drawLine(12,22,2,17);p.drawLine(2,17,2,7);p.drawLine(2,7,12,2);p.drawLine(2,7,12,12);p.drawLine(12,12,22,7);p.drawLine(12,12,12,22);}
                    case "impresion" -> {p.drawRect(7,2,10,6);p.drawRoundRect(3,8,18,10,2,2);p.drawRect(7,14,10,8);p.drawLine(17,11,18,11);}
                    case "backup" -> {p.drawOval(3,3,18,6);p.drawLine(3,6,3,18);p.drawLine(21,6,21,18);p.drawArc(3,15,18,6,180,180);p.drawArc(3,10,18,6,180,180);}
                    case "apariencia" -> {p.drawRoundRect(2,3,20,15,2,2);p.drawLine(12,18,12,22);p.drawLine(7,22,17,22);p.drawLine(3,13,21,13);}
                    case "guardar" -> {p.drawRoundRect(3,3,18,18,2,2);p.drawRect(7,3,10,7);p.drawRect(7,14,10,7);}
                    case "volver" -> {p.drawArc(5,5,15,15,-75,270);p.drawLine(3,5,3,11);p.drawLine(3,11,9,11);}
                    default -> {p.drawOval(7,7,10,10);p.drawOval(10,10,4,4);for(int i=0;i<8;i++){double a=Math.PI*i/4;p.drawLine((int)Math.round(12+8*Math.cos(a)),(int)Math.round(12+8*Math.sin(a)),(int)Math.round(12+10*Math.cos(a)),(int)Math.round(12+10*Math.sin(a)));}}
                }
                p.dispose();
            }
        };
    }
    public static List<Image> iconosVentana(){
        List<Image> r=new ArrayList<>();
        for(int tam:new int[]{16,32,48,64}){
            BufferedImage i=new BufferedImage(tam,tam,BufferedImage.TYPE_INT_ARGB);
            Graphics2D p=i.createGraphics();
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            p.setColor(NAVY);p.fillRoundRect(0,0,tam,tam,tam/4,tam/4);
            p.setColor(Color.WHITE);p.setFont(font(Font.BOLD,Math.max(9,tam*45/100)));
            FontMetrics m=p.getFontMetrics();p.drawString("SS",(tam-m.stringWidth("SS"))/2,(tam-m.getHeight())/2+m.getAscent());p.dispose();r.add(i);
        }
        return r;
    }

    public static void aplicar(JPanel panel,String titulo,String icono){
        recorrer(panel,true);
        JLabel etiqueta=buscarTitulo(panel,titulo);
        if(etiqueta!=null)encabezado(etiqueta,panel,icono);
    }
    private static JLabel buscarTitulo(Container c,String titulo){
        for(Component x:c.getComponents()){
            if(x instanceof JLabel l && titulo.equals(l.getText()))return l;
            if(x instanceof Container k){JLabel l=buscarTitulo(k,titulo);if(l!=null)return l;}
        }
        return null;
    }
    private static boolean soloTextos(Container c){
        for(Component x:c.getComponents()){
            if(x instanceof JLabel || x instanceof Box.Filler)continue;
            if(x instanceof JPanel p && soloTextos(p))continue;
            return false;
        }
        return true;
    }
    private static void pintarTextos(Container c,JLabel titulo){
        for(Component x:c.getComponents()){
            if(x instanceof JLabel l){
                l.setForeground(l==titulo?Color.WHITE:new Color(214,230,245));
                if(l!=titulo)l.setFont(font(Font.PLAIN,13));
                l.setOpaque(false);
            }else if(x instanceof JPanel p){p.setOpaque(false);pintarTextos(p,titulo);}
        }
    }
    private static void encabezado(JLabel titulo,JPanel raiz,String icono){
        titulo.setFont(font(Font.BOLD,21));titulo.setForeground(Color.WHITE);
        titulo.setIcon(icono(icono,23,CYAN));titulo.setIconTextGap(12);
        Container c=titulo.getParent();
        if(c instanceof JPanel && c!=raiz && soloTextos(c)){
            while(c.getParent() instanceof JPanel p && p!=raiz && soloTextos(p))c=p;
            JPanel p=(JPanel)c;
            pintarTextos(p,titulo);
            p.setOpaque(true);p.setBackground(NAVY2);p.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0,4,0,0,CYAN),new EmptyBorder(10,14,10,14)));
            // Algunos encabezados emplean GridLayout(2,1): dejan una fila de altura uniforme para cada texto.
        }else{
            titulo.setOpaque(true);titulo.setBackground(NAVY2);
            titulo.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0,4,0,0,CYAN),new EmptyBorder(10,14,10,14)));
            titulo.setMaximumSize(new Dimension(Integer.MAX_VALUE,titulo.getPreferredSize().height));
            titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
    }
    private static boolean claro(Color c){return c==null || (c.getRed()>220&&c.getGreen()>220&&c.getBlue()>220);}
    private static TitledBorder tituloBorde(Border b){
        if(b instanceof TitledBorder t)return t;
        if(b instanceof CompoundBorder c){TitledBorder t=tituloBorde(c.getOutsideBorder());return t!=null?t:tituloBorde(c.getInsideBorder());}
        return null;
    }
    private static void recorrer(Component x,boolean raiz){
        if(x instanceof JComponent j && Boolean.TRUE.equals(j.getClientProperty("serena.preview")))return;
        if(x instanceof JTable t){tabla(t);return;}
        if(x instanceof JTextComponent f){
            f.setBackground(f.isEditable()?Color.WHITE:new Color(222,232,242));f.setForeground(INK);
            f.setCaretColor(INK);f.setSelectionColor(new Color(184,222,244));f.setSelectedTextColor(INK);
            f.setDisabledTextColor(MUTED);f.setFont(font(Font.PLAIN,14));
            if(f instanceof JTextField){
                Border borde=new CompoundBorder(new LineBorder(BORDER,1,true),new EmptyBorder(4,9,4,9));
                Border foco=new CompoundBorder(new LineBorder(BLUE,1,true),new EmptyBorder(4,9,4,9));
                f.setBorder(borde);f.addFocusListener(new FocusAdapter(){public void focusGained(FocusEvent e){f.setBorder(foco);}public void focusLost(FocusEvent e){f.setBorder(borde);}});
            }
            return;
        }
        if(x instanceof JComboBox<?> c){
            c.setBackground(Color.WHITE);c.setForeground(INK);c.setFont(font(Font.PLAIN,13));return;
        }
        if(x instanceof JSpinner s){s.setBackground(Color.WHITE);s.setForeground(INK);s.setFont(font(Font.PLAIN,13));}
        if(x instanceof JCheckBox b){b.setOpaque(false);b.setForeground(INK);b.setFont(font(Font.PLAIN,13));return;}
        if(x instanceof JRadioButton b){b.setOpaque(false);b.setForeground(INK);return;}
        if(x instanceof JButton b){boton(b);return;}
        if(x instanceof JTabbedPane t){
            t.setBackground(BG);t.setForeground(INK);t.setFont(font(Font.BOLD,13));
            t.setUI(new BasicTabbedPaneUI(){
                protected void paintTabBackground(Graphics g,int placement,int index,int xx,int yy,int w,int h,boolean selected){g.setColor(selected?new Color(194,220,240):new Color(217,230,241));g.fillRect(xx,yy,w,h);if(selected){g.setColor(BLUE);g.fillRect(xx,yy+h-3,w,3);}}
                protected void paintTabBorder(Graphics g,int placement,int index,int xx,int yy,int w,int h,boolean selected){}
            });
        }
        if(x instanceof JScrollPane s){s.getViewport().setBackground(BG);s.getVerticalScrollBar().setUnitIncrement(18);if(s.getBorder()!=null&&!(s.getBorder() instanceof EmptyBorder)&&tituloBorde(s.getBorder())==null)s.setBorder(new LineBorder(BORDER));}
        if(x instanceof JPanel p){
            TitledBorder b=tituloBorde(p.getBorder());
            if(b!=null){
                b.setTitleColor(NAVY2);b.setTitleFont(font(Font.BOLD,14));b.setBorder(new LineBorder(BORDER,1,true));
                p.setOpaque(true);p.setBackground(SURFACE);
            }else if(raiz){p.setOpaque(true);p.setBackground(BG);}
            else if(p.isOpaque()&&claro(p.getBackground())){
                boolean envoltorio=p.getParent()!=null && p.getParent().getClass().getName().startsWith("Paneles.PanelConfig");
                p.setBackground(!envoltorio && p.getBorder() instanceof CompoundBorder?SURFACE:BG);
            }
        }
        if(x instanceof Container c)for(Component child:c.getComponents())recorrer(child,false);
    }
    private static void tabla(JTable t){
        t.setBackground(Color.WHITE);t.setForeground(INK);t.setSelectionBackground(new Color(200,226,244));t.setSelectionForeground(INK);
        t.setGridColor(new Color(221,232,240));t.setShowVerticalLines(false);t.setFillsViewportHeight(true);
        if(t.getRowHeight()<32)t.setRowHeight(32);
        if(t.getDefaultRenderer(Object.class) instanceof javax.swing.plaf.UIResource){
            t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
                public Component getTableCellRendererComponent(JTable a,Object v,boolean sel,boolean focus,int r,int col){
                    super.getTableCellRendererComponent(a,v,sel,focus,r,col);
                    setBackground(sel?a.getSelectionBackground():r%2==0?Color.WHITE:new Color(237,244,250));
                    setForeground(sel?a.getSelectionForeground():INK);setBorder(new EmptyBorder(2,9,2,9));return this;
                }
            });
        }
        if(t.getTableHeader()!=null){
            t.getTableHeader().setBackground(NAVY2);t.getTableHeader().setForeground(Color.WHITE);
            // Los renderers específicos (por ej. estados y permisos) se conservan.
            if(t.getTableHeader().getDefaultRenderer() instanceof javax.swing.plaf.UIResource){
                t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer(){
                    public Component getTableCellRendererComponent(JTable a,Object v,boolean s,boolean f,int r,int col){
                        super.getTableCellRendererComponent(a,v,s,f,r,col);setBackground(NAVY2);setForeground(Color.WHITE);
                        setFont(font(Font.BOLD,12));setBorder(new EmptyBorder(5,10,5,10));setHorizontalAlignment(LEFT);return this;
                    }
                });
            }
        }
    }
    /** No altera el pintado personalizado de botones existentes ni sus ActionListeners. */
    private static void boton(JButton b){
        if(b.getClass()!=JButton.class)return;
        String text=b.getText();if(text==null||text.isBlank())return;
        String n=text.toLowerCase(java.util.Locale.ROOT);
        Color base=b.getBackground();
        if(n.contains("guardar")||n.contains("confirmar"))base=GREEN;
        else if(n.contains("restaurar")||n.contains("descartar")||n.contains("cancelar"))base=new Color(84,107,130);
        else if(n.contains("seleccionar logo"))base=BLUE;
        else if(claro(base)||base instanceof javax.swing.plaf.UIResource)base=BLUE;
        final Color normal=base;
        b.setUI(new BasicButtonUI(){
            public void paint(Graphics g,JComponent c){
                Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                Color co=!b.isEnabled()?new Color(188,203,216):b.getModel().isPressed()?normal.darker():b.getModel().isRollover()?normal.brighter():normal;
                p.setColor(co);p.fillRoundRect(0,0,b.getWidth(),b.getHeight(),10,10);
                if(b.hasFocus()){p.setColor(CYAN);p.setStroke(new BasicStroke(2));p.drawRoundRect(2,2,b.getWidth()-5,b.getHeight()-5,8,8);}
                p.dispose();super.paint(g,c);
            }
            @Override protected void paintText(Graphics g,AbstractButton button,Rectangle r,String text){
                g.setColor(b.isEnabled()?Color.WHITE:new Color(76,92,110));g.setFont(button.getFont());
                javax.swing.plaf.basic.BasicGraphicsUtils.drawStringUnderlineCharAt(g,text,button.getDisplayedMnemonicIndex(),r.x,r.y+g.getFontMetrics().getAscent());
            }
        });
        b.setBackground(normal);b.setForeground(Color.WHITE);b.setFont(font(Font.BOLD,12));b.setContentAreaFilled(false);b.setOpaque(false);b.setBorderPainted(false);b.setFocusPainted(false);b.setRolloverEnabled(true);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
}
