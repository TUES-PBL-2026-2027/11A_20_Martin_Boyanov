/**
 * JPA същности: по един клас за всяка таблица от {@code V1__init.sql}. Имената завършват на
 * {@code Entity}, за да не се бъркат с класовете от engine ({@code Trade}, {@code EquityPoint}).
 *
 * <p>Схемата се управлява от Flyway, а при стартиране Hibernate само проверява дали същностите
 * ѝ отговарят. Времената {@code created_at} и {@code updated_at} се попълват от базата.
 */
package com.stratlab.app.entity;
