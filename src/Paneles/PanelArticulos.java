package Paneles;

import Configuracion.conexion;
import Dialogos.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.border.EmptyBorder;
import static util.CatalogoVisual.*;

/** Catálogo real, edición y baja lógica. Mantiene los mismos diálogos y SQL comercial. */
public class PanelArticulos extends JPanel {
    private final Modelo modelo=new Modelo();
    private final JTable tabla=new JTable(modelo){
        @Override public String getToolTipText(java.awt.event.MouseEvent e){
            int r=rowAtPoint(e.getPoint()),c=columnAtPoint(e.getPoint());return r<0||c<0?null:formato(getValueAt(r,c),convertColumnIndexToModel(c));
        }
    };
    private final JTextField buscar=new JTextField();
    private final JComboBox<String> categoria=new JComboBox<>(),estado=new JComboBox<>(new String[]{"Todos","Activos","Inactivos"});
    private final JLabel resumen=texto("Cargando catálogo…",13,Font.BOLD,INK), seleccion=texto("Seleccioná un artículo para editarlo",12,Font.PLAIN,MUTED),
        estadoCarga=texto("Cargando…",12,Font.PLAIN,CYAN);
    private final JButton editar=boton("Editar", "guardar",BLUE), cambiar=boton("Desactivar",null,RED),
        actualizar=boton("Actualizar","volver",GRAY);
    private final TableRowSorter<Modelo> sorter=new TableRowSorter<>(modelo);
    private final javax.swing.Timer filtroTimer=new javax.swing.Timer(160,e->filtrar());
    private final NumberFormat dinero=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private final NumberFormat cantidades=NumberFormat.getNumberInstance(Locale.forLanguageTag("es-AR"));
    private final Callable<CatalogoArticulos> proveedor;
    private boolean cargando,repetir,actualizando,cargaValida,huboDatos;
    public PanelArticulos(){this(CatalogoArticulos::consultar);}
    PanelArticulos(Callable<CatalogoArticulos> proveedor){
        this.proveedor=proveedor;cantidades.setMaximumFractionDigits(20);
        construir();eventos();recargar();
    }
    private void construir(){
        setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new EmptyBorder(10,14,10,14));
        JPanel arriba=new JPanel(new BorderLayout(0,9));arriba.setOpaque(false);
        arriba.add(encabezado("Gestión de artículos","Catálogo comercial · precios, existencias y promociones","productos",estadoCarga),BorderLayout.NORTH);
        JPanel filtros=tarjeta(Color.WHITE,BORDER,14);filtros.setLayout(new GridBagLayout());filtros.setBorder(new EmptyBorder(9,12,11,12));
        GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(0,0,0,9);
        campo(buscar,"Buscar por nombre, código interno, código de barras o referencia del proveedor");
        combo(categoria,172);combo(estado,102);
        g.gridx=0;g.weightx=1;filtros.add(campoConTitulo("Buscar artículo",buscar),g);
        g.gridx++;g.weightx=0;filtros.add(campoConTitulo("Categoría",categoria),g);
        g.gridx++;filtros.add(campoConTitulo("Estado",estado),g);
        g.gridx++;g.anchor=GridBagConstraints.SOUTH;JButton limpiar=boton("Limpiar",null,GRAY);filtros.add(limpiar,g);
        g.gridx++;JButton vincular=boton("Vincular envase","productos",BLUE);filtros.add(vincular,g);
        g.gridx++;g.insets=new Insets(0,0,0,0);JButton etiquetas=boton("Imprimir etiquetas","impresion",GREEN);filtros.add(etiquetas,g);
        arriba.add(filtros,BorderLayout.CENTER);add(arriba,BorderLayout.NORTH);
        limpiar.addActionListener(e->{actualizando=true;try{buscar.setText("");if(categoria.getItemCount()>0)categoria.setSelectedIndex(0);estado.setSelectedIndex(0);}finally{actualizando=false;}filtrar();});
        vincular.addActionListener(e->{new DialogoAsignarCodigo(SwingUtilities.getWindowAncestor(this),"").setVisible(true);recargar();});
        // El diálogo de etiquetas únicamente lee e imprime: no volver a consultar todo el catálogo al cerrarlo.
        etiquetas.addActionListener(e->new DialogoEtiquetas(SwingUtilities.getWindowAncestor(this)).setVisible(true));

        tabla(tabla,31);tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowSorter(sorter);
        // Identidad interna y referencias continúan en el modelo para búsqueda/edición.
        for(int idx:new int[]{9,1,0})tabla.removeColumn(tabla.getColumnModel().getColumn(idx));
        int[] widths={160,325,155,115,115,82,92};int[] min={115,175,100,95,95,60,78};
        for(int i=0;i<widths.length;i++){TableColumn c=tabla.getColumnModel().getColumn(i);c.setPreferredWidth(widths[i]);c.setMinWidth(min[i]);}
        DefaultTableCellRenderer r=new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int col){
                super.getTableCellRendererComponent(t,v,sel,focus,row,col);colorFila(this,t,sel,row);
                int mc=t.convertColumnIndexToModel(col);setText(formato(v,mc));setHorizontalAlignment(mc>=5&&mc<=7?RIGHT:mc==8?CENTER:LEFT);
                if(mc==8){
                    setFont(fuente(Font.BOLD,12));
                    if(!sel){boolean activo="Activo".equals(v);setBackground(activo?new Color(227,243,237):new Color(250,231,231));setForeground(activo?GREEN:RED);}
                }else if(mc==6){setFont(fuente(Font.BOLD,13));}
                else if(mc==2&&!sel){setForeground(BLUE);}
                return this;
            }
        };
        tabla.setDefaultRenderer(Object.class,r);tabla.setDefaultRenderer(String.class,r);tabla.setDefaultRenderer(BigDecimal.class,r);
        JPanel marco=tarjeta(Color.WHITE,BORDER,14);marco.setLayout(new BorderLayout(0,6));marco.setBorder(new EmptyBorder(8,9,9,9));
        JPanel banda=new JPanel(new BorderLayout());banda.setOpaque(false);resumen.setBorder(new EmptyBorder(1,3,2,0));banda.add(resumen,BorderLayout.WEST);
        marco.add(banda,BorderLayout.NORTH);marco.add(scroll(tabla),BorderLayout.CENTER);add(marco,BorderLayout.CENTER);

        JPanel pie=tarjeta(Color.WHITE,BORDER,14);pie.setLayout(new BorderLayout(8,0));pie.setBorder(new EmptyBorder(9,12,9,12));
        pie.add(seleccion,BorderLayout.CENTER);
        JPanel acciones=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));acciones.setOpaque(false);
        JButton promos=boton("Promociones 2 × 1",null,new Color(105,77,151)),nuevo=boton("+ Nuevo artículo",null,GREEN);
        for(JButton b:new JButton[]{promos,nuevo,editar,cambiar,actualizar})acciones.add(b);
        pie.add(acciones,BorderLayout.EAST);add(pie,BorderLayout.SOUTH);
        nuevo.addActionListener(e->{Window w=SwingUtilities.getWindowAncestor(this);DialogoNuevoArticulo d=new DialogoNuevoArticulo(w);d.setLocationRelativeTo(w);d.setVisible(true);if(d.isGuardado())recargar();});
        editar.addActionListener(e->{Integer id=idSeleccionado();if(id==null)return;DialogoEditarArticulo d=new DialogoEditarArticulo(SwingUtilities.getWindowAncestor(this),id);d.setVisible(true);if(d.isGuardado())recargar();});
        cambiar.addActionListener(e->cambiarEstado());actualizar.addActionListener(e->recargar());
        promos.addActionListener(e->{new DialogoPromociones(SwingUtilities.getWindowAncestor(this)).setVisible(true);recargar();});
        actualizarBotones();
    }
    private String formato(Object v,int c){
        if(v==null)return "—";
        if(v instanceof BigDecimal b)return c==5||c==6?dinero.format(b):cantidades.format(b);
        return String.valueOf(v);
    }
    private void eventos(){
        filtroTimer.setRepeats(false);
        buscar.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){f();}public void removeUpdate(DocumentEvent e){f();}public void changedUpdate(DocumentEvent e){f();}void f(){if(!actualizando)filtroTimer.restart();}});
        buscar.addActionListener(e->filtrar());categoria.addActionListener(e->filtrar());estado.addActionListener(e->filtrar());
        tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())actualizarBotones();});
        tabla.addMouseListener(new java.awt.event.MouseAdapter(){@Override public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2&&tabla.rowAtPoint(e.getPoint())>=0)editar.doClick();}});
    }
    private CatalogoArticulos.Fila filaSeleccionada(){int r=tabla.getSelectedRow();return r<0?null:modelo.filas.get(tabla.convertRowIndexToModel(r));}
    private Integer idSeleccionado(){
        if(filtroTimer.isRunning())filtrar();if(cargando||!cargaValida)return null;
        CatalogoArticulos.Fila f=filaSeleccionada();if(f==null){JOptionPane.showMessageDialog(this,"Seleccioná primero un artículo.");return null;}return f.id();
    }
    private void actualizarBotones(){
        CatalogoArticulos.Fila f=filaSeleccionada();
        boolean ok=!cargando&&cargaValida&&f!=null;
        editar.setEnabled(ok);cambiar.setEnabled(ok);actualizar.setEnabled(!cargando);
        cambiar.setText(f!=null&&"Inactivo".equals(f.estado())?"Reactivar":"Desactivar");
        String n=f==null?"Seleccioná un artículo para editarlo":f.nombre();
        seleccion.setText(n!=null&&n.length()>48?n.substring(0,45)+"…":n);seleccion.setToolTipText(n);
    }
    public final void recargar(){
        if(!SwingUtilities.isEventDispatchThread()){SwingUtilities.invokeLater(this::recargar);return;}
        if(cargando){repetir=true;return;}
        CatalogoArticulos.Fila anterior=filaSeleccionada();Integer previo=anterior==null?null:anterior.id();
        cargando=true;tabla.setEnabled(false);estadoCarga.setText("Cargando catálogo…");estadoCarga.setForeground(CYAN);actualizarBotones();
        new SwingWorker<CatalogoArticulos,Void>(){
            @Override protected CatalogoArticulos doInBackground()throws Exception{return proveedor.call();}
            @Override protected void done(){
                try{
                    CatalogoArticulos datos=get();actualizando=true;Object cat=categoria.getSelectedItem();
                    categoria.removeAllItems();categoria.addItem("Todas");datos.categorias.forEach(categoria::addItem);
                    if(cat!=null&&datos.categorias.contains(cat))categoria.setSelectedItem(cat);
                    tabla.clearSelection();modelo.reemplazar(datos.filas);huboDatos=true;cargaValida=true;
                    actualizando=false;cargando=false;filtrar();
                    if(previo!=null)for(int i=0;i<modelo.getRowCount();i++)if(previo.equals(modelo.getValueAt(i,0))){int vista=tabla.convertRowIndexToView(i);if(vista>=0)tabla.setRowSelectionInterval(vista,vista);break;}
                    estadoCarga.setText("Catálogo actualizado");estadoCarga.setForeground(CYAN);
                }catch(Exception ex){
                    cargaValida=false;estadoCarga.setText(huboDatos?"Sin actualizar · datos anteriores":"No se pudo cargar");estadoCarga.setForeground(new Color(255,199,147));
                    if(!huboDatos)resumen.setText("No se pudo cargar el catálogo");
                    System.err.println("Catálogo: "+ex.getMessage());
                }finally{actualizando=false;cargando=false;tabla.setEnabled(true);actualizarBotones();if(repetir){repetir=false;recargar();}}
            }
        }.execute();
    }
    private void filtrar(){
        filtroTimer.stop();if(cargando||actualizando||!huboDatos)return;
        String q=buscar.getText().trim().toLowerCase(Locale.ROOT),cat=String.valueOf(categoria.getSelectedItem()),est=String.valueOf(estado.getSelectedItem());
        sorter.setRowFilter(new RowFilter<>(){
            @Override public boolean include(Entry<? extends Modelo,? extends Integer> e){
                CatalogoArticulos.Fila f=modelo.filas.get(e.getIdentifier());
                return f.coincide(q)&&("Todas".equals(cat)||cat.equals(f.categoria()))&&("Todos".equals(est)||("Activos".equals(est)?"Activo":"Inactivo").equals(f.estado()));
            }
        });
        resumen.setText(String.format(Locale.forLanguageTag("es-AR"),"%,d visibles  /  %,d artículos",tabla.getRowCount(),modelo.getRowCount()));actualizarBotones();
    }
    private void cambiarEstado(){
        Integer id=idSeleccionado();if(id==null)return;
        CatalogoArticulos.Fila f=filaSeleccionada();boolean activo="Activo".equals(f.estado());String accion=activo?"desactivar":"reactivar";
        if(JOptionPane.showConfirmDialog(this,"¿Querés "+accion+" este artículo?\nNo se borrarán ventas ni movimientos.","Confirmar",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        // Se conserva la misma operación de escritura y confirmación de la versión anterior.
        try(Connection cn=conexion.getConexion();PreparedStatement ps=cn.prepareStatement("UPDATE producto SET activo=? WHERE id_producto=? AND activo=?")){
            ps.setBoolean(1,!activo);ps.setInt(2,id);ps.setBoolean(3,activo);
            if(ps.executeUpdate()!=1)throw new SQLException("El estado del artículo cambió. Actualizá la lista.");
            recargar();
        }catch(SQLException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Error",JOptionPane.ERROR_MESSAGE);}
    }
    private static final class Modelo extends AbstractTableModel{
        final String[] cols={"ID","Código interno","Código de barras","Artículo","Categoría","Costo","Precio","Stock","Estado","Referencias proveedor"};
        List<CatalogoArticulos.Fila> filas=List.of();
        void reemplazar(List<CatalogoArticulos.Fila> f){filas=f;fireTableDataChanged();}
        @Override public int getRowCount(){return filas.size();} @Override public int getColumnCount(){return cols.length;}
        @Override public String getColumnName(int c){return cols[c];}
        @Override public Class<?> getColumnClass(int c){return c==0?Integer.class:c>=5&&c<=7?BigDecimal.class:String.class;}
        @Override public Object getValueAt(int r,int c){return filas.get(r).valor(c);}
    }
}
