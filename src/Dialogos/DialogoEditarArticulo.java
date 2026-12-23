package Dialogos;
import java.awt.*;
import javax.swing.*;
public class DialogoEditarArticulo extends JDialog {
 private final PanelEditarArticulo panel;
 public DialogoEditarArticulo(Window owner,int id){
  super(owner,"Editar artículo · Serena Soft",ModalityType.APPLICATION_MODAL);
  setIconImages(util.ConfiguracionVisual.iconosVentana());
  setDefaultCloseOperation(DISPOSE_ON_CLOSE);
  panel=new PanelEditarArticulo(id,()->PanelEditarArticulo.consultar(id),this::dispose);
  setContentPane(panel); getRootPane().setDefaultButton(panel.guardar);
  Rectangle r=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
  setSize(Math.min(1060,r.width-30),Math.min(690,r.height-30));
  setMinimumSize(new Dimension(760,500));setLocationRelativeTo(owner);
 }
 public boolean isGuardado(){return panel.guardado;}
}
