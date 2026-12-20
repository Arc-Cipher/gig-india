package com.gigindia.app.identity.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class FreelancerProfileRequest {

    @Size(max = 120)
    private String headline;

    @Size(max = 2000)
    private String bio;

    private String city;
    private String state;
    private Set<String> skills;
    private Set<String> languages;
}
