package Dialogos;
import Configuracion.conexion;
import java.awt.*;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.math.BigDecimal;
import java.util.concurrent.Callable;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import static util.CatalogoVisual.*;

/** Catálogo y vigencias. Conserva las consultas y las reglas comerciales de RC64. */
final class PanelPromociones extends JPanel{
 private static final Color PURPLE=new Color(105,77,151);
 static final class Product{
  final int id; final String name,code,barcode,index;
  Product(int i,String n,String c,String b){id=i;name=n;code=c;barcode=b;index=(n+" "+c+" "+b).toLowerCase(Locale.ROOT);}
  public String toString(){return name+"  ·  "+code;}
 }
 record Datos(List<Product> productos,Map<Integer,BigDecimal> stocks,boolean stockConsultado,List<Object[]> promos){}
 private final DefaultTableModel model=new DefaultTableModel(new String[]{"ID","Producto","Desde","Hasta","Estado"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
 final JTable table=new JTable(model);
 final JList<Product> productList=new JList<>();
 final JTextField search=new JTextField();
 private final JLabel estado=texto("Cargando catálogo…",12,Font.PLAIN,CYAN),
  coincidencias=texto("Buscando artículos disponibles…",12,Font.PLAIN,MUTED),
  elegido=texto("Seleccioná un artículo de la lista",13,Font.BOLD,INK),
  stockInfo=texto("—",25,Font.BOLD,BLUE),pairsInfo=texto("—",25,Font.BOLD,GREEN),
  aviso=texto("Seleccioná una promoción para cambiar su estado.",12,Font.PLAIN,MUTED);
 private final JButton start=boton("Elegir fecha",null,BLUE),end=boton("Elegir fecha",null,BLUE),
  crear=boton("+ Crear promoción",null,GREEN),cambiar=boton("Activar / desactivar",null,BLUE),actualizar=boton("Actualizar","volver",GRAY);
 private LocalDate startDate=LocalDate.now(),endDate=LocalDate.now().plusDays(7);
 private List<Product> catalog=List.of();private Map<Integer,BigDecimal> stocks=Map.of();
 private boolean stockConsultado,listo,busy;
 private final Callable<Datos> proveedor;
 private final javax.swing.Timer timer=new javax.swing.Timer(150,e->filter());
 PanelPromociones(Callable<Datos> proveedor,Runnable cerrar){
  this.proveedor=proveedor;setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new EmptyBorder(12,14,12,14));
  add(encabezado("Promociones 2 × 1","Elegí un artículo y la vigencia de la oferta","pagos",estado),BorderLayout.NORTH);
  JPanel cuerpo=new JPanel(new BorderLayout(0,9));cuerpo.setOpaque(false);
  JPanel editor=new JPanel(new GridLayout(1,2,10,0));editor.setOpaque(false);
  JPanel izq=tarjeta(Color.WHITE,BORDER,14);izq.setLayout(new BorderLayout(0,6));izq.setBorder(new EmptyBorder(8,12,8,12));
  JPanel buscador=new JPanel(new BorderLayout(0,4));buscador.setOpaque(false);campo(search,"Buscar por nombre, código o barras");search.setPreferredSize(new Dimension(180,32));buscador.add(campoConTitulo("Buscar artículo",search),BorderLayout.CENTER);buscador.add(coincidencias,BorderLayout.SOUTH);izq.add(buscador,BorderLayout.NORTH);
  productList.setFont(fuente(Font.PLAIN,13));productList.setFixedCellHeight(27);productList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
  productList.setSelectionBackground(new Color(211,232,245));productList.setSelectionForeground(INK);
  productList.setCellRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean s,boolean f){super.getListCellRendererComponent(l,v,i,s,f);setBorder(new EmptyBorder(0,8,0,8));if(!s){setBackground(i%2==0?Color.WHITE:STRIPE);setForeground(INK);}setToolTipText(String.valueOf(v));return this;}});
  JScrollPane candidatos=new JScrollPane(productList);candidatos.setPreferredSize(new Dimension(300,98));candidatos.setBorder(new LineBorder(BORDER));izq.add(candidatos,BorderLayout.CENTER);editor.add(izq);
  JPanel der=tarjeta(Color.WHITE,BORDER,14);der.setLayout(new BorderLayout(0,7));der.setBorder(new EmptyBorder(8,12,8,12));
  JPanel selec=new JPanel(new BorderLayout(0,3));selec.setOpaque(false);selec.add(texto("Artículo seleccionado",12,Font.PLAIN,MUTED),BorderLayout.NORTH);selec.add(elegido,BorderLayout.CENTER);der.add(selec,BorderLayout.NORTH);
  JPanel kpis=new JPanel(new GridLayout(1,2,8,0));kpis.setOpaque(false);kpis.add(indicador("Stock disponible",stockInfo,new Color(231,241,250)));kpis.add(indicador("Pares posibles",pairsInfo,new Color(226,244,237)));der.add(kpis,BorderLayout.CENTER);
  JPanel fechas=new JPanel(new GridLayout(1,2,8,0));fechas.setOpaque(false);fechas.add(campoConTitulo("Fecha de inicio",start));fechas.add(campoConTitulo("Fecha de fin",end));
  start.addActionListener(e->chooseDate(startDate,d->{startDate=d;updateDates();}));end.addActionListener(e->chooseDate(endDate,d->{endDate=d;updateDates();}));der.add(fechas,BorderLayout.SOUTH);editor.add(der);
  cuerpo.add(editor,BorderLayout.NORTH);
  JPanel historial=tarjeta(Color.WHITE,BORDER,14);historial.setLayout(new BorderLayout(0,5));historial.setBorder(new EmptyBorder(8,10,9,10));historial.add(texto("Promociones registradas",14,Font.BOLD,INK),BorderLayout.NORTH);
  tabla(table,31);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
  int[] anchos={55,340,110,110,140};for(int i=0;i<anchos.length;i++)table.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);table.getColumnModel().getColumn(0).setMaxWidth(70);
  table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int row,int col){
   super.getTableCellRendererComponent(t,v,s,f,row,col);colorFila(this,t,s,row);
   if(col==2||col==3){if(v instanceof java.sql.Date d)setText(d.toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));setHorizontalAlignment(CENTER);}
   else if(col==4){setHorizontalAlignment(CENTER);setFont(fuente(Font.BOLD,12));String situacion=situacion((java.sql.Date)t.getValueAt(row,2),(java.sql.Date)t.getValueAt(row,3),"Activa".equals(v),LocalDate.now());setText(situacion);
    if(!s){setBackground(situacion.equals("Vigente")?new Color(226,244,237):situacion.equals("Programada")?new Color(229,239,251):new Color(240,242,246));setForeground(situacion.equals("Vigente")?GREEN:situacion.equals("Programada")?BLUE:MUTED);}}
   else setHorizontalAlignment(LEFT);return this;
  }});
  historial.add(scroll(table),BorderLayout.CENTER);cuerpo.add(historial,BorderLayout.CENTER);add(cuerpo,BorderLayout.CENTER);
  JPanel pie=tarjeta(Color.WHITE,BORDER,14);pie.setLayout(new BorderLayout(6,0));pie.setBorder(new EmptyBorder(7,10,7,10));pie.add(aviso,BorderLayout.CENTER);
  JPanel acciones=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));acciones.setOpaque(false);JButton close=boton("Cerrar",null,GRAY);acciones.add(actualizar);acciones.add(cambiar);acciones.add(crear);acciones.add(close);pie.add(acciones,BorderLayout.EAST);add(pie,BorderLayout.SOUTH);
  crear.addActionListener(e->create());cambiar.addActionListener(e->toggle());actualizar.addActionListener(e->reload());close.addActionListener(e->cerrar.run());
  productList.addListSelectionListener(e->{if(!e.getValueIsAdjusting())updateStockInfo();});table.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())habilitar();});
  timer.setRepeats(false);search.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){timer.restart();}public void removeUpdate(DocumentEvent e){timer.restart();}public void changedUpdate(DocumentEvent e){timer.restart();}});
  search.addActionListener(e->filter());updateDates();reload();
 }
 private static JPanel indicador(String titulo,JLabel dato,Color color){JPanel p=tarjeta(color,null,12);p.setLayout(new BorderLayout(0,1));p.setBorder(new EmptyBorder(8,10,8,10));p.add(texto(titulo,12,Font.BOLD,MUTED),BorderLayout.NORTH);p.add(dato,BorderLayout.CENTER);return p;}
 static String situacion(java.sql.Date desde,java.sql.Date hasta,boolean activo,LocalDate hoy){if(!activo)return "Desactivada";if(desde!=null&&hoy.isBefore(desde.toLocalDate()))return "Programada";if(hasta!=null&&hoy.isAfter(hasta.toLocalDate()))return "Vencida";return "Vigente";}
 static String pares(BigDecimal stock){return stock.max(BigDecimal.ZERO).divideToIntegralValue(new BigDecimal("2")).stripTrailingZeros().toPlainString();}
 private void habilitar(){crear.setEnabled(listo&&!busy&&stockConsultado&&productList.getSelectedValue()!=null&&!endDate.isBefore(startDate));actualizar.setEnabled(!busy);int r=table.getSelectedRow();if(r>=table.getRowCount())r=-1;cambiar.setEnabled(listo&&!busy&&r>=0);cambiar.setText(r>=0&&"Activa".equals(table.getValueAt(r,4))?"Desactivar":"Activar");}
 private void updateDates(){DateTimeFormatter f=DateTimeFormatter.ofPattern("dd/MM/yyyy");start.setText(startDate.format(f));end.setText(endDate.format(f));aviso.setText(endDate.isBefore(startDate)?"La fecha final no puede ser anterior al inicio.":"Seleccioná una promoción para cambiar su estado.");aviso.setForeground(endDate.isBefore(startDate)?RED:MUTED);habilitar();}
 private void filter(){timer.stop();if(!listo||busy)return;Product selected=productList.getSelectedValue();String q=search.getText().trim().toLowerCase(Locale.ROOT);ArrayList<Product> found=new ArrayList<>();int total=0;
  for(Product p:catalog)if(p.index.contains(q)){total++;if(found.size()<100)found.add(p);}
  productList.setListData(found.toArray(Product[]::new));if(selected!=null)for(int i=0;i<found.size();i++)if(found.get(i).id==selected.id){productList.setSelectedIndex(i);break;}
  coincidencias.setText(total>100?String.format(Locale.forLanguageTag("es-AR"),"100 de %,d coincidencias · afiná la búsqueda",total):String.format(Locale.forLanguageTag("es-AR"),"%,d coincidencias",total));
  updateStockInfo();
 }
 private void updateStockInfo(){Product p=productList.getSelectedValue();String n=p==null?"Seleccioná un artículo de la lista":p.name;elegido.setText(n.length()>46?n.substring(0,43)+"…":n);elegido.setToolTipText(n);
  if(p==null||!stockConsultado){stockInfo.setText("—");pairsInfo.setText("—");}else{BigDecimal qty=stocks.getOrDefault(p.id,BigDecimal.ZERO);stockInfo.setText(qty.stripTrailingZeros().toPlainString());stockInfo.setForeground(qty.signum()<=0?RED:BLUE);pairsInfo.setText(pares(qty));}habilitar();
 }
 static Datos consultar()throws SQLException{
  Map<Integer,BigDecimal> stocks=new HashMap<>();boolean stockOk=false;List<Product> cat=new ArrayList<>();List<Object[]> promos=new ArrayList<>();
  try(Connection cn=conexion.getConexion()){
   try(PreparedStatement ps=cn.prepareStatement("SELECT sp.id_producto, COALESCE(SUM(sp.cantidad),0) FROM stock_producto sp JOIN deposito d ON d.id_deposito=sp.id_deposito WHERE d.activo=1 GROUP BY sp.id_producto");ResultSet rs=ps.executeQuery()){while(rs.next())stocks.put(rs.getInt(1),rs.getBigDecimal(2));stockOk=true;}catch(SQLException ex){System.err.println("Stock promociones: "+ex.getMessage());}
   try(PreparedStatement ps=cn.prepareStatement("SELECT id_producto,nombre,codigo,COALESCE(codigo_barra,'') FROM producto WHERE activo=1 AND es_pesable=0 ORDER BY nombre");ResultSet rs=ps.executeQuery()){while(rs.next())cat.add(new Product(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4)));}
   try(PreparedStatement ps=cn.prepareStatement("SELECT pr.id_promocion,p.nombre,pr.fecha_inicio,pr.fecha_fin,pr.activo FROM promocion_2x1 pr JOIN producto p ON p.id_producto=pr.id_producto ORDER BY pr.id_promocion DESC");ResultSet rs=ps.executeQuery()){while(rs.next())promos.add(new Object[]{rs.getInt(1),rs.getString(2),rs.getDate(3),rs.getDate(4),rs.getBoolean(5)?"Activa":"Inactiva"});}
  }return new Datos(List.copyOf(cat),Map.copyOf(stocks),stockOk,List.copyOf(promos));
 }
 private void reload(){if(busy)return;busy=true;listo=false;estado.setText("Cargando catálogo…");estado.setForeground(CYAN);productList.setEnabled(false);table.setEnabled(false);habilitar();
  new SwingWorker<Datos,Void>(){protected Datos doInBackground()throws Exception{return proveedor.call();}
   protected void done(){try{Datos d=get();catalog=d.productos;stocks=d.stocks;stockConsultado=d.stockConsultado;model.setDataVector(d.promos.toArray(Object[][]::new),new Object[]{"ID","Producto","Desde","Hasta","Estado"});int[] widths={55,340,110,110,140};for(int i=0;i<5;i++)table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);table.getColumnModel().getColumn(0).setMaxWidth(70);
    listo=true;estado.setText(stockConsultado?"Catálogo disponible":"Stock no disponible");if(!stockConsultado)estado.setForeground(new Color(255,199,147));}
    catch(Exception ex){estado.setText("Error de carga");estado.setForeground(new Color(255,199,147));aviso.setText("No se pudo actualizar. Reintentá.");System.err.println("Promociones: "+ex.getMessage());}
    finally{busy=false;productList.setEnabled(listo);table.setEnabled(listo);filter();habilitar();}
   }
  }.execute();
 }
    /** Calendario propio con Java Swing: no requiere JCalendar ni librerías adicionales. */
    private void chooseDate(LocalDate initial,java.util.function.Consumer<LocalDate> chosen){JDialog dlg=new JDialog(SwingUtilities.getWindowAncestor(this),"Seleccionar fecha",Dialog.ModalityType.APPLICATION_MODAL);dlg.setIconImages(util.ConfiguracionVisual.iconosVentana());dlg.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);dlg.setLayout(new BorderLayout(8,8));dlg.getContentPane().setBackground(Color.WHITE);
        final YearMonth[] month={YearMonth.from(initial)};JPanel top=new JPanel(new BorderLayout());top.setBackground(Color.WHITE);top.setBorder(new EmptyBorder(12,12,5,12));JLabel monthLabel=texto("",13,Font.BOLD,INK);JButton prev=boton("‹",null,BLUE),next=boton("›",null,BLUE);top.add(prev,BorderLayout.WEST);top.add(monthLabel,BorderLayout.CENTER);top.add(next,BorderLayout.EAST);monthLabel.setHorizontalAlignment(SwingConstants.CENTER);dlg.add(top,BorderLayout.NORTH);
        JPanel grid=new JPanel(new GridLayout(0,7,4,4));grid.setBackground(Color.WHITE);grid.setBorder(new EmptyBorder(8,12,12,12));dlg.add(grid,BorderLayout.CENTER);
        Runnable redraw=()->{grid.removeAll();monthLabel.setText(month[0].getMonth().getDisplayName(java.time.format.TextStyle.FULL,new Locale("es","AR")).toUpperCase(new Locale("es","AR"))+" "+month[0].getYear());for(String day:new String[]{"L","M","X","J","V","S","D"}){JLabel l=texto(day,12,Font.BOLD,INK);l.setHorizontalAlignment(SwingConstants.CENTER);grid.add(l);}int offset=month[0].atDay(1).getDayOfWeek().getValue()-1;for(int i=0;i<offset;i++)grid.add(new JLabel());for(int day=1;day<=month[0].lengthOfMonth();day++){final LocalDate date=month[0].atDay(day);JButton d=new JButton(String.valueOf(day));d.setFont(new Font("Segoe UI",Font.PLAIN,13));d.setBackground(date.equals(initial)?new Color(207,230,255):Color.WHITE);d.setForeground(NAVY);d.setFocusPainted(false);d.addActionListener(e->{chosen.accept(date);dlg.dispose();});grid.add(d);}grid.revalidate();grid.repaint();};prev.addActionListener(e->{month[0]=month[0].minusMonths(1);redraw.run();});next.addActionListener(e->{month[0]=month[0].plusMonths(1);redraw.run();});redraw.run();dlg.setSize(390,360);dlg.setLocationRelativeTo(this);dlg.setVisible(true);}

    private void create(){if(!listo||busy)return;filter();Product p=productList.getSelectedValue();if(p==null){JOptionPane.showMessageDialog(this,"Buscá y seleccioná un producto.");return;}if(!stockConsultado){JOptionPane.showMessageDialog(this,"No se pudo consultar el stock. Verificá los depósitos antes de crear la promoción.");return;}
        if(stocks.getOrDefault(p.id,java.math.BigDecimal.ZERO).compareTo(new java.math.BigDecimal("2"))<0){
            int confirm=JOptionPane.showConfirmDialog(this,"El producto tiene menos de 2 unidades disponibles. ¿Querés registrar la promoción de todos modos?","Stock insuficiente",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);
            if(confirm!=JOptionPane.YES_OPTION)return;
        }
        if(endDate.isBefore(startDate)){JOptionPane.showMessageDialog(this,"La fecha de fin debe ser igual o posterior a la de inicio.");return;}
        try(Connection cn=conexion.getConexion()){try(PreparedStatement ps=cn.prepareStatement("SELECT COUNT(*) FROM promocion_2x1 WHERE id_producto=? AND activo=1 AND fecha_inicio<=? AND fecha_fin>=?")){ps.setInt(1,p.id);ps.setDate(2,java.sql.Date.valueOf(endDate));ps.setDate(3,java.sql.Date.valueOf(startDate));try(ResultSet r=ps.executeQuery()){r.next();if(r.getInt(1)>0){JOptionPane.showMessageDialog(this,"Ya existe una promoción activa superpuesta para este producto.");return;}}}try(PreparedStatement ps=cn.prepareStatement("INSERT INTO promocion_2x1(id_producto,fecha_inicio,fecha_fin,activo) VALUES(?,?,?,1)")){ps.setInt(1,p.id);ps.setDate(2,java.sql.Date.valueOf(startDate));ps.setDate(3,java.sql.Date.valueOf(endDate));ps.executeUpdate();}reload();JOptionPane.showMessageDialog(this,"Promoción registrada correctamente.");}catch(SQLException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Serena Soft",JOptionPane.ERROR_MESSAGE);}}
    private void toggle(){if(!listo||busy)return;int row=table.getSelectedRow();if(row<0){JOptionPane.showMessageDialog(this,"Seleccioná una promoción.");return;}int id=(Integer)table.getValueAt(row,0);boolean active="Activa".equals(table.getValueAt(row,4));try(Connection cn=conexion.getConexion();PreparedStatement ps=cn.prepareStatement("UPDATE promocion_2x1 SET activo=? WHERE id_promocion=?")){ps.setBoolean(1,!active);ps.setInt(2,id);ps.executeUpdate();reload();}catch(SQLException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Serena Soft",JOptionPane.ERROR_MESSAGE);}}

}
