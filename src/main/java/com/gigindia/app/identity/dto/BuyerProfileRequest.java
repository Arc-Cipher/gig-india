package com.gigindia.app.identity.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BuyerProfileRequest {

	@Size(max = 120, message = "Company name too long")
	private String companyName;

	@Size(max = 100, message = "Industry name too long")
	private String industry;

	@Size(max = 255, message = "Website URL too long")
	private String website;

	@Size(max = 2000, message = "Description max 2000 chars")
	private String description;

	@Size(max = 100, message = "City name too long")
	private String city;

	@Size(max = 100, message = "State name too long")
	private String state;

	@Size(max = 100, message = "Country name too long")
	private String country;

	@Size(max = 50, message = "GST number too long")
	private String gstNumber;
}
