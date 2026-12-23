package Dialogos;
import java.awt.Window;
import javax.swing.JDialog;
import util.CajaVisual;
public class DialogoIngresoCaja extends JDialog {
 private final PanelMovimientoCaja panel;
 public DialogoIngresoCaja(Window parent,String usuario){
  super(parent,"Ingreso de caja · Serena Soft",ModalityType.APPLICATION_MODAL);
  panel=new PanelMovimientoCaja(true,usuario,this::dispose,PanelMovimientoCaja::confirmarReal);
  CajaVisual.instalar(this,panel,740,580,parent);
  javax.swing.SwingUtilities.invokeLater(()->panel.monto.requestFocusInWindow());
 }
 public boolean isConfirmado(){return panel.confirmado;}
 public double getMonto(){return panel.importe;}
 public String getMedioPago(){return String.valueOf(panel.medio.getSelectedItem());}
 public String getMotivo(){return String.valueOf(panel.motivo.getSelectedItem());}
 public String getObservaciones(){return panel.observaciones.getText().trim();}
 public String getUsuario(){return panel.usuario;}
 public String getFecha(){return panel.fecha;}
 public String getHora(){return panel.hora;}
}
