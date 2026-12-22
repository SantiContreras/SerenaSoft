package model;
import java.math.*; import java.time.*; import java.util.*;
public class FacturaPdf {
 public final Map<BigDecimal,BigDecimal> ivaPorTasaPdf=new TreeMap<>(); public final List<String> alertas=new ArrayList<>(); public BigDecimal otrosTributos=BigDecimal.ZERO; public boolean demo; public BigDecimal ivaIncluido=BigDecimal.ZERO; public String proveedor,cuit,numero,letra,texto,nombreArchivo; public LocalDate fecha; public String condicionVentaPdf; public LocalDate vencimientoPagoPdf; public byte[] original;
 public BigDecimal netoGravado=BigDecimal.ZERO, exento=BigDecimal.ZERO, noGravado=BigDecimal.ZERO;
 public BigDecimal subtotal,descuento,iva,total; public final List<Linea> lineas=new ArrayList<>();
 public static class Linea { public String condicionFiscal="GRAVADO"; public BigDecimal alicuota=BigDecimal.ZERO,totalConIva=BigDecimal.ZERO; public String codigo,descripcion,unidad; public String fichaIdentidadConfirmada=""; public boolean identidadMemorizada; public String rolCodigo=""; public String confirmacionRolCodigo=""; public BigDecimal factor,cantidad,costo,importe; public Producto producto; public BigDecimal bonificacion=BigDecimal.ZERO; public BigDecimal precioBrutoPdf; public boolean revisarFactor; public BigDecimal pesoTotalReal; public boolean pesoVerificado; public String origenPeso="";
 public BigDecimal stock(){return pesoTotalReal!=null?pesoTotalReal:cantidad.multiply(factor);} public BigDecimal costoBase(){return importe.divide(stock(),2,RoundingMode.HALF_UP);} }
}
