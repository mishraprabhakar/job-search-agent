package com.ai.practice.jobsearchagent.dto;

import java.util.List;

public record JobSearchResponse(List<AvailableJobs> jobs, String note) {}