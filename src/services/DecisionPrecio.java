package services;
import java.math.BigDecimal;
public record DecisionPrecio(BigDecimal costoAnterior, BigDecimal ventaAnterior, BigDecimal ventaNueva) {}
