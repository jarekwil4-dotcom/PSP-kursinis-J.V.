package com.repairshop.model;

/**
 * Type of spare part. RAM and STORAGE parts must match the computer's specification;
 * GENERAL parts (e.g. thermal paste) fit any computer.
 */
public enum PartCategory {
    RAM,
    STORAGE,
    GENERAL
}
