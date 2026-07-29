package com.a2v.server.service;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface CpaCalculatorService {
    String calcCurrentMilestoneName(int cm, Long cpaVersionId);

    Integer getMilestoneIndexByName(String name, Long cpaVersionId);

    String calcNextMilestone(int cm, Long cpaVersionId);

    LocalDate calcNextPlanDate(LocalDate orderDate, int cm, Long cpaVersionId);

    long calcDaysRemaining(LocalDate nextPlanDate);

    String calcStatus(int cm, long daysRemaining);

    BigDecimal calcProgress(int cm);

    LocalDate calcPlanShipDate(LocalDate orderDate, Long cpaVersionId);
}
