package Dialogos;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.Producto;
import services.ProductoService;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import Dao.DepositoDao;
import Dao.StockProductoDao;
import model.Deposito;

public class DialogoBuscarProducto extends JDialog {

    private JTextField txtBuscar;
    private final JLabel estadoCarga = new JLabel("Cargando catálogo…");
    private boolean listo;
    private final javax.swing.Timer filtroTimer = new javax.swing.Timer(150, e -> filtrar());
    private final java.util.Map<Integer,String[]> indice = new java.util.HashMap<>();
    private JButton btnBuscar;
    private final JLabel detalleNombre = new JLabel("Seleccioná un producto");
    private final JLabel detallePrecio = new JLabel("—");
    private final JLabel detalleStock = new JLabel("—");
    private final java.text.NumberFormat moneda = java.text.NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("es-AR"));
    private JButton btnCancelar;
    private JButton btnAgregar;

    private JTable tablaProductos;
    private DefaultTableModel modeloTabla;

    private boolean seleccionado = false;

    private String codigoSeleccionado;
    private String productoSeleccionado;
    private double precioSeleccionado;
    private double stockSeleccionado;

    private final Color AZUL_OSCURO
            = new Color(15, 50, 110);

    private final Color AZUL
            = new Color(25, 70, 145);

    private final Color VERDE
            = new Color(25, 135, 84);

    private final Color GRIS
            = new Color(110, 120, 135);

    private final Color FONDO
            = new Color(245, 247, 250);

    private final Color BORDE
            = new Color(215, 222, 232);

    //==========================================================
// SERVICIOS Y DATOS
//==========================================================
    private final ProductoService productoService
            = new ProductoService();

    private final StockProductoDao stockProductoDao
            = new StockProductoDao();

    private final DepositoDao depositoDao
            = new DepositoDao();

    private Deposito depositoPrincipal;
    private final java.util.Map<Integer,BigDecimal> stockCache = new java.util.HashMap<>();
    private final java.util.Map<Integer,String> promociones = new java.util.HashMap<>();

    private List<Producto> productosActivos
            = new ArrayList<>();

    private Producto objetoProductoSeleccionado;

    public DialogoBuscarProducto(Window parent) {

        this(parent, new DepositoDao().buscarPrincipal());
    }

    public DialogoBuscarProducto(Window parent, Deposito deposito) {
        super(parent);
        this.depositoPrincipal = deposito;

        inicializarComponentes();
        construirDialogo();
        configurarEventos();
        filtroTimer.setRepeats(false);
        cargarProductos();

        setTitle("Buscar Producto");
        setModal(true);

        setSize(
                new Dimension(
                        1120,
                        650
                )
        );

        setMinimumSize(
                new Dimension(
                        850,
                        500
                )
        );

        // Estilos locales: no alterar los botones de otros módulos.
        Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1120, area.width-24), Math.min(650, area.height-24));
        setLocationRelativeTo(parent);
        setResizable(true);
        SwingUtilities.invokeLater(() -> txtBuscar.requestFocusInWindow());
    }

    private void inicializarComponentes() {

        txtBuscar
                = new JTextField();

        btnBuscar
                = crearBoton(
                        "Buscar",
                        AZUL,
                        100
                );

        btnCancelar
                = crearBoton(
                        "Cancelar",
                        GRIS,
                        120
                );

        btnAgregar
                = crearBoton(
                        "Agregar · Enter",
                        VERDE,
                        155
                );

        inicializarTabla();
    }

  //==========================================================
// CARGAR PRODUCTOS ACTIVOS
// Y OBTENER EL DEPÓSITO PRINCIPAL
//==========================================================
private void cargarProductos() {

    btnAgregar.setEnabled(false);
    new SwingWorker<List<Producto>, Void>() {
        @Override protected List<Producto> doInBackground() throws Exception {
            List<Producto> lista = productoService.listarActivos();
            if (depositoPrincipal != null) {
                try (java.sql.Connection cn = Configuracion.conexion.getConexion();
                     java.sql.PreparedStatement ps = cn.prepareStatement(
                         "SELECT id_producto, cantidad FROM stock_producto WHERE id_deposito=?")) {
                    ps.setInt(1, depositoPrincipal.getIdDeposito());
                    try (java.sql.ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) stockCache.put(rs.getInt(1), rs.getBigDecimal(2));
                    }
                }
            }
            cargarPromociones();
            for (Producto p : lista) indice.put(p.getIdProducto(), new String[]{
                normalizar(p.getCodigo()), normalizar(p.getCodigoInterno()), normalizar(p.getCodigoBarra()),
                normalizar(p.getNombre()), normalizar(p.getMarca()==null?null:p.getMarca().getNombre()),
                normalizar(p.getCategoria()==null?null:p.getCategoria().getNombre())});
            return lista;
        }
        @Override protected void done() {
            if (!isDisplayable()) return;
            try { productosActivos = get(); listo = true; filtrar(); }
            catch (Exception ex) { estadoCarga.setText("Error al cargar catálogo. Cerrá y reintentá.");
                System.err.println(ex); }
        }
    }.execute();
}

//==========================================================
// MOSTRAR PRODUCTOS
//==========================================================
    private void cargarPromociones() {
        promociones.clear();
        String sql = "SELECT id_producto FROM promocion_2x1 WHERE activo=1 AND fecha_inicio<=CURRENT_DATE AND fecha_fin>=CURRENT_DATE";
        try (java.sql.Connection cn=Configuracion.conexion.getConexion();
             java.sql.PreparedStatement ps=cn.prepareStatement(sql);
             java.sql.ResultSet rs=ps.executeQuery()) {
            while(rs.next()) promociones.put(rs.getInt(1), "2 x 1");
        } catch (java.sql.SQLException ex) {
            System.err.println("No se pudieron consultar promociones: " + ex.getMessage());
        }
    }

    private void mostrarProductos(
            List<Producto> productos) {

        java.util.Vector<java.util.Vector> filas = new java.util.Vector<>();
        for (Producto producto : productos) filas.add(new java.util.Vector<>(java.util.Arrays.asList(agregarProductoTabla(producto))));
        modeloTabla.getDataVector().clear();
        modeloTabla.getDataVector().addAll(filas);
        modeloTabla.fireTableDataChanged();
        estadoCarga.setText(productos.size() + " productos  |  ↑ ↓ navegar · Enter seleccionar · Esc cerrar" + (depositoPrincipal == null ? " | Sin depósito" : ""));
        tablaProductos.clearSelection();
        actualizarDetalle();
    }

//==========================================================
// AGREGAR PRODUCTO A TABLA
// MOSTRANDO STOCK REAL DEL DEPÓSITO PRINCIPAL
//==========================================================
private Object[] agregarProductoTabla(
        Producto producto) {

    // -----------------------------------------------------
    // MARCA
    // -----------------------------------------------------
    String marca = "";

    if (producto.getMarca() != null
            && producto.getMarca().getNombre() != null) {

        marca = producto
                .getMarca()
                .getNombre();
    }

    // -----------------------------------------------------
    // PRECIO DE VENTA
    // -----------------------------------------------------
    BigDecimal precio
            = producto.getPrecioVenta();

    if (precio == null) {

        precio = BigDecimal.ZERO;
    }

    // -----------------------------------------------------
    // STOCK REAL
    // -----------------------------------------------------
    BigDecimal stock
            = BigDecimal.ZERO;

    stock = stockCache.getOrDefault(producto.getIdProducto(), BigDecimal.ZERO);

    if (stock == null) {

        stock = BigDecimal.ZERO;
    }

    // -----------------------------------------------------
    // UNIDAD DE STOCK
    //
    // En nuestro sistema la unidad de venta representa
    // también la unidad en la que controlamos el stock.
    //
    // Ej:
    // Agua      -> UN
    // Jamón     -> KG
    // Queso     -> KG
    // -----------------------------------------------------
    String unidadStock = "";

    if (producto.getUnidadVenta() != null
            && producto.getUnidadVenta().getCodigo() != null) {

        unidadStock
                = producto
                        .getUnidadVenta()
                        .getCodigo();
    }

    // -----------------------------------------------------
    // TEXTO QUE SE MOSTRARÁ EN LA TABLA
    // -----------------------------------------------------
    String stockMostrar
            = formatearStock(
                    stock,
                    unidadStock
            );
    
    
    

    // -----------------------------------------------------
    // AGREGAR FILA
    // -----------------------------------------------------
    return new Object[]{
                producto.getCodigo(),
                producto.getNombre(),
                marca,
                stockMostrar,
                precio,
                depositoPrincipal == null ? "SIN DEPÓSITO" : stock.signum() <= 0 ? "SIN STOCK" : stock.compareTo(new BigDecimal("5")) <= 0 ? "STOCK BAJO" : "DISPONIBLE",
                promociones.getOrDefault(producto.getIdProducto(), "—")
            };
}


//==========================================================
// FORMATEAR STOCK PARA MOSTRAR
//
// UN -> 56 UN
// KG -> 6,500 KG
//==========================================================
private String formatearStock(
        BigDecimal stock,
        String unidad) {

    if (stock == null) {

        stock = BigDecimal.ZERO;
    }

    String cantidad;

    // -----------------------------------------------------
    // UNIDADES ENTERAS
    // -----------------------------------------------------
    if ("UN".equalsIgnoreCase(unidad)) {

        cantidad
                = stock.setScale(
                        0,
                        java.math.RoundingMode.DOWN
                ).toPlainString();

    } else {

        // -------------------------------------------------
        // KG / LT / ETC.
        // Quitamos ceros innecesarios.
        // -------------------------------------------------
        cantidad
                = stock
                        .stripTrailingZeros()
                        .toPlainString();
    }

    if (unidad == null
            || unidad.trim().isEmpty()) {

        return cantidad;
    }

    return cantidad
            + " "
            + unidad;
}

    private void inicializarTabla() {

        modeloTabla
                = new DefaultTableModel(
                        new Object[]{
                            "Código",
                            "Producto",
                            "Marca",
                            "Stock",
                            "Precio",
                            "Estado", "Promoción"
                        },
                        0
                ) {

            @Override
            public boolean isCellEditable(
                    int row,
                    int column) {

                return false;
            }
        };

        tablaProductos
                = new JTable(
                        modeloTabla
                );

        tablaProductos.setRowHeight(30);

        tablaProductos.setFont(
                new Font(
                        "Segoe UI",
                        Font.PLAIN,
                        13
                )
        );

        tablaProductos.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        tablaProductos.setSelectionBackground(
                new Color(
                        205,
                        220,
                        242
                )
        );

        tablaProductos.setSelectionForeground(
                Color.BLACK
        );

        tablaProductos.setFillsViewportHeight(
                true
        );

        tablaProductos
                .getTableHeader()
                .setPreferredSize(
                        new Dimension(
                                0,
                                38
                        )
                );

        tablaProductos
                .getTableHeader()
                .setReorderingAllowed(
                        false
                );

        aplicarHeaderAzul();
        int[] anchos = {130, 340, 115, 90, 110, 120, 85};
        for (int i=0;i<anchos.length;i++) tablaProductos.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        tablaProductos.getSelectionModel().addListSelectionListener(e -> actualizarDetalle());
        tablaProductos.setRowHeight(36);
        tablaProductos.setShowVerticalLines(false);
        tablaProductos.setGridColor(new Color(229,235,245));
        tablaProductos.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int col) {
                super.getTableCellRendererComponent(t,value,selected,focus,row,col);
                setBorder(new EmptyBorder(0,9,0,9));
                setHorizontalAlignment(col==4 ? SwingConstants.RIGHT : col>=3 ? SwingConstants.CENTER : SwingConstants.LEFT);
                if(col==4 && value instanceof Number) setText(moneda.format(value));
                setToolTipText(value==null?null:value.toString());
                setFont(t.getFont().deriveFont(col==5 || col==4 ? Font.BOLD : Font.PLAIN));
                if(!selected) {
                    setBackground(row%2==0 ? Color.WHITE : new Color(246,249,253));
                    setForeground(AZUL_OSCURO);
                    if(col==5) {
                        boolean disponible = "DISPONIBLE".equals(value);
                        boolean bajo = "STOCK BAJO".equals(value);
                        setForeground(disponible ? new Color(12,100,65) : bajo ? new Color(140,83,10) : new Color(165,45,45));
                        setBackground(disponible ? new Color(226,245,235) : bajo ? new Color(255,241,211) : new Color(253,231,231));
                    }
                    if(col==6 && "2 x 1".equals(value)) setForeground(VERDE);
                }
                return this;
            }
        });
    }

    private void aplicarHeaderAzul() {

        DefaultTableCellRenderer renderer
                = new DefaultTableCellRenderer() {

            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column) {

                JLabel label
                        = (JLabel) super.getTableCellRendererComponent(
                                table,
                                value,
                                isSelected,
                                hasFocus,
                                row,
                                column
                        );

                label.setBackground(
                        new Color(231,238,246)
                );

                label.setForeground(
                        AZUL_OSCURO
                );

                label.setFont(
                        new Font(
                                "Segoe UI",
                                Font.BOLD,
                                13
                        )
                );

                label.setHorizontalAlignment(
                        SwingConstants.CENTER
                );

                label.setOpaque(true);

                return label;
            }
        };

        for (int i = 0;
                i < tablaProductos.getColumnCount();
                i++) {

            tablaProductos
                    .getColumnModel()
                    .getColumn(i)
                    .setHeaderRenderer(
                            renderer
                    );
        }
    }

    private JLabel etiqueta(String texto, int tam, int estilo, Color color) {
        JLabel l = new JLabel(texto); l.setFont(new Font("Segoe UI", estilo, tam)); l.setForeground(color); return l;
    }
    private JPanel tarjeta(LayoutManager layout) {
        JPanel p = new JPanel(layout); p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE), new EmptyBorder(10,14,10,14))); return p;
    }
    private void actualizarDetalle() {
        int r = tablaProductos.getSelectedRow();
        boolean valido = listo && r >= 0 && r < modeloTabla.getRowCount();
        btnAgregar.setEnabled(valido);
        if (!valido) { detalleNombre.setText("Seleccioná un producto"); detallePrecio.setText("—"); detalleStock.setText("—"); return; }
        String nombre = String.valueOf(modeloTabla.getValueAt(r,1));
        detalleNombre.setText(nombre.length()>65 ? nombre.substring(0,62)+"…" : nombre);
        detalleNombre.setToolTipText(nombre);
        detallePrecio.setText(moneda.format(modeloTabla.getValueAt(r,4)));
        detalleStock.setText(modeloTabla.getValueAt(r,3)+"  ·  "+modeloTabla.getValueAt(r,5));
    }
    private void construirDialogo() {
        setLayout(new BorderLayout()); getContentPane().setBackground(FONDO);
        JPanel header = new JPanel(new BorderLayout(12,0)); header.setBackground(new Color(15,35,67));
        header.setBorder(new EmptyBorder(15,24,15,24));
        JPanel titulos = new JPanel(); titulos.setOpaque(false); titulos.setLayout(new BoxLayout(titulos,BoxLayout.Y_AXIS));
        titulos.add(etiqueta("SERENA SOFT  /  PUNTO DE VENTA",11,Font.BOLD,new Color(155,188,229)));
        titulos.add(Box.createVerticalStrut(4)); titulos.add(etiqueta("Buscar productos",25,Font.BOLD,Color.WHITE));
        header.add(titulos,BorderLayout.CENTER); header.add(etiqueta("ESC  Cerrar",12,Font.PLAIN,Color.WHITE),BorderLayout.EAST); add(header,BorderLayout.NORTH);
        JPanel centro = new JPanel(new BorderLayout(0,10)); centro.setBackground(FONDO); centro.setBorder(new EmptyBorder(12,18,10,18));
        JPanel buscador = tarjeta(new BorderLayout(10,0));
        txtBuscar.setFont(new Font("Segoe UI",Font.PLAIN,16)); txtBuscar.setPreferredSize(new Dimension(200,42));
        txtBuscar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(165,185,210)),new EmptyBorder(0,12,0,12)));
        txtBuscar.putClientProperty("JTextField.placeholderText","Escaneá un código o escribí nombre, marca o categoría");
        JButton limpiar = crearBoton("Limpiar",GRIS,88); limpiar.addActionListener(e->{txtBuscar.setText(""); txtBuscar.requestFocusInWindow();});
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0)); acciones.setOpaque(false); acciones.add(limpiar); acciones.add(btnBuscar);
        buscador.add(txtBuscar,BorderLayout.CENTER); buscador.add(acciones,BorderLayout.EAST); centro.add(buscador,BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(tablaProductos); scroll.setBorder(BorderFactory.createLineBorder(BORDE)); scroll.getViewport().setBackground(Color.WHITE); centro.add(scroll,BorderLayout.CENTER);
        estadoCarga.setFont(new Font("Segoe UI",Font.PLAIN,12)); estadoCarga.setForeground(GRIS); centro.add(estadoCarga,BorderLayout.SOUTH); add(centro,BorderLayout.CENTER);
        JPanel footer = tarjeta(new BorderLayout(12,0));
        JPanel detalle = new JPanel(); detalle.setOpaque(false); detalle.setLayout(new BoxLayout(detalle,BoxLayout.Y_AXIS));
        detalle.add(etiqueta("PRODUCTO SELECCIONADO",10,Font.BOLD,GRIS)); detalleNombre.setFont(new Font("Segoe UI",Font.BOLD,14)); detalleNombre.setForeground(AZUL_OSCURO); detalle.add(detalleNombre);
        detalleStock.setFont(new Font("Segoe UI",Font.PLAIN,12)); detalleStock.setForeground(GRIS); detalle.add(detalleStock); footer.add(detalle,BorderLayout.CENTER);
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,8)); derecha.setOpaque(false); detallePrecio.setFont(new Font("Segoe UI",Font.BOLD,23)); detallePrecio.setForeground(VERDE); derecha.add(detallePrecio); derecha.add(btnCancelar); derecha.add(btnAgregar); footer.add(derecha,BorderLayout.EAST); add(footer,BorderLayout.SOUTH);
    }

    private void configurarEventos() {

        btnCancelar.addActionListener(e -> {

            seleccionado = false;

            dispose();
        });

        //======================================================
// FILTRO EN TIEMPO REAL
//======================================================
        txtBuscar.getDocument()
                .addDocumentListener(
                        new javax.swing.event.DocumentListener() {

                    @Override
                    public void insertUpdate(
                            javax.swing.event.DocumentEvent e) {

                        filtroTimer.restart();
                    }

                    @Override
                    public void removeUpdate(
                            javax.swing.event.DocumentEvent e) {

                        filtroTimer.restart();
                    }

                    @Override
                    public void changedUpdate(
                            javax.swing.event.DocumentEvent e) {

                        filtroTimer.restart();
                    }
                });

        btnAgregar.addActionListener(e -> {

            seleccionarProducto();
        });

        btnBuscar.addActionListener(e -> {

            filtroTimer.stop(); filtrar();
        });

        txtBuscar.addActionListener(e -> {
            if (filtroTimer.isRunning()) { filtroTimer.stop(); filtrar(); }
            if (!listo) return;
            if (tablaProductos.getRowCount() > 0) {
                if(tablaProductos.getSelectedRow()<0) {
                    tablaProductos.setRowSelectionInterval(0,0);
                    if(tablaProductos.getRowCount()>1) { tablaProductos.requestFocusInWindow(); return; }
                }
                seleccionarProducto();
            }
        });
        txtBuscar.getInputMap().put(KeyStroke.getKeyStroke("DOWN"), "irTabla");
        txtBuscar.getActionMap().put("irTabla", new AbstractAction(){
            @Override public void actionPerformed(java.awt.event.ActionEvent e){
                if(tablaProductos.getRowCount()>0){tablaProductos.requestFocusInWindow();tablaProductos.setRowSelectionInterval(0,0);}
            }
        });
        tablaProductos.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"),"elegir");
        tablaProductos.getActionMap().put("elegir",new AbstractAction(){
            @Override public void actionPerformed(java.awt.event.ActionEvent e){seleccionarProducto();}
        });
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        tablaProductos.addMouseListener(
                new java.awt.event.MouseAdapter() {

            @Override
            public void mouseClicked(
                    java.awt.event.MouseEvent e) {

                if (e.getClickCount() == 2) {

                    seleccionarProducto();
                }
            }
        });

    }

    //==========================================================
// SELECCIONAR PRODUCTO
//==========================================================
    private void seleccionarProducto() {

        if (!listo || filtroTimer.isRunning()) return;
        int fila
                = tablaProductos.getSelectedRow();

        if (fila == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione un producto.",
                    "Producto",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        //======================================================
        // OBTENER CÓDIGO
        //======================================================
        String codigo
                = modeloTabla
                        .getValueAt(
                                fila,
                                0
                        )
                        .toString();

        //======================================================
        // RECUPERAR PRODUCTO REAL
        //======================================================
        Producto producto
                = productoService.buscarPorCodigo(
                        codigo
                );

        if (producto == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "No se pudo recuperar el producto seleccionado.",
                    "Producto",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        //======================================================
        // GUARDAR PRODUCTO SELECCIONADO
        //======================================================
        objetoProductoSeleccionado
                = producto;

        codigoSeleccionado
                = producto.getCodigo();

        productoSeleccionado
                = producto.getNombre();

        //======================================================
        // PRECIO
        //======================================================
        if (producto.getPrecioVenta() != null) {

            precioSeleccionado
                    = producto
                            .getPrecioVenta()
                            .doubleValue();

        } else {

            precioSeleccionado = 0;
        }

        stockSeleccionado = depositoPrincipal == null ? 0 : stockProductoDao.obtenerCantidad(producto.getIdProducto(), depositoPrincipal.getIdDeposito()).doubleValue();

        seleccionado = true;

        dispose();
    }

    //==========================================================
// FILTRAR PRODUCTOS
//==========================================================
    private void filtrar() {
        if (!listo) return;

        String texto
                = normalizar(
                        txtBuscar
                                .getText()
                                .trim()
                );

        //======================================================
        // SIN TEXTO -> MOSTRAR TODOS
        //======================================================
        if (texto.isEmpty()) {

            mostrarProductos(
                    productosActivos
            );

            return;
        }

        //======================================================
        // FILTRAR
        //======================================================
        List<Producto> filtrados
                = new ArrayList<>();

        for (Producto producto : productosActivos) {

            for (String campo : indice.get(producto.getIdProducto())) {
                if (campo.contains(texto)) { filtrados.add(producto); break; }
            }
        }

        mostrarProductos(
                filtrados
        );
    }

//==========================================================
// NORMALIZAR TEXTO PARA BÚSQUEDA
//==========================================================
    private String normalizar(
            String texto) {

        if (texto == null) {
            return "";
        }

        String normalizado
                = Normalizer.normalize(
                        texto,
                        Normalizer.Form.NFD
                );

        normalizado
                = normalizado.replaceAll(
                        "\\p{M}",
                        ""
                );

        return normalizado
                .toLowerCase()
                .trim();
    }

    public boolean isSeleccionado() {
        return seleccionado;
    }

    public String getCodigoSeleccionado() {
        return codigoSeleccionado;
    }

    public Producto getObjetoProductoSeleccionado() {

        return objetoProductoSeleccionado;
    }

    public String getProductoSeleccionado() {
        return productoSeleccionado;
    }

    public double getPrecioSeleccionado() {
        return precioSeleccionado;
    }

    public double getStockSeleccionado() {
        return stockSeleccionado;
    }

    private JButton crearBoton(
            String texto,
            Color color,
            int ancho) {

        JButton boton
                = new JButton(
                        texto
                );

        boton.setPreferredSize(
                new Dimension(
                        ancho,
                        36
                )
        );

        boton.setBackground(
                color
        );

        boton.setForeground(
                Color.WHITE
        );

        boton.putClientProperty("JButton.buttonType", "roundRect");
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(new EmptyBorder(8,12,8,12));
        boton.setOpaque(true);
        util.PremiumUI.boton(boton,color);
        boton.setFocusPainted(
                false
        );

        boton.setFont(
                new Font(
                        "Segoe UI",
                        Font.BOLD,
                        12
                )
        );

        return boton;
    }
}
