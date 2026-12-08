/**
 * Procesos en segundo plano de SIGIR.
 *
 * Contiene el worker de telemetría, que sondea de forma periódica (30 segundos por defecto) los endpoints de
 * salud de las entidades financieras activas y registra incidentes automáticos ante fallas.
 */
package pe.gob.bcrp.sigir.worker;
