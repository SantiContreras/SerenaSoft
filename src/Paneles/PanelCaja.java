package Paneles;
import Dialogos.*;
import services.CajaService;
import sesion.SesionUsuario;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;
import static util.CatalogoVisual.*;
import static util.CajaVisual.*;

/** RC67: vista de caja; operaciones y permisos del servicio se conservan. */
public class PanelCaja extends JPanel{
 private final CajaService cajaService=new CajaService();
 private final Consulta consulta;
 private CajaService.Resumen resumenActual;
 private final NumberFormat moneda=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
 private final JLabel lblEstadoCaja=texto("Consultando…",15,Font.BOLD,MUTED),lblCajero=texto("—",13,Font.BOLD,INK),lblFechaApertura=texto("—",13,Font.BOLD,INK),
 lblSaldoInicial=texto("—",20,Font.BOLD,BLUE),lblVentas=texto("—",20,Font.BOLD,GREEN),lblIngresos=texto("—",20,Font.BOLD,GREEN),lblEgresos=texto("—",20,Font.BOLD,RED),
 lblSaldoActual=texto("—",35,Font.BOLD,Color.WHITE),lblEfectivo=texto("—",16,Font.BOLD,GREEN),lblTarjeta=texto("—",16,Font.BOLD,BLUE),lblTransferencia=texto("—",16,Font.BOLD,BLUE),lblMercadoPago=texto("—",16,Font.BOLD,BLUE),
 carga=texto("Consultando caja…",12,Font.PLAIN,CYAN),contador=texto("Movimientos de caja",13,Font.BOLD,INK);
 final JComboBox<String> comboTipoMovimiento=new JComboBox<>(new String[]{"Todos","Venta","Ingreso","Egreso","Pago Proveedor","Retiro"}),comboFecha=new JComboBox<>(new String[]{"Hoy","Ayer","Últimos 7 días","Este mes"});
 final JTextField txtBuscarMovimiento=new JTextField();
 private final JButton btnBuscar=boton("Actualizar","volver",GRAY),btnAbrirCaja=boton("Abrir caja","pagos",GREEN),btnIngreso=boton("Ingreso","pagos",GREEN),btnEgreso=boton("Egreso","pagos",new Color(179,87,23)),btnArqueo=boton("Arqueo","seguridad",BLUE),btnCerrarCaja=boton("Cerrar caja","guardar",RED);
 private final DefaultTableModel modeloTabla=new DefaultTableModel(new String[]{"Fecha","Hora","Tipo","Descripción","Medio de pago","Ingreso","Egreso","Usuario"},0){public boolean isCellEditable(int r,int c){return false;}};
 final JTable tablaMovimientos=new JTable(modeloTabla){public String getToolTipText(MouseEvent e){int r=rowAtPoint(e.getPoint()),c=columnAtPoint(e.getPoint());return r<0||c<0?null:String.valueOf(getValueAt(r,c));}};
 private final TableRowSorter<DefaultTableModel> filtroTabla=new TableRowSorter<>(modeloTabla);
 private boolean ocupado,valido,repetir;private long revision;
 record Datos(CajaService.Resumen resumen,List<Object[]> filas){}
 @FunctionalInterface interface Consulta{Datos consultar(String tipo,String periodo)throws Exception;}
 public PanelCaja(){this(null,SesionUsuario.esAdministrador());}
 PanelCaja(Consulta consulta,boolean admin){
  this.consulta=consulta==null?this::consultar:consulta;
  setLayout(new BorderLayout(0,7));setBackground(BG);setBorder(new EmptyBorder(8,14,8,14));
  JPanel top=new JPanel(new BorderLayout(0,8));top.setOpaque(false);JPanel cabecera=encabezado("Caja y movimientos","Control de efectivo y cierre del turno","pagos",carga);cabecera.setPreferredSize(new Dimension(0,54));cabecera.setBorder(new EmptyBorder(4,15,4,15));top.add(cabecera,BorderLayout.NORTH);
  JPanel bloque=new JPanel(new BorderLayout(9,0));bloque.setOpaque(false);JPanel saldo=tarjeta(NAVY,null,14);saldo.setLayout(new BorderLayout(0,2));saldo.setBorder(new EmptyBorder(6,17,6,17));saldo.setPreferredSize(new Dimension(0,90));saldo.add(texto("EFECTIVO ESPERADO EN CAJA",12,Font.BOLD,new Color(207,228,243)),BorderLayout.NORTH);saldo.add(lblSaldoActual,BorderLayout.CENTER);saldo.add(texto("Saldo físico teórico según los movimientos de la sesión",12,Font.PLAIN,new Color(207,228,243)),BorderLayout.SOUTH);bloque.add(saldo,BorderLayout.CENTER);
  JPanel sesion=card(Color.WHITE,10);sesion.setPreferredSize(new Dimension(405,90));sesion.setLayout(new GridLayout(3,1,0,3));sesion.add(dato("Estado de caja",lblEstadoCaja));sesion.add(dato("Cajero",lblCajero));sesion.add(dato("Apertura",lblFechaApertura));bloque.add(sesion,BorderLayout.EAST);
  JPanel kpis=new JPanel(new GridLayout(1,4,9,0));kpis.setOpaque(false);kpis.setPreferredSize(new Dimension(0,58));kpis.add(metric("Saldo inicial",lblSaldoInicial,"pagos",BLUE,PALE_BLUE,21));kpis.add(metric("Ventas · todos los medios",lblVentas,"comprobantes",GREEN,PALE_GREEN,21));kpis.add(metric("Ingresos adicionales",lblIngresos,"pagos",GREEN,PALE_GREEN,21));kpis.add(metric("Egresos · todos los medios",lblEgresos,"pagos",RED,PALE_RED,21));
  JPanel medios=new JPanel(new GridLayout(1,3,9,0));medios.setOpaque(false);medios.setPreferredSize(new Dimension(0,37));medios.add(canal("Ventas en tarjeta",lblTarjeta));medios.add(canal("Ventas por transferencia",lblTransferencia));medios.add(canal("Ventas por Mercado Pago",lblMercadoPago));
  JPanel res=new JPanel(new BorderLayout(0,8));res.setOpaque(false);res.add(bloque,BorderLayout.NORTH);res.add(kpis,BorderLayout.CENTER);res.add(medios,BorderLayout.SOUTH);top.add(res,BorderLayout.CENTER);
  JPanel filtros=card(Color.WHITE,5);filtros.setLayout(new BorderLayout(8,0));campo(txtBuscarMovimiento,"Buscar por fecha, tipo, descripción, medio de pago o usuario");combo(comboTipoMovimiento,142);combo(comboFecha,140);filtros.add(campoConTitulo("Buscar movimiento",txtBuscarMovimiento),BorderLayout.CENTER);
  JPanel der=new JPanel(new GridBagLayout());der.setOpaque(false);GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.anchor=GridBagConstraints.SOUTH;g.insets=new Insets(0,0,0,8);g.gridx=0;der.add(campoConTitulo("Tipo",comboTipoMovimiento),g);g.gridx++;der.add(campoConTitulo("Período",comboFecha),g);g.gridx++;g.insets=new Insets(0,0,0,0);der.add(btnBuscar,g);filtros.add(der,BorderLayout.EAST);top.add(filtros,BorderLayout.SOUTH);add(top,BorderLayout.NORTH);
  tabla(tablaMovimientos,31);tablaMovimientos.setRowSorter(filtroTabla);tablaMovimientos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
  int[] widths={100,67,110,245,155,142,142,170};for(int i=0;i<8;i++)tablaMovimientos.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
  Icon venta=util.ConfiguracionVisual.icono("comprobantes",14,BLUE),mov=util.ConfiguracionVisual.icono("pagos",14,GREEN),salida=util.ConfiguracionVisual.icono("pagos",14,RED);
  tablaMovimientos.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean f,int row,int col){super.getTableCellRendererComponent(t,v,sel,f,row,col);colorFila(this,t,sel,row);setIcon(null);setHorizontalAlignment(col==5||col==6?RIGHT:LEFT);if(col==2){String tipo=String.valueOf(v);boolean in="Ingreso".equals(tipo),out="Egreso".equals(tipo);setIcon(in?mov:out?salida:venta);setIconTextGap(5);setFont(fuente(Font.BOLD,12));if(!sel){setForeground(in?GREEN:out?RED:BLUE);setBackground(in?PALE_GREEN:out?PALE_RED:PALE_BLUE);}}if(col==5||col==6){setFont(fuente(Font.BOLD,13));if(!sel)setForeground(col==5?GREEN:RED);}return this;}});
  Comparator<String> cmp=(a,b)->{BigDecimal x=ImporteCaja.parsear(a),y=ImporteCaja.parsear(b);return (x==null?BigDecimal.ZERO:x).compareTo(y==null?BigDecimal.ZERO:y);};filtroTabla.setComparator(5,cmp);filtroTabla.setComparator(6,cmp);
  JPanel tabla=card(Color.WHITE,9);tabla.setLayout(new BorderLayout(0,6));tabla.add(contador,BorderLayout.NORTH);tabla.add(scroll(tablaMovimientos),BorderLayout.CENTER);add(tabla,BorderLayout.CENTER);
  JPanel actions=card(Color.WHITE,8);actions.setLayout(new BorderLayout(6,0));actions.add(texto("Operaciones del turno",12,Font.BOLD,MUTED),BorderLayout.CENTER);JPanel botones=row();for(JButton b:new JButton[]{btnAbrirCaja,btnIngreso,btnEgreso,btnArqueo,btnCerrarCaja})botones.add(b);
  if(admin){JButton auditoria=boton("Historial","comprobantes",GRAY);auditoria.addActionListener(e->{try{new DialogoAuditoriaCajas(SwingUtilities.getWindowAncestor(this)).setVisible(true);}catch(Exception ex){error(ex);}});botones.add(auditoria);}
  actions.add(botones,BorderLayout.EAST);add(actions,BorderLayout.SOUTH);configurarEventos();habilitar();refrescarCaja();
 }
 private static JPanel canal(String texto,JLabel valor){JPanel p=card(Color.WHITE,6);p.setLayout(new BorderLayout(8,0));p.add(util.CatalogoVisual.texto(texto,11,Font.PLAIN,MUTED),BorderLayout.CENTER);p.add(valor,BorderLayout.EAST);return p;}
 private static JPanel dato(String label,JLabel v){JPanel p=new JPanel(new BorderLayout(8,0));p.setOpaque(false);JLabel l=texto(label,12,Font.PLAIN,MUTED);l.setPreferredSize(new Dimension(99,20));p.add(l,BorderLayout.WEST);p.add(v,BorderLayout.CENTER);return p;}
 private String dinero(BigDecimal v){return moneda.format(v==null?BigDecimal.ZERO:v);}
 private Datos consultar(String tipo,String periodo)throws SQLException{
  CajaService.Resumen r=cajaService.obtenerResumen();List<Object[]> filas=new ArrayList<>();
  if(r.idSesion>0){NumberFormat fmt=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    for(CajaService.Movimiento m:cajaService.movimientos(r.idSesion,tipo,periodo))filas.add(new Object[]{m.fecha,m.hora,m.tipo,m.descripcion,m.medio,m.ingreso.signum()==0?"":fmt.format(m.ingreso),m.egreso.signum()==0?"":fmt.format(m.egreso),m.usuario});}
  return new Datos(r,filas);
 }
 private void habilitar(){boolean abierta=resumenActual!=null&&resumenActual.idSesion>0;btnAbrirCaja.setEnabled(valido&&!ocupado&&!abierta);for(JButton b:new JButton[]{btnIngreso,btnEgreso,btnArqueo,btnCerrarCaja})b.setEnabled(valido&&!ocupado&&abierta);}
 private void refrescarCaja(){
  long pedido=++revision;valido=false;if(ocupado){repetir=true;habilitar();return;}ocupado=true;habilitar();carga.setText("Consultando caja…");carga.setForeground(CYAN);
  String tipo=String.valueOf(comboTipoMovimiento.getSelectedItem()),periodo=String.valueOf(comboFecha.getSelectedItem());int usuario=SesionUsuario.getIdUsuario();
  new SwingWorker<Datos,Void>(){protected Datos doInBackground()throws Exception{return consulta.consultar(tipo,periodo);}
    protected void done(){try{Datos d=get();if(pedido!=revision||usuario!=SesionUsuario.getIdUsuario())return;resumenActual=d.resumen;CajaService.Resumen r=d.resumen;boolean abierta=r.idSesion>0;
       lblEstadoCaja.setText(abierta?"ABIERTA #"+r.idSesion:"SIN APERTURA");lblEstadoCaja.setForeground(abierta?GREEN:RED);lblCajero.setText(abierta?r.cajero:"Sin sesión abierta");lblFechaApertura.setText(abierta?r.apertura:"—");lblSaldoInicial.setText(dinero(r.inicial));lblVentas.setText(dinero(r.ventas));lblIngresos.setText(dinero(r.ingresos));lblEgresos.setText(dinero(r.egresos));lblSaldoActual.setText(dinero(r.efectivoEsperado));lblEfectivo.setText(dinero(r.efectivoEsperado));lblTarjeta.setText(dinero(r.tarjeta));lblTransferencia.setText(dinero(r.transferencia));lblMercadoPago.setText(dinero(r.mercadoPago));
       java.util.Vector<java.util.Vector> v=modeloTabla.getDataVector();v.clear();for(Object[] f:d.filas)v.add(new java.util.Vector<>(Arrays.asList(f)));modeloTabla.fireTableDataChanged();aplicarBusquedaLocal();valido=true;carga.setText("Caja actualizada");
     }catch(Exception ex){if(pedido==revision){valido=false;resumenActual=null;lblEstadoCaja.setText("ERROR DE CONSULTA");lblEstadoCaja.setForeground(RED);lblCajero.setText("Actualizá para volver a consultar");lblFechaApertura.setText("—");for(JLabel l:new JLabel[]{lblSaldoInicial,lblVentas,lblIngresos,lblEgresos,lblSaldoActual,lblEfectivo,lblTarjeta,lblTransferencia,lblMercadoPago})l.setText("—");modeloTabla.setRowCount(0);carga.setText("No se pudo actualizar");carga.setForeground(new Color(255,199,147));contador.setText("Error de lectura · operaciones bloqueadas");System.err.println("Caja: "+ex.getMessage());}}
     finally{ocupado=false;habilitar();if(repetir){repetir=false;refrescarCaja();}}}
  }.execute();
 }
 private void aplicarBusquedaLocal(){String q=txtBuscarMovimiento.getText().trim();filtroTabla.setRowFilter(q.isEmpty()?null:RowFilter.regexFilter("(?iu)"+java.util.regex.Pattern.quote(q)));contador.setText(String.format(Locale.forLanguageTag("es-AR"),"Movimientos de caja · %,d visibles",tablaMovimientos.getRowCount()));}
 private void error(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Caja · Operación no realizada",JOptionPane.ERROR_MESSAGE);}
    private int usuarioId() {
        int id = SesionUsuario.getIdUsuario();
        if (id <= 0) throw new IllegalStateException("Iniciá sesión para operar la caja.");
        return id;
    }

    //==========================================================
    // EVENTOS TEMPORALES
    //==========================================================
    private void configurarEventos() {
        btnBuscar.addActionListener(e -> refrescarCaja());
        comboTipoMovimiento.addActionListener(e -> refrescarCaja());
        comboFecha.addActionListener(e -> refrescarCaja());
        txtBuscarMovimiento.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { aplicarBusquedaLocal(); }
            public void removeUpdate(DocumentEvent e) { aplicarBusquedaLocal(); }
            public void changedUpdate(DocumentEvent e) { aplicarBusquedaLocal(); }
        });
        btnAbrirCaja.addActionListener(e -> {
            if(!valido || ocupado)return;
            try {
                Window w = SwingUtilities.getWindowAncestor(this);
                DialogoAperturaCaja d = new DialogoAperturaCaja(w, SesionUsuario.getNombreUsuario());
                d.setVisible(true);
                if (d.isConfirmado()) {
                    cajaService.abrir(usuarioId(), BigDecimal.valueOf(d.getSaldoInicial()), d.getObservaciones());
                    exito(this,"Caja abierta","Apertura registrada correctamente",dinero(BigDecimal.valueOf(d.getSaldoInicial())));
                    refrescarCaja();
                }
            } catch (Exception ex) { error(ex); }
        });
        btnIngreso.addActionListener(e -> registrarMovimiento(true));
        btnEgreso.addActionListener(e -> registrarMovimiento(false));
        btnArqueo.addActionListener(e -> {
            try {
                if (!valido || ocupado || resumenActual == null || resumenActual.idSesion <= 0) return;
                CajaService.Resumen r = resumenActual;
                DialogoArqueoCaja d = new DialogoArqueoCaja(SwingUtilities.getWindowAncestor(this),
                    SesionUsuario.getNombreUsuario(), r.efectivoEsperado.doubleValue(),
                    r.tarjeta.doubleValue(), r.transferencia.doubleValue(), r.mercadoPago.doubleValue());
                d.setVisible(true);
                if (d.isConfirmado()) {
                    cajaService.arquear(r.idSesion, usuarioId(), BigDecimal.valueOf(d.getEfectivoContado()), d.getObservaciones());
                    exito(this,"Arqueo registrado","Efectivo contado",dinero(BigDecimal.valueOf(d.getEfectivoContado())));
                    refrescarCaja();
                }
            } catch (Exception ex) { error(ex); }
        });
        btnCerrarCaja.addActionListener(e -> {
            try {
                if (!valido || ocupado || resumenActual == null || resumenActual.idSesion <= 0) return;
                CajaService.Resumen r = resumenActual;
                DialogoCerrarCaja d = new DialogoCerrarCaja(SwingUtilities.getWindowAncestor(this),
                    SesionUsuario.getNombreUsuario(), r.inicial.doubleValue(), r.ventasEfectivo.doubleValue(),
                    r.ingresosEfectivo.doubleValue(), r.egresosEfectivo.doubleValue(),
                    r.tarjeta.doubleValue(), r.transferencia.doubleValue(), r.mercadoPago.doubleValue());
                d.setResumenFinanciero(r);
                d.setVisible(true);
                if (d.isConfirmado()) {
                    cajaService.cerrar(r.idSesion, usuarioId(), BigDecimal.valueOf(d.getEfectivoContado()), d.getObservaciones());
                    exito(this,"Caja cerrada","Cierre confirmado",dinero(BigDecimal.valueOf(d.getEfectivoContado())));
                    refrescarCaja();
                }
            } catch (Exception ex) { error(ex); }
        });
    }

    private void registrarMovimiento(boolean ingreso) {
        try {
            if (!valido || ocupado || resumenActual == null || resumenActual.idSesion <= 0) return;
            Window w = SwingUtilities.getWindowAncestor(this);
            if (ingreso) {
                DialogoIngresoCaja d = new DialogoIngresoCaja(w, SesionUsuario.getNombreUsuario());
                d.setVisible(true);
                if (d.isConfirmado()) {
                    cajaService.registrar(resumenActual.idSesion, usuarioId(), true,
                        BigDecimal.valueOf(d.getMonto()), d.getMedioPago(), d.getMotivo(), d.getObservaciones());
                    exito(this,ingreso?"Ingreso registrado":"Egreso registrado",d.getMotivo()+" · "+d.getMedioPago(),dinero(BigDecimal.valueOf(d.getMonto())));
                    refrescarCaja();
                }
            } else {
                DialogoEgresoCaja d = new DialogoEgresoCaja(w, SesionUsuario.getNombreUsuario());
                d.setVisible(true);
                if (d.isConfirmado()) {
                    cajaService.registrar(resumenActual.idSesion, usuarioId(), false,
                        BigDecimal.valueOf(d.getMonto()), d.getMedioPago(), d.getMotivo(), d.getObservaciones());
                    exito(this,ingreso?"Ingreso registrado":"Egreso registrado",d.getMotivo()+" · "+d.getMedioPago(),dinero(BigDecimal.valueOf(d.getMonto())));
                    refrescarCaja();
                }
            }
        } catch (Exception ex) { error(ex); }
    }


}
