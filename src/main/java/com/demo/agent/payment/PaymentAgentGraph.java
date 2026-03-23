package com.demo.agent.payment;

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
public class PaymentAgentGraph {

    private static final String HUMAN = "human_node";
    private static final String AGENT = "agent_node";

    private final PaymentAgentService paymentAgentService;

    @Bean
    public CompiledGraph<PaymentAgentState> paymentGraph() throws Exception {

        // Human node: injects the user input
        AsyncNodeAction<PaymentAgentState> humanAction = state ->
                CompletableFuture.supplyAsync(() -> {
                    String txnId = state.transactionId().orElse("UNKNOWN");
                    Map<String, String> userMessage = Map.of(
                            "role", "user",
                            "content", "Investigate transaction " + txnId
                    );
                    return Map.of(
                            "messages", List.of(userMessage)
                    );
                });

        // Agent node: runs the full ReAct loop
        AsyncNodeAction<PaymentAgentState> agentAction = state ->
                CompletableFuture.supplyAsync(() -> {
                    String txnId = state.transactionId().orElse("UNKNOWN");
                    List<Map<String, String>> messages = state.messages();

                    PaymentAgentService.ReActResult result =
                            paymentAgentService.runInvestigation(txnId, messages);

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

        return new StateGraph<>(PaymentAgentState.SCHEMA, PaymentAgentState::new)
                .addNode(HUMAN, humanAction)
                .addNode(AGENT, agentAction)
                .addEdge(START, HUMAN)
                .addEdge(HUMAN, AGENT)
                .addEdge(AGENT, END)
                .compile(compileConfig);
    }
}
