package com.sanchay.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Household health or term insurance coverage record. */
public class InsurancePolicy {
    public enum Type { HEALTH, TERM }
    public enum Source { PERSONAL, EMPLOYER }

    private String id;
    private Type type;
    private Source source;
    private String provider;
    private String policyName;
    private String policyNumber;
    private String employer;
    private long coveragePaise;
    private long premiumPaise;
    private String premiumFrequency;
    private LocalDate startDate;
    private LocalDate renewalDate;
    private LocalDate endDate;
    private List<String> insuredMemberIds = new ArrayList<>();
    private String nominee;
    private String notes;

    public InsurancePolicy() { id = UUID.randomUUID().toString(); }
    public String getId() { return id; }
    public Type getType() { return type; }
    public Source getSource() { return source; }
    public String getProvider() { return provider; }
    public String getPolicyName() { return policyName; }
    public String getPolicyNumber() { return policyNumber; }
    public String getEmployer() { return employer; }
    public long getCoveragePaise() { return coveragePaise; }
    public long getPremiumPaise() { return premiumPaise; }
    public String getPremiumFrequency() { return premiumFrequency; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getRenewalDate() { return renewalDate; }
    public LocalDate getEndDate() { return endDate; }
    public List<String> getInsuredMemberIds() { return insuredMemberIds; }
    public String getNominee() { return nominee; }
    public String getNotes() { return notes; }
    public void setId(String v) { id = v; }
    public void setType(Type v) { type = v; }
    public void setSource(Source v) { source = v; }
    public void setProvider(String v) { provider = v; }
    public void setPolicyName(String v) { policyName = v; }
    public void setPolicyNumber(String v) { policyNumber = v; }
    public void setEmployer(String v) { employer = v; }
    public void setCoveragePaise(long v) { coveragePaise = v; }
    public void setPremiumPaise(long v) { premiumPaise = v; }
    public void setPremiumFrequency(String v) { premiumFrequency = v; }
    public void setStartDate(LocalDate v) { startDate = v; }
    public void setRenewalDate(LocalDate v) { renewalDate = v; }
    public void setEndDate(LocalDate v) { endDate = v; }
    public void setInsuredMemberIds(List<String> v) { insuredMemberIds = v == null ? new ArrayList<>() : v; }
    public void setNominee(String v) { nominee = v; }
    public void setNotes(String v) { notes = v; }
}
