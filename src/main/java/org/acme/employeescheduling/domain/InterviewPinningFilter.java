package org.acme.employeescheduling.domain;

import org.optaplanner.core.api.domain.entity.PinningFilter;

public class InterviewPinningFilter implements PinningFilter<EmployeeSchedule, Interview> {

    @Override
    public boolean accept(EmployeeSchedule employeeSchedule, Interview interview) {
        ScheduleState scheduleState = employeeSchedule.getScheduleState();
        return !scheduleState.isDraft(interview);
    }
}
