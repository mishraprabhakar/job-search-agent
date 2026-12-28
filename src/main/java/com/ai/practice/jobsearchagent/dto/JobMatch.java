package com.ai.practice.jobsearchagent.dto;

public record JobMatch(String title, String company, String applyLink,
                       String recruiterEmail, String whyItMatches,
                       String emailDraft) {}
