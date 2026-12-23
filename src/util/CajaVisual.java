package util;
import java.awt.*;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import static util.CatalogoVisual.*;

/** Recursos de caja locales a RC67. */
public final class CajaVisual{
 private CajaVisual(){}
 public static final Color PALE_GREEN=new Color(227,244,236),PALE_RED=new Color(251,233,233),PALE_BLUE=new Color(230,240,250),PALE_GRAY=new Color(237,241,245);
 public static String dinero(double v){return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR")).format(v);}
 public static JPanel card(Color bg,int pad){JPanel p=tarjeta(bg,BORDER,14);p.setBorder(new EmptyBorder(pad,pad,pad,pad));return p;}
 public static JPanel metric(String name,JLabel value,String glyph,Color ink,Color bg,int size){
  JPanel p=card(bg,9);p.setLayout(new BorderLayout(8,2));JLabel icon=new JLabel(ConfiguracionVisual.icono(glyph,21,ink));icon.setHorizontalAlignment(SwingConstants.CENTER);p.add(icon,BorderLayout.WEST);
  JPanel text=new JPanel(new GridLayout(2,1,0,1));text.setOpaque(false);text.add(texto(name,12,Font.BOLD,INK));value.setFont(fuente(Font.BOLD,size));value.setForeground(ink);text.add(value);p.add(text,BorderLayout.CENTER);return p;
 }
 public static JPanel root(){JPanel p=new JPanel(new BorderLayout(0,9));p.setBackground(BG);p.setBorder(new EmptyBorder(12,14,12,14));return p;}
 public static JPanel row(){JPanel p=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));p.setOpaque(false);return p;}
 public static JPanel footer(JLabel hint,JButton... buttons){JPanel p=card(Color.WHITE,8);p.setLayout(new BorderLayout(8,0));if(hint!=null)p.add(hint,BorderLayout.CENTER);JPanel b=row();for(JButton x:buttons)b.add(x);p.add(b,BorderLayout.EAST);return p;}
 public static JPanel info(String usuario,String fecha,String hora){JPanel p=card(Color.WHITE,5);p.setLayout(new GridLayout(1,3,10,0));p.add(dato("Operador",usuario));p.add(dato("Fecha",fecha));p.add(dato("Hora",hora));return p;}
 private static JPanel dato(String k,String v){JPanel p=new JPanel(new BorderLayout(0,3));p.setOpaque(false);p.add(texto(k,11,Font.PLAIN,MUTED),BorderLayout.NORTH);JLabel l=texto(v,13,Font.BOLD,INK);l.setToolTipText(v);p.add(l,BorderLayout.CENTER);return p;}
 public static JPanel monto(String titulo,JTextField input,Color ink){JPanel p=card(ink.equals(RED)?PALE_RED:ink.equals(GREEN)?PALE_GREEN:PALE_BLUE,8);p.setLayout(new BorderLayout(0,5));p.add(texto(titulo,14,Font.BOLD,ink),BorderLayout.NORTH);campo(input,"Importe en pesos, hasta dos decimales");input.setFont(fuente(Font.BOLD,31));input.setForeground(ink);input.setHorizontalAlignment(JTextField.RIGHT);input.setPreferredSize(new Dimension(230,47));p.add(input,BorderLayout.CENTER);p.add(texto("Pesos argentinos (ARS) · Ej.: 1.250,50",11,Font.PLAIN,MUTED),BorderLayout.SOUTH);return p;}
 public static JPanel observaciones(JTextArea area,String label){campoArea(area);JPanel p=card(Color.WHITE,9);p.setLayout(new BorderLayout(0,5));p.add(texto(label,12,Font.BOLD,INK),BorderLayout.NORTH);JScrollPane s=new JScrollPane(area);s.setBorder(BorderFactory.createLineBorder(BORDER));s.setPreferredSize(new Dimension(0,50));p.add(s,BorderLayout.CENTER);return p;}
 private static void campoArea(JTextArea area){area.setFont(fuente(Font.PLAIN,13));area.setForeground(INK);area.setLineWrap(true);area.setWrapStyleWord(true);area.setBorder(new EmptyBorder(6,8,6,8));}
 public static void instalar(JDialog d,JPanel contenido,int ancho,int alto,Window owner){JPanel holder=new JPanel(new BorderLayout());holder.add(contenido,BorderLayout.CENTER);JScrollPane scroll=new JScrollPane(holder);scroll.setBorder(null);scroll.getVerticalScrollBar().setUnitIncrement(16);d.setContentPane(scroll);d.setModal(true);d.setIconImages(ConfiguracionVisual.iconosVentana());d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);contenido.setMinimumSize(new Dimension(0,alto-40));holder.setMinimumSize(new Dimension(0,alto-40));holder.setPreferredSize(new Dimension(ancho-35,alto-40));Rectangle r=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();d.setSize(Math.min(ancho,r.width-24),Math.min(alto,r.height-24));d.setMinimumSize(new Dimension(Math.min(ancho,620),Math.min(alto,500)));d.setLocationRelativeTo(owner);}
 /** Confirmación visual previa a enviar las operaciones: cerrar o cancelar devuelve false. */
 public static boolean confirmar(Component parent,String titulo,String detalle,String importe,String[] lineas,Color accent,String accion){
  JDialog d=new JDialog(SwingUtilities.getWindowAncestor(parent),titulo,Dialog.ModalityType.APPLICATION_MODAL);
  JPanel p=root();p.add(encabezado(titulo,detalle,"seguridad",null),BorderLayout.NORTH);
  JPanel c=card(Color.WHITE,14);c.setLayout(new BoxLayout(c,BoxLayout.Y_AXIS));
  JLabel v=texto(importe,30,Font.BOLD,accent);v.setAlignmentX(Component.LEFT_ALIGNMENT);c.add(v);c.add(Box.createVerticalStrut(12));
  for(String s:lineas){JLabel l=texto(s,13,Font.PLAIN,INK);l.setAlignmentX(Component.LEFT_ALIGNMENT);c.add(l);c.add(Box.createVerticalStrut(5));}p.add(c,BorderLayout.CENTER);
  boolean[] ok={false};JButton no=boton("Volver",null,GRAY),si=boton(accion,"guardar",accent);no.addActionListener(e->d.dispose());si.addActionListener(e->{ok[0]=true;d.dispose();});p.add(footer(null,no,si),BorderLayout.SOUTH);
  d.setIconImages(ConfiguracionVisual.iconosVentana());d.setContentPane(p);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);d.pack();d.setMinimumSize(new Dimension(480,d.getHeight()));d.setLocationRelativeTo(parent);d.setVisible(true);return ok[0];
 }
 public static void exito(Component parent,String titulo,String detalle,String importe){JDialog d=new JDialog(SwingUtilities.getWindowAncestor(parent),titulo,Dialog.ModalityType.APPLICATION_MODAL);JPanel p=root();p.add(encabezado(titulo,"Operación confirmada por la base de datos","seguridad",null),BorderLayout.NORTH);JPanel c=card(PALE_GREEN,16);c.setLayout(new BorderLayout(0,7));c.add(texto(detalle,15,Font.BOLD,GREEN),BorderLayout.NORTH);if(importe!=null)c.add(texto(importe,30,Font.BOLD,GREEN),BorderLayout.CENTER);p.add(c,BorderLayout.CENTER);JButton ok=boton("Finalizar",null,GREEN);ok.addActionListener(e->d.dispose());p.add(footer(null,ok),BorderLayout.SOUTH);d.setIconImages(ConfiguracionVisual.iconosVentana());d.setContentPane(p);d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);d.pack();d.setMinimumSize(new Dimension(480,d.getHeight()));d.setLocationRelativeTo(parent);d.setVisible(true);}
}
