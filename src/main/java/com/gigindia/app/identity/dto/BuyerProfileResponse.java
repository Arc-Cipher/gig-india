package com.gigindia.app.identity.dto;

import com.gigindia.app.identity.domain.BuyerProfile;
import lombok.Getter;

@Getter
public class BuyerProfileResponse {
	private final Long id;
	private final Long userId;
	private final String fullName;
	private final String email;
	private final String phone;
	private final String companyName;
	private final String industry;
	private final String website;
	private final String description;
	private final String city;
	private final String state;
	private final String country;
	private final String gstNumber;

	public BuyerProfileResponse(BuyerProfile profile) {
		this.id = profile.getId();
		this.userId = profile.getUser().getId();
		this.fullName = profile.getUser().getFullName();
		this.email = profile.getUser().getEmail();
		this.phone = profile.getUser().getPhone();
		this.companyName = profile.getCompanyName();
		this.industry = profile.getIndustry();
		this.website = profile.getWebsite();
		this.description = profile.getDescription();
		this.city = profile.getCity();
		this.state = profile.getState();
		this.country = profile.getCountry();
		this.gstNumber = profile.getGstNumber();
	}
}
