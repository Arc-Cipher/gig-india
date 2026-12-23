package com.gigindia.app.identity.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gigindia.app.identity.domain.BuyerProfile;
import lombok.Getter;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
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
		this(profile, true);
	}

	public BuyerProfileResponse(BuyerProfile profile, boolean includePrivateFields) {
		this.id = profile.getId();
		this.userId = profile.getUser().getId();
		this.fullName = profile.getUser().getFullName();
		this.email = includePrivateFields ? profile.getUser().getEmail() : null;
		this.phone = includePrivateFields ? profile.getUser().getPhone() : null;
		this.companyName = profile.getCompanyName();
		this.industry = profile.getIndustry();
		this.website = profile.getWebsite();
		this.description = profile.getDescription();
		this.city = profile.getCity();
		this.state = profile.getState();
		this.country = profile.getCountry();
		this.gstNumber = includePrivateFields ? profile.getGstNumber() : null;
	}

	public static BuyerProfileResponse publicView(BuyerProfile profile) {
		return new BuyerProfileResponse(profile, false);
	}
}
