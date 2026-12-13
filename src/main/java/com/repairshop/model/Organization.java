package com.repairshop.model;

/** A repair company. Each organization is a separate client (tenant) of the system. */
public record Organization(int id, String name) {
}
