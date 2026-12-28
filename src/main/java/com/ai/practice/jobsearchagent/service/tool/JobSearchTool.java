package com.ai.practice.jobsearchagent.service.tool;

import com.ai.practice.jobsearchagent.dto.JobResult;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Component
public class JobSearchTool {

    private static final Pattern EMAIL =
            Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");

    private final RestClient restClient;
    private final Map<String, JobResult> found = new ConcurrentHashMap<>();

    public JobSearchTool(@Value("${jobsearch.api-key}") String apiKey) {
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(30));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl("https://api.openwebninja.com/jsearch")
                .defaultHeader("x-api-key", apiKey)
                .build();
    }

    @Tool(name = "search_jobs", description = "Search recent job postings")
    public List<JobResult> searchJobs(
            @ToolParam(description = "Job title and location, e.g. 'Java developer in Pune'") String query,
            @ToolParam(description = "Two-letter country code, e.g. in, us") String country,
            @ToolParam(description = "One of: all, today, 3days, week, month") String datePosted,
            @ToolParam(description = "Candidate's years of experience", required = false) Integer years,
            @ToolParam(description = "Maximum results, 1 to 10") int topK) {

        Optional<String> requirement = Optional.ofNullable(years)
                .map(y -> y < 3 ? "under_3_years_experience" : "more_than_3_years_experience");

        ApiResponse response = restClient.get()
                .uri(builder -> builder.path("/search-v2")
                        .queryParam("query", "{query}")
                        .queryParam("country", "{country}")
                        .queryParam("date_posted", "{date}")
                        .queryParamIfPresent("job_requirements", requirement)
                        .build(query, country, datePosted))
                .retrieve()
                .body(ApiResponse.class);

        if (response == null || response.data() == null || response.data().jobs() == null) {
            return List.of();
        }

        return response.data().jobs().stream()
                .limit(Math.max(1, Math.min(topK, 10)))
                .map(this::toResult)
                .toList();
    }

    private JobResult toResult(Job job) {
        String description = Objects.toString(job.description(), "");
        var matcher = EMAIL.matcher(description);
        String email = matcher.find() ? matcher.group() : null;

        var result = new JobResult(job.id(), job.title(), job.company(), job.location(),
                job.postedAt(), job.applyLink(), email,
                description.substring(0, Math.min(description.length(), 2000)));
        if (job.id() != null) found.put(job.id(), result);
        return result;
    }

    public JobResult find(String jobId) {
        return found.get(jobId);
    }


    @JsonIgnoreProperties(ignoreUnknown = true)
    record ApiResponse(Data data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Data(List<Job> jobs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Job(@JsonProperty("job_id") String id,
               @JsonProperty("job_title") String title,
               @JsonProperty("employer_name") String company,
               @JsonProperty("job_location") String location,
               @JsonProperty("job_posted_at_datetime_utc") String postedAt,
               @JsonProperty("job_apply_link") String applyLink,
               @JsonProperty("job_description") String description) {
    }
}