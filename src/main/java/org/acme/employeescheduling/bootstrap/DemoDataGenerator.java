package org.acme.employeescheduling.bootstrap;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.transaction.Transactional;

import org.acme.employeescheduling.domain.*;
import org.acme.employeescheduling.persistence.*;
import org.acme.employeescheduling.rest.EmployeeScheduleResource;
import org.eclipse.microprofile.config.inject.ConfigProperty;


import io.quarkus.runtime.StartupEvent;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.ValueRange;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
@ApplicationScoped
public class DemoDataGenerator {

    @ConfigProperty(name = "schedule.demoData", defaultValue = "SMALL")
    DemoData demoData;

    public enum DemoData {
        NONE,
        SMALL,
        LARGE
    }

    static final String[] DESIGNATION = {"MTS","SMTS","PMTS","LMTS","Director","Manager"};
    static final String[] SKILLS = { "Technical", "Managerial"};
    static final Integer[] SKILL_LEVELS = {50,55,80,90,99};
    static final String[] LOCATIONS = { "Pune","Hyderabad", "Delhi"};

    static final Boolean[] BOOLEANS = {Boolean.TRUE,Boolean.FALSE};
    static final Duration[] INTERVIEW_LENGTH_LIST = {Duration.ofHours(2)};
    static final LocalTime MORNING_INTERVIEW_START_TIME = LocalTime.of(6, 0);
    static final LocalTime DAY_INTERVIEW_START_TIME = LocalTime.of(10, 0);
    static final LocalTime AFTERNOON_INTERVIEW_START_TIME = LocalTime.of(14, 0);

    static final LocalTime BREAK_START_TIME = LocalTime.of(12,0);
    static final LocalTime BREAK_END_TIME = LocalTime.of(13,0);
    static final LocalTime AFTERNOON_INTERVIEW_START_TIME_1 = LocalTime.of(17, 45);
    static final LocalTime NIGHT_INTERVIEW_START_TIME = LocalTime.of(22, 0);

    static final LocalTime AVAILABILITY_START_TIME = LocalTime.of(6, 0);
    static final LocalTime AVAILABILITY_END_TIME = LocalTime.of(23, 0);

    static final LocalTime[][] SHIFT_START_TIMES_COMBOS = {
            {MORNING_INTERVIEW_START_TIME, AFTERNOON_INTERVIEW_START_TIME},
            {MORNING_INTERVIEW_START_TIME, AFTERNOON_INTERVIEW_START_TIME_1, AFTERNOON_INTERVIEW_START_TIME,NIGHT_INTERVIEW_START_TIME},
            {MORNING_INTERVIEW_START_TIME, DAY_INTERVIEW_START_TIME, AFTERNOON_INTERVIEW_START_TIME, NIGHT_INTERVIEW_START_TIME},
    };

    Map<String,List<LocalTime>> locationToInterviewStartTimeListMap = new HashMap<>();

    @Inject
    EmployeeRepository employeeRepository;
    @Inject
    AvailabilityRepository availabilityRepository;
    @Inject
    InterviewRepository interviewRepository;
    @Inject
    ScheduleStateRepository scheduleStateRepository;

    @Inject
    BreakRepository breakRepository;

    @Transactional
    public void generateDemoData(@Observes StartupEvent startupEvent) throws IOException {
        final int INITIAL_ROSTER_LENGTH_IN_DAYS = 14;
        final LocalDate START_DATE = LocalDate.now().minusDays(5);

        ScheduleState scheduleState = new ScheduleState();
        scheduleState.setFirstDraftDate(START_DATE);
        scheduleState.setDraftLength(INITIAL_ROSTER_LENGTH_IN_DAYS);
        scheduleState.setPublishLength(7);
        scheduleState.setLastHistoricDate(START_DATE.minusDays(7));
        scheduleState.setTenantId(EmployeeScheduleResource.SINGLETON_SCHEDULE_ID);

        scheduleStateRepository.persist(scheduleState);

        Random random = new Random(0);

        int shiftTemplateIndex = 0;
        for (String location : LOCATIONS) {
            locationToInterviewStartTimeListMap.put(location, List.of(SHIFT_START_TIMES_COMBOS[shiftTemplateIndex]));
            shiftTemplateIndex = (shiftTemplateIndex + 1) % SHIFT_START_TIMES_COMBOS.length;
        }

        if (demoData == DemoData.NONE) {
            return;
        }




        // 3 employees
        /*
        Employee emp1 = new Employee("Pratyush","MTS",Boolean.TRUE,60,Boolean.FALSE,0);
        Employee emp2 = new Employee("Kartik","SMTS",Boolean.TRUE,80,Boolean.FALSE,0);
        Employee emp3 = new Employee("Mahesh","Director",Boolean.FALSE,0,Boolean.TRUE,90);
        Employee emp4 = new Employee("Pavan","PMTS",Boolean.TRUE,90,Boolean.FALSE,0);
        Employee emp5 = new Employee("Santosh","LMTS",Boolean.TRUE,85,Boolean.FALSE,0);
        List<Employee> employeeList = List.of(emp1,emp2,emp3,emp4);
        employeeRepository.persist(emp1);
        employeeRepository.persist(emp2);
        employeeRepository.persist(emp3);
        employeeRepository.persist(emp4);

         */
        // List<Employee> employeeList = generateEmployees();
         String spreadsheetId = System.getenv("GOOGLE_SPREADSHEET_ID");
         String credentialsFilePath = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
         List<Employee> employeeList = generateEmployeesGDrive(spreadsheetId,"Employee",credentialsFilePath);
         generateAvailabilityGDrive(employeeList,spreadsheetId,"Availability",credentialsFilePath);
         generateBreaksGDrive(employeeList,spreadsheetId,"Break",credentialsFilePath);
         generateInterviewsGDrive(spreadsheetId,"Interview",credentialsFilePath);
        // availability - 9AM - 5PM

/*
        for (int i = 0; i < INITIAL_ROSTER_LENGTH_IN_DAYS; i+=1) {
            Set<Employee> employeesWithAvailabitiesOnDay = pickSubset(employeeList, random, 4, 3, 2, 1);
            LocalDate date = START_DATE.plusDays(i);
            LocalDateTime startTime = date.atTime(AVAILABILITY_START_TIME);
            LocalDateTime endTime = date.atTime(AVAILABILITY_END_TIME);
            LocalDateTime breakStartTime = date.atTime(BREAK_START_TIME);
            LocalDateTime breakEndTime = date.atTime(BREAK_END_TIME);
            for (Employee employee : employeesWithAvailabitiesOnDay) {
                String location = pickRandom(LOCATIONS,random);
                availabilityRepository.persist(new Availability(employee,date,startTime,endTime,pickRandom(BOOLEANS,random),location));
                breakRepository.persist(new Break(employee,"lunch",date,breakStartTime,breakEndTime));
                generateInterviewsForDay(date, employee,location, random);
            }

        }

 */
    }

    private List<Employee> generateEmployees() throws IOException {
        List<Employee> employeeList = new ArrayList<>();
        FileInputStream excelFile = new FileInputStream(new java.io.File("src/main/java/org/acme/employeescheduling/bootstrap/employee_data.xlsx"));
        Workbook workbook = new XSSFWorkbook(excelFile);
        Sheet sheet = workbook.getSheetAt(0); // Assuming you are reading the first sheet


        // Iterate through rows (skipping the header row)
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);

            String name = row.getCell(0).getStringCellValue();
            String designation = row.getCell(1).getStringCellValue();
            Boolean technicalRoundPanel = row.getCell(2).getBooleanCellValue();
            Integer technicalRoundSkillLevel = (int) row.getCell(3).getNumericCellValue();
            Boolean managerPanel = row.getCell(4).getBooleanCellValue();
            Integer managerSkillLevel = (int) row.getCell(5).getNumericCellValue();

            // Create an Employee object and populate it
            Employee employee = new Employee();
            employee.setName(name);
            employee.setDesignation(designation);
            employee.setTechnicalRoundPanel(technicalRoundPanel);
            employee.setTechnicalRoundSkillLevel(technicalRoundSkillLevel);
            employee.setManagerPanel(managerPanel);
            employee.setManagerSkillLevel(managerSkillLevel);
            employeeList.add(employee);
            employeeRepository.persist(employee);
        }
        workbook.close();
        return employeeList;
    }

    private List<Employee> generateEmployeesGDrive(String spreadsheetId,String sheetName,String credentialsFilePath) throws IOException {
        List<Employee> employeeList = new ArrayList<>();
       // String credentialsFilePath = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");

        // Set up Google Drive and Sheets API
        try {
            GoogleCredential credentials = GoogleCredential.fromStream(new FileInputStream(credentialsFilePath))
                    .createScoped(Collections.singletonList("https://www.googleapis.com/auth/drive"));;

            Drive driveService = new Drive.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
                    .setApplicationName("Google Drive and Sheets Example")
                    .build();

            Sheets sheetsService = new Sheets.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
                    .setApplicationName("Google Drive and Sheets Example")
                    .build();

            // Find the file in Google Drive
            File file = driveService.files().get(spreadsheetId).execute();

            if (file != null) {
                // Access the spreadsheet using Google Sheets API
                ValueRange response = sheetsService.spreadsheets().values()
                        .get(spreadsheetId, sheetName)
                        .execute();

                List<List<Object>> values = response.getValues();

                if (values != null && !values.isEmpty()) {
                    values.remove(0);
                    for (List<Object> row : values) {

                        // Process each row of data here
                        String name = (String) row.get(0);
                        String designation = (String) row.get(1);
                        Boolean technicalRoundPanel = Boolean.valueOf(row.get(2).toString());
                        Integer technicalRoundSkillLevel = Integer.valueOf(row.get(3).toString());
                        Boolean managerPanel = Boolean.valueOf(row.get(4).toString());
                        Integer managerSkillLevel = Integer.valueOf(row.get(5).toString());

                        // Create an Employee object and populate it
                        Employee employee = new Employee();
                        employee.setName(name);
                        employee.setDesignation(designation);
                        employee.setTechnicalRoundPanel(technicalRoundPanel);
                        employee.setTechnicalRoundSkillLevel(technicalRoundSkillLevel);
                        employee.setManagerPanel(managerPanel);
                        employee.setManagerSkillLevel(managerSkillLevel);
                        employeeList.add(employee);
                        employeeRepository.persist(employee);
                    }
                } else {
                    System.out.println("No data found.");
                }
            } else {
                System.out.println("Spreadsheet not found in Google Drive.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Iterate through rows (skipping the header row)
        /*
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);

            String name = row.getCell(0).getStringCellValue();
            String designation = row.getCell(1).getStringCellValue();
            Boolean technicalRoundPanel = row.getCell(2).getBooleanCellValue();
            Integer technicalRoundSkillLevel = (int) row.getCell(3).getNumericCellValue();
            Boolean managerPanel = row.getCell(4).getBooleanCellValue();
            Integer managerSkillLevel = (int) row.getCell(5).getNumericCellValue();

            // Create an Employee object and populate it
            Employee employee = new Employee();
            employee.setName(name);
            employee.setDesignation(designation);
            employee.setTechnicalRoundPanel(technicalRoundPanel);
            employee.setTechnicalRoundSkillLevel(technicalRoundSkillLevel);
            employee.setManagerPanel(managerPanel);
            employee.setManagerSkillLevel(managerSkillLevel);
            employeeList.add(employee);
            employeeRepository.persist(employee);
        }
        workbook.close();

         */
        return employeeList;
    }


    private List<Availability> generateAvailability(List<Employee> employees) throws IOException {
        FileInputStream excelFile = new FileInputStream(new java.io.File("src/main/java/org/acme/employeescheduling/bootstrap/employee_availability_data.xlsx"));
        Workbook workbook = new XSSFWorkbook(excelFile);

        // ... Employee data reading code (same as previous example) ...

        // Read Availability Data from Sheet 2
        Sheet availabilitySheet = workbook.getSheetAt(0);
        List<Availability> availabilities = new ArrayList<>();

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // Iterate through rows (skipping the header row)
        for (int rowIndex = 1; rowIndex <= availabilitySheet.getLastRowNum(); rowIndex++) {
            Row row = availabilitySheet.getRow(rowIndex);

            String name = row.getCell(0).getStringCellValue();
            LocalDate date = row.getCell(1).getLocalDateTimeCellValue().toLocalDate();
            Boolean online = row.getCell(2).getBooleanCellValue();
            String location = row.getCell(3).getStringCellValue();
            LocalDateTime startDateTime = row.getCell(4).getLocalDateTimeCellValue();
            LocalDateTime endDateTime = row.getCell(5).getLocalDateTimeCellValue();

            // Create an Availability object and populate it
            Availability availability = new Availability();
            availability.setEmployee(findEmployeeByName(employees, name)); // Find the associated employee
            availability.setDate(date);
            availability.setOnline(online);
            availability.setLocation(location);
            availability.setStartDateTime(startDateTime);
            availability.setEndDateTime(endDateTime);
            availabilities.add(availability);
            availabilityRepository.persist(availability);
        }

        workbook.close();
        return availabilities;
    }

    private List<Availability> generateAvailabilityGDrive(List<Employee> employees,String spreadsheetId,String sheetName,String credentialsFilePath) {
        List<Availability> availabilities = new ArrayList<>();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm:ss");
        try {
            GoogleCredential credentials = GoogleCredential.fromStream(new FileInputStream(credentialsFilePath))
                    .createScoped(Collections.singletonList("https://www.googleapis.com/auth/drive"));

            Drive driveService = new Drive.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
                    .setApplicationName("Google Drive and Sheets Example")
                    .build();

            Sheets sheetsService = new Sheets.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
                    .setApplicationName("Google Drive and Sheets Example")
                    .build();

            // Find the file in Google Drive
            File file = driveService.files().get(spreadsheetId).execute();
            if (file != null) {
                // Access the spreadsheet using Google Sheets API
                ValueRange response = sheetsService.spreadsheets().values()
                        .get(spreadsheetId, sheetName)
                        .execute();

                List<List<Object>> values = response.getValues();

                if (values != null && !values.isEmpty()) {
                    values.remove(0);
                    for (List<Object> row : values) {

                        // Process each row of data here
                        String name = row.get(0).toString();
                        LocalDate date = LocalDate.parse(row.get(1).toString(),dateFormatter);
                        Boolean online = Boolean.valueOf(row.get(2).toString());
                        String location = row.get(3).toString();
                        LocalDateTime startDateTime = LocalDateTime.parse(row.get(4).toString(),dateTimeFormatter);
                        LocalDateTime endDateTime = LocalDateTime.parse(row.get(5).toString(),dateTimeFormatter);

                        // Create an Availability object and populate it
                        Availability availability = new Availability();
                        availability.setEmployee(findEmployeeByName(employees, name)); // Find the associated employee
                        availability.setDate(date);
                        availability.setOnline(online);
                        availability.setLocation(location);
                        availability.setStartDateTime(startDateTime);
                        availability.setEndDateTime(endDateTime);
                        availabilities.add(availability);
                        availabilityRepository.persist(availability);
                    }
                } else {
                    System.out.println("No data found.");
                }
            } else {
                System.out.println("Spreadsheet not found in Google Drive.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
      return availabilities;
    }

    private List<Break> generateBreaks(List<Employee> employees) throws IOException {
        FileInputStream excelFile = new FileInputStream(new java.io.File("src/main/java/org/acme/employeescheduling/bootstrap/employee_break.xlsx"));
        Workbook workbook = new XSSFWorkbook(excelFile);



        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        Sheet breakSheet = workbook.getSheetAt(0);
        List<Break> breaks = new ArrayList<>();

// Iterate through rows (skipping the header row)
        for (int rowIndex = 1; rowIndex <= breakSheet.getLastRowNum(); rowIndex++) {
            Row row = breakSheet.getRow(rowIndex);

            String employeeName = row.getCell(0).getStringCellValue();
            String name = row.getCell(1).getStringCellValue();
            LocalDate date = row.getCell(2).getLocalDateTimeCellValue().toLocalDate();
            LocalDateTime startTime = row.getCell(3).getLocalDateTimeCellValue();
            LocalDateTime endTime = row.getCell(4).getLocalDateTimeCellValue();

            // Create a Break object and populate it
            Break breakObj = new Break();
            breakObj.setName(name); // Store the employee name for reference
            breakObj.setDate(date);
            breakObj.setStartTime(startTime);
            breakObj.setEndTime(endTime);

            // Find the associated Employee object and set it
            Employee associatedEmployee = findEmployeeByName(employees, employeeName);
            breakObj.setEmployee(associatedEmployee);
            breaks.add(breakObj);
            breakRepository.persist(breakObj);
        }
        workbook.close();
        return breaks;
    }

    private List<Break> generateBreaksGDrive(List<Employee> employees,String spreadsheetId,String sheetName,String credentialsFilePath) throws IOException {
        List<Break> breaks = new ArrayList<>();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm:ss");
        try {
            GoogleCredential credentials = GoogleCredential.fromStream(new FileInputStream(credentialsFilePath))
                    .createScoped(Collections.singletonList("https://www.googleapis.com/auth/drive"));
            ;

            Drive driveService = new Drive.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
                    .setApplicationName("Google Drive and Sheets Example")
                    .build();

            Sheets sheetsService = new Sheets.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
                    .setApplicationName("Google Drive and Sheets Example")
                    .build();

            // Find the file in Google Drive
            File file = driveService.files().get(spreadsheetId).execute();
            if (file != null) {
                // Access the spreadsheet using Google Sheets API
                ValueRange response = sheetsService.spreadsheets().values()
                        .get(spreadsheetId, sheetName)
                        .execute();

                List<List<Object>> values = response.getValues();

                if (values != null && !values.isEmpty()) {
                    values.remove(0);
                    for (List<Object> row : values) {

                        // Process each row of data here
                        String employeeName = row.get(0).toString();
                        String name = row.get(1).toString();
                        LocalDate date = LocalDate.parse(row.get(2).toString(),dateFormatter);
                        LocalDateTime startTime = LocalDateTime.parse(row.get(3).toString(),dateTimeFormatter);
                        LocalDateTime endTime = LocalDateTime.parse(row.get(4).toString(),dateTimeFormatter);

                        // Create a Break object and populate it
                        Break breakObj = new Break();
                        breakObj.setName(name); // Store the employee name for reference
                        breakObj.setDate(date);
                        breakObj.setStartTime(startTime);
                        breakObj.setEndTime(endTime);

                        // Find the associated Employee object and set it
                        Employee associatedEmployee = findEmployeeByName(employees, employeeName);
                        breakObj.setEmployee(associatedEmployee);
                        breaks.add(breakObj);
                        breakRepository.persist(breakObj);
                    }
                } else {
                    System.out.println("No data found.");
                }
            } else {
                System.out.println("Spreadsheet not found in Google Drive.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return breaks;
    }

    private List<Interview> generateInterviews() throws IOException {

        FileInputStream excelFile = new FileInputStream(new java.io.File("src/main/java/org/acme/employeescheduling/bootstrap/interview.xlsx"));
        Workbook workbook = new XSSFWorkbook(excelFile);

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        Sheet interviewSheet = workbook.getSheetAt(0); // Assuming Sheet 4 for Interview data
        List<Interview> interviews = new ArrayList<>();

// Iterate through rows (skipping the header row)
        for (int rowIndex = 1; rowIndex <= interviewSheet.getLastRowNum(); rowIndex++) {
            Row row = interviewSheet.getRow(rowIndex);

            String designation = row.getCell(0).getStringCellValue();
            String candidateName = row.getCell(1).getStringCellValue();
            String company = row.getCell(2).getStringCellValue();
            Boolean isOnline = row.getCell(3).getBooleanCellValue();
            LocalDate date = row.getCell(4).getLocalDateTimeCellValue().toLocalDate();
            LocalDateTime start = row.getCell(5).getLocalDateTimeCellValue();
            LocalDateTime end = row.getCell(6).getLocalDateTimeCellValue();
            String location = row.getCell(7).getStringCellValue();
            Boolean technicalRound = row.getCell(8).getBooleanCellValue();
            Integer technicalRoundSkillLevel = (int) row.getCell(9).getNumericCellValue();
            Boolean managerRound = row.getCell(10).getBooleanCellValue();
            Integer managerRoundSkillLevel = (int) row.getCell(11).getNumericCellValue();

            // Create an Interview object and populate it
            Interview interview = new Interview();

            // Store the employee name for reference in the Interview object
            interview.setCandidateName(candidateName);

            interview.setDesignation(designation);
            interview.setCompany(company);
            interview.setOnline(isOnline);
            interview.setDate(date);
            interview.setStart(start);
            interview.setEnd(end);
            interview.setLocation(location);
            interview.setTechnicalRound(technicalRound);
            interview.setTechnicalRoundSkillLevel(technicalRoundSkillLevel);
            interview.setManagerRound(managerRound);
            interview.setManagerRoundSkillLevel(managerRoundSkillLevel);

            interviewRepository.persist(interview);
            interviews.add(interview);
        }
        workbook.close();
        return interviews;
    }

    private List<Interview> generateInterviewsGDrive(String spreadsheetId,String sheetName,String credentialsFilePath) throws IOException {
        List<Interview> interviews = new ArrayList<>();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm:ss");
        try {
            GoogleCredential credentials = GoogleCredential.fromStream(new FileInputStream(credentialsFilePath))
                    .createScoped(Collections.singletonList("https://www.googleapis.com/auth/drive"));
            ;

            Drive driveService = new Drive.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
                    .setApplicationName("Google Drive and Sheets Example")
                    .build();

            Sheets sheetsService = new Sheets.Builder(credentials.getTransport(), credentials.getJsonFactory(), credentials)
                    .setApplicationName("Google Drive and Sheets Example")
                    .build();

            // Find the file in Google Drive
            File file = driveService.files().get(spreadsheetId).execute();
            if (file != null) {
                // Access the spreadsheet using Google Sheets API
                ValueRange response = sheetsService.spreadsheets().values()
                        .get(spreadsheetId, sheetName)
                        .execute();

                List<List<Object>> values = response.getValues();

                if (values != null && !values.isEmpty()) {
                    values.remove(0);
                    for (List<Object> row : values) {

                        // Process each row of data here
                        String designation = row.get(0).toString();
                        String candidateName = row.get(1).toString();
                        String company = row.get(2).toString();
                        Boolean isOnline = Boolean.valueOf(row.get(3).toString());
                        LocalDate date = LocalDate.parse(row.get(4).toString(),dateFormatter);
                        LocalDateTime start = LocalDateTime.parse(row.get(5).toString(),dateTimeFormatter);
                        LocalDateTime end = LocalDateTime.parse(row.get(6).toString(),dateTimeFormatter);
                        String location = row.get(7).toString();
                        Boolean technicalRound = Boolean.valueOf(row.toString());
                        Integer technicalRoundSkillLevel = Integer.valueOf(row.get(9).toString());
                        Boolean managerRound = Boolean.valueOf(row.get(10).toString());
                        Integer managerRoundSkillLevel = Integer.valueOf(row.get(11).toString());

                        // Create an Interview object and populate it
                        Interview interview = new Interview();

                        // Store the employee name for reference in the Interview object
                        interview.setCandidateName(candidateName);

                        interview.setDesignation(designation);
                        interview.setCompany(company);
                        interview.setOnline(isOnline);
                        interview.setDate(date);
                        interview.setStart(start);
                        interview.setEnd(end);
                        interview.setLocation(location);
                        interview.setTechnicalRound(technicalRound);
                        interview.setTechnicalRoundSkillLevel(technicalRoundSkillLevel);
                        interview.setManagerRound(managerRound);
                        interview.setManagerRoundSkillLevel(managerRoundSkillLevel);

                        interviewRepository.persist(interview);
                        interviews.add(interview);
                    }
                } else {
                    System.out.println("No data found.");
                }
            } else {
                System.out.println("Spreadsheet not found in Google Drive.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return interviews;
    }
    private Employee findEmployeeByName(List<Employee> employees, String name) {
        for (Employee employee : employees) {
            if (employee.getName().equals(name)) {
                return employee;
            }
        }
        return null; // Handle the case where an employee is not found
    }
    private void generateInterviewsForDay(LocalDate date,Employee employee,String location, Random random) {
            List<LocalTime> interviewStartTimeList = locationToInterviewStartTimeListMap.get(location);
            for (LocalTime interviewStartTime : interviewStartTimeList) {
                LocalDateTime interviewStartDateTime = date.atTime(interviewStartTime);
                LocalDateTime interviewEndDateTime = interviewStartDateTime.plus(pickRandom(INTERVIEW_LENGTH_LIST,random));
                generateInterviewForTimeslot(date,interviewStartDateTime,interviewEndDateTime, location, random,employee);
          }
    }
    private int counter=1;
    private void generateInterviewForTimeslot(LocalDate date,LocalDateTime timeslotStart, LocalDateTime timeslotEnd, String location,
                                          Random random, Employee employee) {
        int interviewCount = 1;

        for (int i = 0; i < interviewCount; i++) {
            String requiredSkill = pickRandom(SKILLS,random);
            Integer requiredSkillLevel = pickRandom(SKILL_LEVELS,random);
            int interviewId = 100+counter++;
            Boolean isTechincal = pickRandom(BOOLEANS,random);
            Boolean isManagerial = !isTechincal;
            Integer techincalSkillLevel = isTechincal ? pickRandom(SKILL_LEVELS,random) : 0;
            Integer managerialSkillLevel = isManagerial ? pickRandom(SKILL_LEVELS,random) : 0;
            interviewRepository.persist(new Interview(null,date,"yoyo","salesforce",pickRandom(BOOLEANS,random),
                    timeslotStart,timeslotEnd,location,isTechincal,techincalSkillLevel,isManagerial,managerialSkillLevel));
        }
    }

    private <T> T pickRandom(T[] source, Random random) {
        return source[random.nextInt(source.length)];
    }

    private <T> Set<T> pickSubset(List<T> sourceSet, Random random, int... distribution) {
        int probabilitySum = 0;
        for (int probability : distribution) {
            probabilitySum += probability;
        }
        int choice = random.nextInt(probabilitySum);
        int numOfItems = 0;
        while (choice >= distribution[numOfItems]) {
            choice -= distribution[numOfItems];
            numOfItems++;
        }
        List<T> items = new ArrayList<>(sourceSet);
        Collections.shuffle(items, random);
        return new HashSet<>(items.subList(0, numOfItems + 1));
    }

    private List<String> joinAllCombinations(String[]... partArrays) {
        int size = 1;
        for (String[] partArray : partArrays) {
            size *= partArray.length;
        }
        List<String> out = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            StringBuilder item = new StringBuilder();
            int sizePerIncrement = 1;
            for (String[] partArray : partArrays) {
                item.append(' ');
                item.append(partArray[(i / sizePerIncrement) % partArray.length]);
                sizePerIncrement *= partArray.length;
            }
            item.delete(0,1);
            out.add(item.toString());
        }
        return out;
    }

    public void generateDraftInterviews(ScheduleState scheduleState) {
/*
        List<Employee> employeeList = employeeRepository.listAll();
        Random random = new Random(0);
        for (int i = 0; i < scheduleState.getPublishLength(); i+=2) {
            Set<Employee> employeesWithAvailabitiesOnDay = pickSubset(employeeList, random, 4, 3, 2, 1);
            LocalDate date = scheduleState.getFirstDraftDate().plusDays(scheduleState.getPublishLength() + i);
            LocalDateTime startTime = date.atTime(AVAILABILITY_START_TIME);
            LocalDateTime endTime = date.atTime(AVAILABILITY_END_TIME);
            for (Employee employee : employeesWithAvailabitiesOnDay) {
                String location = pickRandom(LOCATIONS,random);
                availabilityRepository.persist(new Availability(employee,date,startTime,endTime,pickRandom(BOOLEANS,random),pickRandom(LOCATIONS,random)));
                generateInterviewsForDay(date, employee,location, random);
            }

        }

 */
    }

}
