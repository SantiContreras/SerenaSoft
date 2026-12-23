package Dialogos;

import java.awt.*;
import java.awt.print.*;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

/** Diálogo RC64: nueva vista, mismo motor de etiquetas A4. */
public final class DialogoEtiquetas extends JDialog {
 private final PanelEtiquetas.Modelo m;
 private final JTable t;
 private record Etiqueta(String nombre,String codigo,String patron){}
 public DialogoEtiquetas(Window owner){
    super(owner,"Serena Soft | Etiquetas",ModalityType.APPLICATION_MODAL);
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    setIconImages(util.ConfiguracionVisual.iconosVentana());
    PanelEtiquetas vista=new PanelEtiquetas(PanelEtiquetas::consultar,this::imprimir,this::dispose);
    m=vista.m;t=vista.t;setContentPane(vista);
    setSize(940,650);setMinimumSize(new Dimension(760,520));setLocationRelativeTo(owner);
 }
 private void imprimir(){try{if(t.isEditing()&&!t.getCellEditor().stopCellEditing())return;List<Etiqueta> lista=new ArrayList<>();for(int i=0;i<m.getRowCount();i++)if(Boolean.TRUE.equals(m.getValueAt(i,0))){String n=(String)m.getValueAt(i,1),c=(String)m.getValueAt(i,2);int copias=(Integer)m.getValueAt(i,3);if(copias<1||copias>1000||lista.size()+copias>10000)throw new IllegalArgumentException("Revisá cantidad de copias (1 a 1000 por artículo, máximo 10000).");String patron=DialogoNuevoArticulo.codificarCode128B(c);int mod=20;for(char x:patron.toCharArray())mod+=x-'0';if(mod>600)throw new IllegalArgumentException("Código demasiado largo para etiqueta: "+n);for(int j=0;j<copias;j++)lista.add(new Etiqueta(n,c,patron));}if(lista.isEmpty())throw new IllegalArgumentException("Seleccioná artículos.");PrinterJob job=PrinterJob.getPrinterJob();PageFormat pf=job.defaultPage();Paper paper=new Paper();paper.setSize(595.28,841.89);paper.setImageableArea(28,28,539.28,785.89);pf.setPaper(paper);job.setJobName("Serena Soft - Etiquetas");job.setPrintable((graphics,page,index)->{int cols=2,rows=(int)(page.getImageableHeight()/90),per=cols*rows;if(per<=0||index*per>=lista.size())return Printable.NO_SUCH_PAGE;Graphics2D g=(Graphics2D)graphics.create();try{g.translate(page.getImageableX(),page.getImageableY());double w=page.getImageableWidth()/cols;for(int k=0;k<per&&index*per+k<lista.size();k++){Etiqueta a=lista.get(index*per+k);double x=k%cols*w,y=k/cols*90;g.setColor(Color.LIGHT_GRAY);g.draw(new Rectangle2D.Double(x,y,w,90));g.setColor(Color.BLACK);g.setFont(new Font("SansSerif",Font.BOLD,10));String n=a.nombre;while(n.length()>1&&g.getFontMetrics().stringWidth(n)>w-16)n=n.substring(0,n.length()-1);g.drawString(n,(float)x+8,(float)y+15);int mod=20;for(char z:a.patron.toCharArray())mod+=z-'0';double u=(w-16)/mod,b=x+8+10*u;for(int j=0;j<a.patron.length();j++){double bw=(a.patron.charAt(j)-'0')*u;if(j%2==0)g.fill(new Rectangle2D.Double(b,y+22,bw,43));b+=bw;}g.setFont(new Font("Monospaced",Font.PLAIN,9));g.drawString(a.codigo,(float)(x+(w-g.getFontMetrics().stringWidth(a.codigo))/2),(float)y+78);}return Printable.PAGE_EXISTS;}finally{g.dispose();}},pf);if(job.printDialog())job.print();}catch(Exception ex){error(ex);}}
 private void error(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Etiquetas",JOptionPane.ERROR_MESSAGE);}
}
