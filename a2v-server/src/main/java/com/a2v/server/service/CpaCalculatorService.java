package com.a2v.server.service;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface CpaCalculatorService {
    String calcCurrentMilestoneName(int cm);

    Integer getMilestoneIndexByName(String name);

    String calcNextMilestone(int cm);

    LocalDate calcNextPlanDate(LocalDate orderDate, int cm);

    long calcDaysRemaining(LocalDate nextPlanDate);

    String calcStatus(int cm, long daysRemaining);

    BigDecimal calcProgress(int cm);

    LocalDate calcPlanShipDate(LocalDate orderDate);
}
