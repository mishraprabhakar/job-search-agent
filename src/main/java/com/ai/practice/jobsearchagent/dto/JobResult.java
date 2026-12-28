package com.ai.practice.jobsearchagent.dto;

public record JobResult(String id, String title, String company, String location,
                        String postedAt, String applyLink,
                        String contactEmail, String description) {}
