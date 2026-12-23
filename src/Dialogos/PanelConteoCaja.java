package Dialogos;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import services.CajaService;
import static util.CatalogoVisual.*;
import static util.CajaVisual.*;

/** Arqueo y cierre tienen la misma validación de efectivo; no ejecuta escrituras. */
final class PanelConteoCaja extends JPanel{
 final boolean cierre;final String usuario,fecha,hora;final double inicial,ventas,ingresos,egresos,esperado,tarjeta,transferencia,mp;
 final JTextField contado=new JTextField();final JTextArea observaciones=new JTextArea();
 final JLabel diferenciaLabel=texto("—",29,Font.BOLD,INK),estado=texto("Ingresá el efectivo contado",13,Font.BOLD,MUTED),aviso=texto("Los otros medios no forman parte del conteo físico.",12,Font.PLAIN,MUTED);
 final JButton guardar;boolean confirmado;double efectivoContado,diferencia;
 private final JPanel financiero=new JPanel(new GridLayout(0,1,0,4));
 interface Confirmador{boolean confirmar(PanelConteoCaja p);}
 PanelConteoCaja(boolean cierre,String usuario,double inicial,double ventas,double ingresos,double egresos,double esperado,double tarjeta,double transferencia,double mp,Runnable cerrar,Confirmador confirmar){
  this.cierre=cierre;this.usuario=usuario;this.inicial=inicial;this.ventas=ventas;this.ingresos=ingresos;this.egresos=egresos;this.esperado=esperado;this.tarjeta=tarjeta;this.transferencia=transferencia;this.mp=mp;
  LocalDateTime t=LocalDateTime.now();fecha=t.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));hora=t.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
  setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new EmptyBorder(12,14,12,14));
  JPanel top=new JPanel(new BorderLayout(0,9));top.setOpaque(false);top.add(encabezado(cierre?"Cierre de caja":"Arqueo de caja",cierre?"Verificá el efectivo antes de finalizar el turno":"Compará el efectivo contado con los movimientos registrados","seguridad",null),BorderLayout.NORTH);top.add(info(usuario==null||usuario.isBlank()?"Usuario":usuario,fecha,hora),BorderLayout.SOUTH);add(top,BorderLayout.NORTH);
  JPanel centro=new JPanel(new GridLayout(1,2,10,0));centro.setOpaque(false);
  JPanel izq=card(Color.WHITE,10);izq.setLayout(new BorderLayout(0,8));JLabel importe=texto(dinero(esperado),31,Font.BOLD,Color.WHITE);JPanel hero=tarjeta(NAVY,null,12);hero.setLayout(new BorderLayout(0,4));hero.setBorder(new EmptyBorder(12,14,12,14));hero.add(texto("EFECTIVO ESPERADO",12,Font.BOLD,new Color(207,228,243)),BorderLayout.NORTH);hero.add(importe,BorderLayout.CENTER);hero.add(texto("Sólo dinero físico en caja",12,Font.PLAIN,new Color(207,228,243)),BorderLayout.SOUTH);izq.add(hero,BorderLayout.NORTH);
  JPanel valores=new JPanel();valores.setOpaque(false);valores.setLayout(new BoxLayout(valores,BoxLayout.Y_AXIS));
  if(cierre){valores.add(titulo("Composición del efectivo"));valores.add(fila("Saldo inicial",dinero(inicial),BLUE));valores.add(fila("Ventas en efectivo",dinero(ventas),GREEN));valores.add(fila("Ingresos en efectivo",dinero(ingresos),GREEN));valores.add(fila("Egresos en efectivo","− "+dinero(egresos),RED));valores.add(Box.createVerticalStrut(8));}
  valores.add(titulo("Ventas por otros medios"));valores.add(fila("Tarjeta",dinero(tarjeta),BLUE));valores.add(fila("Transferencia",dinero(transferencia),BLUE));valores.add(fila("Mercado Pago",dinero(mp),BLUE));
  JScrollPane s=scrollContenido(valores);
  if(cierre){JTabbedPane tabs=new JTabbedPane();tabs.setFont(fuente(Font.BOLD,12));tabs.addTab("Efectivo y medios",s);financiero.setOpaque(false);financiero.add(texto("Detalle del turno no disponible",12,Font.PLAIN,MUTED));tabs.addTab("Resumen financiero",scrollContenido(financiero));izq.add(tabs,BorderLayout.CENTER);}else izq.add(s,BorderLayout.CENTER);centro.add(izq);
  JPanel der=new JPanel(new BorderLayout(0,9));der.setOpaque(false);
  JPanel conteo=new JPanel(new BorderLayout(0,9));conteo.setOpaque(false);conteo.add(monto("Efectivo contado",contado,BLUE),BorderLayout.NORTH);
  JPanel dif=card(PALE_BLUE,11);dif.setLayout(new BorderLayout(0,4));dif.add(texto("Diferencia",12,Font.BOLD,INK),BorderLayout.NORTH);dif.add(diferenciaLabel,BorderLayout.CENTER);dif.add(estado,BorderLayout.SOUTH);conteo.add(dif,BorderLayout.CENTER);der.add(conteo,BorderLayout.NORTH);der.add(observaciones(observaciones,"Observaciones · obligatorias si hay diferencia"),BorderLayout.CENTER);centro.add(der);add(centro,BorderLayout.CENTER);
  guardar=boton(cierre?"Cerrar caja":"Registrar arqueo","guardar",cierre?RED:GREEN);JButton cancelar=boton("Cancelar",null,GRAY);add(footer(aviso,cancelar,guardar),BorderLayout.SOUTH);
  contado.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){actualizar();}public void removeUpdate(javax.swing.event.DocumentEvent e){actualizar();}public void changedUpdate(javax.swing.event.DocumentEvent e){actualizar();}});
  cancelar.addActionListener(e->{confirmado=false;cerrar.run();});contado.addActionListener(e->observaciones.requestFocusInWindow());
  guardar.addActionListener(e->{BigDecimal n=ImporteCaja.parsear(contado.getText());if(n==null||n.signum()<0||!Double.isFinite(n.doubleValue())){error("Ingresá un efectivo contado válido.",contado);return;}efectivoContado=n.doubleValue();diferencia=efectivoContado-esperado;if(Math.abs(diferencia)>=0.01&&observaciones.getText().trim().isEmpty()){error("Ingresá una observación por la diferencia.",observaciones);return;}if(confirmar.confirmar(this)){confirmado=true;cerrar.run();}});
 }
 private void error(String s,JComponent c){aviso.setText(s);aviso.setForeground(RED);c.requestFocusInWindow();}
 private void actualizar(){BigDecimal n=ImporteCaja.parsear(contado.getText());if(n==null||!Double.isFinite(n.doubleValue())){diferencia=0;diferenciaLabel.setText("—");estado.setText("Ingresá el efectivo contado");diferenciaLabel.setForeground(INK);estado.setForeground(MUTED);return;}diferencia=n.doubleValue()-esperado;diferenciaLabel.setText(dinero(diferencia));String s=resultado();Color c=s.equals("EXACTA")?GREEN:s.equals("SOBRANTE")?BLUE:RED;diferenciaLabel.setForeground(c);estado.setForeground(c);estado.setText(s.equals("EXACTA")?"Caja exacta":s.equals("SOBRANTE")?"Sobrante de efectivo":"Faltante de efectivo");}
 String resultado(){return Math.abs(diferencia)<0.01?"EXACTA":diferencia>0?"SOBRANTE":"FALTANTE";}
 private static JScrollPane scrollContenido(JPanel p){JPanel holder=new JPanel(new BorderLayout());holder.setOpaque(false);holder.add(p,BorderLayout.NORTH);JScrollPane s=new JScrollPane(holder);s.setBorder(null);s.setOpaque(false);s.getViewport().setOpaque(false);s.getVerticalScrollBar().setUnitIncrement(18);s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);return s;}
 private static JLabel titulo(String t){JLabel l=texto(t,13,Font.BOLD,INK);l.setBorder(new EmptyBorder(5,5,5,0));return l;}
 private static JPanel fila(String label,String monto,Color c){JPanel p=tarjeta(STRIPE,null,8);p.setBorder(new EmptyBorder(6,7,6,7));p.setLayout(new BorderLayout(8,0));p.add(texto(label,12,Font.PLAIN,INK),BorderLayout.CENTER);p.add(texto(monto,13,Font.BOLD,c),BorderLayout.EAST);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,p.getPreferredSize().height));return p;}
 void setResumenFinanciero(CajaService.Resumen r){financiero.removeAll();if(r==null){financiero.add(titulo("Detalle no disponible"));}else{
  agregar("Ventas del turno",r.ventas);agregar("Otros ingresos",r.ingresos);agregar("Egresos totales",r.egresos.negate());agregar("Transferencias recibidas",r.transferencia.add(r.ingresosTransferencia));agregar("Transferencias enviadas",r.egresosTransferencia.negate());agregar("Neto transferencias",r.transferencia.add(r.ingresosTransferencia).subtract(r.egresosTransferencia));agregar("Tarjetas: neto",r.tarjeta.add(r.ingresosTarjeta).subtract(r.egresosTarjeta));agregar("Mercado Pago: neto",r.mercadoPago.add(r.ingresosMercadoPago).subtract(r.egresosMercadoPago));agregar("Efectivo esperado",r.efectivoEsperado);
 }financiero.revalidate();financiero.repaint();}
 private void agregar(String s,BigDecimal n){financiero.add(fila(s,java.text.NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("es-AR")).format(n),n.signum()<0?RED:BLUE));}
 static boolean confirmarReal(PanelConteoCaja p){String[] datos={"Efectivo esperado: "+dinero(p.esperado),"Diferencia: "+dinero(p.diferencia),"Resultado: "+p.resultado(),p.cierre?"Después del cierre no se podrán registrar movimientos.":"Se registra el arqueo sin cerrar la caja."};return confirmar(p,p.cierre?"Confirmar cierre":"Confirmar arqueo","Efectivo contado",dinero(p.efectivoContado),datos,p.cierre?RED:GREEN,p.cierre?"Confirmar cierre":"Confirmar arqueo");}
}
