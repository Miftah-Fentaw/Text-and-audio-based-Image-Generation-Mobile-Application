package com.project.imagegeneration.domain.model;

/** A shared image the user reported. Explore leaves it out for them until they take the report back. */
public class ReportedImage {

    private final PublicImage image;
    private final String reason;
    private final String reportedAt;

    public ReportedImage(PublicImage image, String reason, String reportedAt) {
        this.image = image;
        this.reason = reason;
        this.reportedAt = reportedAt;
    }

    public PublicImage getImage() {
        return image;
    }

    /** One of sexual, violent, hateful, harassment, spam or other. */
    public String getReason() {
        return reason;
    }

    /** When, as ISO 8601. */
    public String getReportedAt() {
        return reportedAt;
    }
}
