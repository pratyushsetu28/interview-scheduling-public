package org.acme.employeescheduling.solver;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

import org.acme.employeescheduling.domain.Availability;
import org.acme.employeescheduling.domain.Break;
import org.acme.employeescheduling.domain.Interview;
import org.optaplanner.core.api.score.buildin.hardsoft.HardSoftScore;
import org.optaplanner.core.api.score.stream.Constraint;
import org.optaplanner.core.api.score.stream.ConstraintFactory;
import org.optaplanner.core.api.score.stream.ConstraintProvider;
import org.optaplanner.core.api.score.stream.Joiners;

public class EmployeeSchedulingConstraintProvider implements ConstraintProvider {

    private static int getinterviewDurationInMinutes(Interview interview) {
        return (int) Duration.between(interview.getStart(), interview.getEnd()).toMinutes();
    }

    @Override
    public Constraint[] defineConstraints(ConstraintFactory constraintFactory) {
        return new Constraint[]{
                requiredSkill(constraintFactory),
                requiredSkillLevel(constraintFactory),//#TODO  compare skill levels
                noOverlappinginterviews(constraintFactory),
                atLeast30minBetweenTwoInterviews(constraintFactory),
                unavailableEmployee(constraintFactory),//#date
                unavailableEmployeeDueToBreak(constraintFactory),
                locationMatch(constraintFactory)
        };
    }
    Constraint requiredSkill(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(Interview.class)
                .filter(interview ->
                        interview.getTechnicalRound() ? !interview.getEmployee().getTechnicalRoundPanel() : !interview.getEmployee().getManagerPanel()
                )
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("Missing required skill");
    }
    Constraint requiredSkillLevel(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(Interview.class)
                .filter(interview ->
                        interview.getManagerRound() ? interview.getEmployee().getManagerSkillLevel() <  interview.getManagerRoundSkillLevel() : interview.getEmployee().getTechnicalRoundSkillLevel() < interview.getTechnicalRoundSkillLevel()
                )
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("Missing required skill level");
    }

    Constraint noOverlappinginterviews(ConstraintFactory constraintFactory) {
        return constraintFactory.forEachUniquePair(Interview.class, Joiners.equal(Interview::getEmployee),
                        Joiners.overlapping(Interview::getStart, Interview::getEnd))
                .penalize(HardSoftScore.ONE_HARD,
                        EmployeeSchedulingConstraintProvider::getMinuteOverlap)
                .asConstraint("Overlapping Interviews");
    }

    Constraint atLeast30minBetweenTwoInterviews(ConstraintFactory constraintFactory) {
        return constraintFactory.forEachUniquePair(Interview.class,
                        Joiners.equal(Interview::getEmployee),
                        Joiners.lessThanOrEqual(Interview::getEnd, Interview::getStart))
                .filter((firstinterview, secondinterview) -> Duration.between(firstinterview.getEnd(), secondinterview.getStart()).toMinutes() < 30)
                .penalize(HardSoftScore.ONE_HARD,
                        (firstinterview, secondinterview) -> {
                            int breakLength = (int) Duration.between(firstinterview.getEnd(), secondinterview.getStart()).toMinutes();
                            return ( 30 ) - breakLength;
                        })
                .asConstraint("At least 30 mins between 2 interviews");
    }

    Constraint unavailableEmployee(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(Interview.class)
                .join(Availability.class,
                        Joiners.equal(Interview::getEmployee, Availability::getEmployee),Joiners.equal(Interview::getDate, Availability::getDate))
                .filter(EmployeeSchedulingConstraintProvider::getOverlap)
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("Unavailable employee");
    }

    Constraint unavailableEmployeeDueToBreak(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(Interview.class)
                .join(Break.class,
                        Joiners.equal(Interview::getEmployee, Break::getEmployee),Joiners.equal(Interview::getDate , Break::getDate))
                .filter(EmployeeSchedulingConstraintProvider::getOverlap)
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("unavailability due to break");
    }

    Constraint locationMatch(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(Interview.class)
                .join(Availability.class,
                        Joiners.equal(Interview::getEmployee, Availability::getEmployee))
                .filter(((interview, availability) -> interview.getOnline() ? !availability.getOnline() : !Objects.equals(interview.getLocation(), availability.getLocation())))
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("location does not match");

    }

    private static int getMinuteOverlap(Interview interview1, Interview interview2) {
        // The overlap of two timeslot occurs in the range common to both timeslots.
        // Both timeslots are active after the higher of their two start times,
        // and before the lower of their two end times.
        LocalDateTime interview1Start = interview1.getStart();
        LocalDateTime interview1End = interview1.getEnd();
        LocalDateTime interview2Start = interview2.getStart();
        LocalDateTime interview2End = interview2.getEnd();
        return (int) Duration.between((interview1Start.compareTo(interview2Start) > 0) ? interview1Start : interview2Start,
                (interview1End.compareTo(interview2End) < 0) ? interview1End : interview2End).toMinutes();
    }

    private static boolean getOverlap(Interview interview, Break break1) {
        // The overlap of two timeslot occurs in the range common to both timeslots.
        // Both timeslots are active after the higher of their two start times,
        // and before the lower of their two end times.
        LocalDateTime interviewStart = interview.getStart();
        LocalDateTime interviewEnd = interview.getEnd();
        LocalDateTime breakStart = break1.getStartTime();
        LocalDateTime breakEnd = break1.getEndTime();
        return interviewEnd.compareTo(breakStart) >= 0 || interviewStart.compareTo(breakEnd) <= 0;
    }

    private static boolean getOverlap(Interview interview, Availability availability) {
        // The overlap of two timeslot occurs in the range common to both timeslots.
        // Both timeslots are active after the higher of their two start times,
        // and before the lower of their two end times.
        LocalDateTime interviewStart = interview.getStart();
        LocalDateTime interviewEnd = interview.getEnd();
        LocalDateTime availabilityStart = availability.getStartDateTime();
        LocalDateTime availabilityEnd = availability.getEndDateTime();
        return !(interviewStart.compareTo(availabilityStart) >=0 && interviewEnd.compareTo(availabilityEnd)<=0);
    }
}
