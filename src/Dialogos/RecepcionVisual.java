package Dialogos;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Locale;

/** Estilo visual de recepción. No modifica el logo original de la aplicación. */
final class RecepcionVisual {
 static final Color NAVY=new Color(18,40,65), BLUE=new Color(35,79,119),
   TEAL=new Color(8,113,98), MINT=new Color(227,246,239),
   BG=new Color(246,249,252), INK=new Color(28,48,68),
   MUTED=new Color(82,102,122), BORDER=new Color(215,225,235), AMBER=new Color(153,87,12);
 private static final String FAMILY=fuente();
 private static String fuente(){
  var fonts=java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
  for(String f:new String[]{"Segoe UI Variable","Segoe UI","Inter","SansSerif"})if(fonts.contains(f))return f;
  return Font.SANS_SERIF;
 }
 static Font font(int style,int size){return new Font(FAMILY,style,size);}
 static JLabel label(String s,int size,int style,Color color){JLabel l=new JLabel(s);l.setFont(font(style,size));l.setForeground(color);return l;}
 static JPanel vertical(){JPanel p=new JPanel();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.setOpaque(false);return p;}
 static void item(JPanel p,JComponent c){c.setAlignmentX(Component.LEFT_ALIGNMENT);p.add(c);}
 static JTextArea text(String s,int cols){JTextArea t=new JTextArea(s);t.setRows(1);t.setColumns(cols);t.setEditable(false);t.setFocusable(false);t.setOpaque(false);t.setLineWrap(true);t.setWrapStyleWord(true);t.setFont(font(Font.PLAIN,14));t.setForeground(INK);t.setBorder(null);return t;}
 static JPanel card(Color color){JPanel p=new JPanel(new BorderLayout(12,8));p.setBackground(color);p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),new EmptyBorder(14,16,14,16)));return p;}
 static void icono(Window d){d.setIconImages(java.util.List.of(icono(16),icono(32),icono(48),icono(64)));}
 private static BufferedImage icono(int size){BufferedImage b=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(NAVY);g.fillRoundRect(0,0,size,size,size/4,size/4);g.setColor(Color.WHITE);g.setFont(font(Font.BOLD,Math.max(9,size*45/100)));FontMetrics m=g.getFontMetrics();String s="SS";g.drawString(s,(size-m.stringWidth(s))/2,(size-m.getHeight())/2+m.getAscent());g.dispose();return b;}
 static Icon mark(int tipo){return new Icon(){
  public int getIconWidth(){return 48;}public int getIconHeight(){return 48;}
  public void paintIcon(Component c,Graphics g,int x,int y){Graphics2D a=(Graphics2D)g.create();a.translate(x,y);a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);Color col=tipo==JOptionPane.ERROR_MESSAGE?new Color(176,49,54):tipo==JOptionPane.WARNING_MESSAGE?AMBER:tipo==JOptionPane.INFORMATION_MESSAGE?TEAL:BLUE;a.setColor(new Color(col.getRed(),col.getGreen(),col.getBlue(),28));a.fillOval(0,0,48,48);a.setColor(col);a.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));if(tipo==JOptionPane.INFORMATION_MESSAGE){a.drawLine(14,25,21,32);a.drawLine(21,32,34,17);}else if(tipo==JOptionPane.ERROR_MESSAGE||tipo==JOptionPane.WARNING_MESSAGE){a.drawLine(24,13,24,26);a.fillOval(22,32,4,4);}else{a.drawLine(24,23,24,34);a.fillOval(22,14,4,4);}a.dispose();}
 };}
 static String moneda(java.math.BigDecimal n){return java.text.NumberFormat.getCurrencyInstance(new Locale("es","AR")).format(n);}
}
