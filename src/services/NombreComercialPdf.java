package services;

import java.math.BigDecimal;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conserva marca, variedad y contenido de venta. Separa únicamente embalaje
 * exterior explícito, concordante con la presentación y el factor. */
public final class NombreComercialPdf {
    private NombreComercialPdf() {}
    private static final Pattern EXTERIOR = Pattern.compile(
        "(?iu)\\s*\\((caja|pack|bulto|display|disp|paquete|bandeja|bl[ií]ster|cart[oó]n|caj[oó]n|jaula)\\s*x\\s*(\\d+)\\s*(?:unidades)?\\s*\\)\\s*$");
    // Solo con venta por KG: retira la descripción logística explícita del envase.
    // Nunca altera la medida de un artículo vendido por unidad.
    private static final Pattern PESO_ENVASE = Pattern.compile(
        "(?iu)\\s*(?:\\(\\s*)?(?:horma|pieza|barra|bast[oó]n)\\s+x\\s*\\d+(?:[.,]\\d+)?\\s*kg(?:\\s+(?:aprox\\.?|aproximado|aproximadamente))?\\s*\\)?$");
    private static final Pattern PIEZA_FINAL = Pattern.compile(
        "(?iu)\\s*\\((?:horma|pieza|barra|bast[oó]n|peso variable|kg|kilos?)\\)$");
    public static String nombreKg(String texto) {
        if (texto == null) return "";
        String n=texto.strip();
        String limpio=PESO_ENVASE.matcher(n).replaceFirst("").strip();
        if(limpio.equals(n)) limpio=PIEZA_FINAL.matcher(n).replaceFirst("").strip();
        // El patrón "Pieza (Peso Variable)" deja el tipo de envase redundante.
        if(!limpio.equals(n) && n.toLowerCase(java.util.Locale.ROOT).contains("peso variable"))
            limpio=limpio.replaceFirst("(?iu)\\s+(?:horma|pieza|barra|bast[oó]n)$","").strip();
        return limpio.isBlank()?n:limpio;
    }
    public static String sugerir(String descripcion, String compra, String stock, BigDecimal factor) {
        if (descripcion == null) return "";
        String original = descripcion.strip();
        if ("KG".equals(stock)) original = nombreKg(original);
        if ("UN".equals(stock) && "UN".equals(PresentacionPdf.normalizar(compra)) && BigDecimal.ONE.compareTo(factor==null?BigDecimal.ZERO:factor)==0) {String limpio=original.replaceFirst("(?iu)\\s*\\(unidad(?:es)?\\)\\s*$","").strip();if(!limpio.isBlank())original=limpio;}
        if (factor == null || factor.signum() <= 0) return original;
        Matcher m = EXTERIOR.matcher(original);
        if (!m.find() || !PresentacionPdf.normalizar(m.group(1)).equals(PresentacionPdf.normalizar(compra))) return original;
        BigDecimal cantidad = new BigDecimal(m.group(2));
        if (cantidad.compareTo(BigDecimal.ONE) <= 0) return original;
        boolean coincide = "UN".equals(stock) && cantidad.compareTo(factor) == 0;
        if ("KG".equals(stock) && !PresentacionPdf.pesoVariable(descripcion)) {
            BigDecimal peso = PresentacionPdf.pesoIndividual(descripcion);
            coincide = peso != null && cantidad.multiply(peso).compareTo(factor) == 0;
        }
        String nombre = original.substring(0, m.start()).strip();
        return coincide && !nombre.isBlank() ? ("KG".equals(stock)?nombreKg(nombre):nombre) : original;
    }
}
