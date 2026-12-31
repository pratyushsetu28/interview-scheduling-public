package org.acme.employeescheduling.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import jakarta.persistence.criteria.CriteriaBuilder;
import org.optaplanner.core.api.domain.entity.PlanningEntity;
import org.optaplanner.core.api.domain.lookup.PlanningId;
import org.optaplanner.core.api.domain.variable.PlanningVariable;

@Entity
@PlanningEntity(pinningFilter = InterviewPinningFilter.class)
public class Interview {
    @Id
    @PlanningId
    @GeneratedValue
    Long id;

    String designation;
    String candidateName;
    String company;
    Boolean isOnline;

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    LocalDate date;
    LocalDateTime start;
    @Column(name = "endDateTime") // "end" clashes with H2 syntax.
    LocalDateTime end;

    String location;

    Boolean technicalRound;
    Integer technicalRoundSkillLevel;
    Boolean managerRound;
    Integer managerRoundSkillLevel;

    @PlanningVariable
    @ManyToOne
    Employee employee;



    public Interview() {
    }



    public Interview(String designation,LocalDate date, String candidateName, String company, Boolean isOnline, LocalDateTime start, LocalDateTime end, String location, Boolean technicalRound, Integer technicalRoundSkillLevel, Boolean managerRound, Integer managerRoundSkillLevel) {
        this.designation = designation;
        this.candidateName = candidateName;
        this.company = company;
        this.isOnline = isOnline;
        this.start = start;
        this.end = end;
        this.location = location;
        this.technicalRound = technicalRound;
        this.technicalRoundSkillLevel = technicalRoundSkillLevel;
        this.managerRound = managerRound;
        this.managerRoundSkillLevel = managerRoundSkillLevel;
        this.date = date;
        this.employee = null;
    }

    public Interview(String designation,LocalDate date, String candidateName, String company, Boolean isOnline, LocalDateTime start, LocalDateTime end, String location, Boolean technicalRound, Integer technicalRoundSkillLevel, Boolean managerRound, Integer managerRoundSkillLevel,Employee employee) {
        this.id = null;
        this.designation = designation;
        this.candidateName = candidateName;
        this.company = company;
        this.isOnline = isOnline;
        this.start = start;
        this.end = end;
        this.location = location;
        this.technicalRound = technicalRound;
        this.technicalRoundSkillLevel = technicalRoundSkillLevel;
        this.managerRound = managerRound;
        this.managerRoundSkillLevel = managerRoundSkillLevel;
        this.employee = employee;
        this.date = date;
    }

    public Interview(Long id, LocalDate date,String designation, String candidateName, String company, Boolean isOnline, LocalDateTime start, LocalDateTime end, String location, Boolean technicalRound, Integer technicalRoundSkillLevel, Boolean managerRound, Integer managerRoundSkillLevel) {
        this.id = id;
        this.designation = designation;
        this.candidateName = candidateName;
        this.company = company;
        this.isOnline = isOnline;
        this.start = start;
        this.end = end;
        this.location = location;
        this.technicalRound = technicalRound;
        this.technicalRoundSkillLevel = technicalRoundSkillLevel;
        this.managerRound = managerRound;
        this.managerRoundSkillLevel = managerRoundSkillLevel;
        this.employee = null;
        this.date = date;
    }


    public Interview(Long id, LocalDate date,String designation, String candidateName, String company, Boolean isOnline, LocalDateTime start, LocalDateTime end, String location, Boolean technicalRound, Integer technicalRoundSkillLevel, Boolean managerRound, Integer managerRoundSkillLevel, Employee employee) {
        this.id = id;
        this.designation = designation;
        this.candidateName = candidateName;
        this.company = company;
        this.isOnline = isOnline;
        this.start = start;
        this.end = end;
        this.location = location;
        this.technicalRound = technicalRound;
        this.technicalRoundSkillLevel = technicalRoundSkillLevel;
        this.managerRound = managerRound;
        this.managerRoundSkillLevel = managerRoundSkillLevel;
        this.employee = employee;
        this.date = date;
    }


	@Override
    public String toString() {
        return candidateName + ", " + location + " " + start + "-" + end;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getCandidateName() {
        return candidateName;
    }

    public void setCandidateName(String candidateName) {
        this.candidateName = candidateName;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public Boolean getOnline() {
        return isOnline;
    }

    public void setOnline(Boolean online) {
        isOnline = online;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public void setEnd(LocalDateTime end) {
        this.end = end;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Boolean getTechnicalRound() {
        return technicalRound;
    }

    public void setTechnicalRound(Boolean technicalRound) {
        this.technicalRound = technicalRound;
    }

    public Integer getTechnicalRoundSkillLevel() {
        return technicalRoundSkillLevel;
    }

    public void setTechnicalRoundSkillLevel(Integer technicalRoundSkillLevel) {
        this.technicalRoundSkillLevel = technicalRoundSkillLevel;
    }

    public Boolean getManagerRound() {
        return managerRound;
    }

    public void setManagerRound(Boolean managerRound) {
        this.managerRound = managerRound;
    }

    public Integer getManagerRoundSkillLevel() {
        return managerRoundSkillLevel;
    }

    public void setManagerRoundSkillLevel(Integer managerRoundSkillLevel) {
        this.managerRoundSkillLevel = managerRoundSkillLevel;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }
}
