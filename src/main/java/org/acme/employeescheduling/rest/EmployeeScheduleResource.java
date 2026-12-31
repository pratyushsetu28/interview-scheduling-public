package org.acme.employeescheduling.rest;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;

import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.ValueRange;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

import org.acme.employeescheduling.bootstrap.DemoDataGenerator;
import org.acme.employeescheduling.domain.EmployeeSchedule;
import org.acme.employeescheduling.domain.ScheduleState;
import org.acme.employeescheduling.domain.Interview;
import org.acme.employeescheduling.persistence.*;
import org.optaplanner.core.api.score.buildin.hardsoft.HardSoftScore;
import org.optaplanner.core.api.solver.SolutionManager;
import org.optaplanner.core.api.solver.SolverManager;
import org.optaplanner.core.api.solver.SolverStatus;

import io.quarkus.panache.common.Sort;

@Path("/schedule")
public class EmployeeScheduleResource {

    public static final Long SINGLETON_SCHEDULE_ID = 1L;

    @Inject
    AvailabilityRepository availabilityRepository;
    @Inject
    EmployeeRepository employeeRepository;
    @Inject
    InterviewRepository interviewRepository;

    @Inject
    BreakRepository breakRepository;
    @Inject
    ScheduleStateRepository scheduleStateRepository;

    @Inject
    DemoDataGenerator dataGenerator;

    @Inject
    SolverManager<EmployeeSchedule, Long> solverManager;
    @Inject
    SolutionManager<EmployeeSchedule, HardSoftScore> solutionManager;

    // To try, open http://localhost:8080/schedule
    @GET
    public EmployeeSchedule getSchedule() {
        // Get the solver status before loading the solution
        // to avoid the race condition that the solver terminates between them
        SolverStatus solverStatus = getSolverStatus();
        EmployeeSchedule solution = findById(SINGLETON_SCHEDULE_ID);
        solutionManager.update(solution); // Sets the score
        solution.setSolverStatus(solverStatus);
        return solution;
    }

    public SolverStatus getSolverStatus() {
        return solverManager.getSolverStatus(SINGLETON_SCHEDULE_ID);
    }

    @POST
    @Path("solve")
    public void solve() {
        solverManager.solveAndListen(SINGLETON_SCHEDULE_ID,
                this::findById,
                this::save);
    }

    @POST
    @Transactional
    @Path("publish")
    public void publish() {
        if (!getSolverStatus().equals(SolverStatus.NOT_SOLVING)) {
            throw new IllegalStateException("Cannot publish a schedule while solving is in progress.");
        }
        ScheduleState scheduleState = scheduleStateRepository.findById(SINGLETON_SCHEDULE_ID);
        LocalDate newHistoricDate = scheduleState.getFirstDraftDate();
        LocalDate newDraftDate = scheduleState.getFirstDraftDate().plusDays(scheduleState.getPublishLength());

        scheduleState.setLastHistoricDate(newHistoricDate);
        scheduleState.setFirstDraftDate(newDraftDate);
    }

    @POST
    @Path("stopSolving")
    public void stopSolving() {
        solverManager.terminateEarly(SINGLETON_SCHEDULE_ID);
    }

    @Transactional
    protected EmployeeSchedule findById(Long id) {
        if (!SINGLETON_SCHEDULE_ID.equals(id)) {
            throw new IllegalStateException("There is no schedule with id (" + id + ").");
        }
        return new EmployeeSchedule(
                scheduleStateRepository.findById(SINGLETON_SCHEDULE_ID),
                availabilityRepository.listAll(Sort.by("date").and("id")),
                employeeRepository.listAll(Sort.by("name")),
                interviewRepository.listAll(Sort.by("location").and("start").and("id")),
                breakRepository.listAll(Sort.by("name")));
    }

    @Transactional
    protected void save(EmployeeSchedule schedule) {
        int i = 1 ;
        for (Interview shift : schedule.getInterviewList()) {
            // TODO this is awfully naive: optimistic locking causes issues if called by the SolverManager
            Interview attachedShift = interviewRepository.findById(shift.getId());
            attachedShift.setEmployee(shift.getEmployee());
try {
    String credentialsFilePath = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
    GoogleCredential credentials = GoogleCredential.fromStream(new FileInputStream(credentialsFilePath))
            .createScoped(Collections.singletonList("https://www.googleapis.com/auth/drive"));
    ;
    Sheets sheetsService = new Sheets.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
            .setApplicationName("Google Drive and Sheets Example")
            .build();
    String spreadsheetId = System.getenv("GOOGLE_SPREADSHEET_ID");
    ValueRange newValue = new ValueRange().setValues(Collections.singletonList(Collections.singletonList(shift.getCandidateName())));
    sheetsService.spreadsheets().values()
            .update(spreadsheetId, "Employee!A" + i, newValue)
            .setValueInputOption("RAW")
            .execute();
    ValueRange newValueB = new ValueRange().setValues(Collections.singletonList(Collections.singletonList(shift.getEmployee().getName())));
    sheetsService.spreadsheets().values()
            .update(spreadsheetId, "Employee!B" + i, newValueB)
            .setValueInputOption("RAW")
            .execute();
}catch (Exception e){

}
i+=1;
        }
    }
}
