package Dialogos;

import Dao.ProductoDao;
import model.Producto;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Recepción asistida por escáner HID.
 * Hereda íntegramente el circuito seguro de entrada manual: proveedor, depósito,
 * comprobante, impuestos, presentaciones, cantidades, costos, precios pendientes,
 * conciliación, CompraService y persistencia. Sólo automatiza la identificación.
 * No modifica stock por leer un código: el operador agrega y confirma cada línea.
 */
public final class DialogoEntradaScanner extends DialogoEntradaManual {
    private final ProductoDao productoDao = new ProductoDao();
    private final JTextField campoCodigo = new JTextField(26);
    private final JLabel estado = new JLabel("El lector identifica el artículo. Vos verificás presentación, cantidad, costo y precio antes de agregar.");
    private boolean procesando = false;

    public DialogoEntradaScanner(Window parent) {
        super(parent, true);
        setTitle("Serena Soft | Entrada de mercadería por escáner");
        configurarBarraScanner();
        ajustarVentanaCompacta(parent);
        // El modo escáner comienza en recepción, ahora el primer paso.
        seleccionarPasoProductos();
        SwingUtilities.invokeLater(() -> campoCodigo.requestFocusInWindow());
    }

    private void ajustarVentanaCompacta(Window parent) {
        java.awt.Rectangle area = new java.awt.Rectangle(getGraphicsConfiguration().getBounds());
        java.awt.Insets insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        area.x += insets.left;
        area.y += insets.top;
        area.width -= insets.left + insets.right;
        area.height -= insets.top + insets.bottom;
        int ancho = Math.min(1100, Math.max(1, area.width - 24));
        int alto = Math.min(650, Math.max(1, area.height - 24));
        setMinimumSize(new Dimension(Math.min(840, ancho), Math.min(510, alto)));
        pack(); // Realizar la ventana para medir el área cliente y sus decoraciones.
        setSize(ancho, alto);
        validate();
        // Los pasos ya disponen de scroll propio; su tamaño preferido no debe
        // provocar que un adaptador global vuelva a agrandar toda la ventana.
        getContentPane().setPreferredSize(getContentPane().getSize());
        setLocationRelativeTo(parent);
        setLocation(Math.max(area.x, Math.min(getX(), area.x + area.width - ancho)),
                Math.max(area.y, Math.min(getY(), area.y + area.height - alto)));
    }

    private void seleccionarPasoProductos() {
        for (java.awt.Component c : getContentPane().getComponents()) {
            if (c instanceof javax.swing.JTabbedPane) {
                ((javax.swing.JTabbedPane) c).setSelectedIndex(0);
            }
        }
    }

    private void configurarBarraScanner() {
        JPanel raiz = (JPanel) getContentPane();
        java.awt.Component cabeceraExistente = ((BorderLayout) raiz.getLayout())
                .getLayoutComponent(BorderLayout.NORTH);
        if (cabeceraExistente != null) raiz.remove(cabeceraExistente);

        JPanel encabezado = new JPanel(new BorderLayout());
        // El encabezado común es el mismo, pero identifica correctamente el modo escáner.
        cambiarTituloCabecera(cabeceraExistente);
        if (cabeceraExistente != null) encabezado.add(cabeceraExistente, BorderLayout.NORTH);

        JPanel barra = new JPanel(new BorderLayout(10, 3));
        barra.setBackground(Color.WHITE);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, SC_LINE),
                BorderFactory.createEmptyBorder(5, 16, 5, 16)));
        JLabel titulo = new JLabel("Código de barras");
        titulo.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        titulo.setForeground(SC_NAVY);

        JPanel fila = new JPanel(new BorderLayout(10, 0));
        fila.setOpaque(false);
        campoCodigo.setFont(new Font("Segoe UI", Font.PLAIN, 22));
        campoCodigo.setPreferredSize(new Dimension(330, 39));
        campoCodigo.setBackground(Color.WHITE);
        campoCodigo.setForeground(SC_NAVY);
        campoCodigo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SC_TEAL, 2),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        campoCodigo.setToolTipText("Lector USB tipo teclado: configurar sufijo Enter");
        fila.add(campoCodigo, BorderLayout.CENTER);
        fila.add(titulo, BorderLayout.WEST);
        JButton buscar = new JButton("Buscar artículo");
        estiloBotonScanner(buscar,"gris");
        buscar.setPreferredSize(new Dimension(162,39));
        fila.add(buscar, BorderLayout.EAST);
        barra.add(fila, BorderLayout.CENTER);

        estado.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        estado.setForeground(SC_MUTED);
        estado.setToolTipText(estado.getText());
        estado.addPropertyChangeListener("text", e -> estado.setToolTipText(estado.getText()));
        barra.add(estado, BorderLayout.SOUTH);
        encabezado.add(barra, BorderLayout.CENTER);
        raiz.add(encabezado, BorderLayout.NORTH);

        campoCodigo.addActionListener(e -> identificar());
        buscar.addActionListener(e -> identificar());
        raiz.revalidate();
        raiz.repaint();
    }

    private void cambiarTituloCabecera(java.awt.Component componente) {
        if (componente instanceof javax.swing.JLabel) {
            javax.swing.JLabel l = (javax.swing.JLabel) componente;
            if (l.getText() != null && l.getText().contains("ENTRADA MANUAL DE MERCADERÍA"))
                l.setText("Serena Soft  |  Entrada de mercadería por escáner");
        }
        if (componente instanceof java.awt.Container)
            for (java.awt.Component hijo : ((java.awt.Container) componente).getComponents())
                cambiarTituloCabecera(hijo);
    }

    private void identificar() {
        if (procesando) return;
        String codigo = campoCodigo.getText().trim();
        if (codigo.isEmpty()) {
            estado.setText("Ingresá un código para continuar.");
            campoCodigo.requestFocusInWindow();
            return;
        }
        procesando = true;
        try {
            Producto producto = productoDao.buscarParaEscaner(codigo);
            if (producto == null) {
                if(JOptionPane.showConfirmDialog(this,"Código no registrado. ¿Vincularlo a un artículo existente?\nSi es nuevo, usá + NUEVO ARTÍCULO.","Identificar mercadería",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){
                    new DialogoAsignarCodigo(SwingUtilities.getWindowAncestor(this),codigo).setVisible(true);
                    estado.setText("Volvé a escanear para recibir la mercadería.");
                }
                return;
            }
            if (!producto.isActivo()) {
                estado.setText("Artículo inactivo: " + producto.getNombre());
                JOptionPane.showMessageDialog(this,
                        "El artículo está inactivo. Un administrador debe revisarlo antes de recibirlo.",
                        "Artículo inactivo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            seleccionarProductoDesdeScanner(producto);
            estado.setText("Identificado: " + producto.getCodigo() + " | " + producto.getNombre()
                    + "  —  Elegí presentación, cantidad, costo y precio; luego AGREGAR PRODUCTO.");
            campoCodigo.setText("");
        } catch (Exception ex) {
            estado.setText("No se pudo identificar el código. Revisá la conexión y el catálogo.");
            JOptionPane.showMessageDialog(this,
                    "No se pudo buscar el artículo: " + ex.getMessage(),
                    "Lectura de código", JOptionPane.ERROR_MESSAGE);
        } finally {
            procesando = false;
        }
    }
}
