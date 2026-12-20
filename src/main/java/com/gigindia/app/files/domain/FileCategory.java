package com.gigindia.app.files.domain;

public enum FileCategory {
    AVATAR,           // 1 per user — new upload replaces the old one
    PORTFOLIO_IMAGE,  // up to 6 per user
    PORTFOLIO_DOC,    // up to 6 per user
    GIG_IMAGE         // up to 6 per gig
}
