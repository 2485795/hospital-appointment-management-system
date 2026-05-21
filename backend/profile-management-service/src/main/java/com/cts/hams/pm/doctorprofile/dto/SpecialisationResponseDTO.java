package com.cts.hams.pm.doctorprofile.dto;

public class SpecialisationResponseDTO {

    private Integer specialisationId;
    private String name;
    private String description;

    public SpecialisationResponseDTO() {}

    public SpecialisationResponseDTO(Integer specialisationId, String name, String description) {
        this.specialisationId = specialisationId;
        this.name = name;
        this.description = description;
    }

    public Integer getSpecialisationId() { return specialisationId; }
    public void setSpecialisationId(Integer specialisationId) { this.specialisationId = specialisationId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}