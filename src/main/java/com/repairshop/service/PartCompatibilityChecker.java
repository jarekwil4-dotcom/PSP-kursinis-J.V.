package com.repairshop.service;

import com.repairshop.model.Computer;
import com.repairshop.model.Part;

import java.util.Optional;

/** Decides whether a spare part fits a computer, based on the computer's specifications. */
public class PartCompatibilityChecker {

    /** @return the reason the part is incompatible, or empty if it fits */
    public Optional<String> findIncompatibility(Part part, Computer computer) {
        return switch (part.category()) {
            case RAM -> compare(part, computer.ramType(), "RAM");
            case STORAGE -> compare(part, computer.storageInterface(), "storage interface");
            case GENERAL -> Optional.empty();
        };
    }

    private Optional<String> compare(Part part, String computerSpec, String specName) {
        if (part.spec() != null && part.spec().equalsIgnoreCase(computerSpec)) {
            return Optional.empty();
        }
        return Optional.of("Part \"" + part.name() + "\" is incompatible: it is " + part.spec()
                + ", but the computer uses " + computerSpec + " " + specName + ".");
    }
}
