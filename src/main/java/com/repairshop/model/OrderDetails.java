package com.repairshop.model;

import java.util.List;

/** Everything an employee sees about one order. fault and part may be null. */
public record OrderDetails(RepairOrder order, Customer customer, Computer computer,
                           Fault fault, Part part, List<RepairWork> works) {
}
