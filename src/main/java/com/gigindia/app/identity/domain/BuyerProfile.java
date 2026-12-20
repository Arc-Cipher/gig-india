package com.gigindia.app.identity.domain;

import com.gigindia.app.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "buyer_profiles")
@Getter
@Setter
@NoArgsConstructor
public class BuyerProfile extends BaseEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, unique = true)
	private User user;

	private String companyName;

	private String industry;

	private String website;

	@Column(length = 2000)
	private String description;

	private String city;

	private String state;

	private String country;

	private String gstNumber;
}
