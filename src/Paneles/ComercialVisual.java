package Paneles;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import static util.CatalogoVisual.*;

/** Presentación local: reutiliza la paleta RC64; iconos de tamaño fijo, sin cargar imágenes. */
final class ComercialVisual {
 static final Color PALE_BLUE=new Color(230,240,251),PALE_GREEN=new Color(226,244,237),PALE_RED=new Color(250,233,232),PALE_GRAY=new Color(237,241,245);
 private ComercialVisual(){}
 static JPanel card(int pad){JPanel p=tarjeta(Color.WHITE,BORDER,14);p.setBorder(new EmptyBorder(pad,pad,pad,pad));return p;}
 static JPanel metric(String title,JLabel value,String icon,Color color,Color background){
  JPanel p=tarjeta(background,BORDER,14);p.setLayout(new BorderLayout(10,0));p.setBorder(new EmptyBorder(9,13,9,13));
  JLabel pict=new JLabel(util.ConfiguracionVisual.icono(icon,26,color));pict.setHorizontalAlignment(SwingConstants.CENTER);pict.setPreferredSize(new Dimension(35,35));p.add(pict,BorderLayout.WEST);
  JPanel content=new JPanel(new GridLayout(2,1,0,1));content.setOpaque(false);content.add(texto(title,12,Font.BOLD,INK));value.setFont(fuente(Font.BOLD,23));value.setForeground(color);content.add(value);p.add(content,BorderLayout.CENTER);return p;
 }
 static void widths(JTable t,int... values){for(int i=0;i<values.length;i++)t.getColumnModel().getColumn(i).setPreferredWidth(values[i]);}
 static void state(DefaultTableCellRenderer r,boolean selected,Color ink,Color background,Icon icon){r.setFont(fuente(Font.BOLD,12));r.setHorizontalAlignment(SwingConstants.CENTER);r.setIcon(icon);r.setIconTextGap(5);if(!selected){r.setForeground(ink);r.setBackground(background);}}
 static Icon icon(String name,Color color){return util.ConfiguracionVisual.icono(name,14,color);}
}
