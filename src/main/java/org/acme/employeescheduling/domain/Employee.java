package org.acme.employeescheduling.domain;

import java.util.Set;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;

import org.optaplanner.core.api.domain.lookup.PlanningId;

@Entity
public class Employee {
    @Id
    @PlanningId
    String name;
    String designation;
    Boolean technicalRoundPanel;
    Integer technicalRoundSkillLevel;
    Boolean managerPanel;
    Integer managerSkillLevel;

   
    public Employee() {

    }

    public Employee(String name, String designation, Boolean technicalRoundPanel, Integer technicalRoundSkillLevel, Boolean managerPanel, Integer managerSkillLevel) {
        this.name = name;
        this.designation = designation;
        this.technicalRoundPanel = technicalRoundPanel;
        this.technicalRoundSkillLevel = technicalRoundSkillLevel;
        this.managerPanel = managerPanel;
        this.managerSkillLevel = managerSkillLevel;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }


    @Override
    public String toString() {
        return name;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public Boolean getTechnicalRoundPanel() {
        return technicalRoundPanel;
    }

    public void setTechnicalRoundPanel(Boolean technicalRoundPanel) {
        this.technicalRoundPanel = technicalRoundPanel;
    }

    public Integer getTechnicalRoundSkillLevel() {
        return technicalRoundSkillLevel;
    }

    public void setTechnicalRoundSkillLevel(Integer technicalRoundSkillLevel) {
        this.technicalRoundSkillLevel = technicalRoundSkillLevel;
    }

    public Boolean getManagerPanel() {
        return managerPanel;
    }

    public void setManagerPanel(Boolean managerPanel) {
        this.managerPanel = managerPanel;
    }

    public Integer getManagerSkillLevel() {
        return managerSkillLevel;
    }

    public void setManagerSkillLevel(Integer managerSkillLevel) {
        this.managerSkillLevel = managerSkillLevel;
    }
}
