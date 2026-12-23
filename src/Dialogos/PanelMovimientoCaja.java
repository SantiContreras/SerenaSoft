package Dialogos;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import static util.CatalogoVisual.*;
import static util.CajaVisual.*;

/** Formulario de ingreso/egreso. No guarda en base: el panel de caja confirma. */
final class PanelMovimientoCaja extends JPanel {
 final String usuario,fecha,hora;final boolean ingreso;
 final JTextField monto=new JTextField();
 final JComboBox<String> medio=new JComboBox<>(new String[]{"Seleccione...","Efectivo","Transferencia","Tarjeta","Mercado Pago"});
 final JComboBox<String> motivo;
 final JTextArea observaciones=new JTextArea();
 final JButton guardar;final JLabel aviso=texto("Completá monto, medio de pago y motivo.",12,Font.PLAIN,MUTED);
 boolean confirmado;double importe;
 interface Confirmador{boolean confirmar(PanelMovimientoCaja p,double valor);}
 PanelMovimientoCaja(boolean ingreso,String usuario,Runnable cerrar,Confirmador confirmar){
  this.ingreso=ingreso;this.usuario=usuario;
  LocalDateTime ahora=LocalDateTime.now();fecha=ahora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));hora=ahora.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
  Color ac=ingreso?GREEN:RED;String accion=ingreso?"Ingreso":"Egreso";
  motivo=new JComboBox<>(ingreso?new String[]{"Seleccione...","Fondo adicional","Aporte de efectivo","Devolución recibida","Ajuste autorizado","Cobro pendiente","Otro"}:new String[]{"Seleccione...","Retiro de efectivo","Pago a proveedor","Compra de insumos","Gastos de transporte","Gastos de limpieza","Servicios","Devolución a cliente","Ajuste autorizado","Otro"});
  setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new javax.swing.border.EmptyBorder(12,14,12,14));
  add(encabezado(accion+" de caja",ingreso?"Registrar entrada de fondos":"Registrar salida de fondos","pagos",null),BorderLayout.NORTH);
  JPanel body=new JPanel(new BorderLayout(0,9));body.setOpaque(false);JPanel top=new JPanel(new BorderLayout(0,9));top.setOpaque(false);top.add(info(usuario==null||usuario.isBlank()?"Usuario":usuario,fecha,hora),BorderLayout.NORTH);top.add(monto("Importe del "+accion.toLowerCase(),monto,ac),BorderLayout.CENTER);body.add(top,BorderLayout.NORTH);
  JPanel detalles=card(Color.WHITE,10);detalles.setLayout(new GridLayout(1,2,10,0));combo(medio,180);combo(motivo,180);detalles.add(campoConTitulo("Medio de pago *",medio));detalles.add(campoConTitulo("Motivo *",motivo));
  JPanel middle=new JPanel(new BorderLayout(0,9));middle.setOpaque(false);middle.add(detalles,BorderLayout.NORTH);middle.add(observaciones(observaciones,"Observaciones (opcional)"),BorderLayout.CENTER);body.add(middle,BorderLayout.CENTER);add(body,BorderLayout.CENTER);
  guardar=boton("Registrar "+accion.toLowerCase(),"guardar",ac);JButton cancelar=boton("Cancelar",null,GRAY);add(footer(aviso,cancelar,guardar),BorderLayout.SOUTH);
  cancelar.addActionListener(e->{confirmado=false;cerrar.run();});monto.addActionListener(e->medio.requestFocusInWindow());
  guardar.addActionListener(e->{BigDecimal n=ImporteCaja.parsear(monto.getText());if(n==null||n.signum()<=0||!Double.isFinite(n.doubleValue())){fallo("Ingresá un monto válido mayor a cero.",monto);return;}if(medio.getSelectedIndex()==0){fallo("Seleccioná el medio de pago.",medio);return;}if(motivo.getSelectedIndex()==0){fallo("Seleccioná el motivo.",motivo);return;}if(confirmar.confirmar(this,n.doubleValue())){importe=n.doubleValue();confirmado=true;cerrar.run();}});
 }
 private void fallo(String s,JComponent c){aviso.setText(s);aviso.setForeground(RED);c.requestFocusInWindow();}
 static boolean confirmarReal(PanelMovimientoCaja p,double v){return confirmar(p,"Confirmar "+(p.ingreso?"ingreso":"egreso"),"Revisá los datos antes de registrar",dinero(v),new String[]{"Medio de pago: "+p.medio.getSelectedItem(),"Motivo: "+p.motivo.getSelectedItem(),"Operador: "+p.usuario},p.ingreso?GREEN:RED,"Confirmar");}
}
