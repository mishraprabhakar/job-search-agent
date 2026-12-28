package com.ai.practice.jobsearchagent.dto;

public record AvailableJobs(String jobTitle, String companyName, String email,
                            String postDate, String applyLink,
                            String whyItMatches, String emailDraft) {}
