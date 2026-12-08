/**
 * Controladores REST de SIGIR - BCRP bajo el prefijo {@code /api/v1}.
 *
 * <p>Exponen los endpoints de entidades financieras ({@code /entidades}), incidentes ({@code /incidentes}) y
 * reportes regulatorios y KPIs ({@code /reportes}) del Switch CCE, conforme a la Circular BCRP N° 0014-2023.
 * Los endpoints están protegidos por Spring Security (roles OPERADOR, SUPERVISOR y ADMIN) y los errores se devuelven
 * en formato RFC 7807 mediante {@link pe.gob.bcrp.sigir.web.exception.GlobalExceptionHandler}.</p>
 */
package pe.gob.bcrp.sigir.web.controller;
