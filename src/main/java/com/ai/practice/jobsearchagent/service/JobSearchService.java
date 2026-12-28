package com.ai.practice.jobsearchagent.service;

import com.ai.practice.jobsearchagent.dto.JobSearchResponse;
import com.ai.practice.jobsearchagent.service.tool.EmailDraftTool;
import com.ai.practice.jobsearchagent.service.tool.JobSearchTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class JobSearchService {

    private final VectorStore vectorStore;
    private final ChatClient chatClient;
    private final JobSearchTool jobSearchTool;
    private final EmailDraftTool emailDraftTool;

    @Value("classpath*:resume/*.pdf")
    private Resource[] resumes;

    public JobSearchService(VectorStore vectorStore, ChatClient.Builder chatClientBuilder, JobSearchTool jobSearchTool, EmailDraftTool emailDraftTool) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder.build();
        this.jobSearchTool = jobSearchTool;
        this.emailDraftTool = emailDraftTool;
    }

    public void loadAvailableResume() {
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(300)
                .build();

        for (Resource resource : resumes) {
            String resumeId = resource.getFilename();
            List<Document> chunks = splitter.apply(new PagePdfDocumentReader(resource).read());

            if (chunks.isEmpty()) {
                System.out.println("No text found in " + resumeId);
                continue;
            }

            List<Document> docs = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                Map<String, Object> metadata = new HashMap<>(chunks.get(i).getMetadata());
                metadata.put("resume_id", resumeId);
                docs.add(new Document(resumeId + "-" + i, chunks.get(i).getText(), metadata));
            }
            vectorStore.add(docs);

        }
    }


    public JobSearchResponse query(String prompt) {
        String resume = vectorStore.similaritySearch(prompt).stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n"));

        return chatClient.prompt()
                .system("""
                    You help a candidate apply for jobs with the help of following two tools.
                    
                    1. Call search_jobs. Default to 10 results.
                    2. Call draft_email once for each job.
                    Copy each draft unchanged into emailDraft.
                    If there is no contact email, set recruiterEmail to null.
                    If no jobs are found, explain that in note.
                    If user is giving other some different prompt other than finding job say : 
                    This is job search agent and cannot serve this request.
                    
                    Candidate resume:
                    """ + resume)
                .user(prompt)
                .tools(jobSearchTool, emailDraftTool)
                .call()
                .entity(JobSearchResponse.class);
    }

}
