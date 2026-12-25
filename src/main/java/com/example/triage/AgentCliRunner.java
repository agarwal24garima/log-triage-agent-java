package com.example.triage;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import com.google.adk.events.Event;
import com.google.adk.runner.InMemoryRunner;
import com.google.adk.sessions.Session;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import io.reactivex.rxjava3.core.Flowable;

/**
 * Talks to the agent from the terminal. Type "quit" to stop.
 * If this does not compile with your ADK version, copy the runner from the ADK Java quickstart.
 */
public class AgentCliRunner {

    public static void main(String[] args) {
        InMemoryRunner runner = new InMemoryRunner(LogTriageAgent.ROOT_AGENT);
        Session session = runner.sessionService()
                .createSession(runner.appName(), "local-user")
                .blockingGet();

        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (true) {
                System.out.print("\nYou > ");
                String input = scanner.nextLine();
                if ("quit".equalsIgnoreCase(input.trim())) {
                    break;
                }
                Content message = Content.fromParts(Part.fromText(input));
                Flowable<Event> events = runner.runAsync(session.userId(), session.id(), message);
                System.out.print("\nAgent > ");
                events.blockingForEach(event -> {
                    if (event.finalResponse()) {
                        System.out.println(event.stringifyContent());
                    }
                });
            }
        }
    }
}
