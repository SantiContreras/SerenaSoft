package Dialogos;
import Configuracion.conexion;
import java.awt.*;
import java.math.*;
import java.sql.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import static util.CatalogoVisual.*;

/** Ficha de edición RC65. Lectura asíncrona; conserva las reglas de escritura. */
final class PanelEditarArticulo extends JPanel {
 private final int id; boolean guardado; private boolean listo;
 private final Runnable cerrar;
 final JButton guardar=boton("Guardar cambios","guardar",GREEN);
 private final JLabel estado=texto("Cargando ficha…",12,Font.PLAIN,CYAN);
 private final JLabel aviso=texto("La ficha se está consultando.",12,Font.PLAIN,MUTED);
 final JTextField codigo=new JTextField(),barra=new JTextField(),interno=new JTextField(),nombre=new JTextField(),descripcion=new JTextField(),ubicacion=new JTextField(),costo=new JTextField(),precio=new JTextField(),minimo=new JTextField(),factor=new JTextField();
 final JComboBox<Item> categoria=new JComboBox<>(),rubro=new JComboBox<>(),marca=new JComboBox<>(),iva=new JComboBox<>(),compra=new JComboBox<>(),venta=new JComboBox<>();
 final JCheckBox activo=new JCheckBox("Activo"),controla=new JCheckBox("Controla stock"),sinStock=new JCheckBox("Permite venta sin stock"),pesable=new JCheckBox("Pesable"),descuento=new JCheckBox("Permite descuentos");
 record Item(Integer id,String nombre){public String toString(){return nombre;}}
 record Datos(List<Item> rubros,List<Item> categorias,List<Item> marcas,List<Item> ivas,List<Item> unidades,String[] valores,int[] ids,boolean[] checks){}
 private final JTextField[] campos={codigo,barra,interno,nombre,descripcion,ubicacion,costo,precio,minimo,factor};
 private final java.util.List<JComboBox<Item>> combos=List.of(rubro,categoria,marca,iva,compra,venta);
 private final JCheckBox[] flags={activo,controla,sinStock,pesable,descuento};
 PanelEditarArticulo(int id,Callable<Datos> proveedor,Runnable cerrar){
  this.id=id;this.cerrar=cerrar;
  setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new EmptyBorder(12,14,12,14));
  add(encabezado("Editar artículo","Identificación, clasificación y condiciones comerciales","productos",estado),BorderLayout.NORTH);
  for(JTextField f:campos){campo(f,"Editar dato del artículo");f.setPreferredSize(new Dimension(150,29));}
  for(JComboBox<Item> c:combos){combo(c,160);c.setPreferredSize(new Dimension(160,29));}
  codigo.setEditable(false);codigo.setBackground(new Color(229,237,245));codigo.setToolTipText("Identificador permanente de Serena Soft. No se modifica.");
  JPanel centro=new JPanel();centro.setLayout(new BoxLayout(centro,BoxLayout.Y_AXIS));centro.setOpaque(false);
  JPanel ids=grid(3);
  agregar(ids,"Nombre comercial *",nombre);agregar(ids,"Código de barras",barra);agregar(ids,"Código Serena Soft · fijo",codigo);
  agregar(ids,"Descripción",descripcion);agregar(ids,"Código interno",interno);agregar(ids,"Ubicación",ubicacion);
  centro.add(seccion("Identificación del artículo","productos",ids));centro.add(Box.createVerticalStrut(5));
  JPanel clas=grid(3);agregar(clas,"Rubro",rubro);agregar(clas,"Categoría",categoria);agregar(clas,"Marca",marca);
  agregar(clas,"IVA",iva);agregar(clas,"Unidad de compra",compra);agregar(clas,"Unidad de venta",venta);
  centro.add(seccion("Clasificación y unidades","comprobantes",clas));centro.add(Box.createVerticalStrut(5));
  JPanel valores=grid(4);agregar(valores,"Factor de conversión",factor);agregar(valores,"Costo unitario ($)",costo);agregar(valores,"Precio de venta ($)",precio);agregar(valores,"Stock mínimo",minimo);
  centro.add(seccion("Precios, conversión y stock mínimo","pagos",valores));centro.add(Box.createVerticalStrut(5));
  JPanel checks=new JPanel(new FlowLayout(FlowLayout.LEFT,12,0));checks.setOpaque(false);
  for(JCheckBox c:flags){c.setOpaque(false);c.setFont(fuente(Font.PLAIN,13));c.setForeground(INK);checks.add(c);}
  centro.add(seccion("Condiciones de operación","seguridad",checks));
  JPanel hoja=new Hoja();hoja.setOpaque(false);hoja.add(centro,BorderLayout.NORTH);JScrollPane sc=new JScrollPane(hoja);sc.setBorder(null);sc.setOpaque(false);sc.getViewport().setOpaque(false);sc.getVerticalScrollBar().setUnitIncrement(18);sc.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);add(sc,BorderLayout.CENTER);
  JPanel pie=tarjeta(Color.WHITE,BORDER,14);pie.setLayout(new BorderLayout(8,0));pie.setBorder(new EmptyBorder(7,10,7,10));pie.add(aviso,BorderLayout.CENTER);
  JPanel acciones=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));acciones.setOpaque(false);
  JButton cancelar=boton("Cancelar",null,GRAY);acciones.add(cancelar);acciones.add(guardar);pie.add(acciones,BorderLayout.EAST);add(pie,BorderLayout.SOUTH);
  cancelar.addActionListener(e->cerrar.run());guardar.addActionListener(e->guardar());habilitar(false);
  new SwingWorker<Datos,Void>(){
   protected Datos doInBackground()throws Exception{return proveedor.call();}
   protected void done(){try{aplicar(get());listo=true;habilitar(true);estado.setText("Ficha disponible");aviso.setText("Guardar no modifica existencias ni el código fijo.");}
    catch(Exception ex){estado.setText("Error de carga");estado.setForeground(new Color(255,199,147));aviso.setText("No se pudo cargar. Cerrá y volvé a intentar.");aviso.setForeground(RED);System.err.println("Editar artículo: "+ex.getMessage());}}
  }.execute();
 }
 private static class Hoja extends JPanel implements Scrollable{
  Hoja(){super(new BorderLayout());}
  public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
  public int getScrollableUnitIncrement(Rectangle r,int o,int d){return 18;}
  public int getScrollableBlockIncrement(Rectangle r,int o,int d){return Math.max(18,r.height-18);}
  public boolean getScrollableTracksViewportWidth(){return true;}
  public boolean getScrollableTracksViewportHeight(){return false;}
 }
 private static JPanel grid(int cols){JPanel p=new JPanel(new GridLayout(0,cols,10,4));p.setOpaque(false);return p;}
 private static void agregar(JPanel p,String label,JComponent c){JPanel f=new JPanel(new BorderLayout(0,2));f.setOpaque(false);JLabel l=texto(label,12,Font.BOLD,INK);l.setLabelFor(c);f.add(l,BorderLayout.NORTH);f.add(c,BorderLayout.CENTER);p.add(f);}
 private static JPanel seccion(String titulo,String icon,JPanel contenido){
  JPanel p=tarjeta(Color.WHITE,BORDER,12);p.setLayout(new BorderLayout(0,3));p.setBorder(new EmptyBorder(5,11,5,11));
  JLabel l=texto(titulo,13,Font.BOLD,BLUE);l.setIcon(util.ConfiguracionVisual.icono(icon,16,BLUE));l.setIconTextGap(6);p.add(l,BorderLayout.NORTH);p.add(contenido,BorderLayout.CENTER);
  p.setAlignmentX(LEFT_ALIGNMENT);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,p.getPreferredSize().height));return p;
 }
 private void habilitar(boolean b){for(JTextField f:campos)f.setEnabled(b);for(JComboBox<Item> c:combos)c.setEnabled(b);for(JCheckBox c:flags)c.setEnabled(b);guardar.setEnabled(b);}
 private void aplicar(Datos d){List<List<Item>> listas=List.of(d.rubros,d.categorias,d.marcas,d.ivas,d.unidades,d.unidades);
  for(int i=0;i<combos.size();i++){JComboBox<Item> c=combos.get(i);c.setModel(new DefaultComboBoxModel<>(listas.get(i).toArray(Item[]::new)));elegir(c,d.ids[i]);}
  for(int i=0;i<campos.length;i++)campos[i].setText(d.valores[i]);for(int i=0;i<flags.length;i++)flags[i].setSelected(d.checks[i]);
 }
 private static List<Item> leerCombo(Connection cn,String sql)throws SQLException{List<Item> l=new ArrayList<>();l.add(new Item(null,"Sin asignar"));try(PreparedStatement p=cn.prepareStatement(sql);ResultSet r=p.executeQuery()){while(r.next())l.add(new Item(r.getInt(1),r.getString(2)));}return List.copyOf(l);}
 private static void elegir(JComboBox<Item> c,int id){for(int i=0;i<c.getItemCount();i++)if(Objects.equals(c.getItemAt(i).id,id==0?null:id)){c.setSelectedIndex(i);return;}}
 private static Integer seleccionado(JComboBox<Item> c){Item i=(Item)c.getSelectedItem();return i==null?null:i.id;}
 static Datos consultar(int id)throws SQLException{try(Connection cn=conexion.getConexion()){
  var ru=leerCombo(cn,"SELECT id_rubro,nombre FROM rubro ORDER BY nombre");var ca=leerCombo(cn,"SELECT id_categoria,nombre FROM categoria ORDER BY nombre");var ma=leerCombo(cn,"SELECT id_marca,nombre FROM marca ORDER BY nombre");var iv=leerCombo(cn,"SELECT id_iva,nombre FROM tipo_iva ORDER BY nombre");var un=leerCombo(cn,"SELECT id_unidad,nombre FROM unidad_medida ORDER BY nombre");
  try(PreparedStatement ps=cn.prepareStatement("SELECT * FROM producto WHERE id_producto=?")){ps.setInt(1,id);try(ResultSet r=ps.executeQuery()){if(!r.next())throw new SQLException("El artículo no existe.");
   String[] v=new String[10];String[] col={"codigo","codigo_barra","codigo_interno","nombre","descripcion","ubicacion","precio_compra","precio_venta","stock_minimo","factor_conversion"};
   for(int i=0;i<col.length;i++)v[i]=i<6?r.getString(col[i]):r.getBigDecimal(col[i]).toPlainString();
   int[] ids={r.getInt("id_rubro"),r.getInt("id_categoria"),r.getInt("id_marca"),r.getInt("id_iva"),r.getInt("id_unidad_compra"),r.getInt("id_unidad_venta")};
   boolean[] ck={r.getBoolean("activo"),r.getBoolean("controla_stock"),r.getBoolean("permite_venta_sin_stock"),r.getBoolean("es_pesable"),r.getBoolean("permite_descuento")};
   return new Datos(ru,ca,ma,iv,un,v,ids,ck);
  }}
 }}
 private static void nullable(PreparedStatement p,int n,Integer id)throws SQLException{if(id==null)p.setNull(n,Types.INTEGER);else p.setInt(n,id);}
 private static void textoSql(PreparedStatement p,int n,String s)throws SQLException{if(s==null||s.isBlank())p.setNull(n,Types.VARCHAR);else p.setString(n,s.trim());}
 private void guardar(){if(!listo)return;try{
 if(nombre.getText().isBlank())throw new Exception("El nombre es obligatorio.");BigDecimal pc=new BigDecimal(costo.getText().trim().replace(',','.')),pv=new BigDecimal(precio.getText().trim().replace(',','.')),min=new BigDecimal(minimo.getText().trim().replace(',','.')),fc=new BigDecimal(factor.getText().trim().replace(',','.'));
 if(pc.signum()<0||pv.signum()<0||min.signum()<0||fc.signum()<=0)throw new Exception("Precios y stock mínimo deben ser positivos o cero; factor mayor que cero.");if(pc.scale()>2||pv.scale()>2||min.scale()>3||fc.scale()>4)throw new Exception("Revisá los decimales de importes, mínimo o factor.");
 if(seleccionado(compra)==null||seleccionado(venta)==null)throw new Exception("Seleccioná unidades de compra y venta.");
 try(Connection cn=conexion.getConexion()){cn.setAutoCommit(false);try{
 // Impedir cambiar unidades si existen movimientos/presentaciones que dependen de ellas.
 try(PreparedStatement check=cn.prepareStatement("SELECT id_unidad_compra,id_unidad_venta,factor_conversion FROM producto WHERE id_producto=? FOR UPDATE")){check.setInt(1,id);try(ResultSet r=check.executeQuery()){if(!r.next())throw new SQLException("Artículo inexistente.");boolean unidadesCambiadas=!Objects.equals(r.getInt(1),seleccionado(compra))||!Objects.equals(r.getInt(2),seleccionado(venta))||r.getBigDecimal(3).compareTo(fc)!=0;if(unidadesCambiadas){try(PreparedStatement mov=cn.prepareStatement("SELECT (SELECT COUNT(*) FROM producto_presentacion WHERE id_producto=?) + (SELECT COUNT(*) FROM stock_producto WHERE id_producto=?)")){mov.setInt(1,id);mov.setInt(2,id);try(ResultSet m=mov.executeQuery()){m.next();if(m.getLong(1)>0)throw new SQLException("Este artículo tiene presentaciones o existencias. Para proteger la conversión histórica, no se pueden cambiar sus unidades/factor desde Editar. Utilizá la gestión de presentaciones.");}}}}}
 String sql="UPDATE producto SET codigo_interno=?,codigo_barra=?,nombre=?,descripcion=?,ubicacion=?,id_rubro=?,id_categoria=?,id_marca=?,id_iva=?,id_unidad_compra=?,id_unidad_venta=?,factor_conversion=?,precio_compra=?,precio_venta=?,margen_porcentaje=?,stock_minimo=?,activo=?,controla_stock=?,permite_venta_sin_stock=?,es_pesable=?,permite_descuento=? WHERE id_producto=?";
 try(PreparedStatement p=cn.prepareStatement(sql)){textoSql(p,1,interno.getText());textoSql(p,2,barra.getText());p.setString(3,nombre.getText().trim());textoSql(p,4,descripcion.getText());textoSql(p,5,ubicacion.getText());nullable(p,6,seleccionado(rubro));nullable(p,7,seleccionado(categoria));nullable(p,8,seleccionado(marca));nullable(p,9,seleccionado(iva));nullable(p,10,seleccionado(compra));nullable(p,11,seleccionado(venta));p.setBigDecimal(12,fc);p.setBigDecimal(13,pc);p.setBigDecimal(14,pv);p.setBigDecimal(15,pc.signum()==0?BigDecimal.ZERO:pv.subtract(pc).multiply(new BigDecimal("100")).divide(pc,2,RoundingMode.HALF_UP));p.setBigDecimal(16,min);p.setBoolean(17,activo.isSelected());p.setBoolean(18,controla.isSelected());p.setBoolean(19,sinStock.isSelected());p.setBoolean(20,pesable.isSelected());p.setBoolean(21,descuento.isSelected());p.setInt(22,id);if(p.executeUpdate()!=1)throw new SQLException("No se actualizó el artículo.");}
 cn.commit();guardado=true;JOptionPane.showMessageDialog(this,"Artículo actualizado correctamente.");cerrar.run();}catch(Exception ex){cn.rollback();throw ex;}finally{cn.setAutoCommit(true);}}
 }catch(Exception ex){JOptionPane.showMessageDialog(this,"No se pudo guardar:\n"+ex.getMessage(),"Serena Soft",JOptionPane.ERROR_MESSAGE);}}

}
