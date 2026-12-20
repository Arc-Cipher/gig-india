package com.gigindia.app.identity.dto;

import com.gigindia.app.identity.domain.FreelancerProfile;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Set;

@Getter
public class FreelancerProfileResponse {
    private final Long id;
    private final Long userId;
    private final String fullName;
    private final String headline;
    private final String bio;
    private final String city;
    private final String state;
    private final Set<String> skills;
    private final Set<String> languages;
    private final BigDecimal avgRating;
    private final int completedOrders;

    public FreelancerProfileResponse(FreelancerProfile profile) {
        this.id = profile.getId();
        this.userId = profile.getUser().getId();
        this.fullName = profile.getUser().getFullName();
        this.headline = profile.getHeadline();
        this.bio = profile.getBio();
        this.city = profile.getCity();
        this.state = profile.getState();
        this.skills = profile.getSkills();
        this.languages = profile.getLanguages();
        this.avgRating = profile.getAvgRating();
        this.completedOrders = profile.getCompletedOrders();
    }
}
