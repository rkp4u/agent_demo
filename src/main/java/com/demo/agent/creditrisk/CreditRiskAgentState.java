package com.demo.agent.creditrisk;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.io.Serializable;
import java.util.*;

public class CreditRiskAgentState extends AgentState implements Serializable {

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            "messages", Channels.appender(ArrayList::new)
    );

    public CreditRiskAgentState(Map<String, Object> initData) {
        super(initData);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, String>> messages() {
        return (List<Map<String, String>>) value("messages").orElse(new ArrayList<>());
    }

    public Optional<String> applicantId() {
        return value("applicant_id");
    }

    public int toolCallCount() {
        return this.<Integer>value("tool_call_count").orElse(0);
    }

    public Optional<String> finalReport() {
        return value("final_report");
    }
}
