package services;
import model.FacturaPdf;

/** Canonicaliza la representación, no cambia el número fiscal. */
public final class NumeroComprobantePdf {
 private NumeroComprobantePdf(){}
 public static String normalizar(String numero) {
  if(numero==null||!numero.matches("[0-9]{4,5}-[0-9]{8}")) throw new IllegalArgumentException("Número de comprobante inválido: "+numero+" (punto de venta de 4 o 5 dígitos y número de 8 dígitos).");
  return numero.length()==13?"0"+numero:numero;
 }
 public static void validar(FacturaPdf f) {
  if(f==null||f.original==null||f.original.length==0)throw new IllegalArgumentException("Falta el archivo PDF original.");
  if(f.fecha==null)throw new IllegalArgumentException("Falta la fecha de emisión del comprobante.");
  if(f.letra==null||!f.letra.matches("[ABC]"))throw new IllegalArgumentException("Letra de comprobante inválida: "+f.letra);
  f.numero=normalizar(f.numero);
 }
}
