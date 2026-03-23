package com.demo.agent.payment;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.io.Serializable;
import java.util.*;

public class PaymentAgentState extends AgentState implements Serializable {

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            "messages", Channels.appender(ArrayList::new)
    );

    public PaymentAgentState(Map<String, Object> initData) {
        super(initData);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, String>> messages() {
        return (List<Map<String, String>>) value("messages").orElse(new ArrayList<>());
    }

    public Optional<String> transactionId() {
        return value("transaction_id");
    }

    public int toolCallCount() {
        return this.<Integer>value("tool_call_count").orElse(0);
    }

    public Optional<String> finalReport() {
        return value("final_report");
    }
}
