package com.demo.agent.creditrisk;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.checkpoint.MemorySaver;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.StateGraph.END;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class CreditRiskAgentGraph {

    private static final String HUMAN = "human_node";
    private static final String AGENT = "agent_node";

    private final CreditRiskAgentService creditRiskAgentService;

    @Bean
    public CompiledGraph<CreditRiskAgentState> creditRiskGraph() throws Exception {

        AsyncNodeAction<CreditRiskAgentState> humanAction = state ->
                CompletableFuture.supplyAsync(() -> {
                    String appId = state.applicantId().orElse("UNKNOWN");
                    Map<String, String> userMessage = Map.of(
                            "role", "user",
                            "content", "Assess credit application for applicant " + appId
                    );
                    return Map.of("messages", List.of(userMessage));
                });

        AsyncNodeAction<CreditRiskAgentState> agentAction = state ->
                CompletableFuture.supplyAsync(() -> {
                    String appId = state.applicantId().orElse("UNKNOWN");
                    List<Map<String, String>> messages = state.messages();

                    CreditRiskAgentService.ReActResult result =
                            creditRiskAgentService.runAssessment(appId, messages);

                    Map<String, String> reportMessage = Map.of(
                            "role", "assistant",
                            "content", result.report()
                    );

                    return Map.of(
                            "messages", List.of(reportMessage),
                            "final_report", result.report(),
                            "tool_call_count", result.toolCallCount()
                    );
                });

        CompileConfig compileConfig = CompileConfig.builder()
                .checkpointSaver(new MemorySaver())
                .build();

        return new StateGraph<>(CreditRiskAgentState.SCHEMA, CreditRiskAgentState::new)
                .addNode(HUMAN, humanAction)
                .addNode(AGENT, agentAction)
                .addEdge(START, HUMAN)
                .addEdge(HUMAN, AGENT)
                .addEdge(AGENT, END)
                .compile(compileConfig);
    }
}
