package com.websocket;

import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Broadcasts soccer events to users based on their selected teams
 */
public class SoccerEventBroadcaster {
    
    private final Set<WebSocketSession> sessions = new CopyOnWriteArraySet<>();
    
    public void addSession(WebSocketSession session) {
        sessions.add(session);
    }
    
    public void removeSession(WebSocketSession session) {
        sessions.remove(session);
    }
    
    public void broadcastEvent(SoccerEvent event) {
        TextMessage message = new TextMessage("SOCCER_EVENT:" + event.toJson());
        
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    // Check if user has selected the team involved in this event
                    if (shouldReceiveEvent(session, event)) {
                        session.sendMessage(message);
                    }
                } catch (IOException e) {
                    System.err.println("Error sending soccer event to session: " + e.getMessage());
                }
            }
        }
    }
    
    private boolean shouldReceiveEvent(WebSocketSession session, SoccerEvent event) {
        String selectedTeams = (String) session.getAttributes().get("selectedTeams");
        if (selectedTeams == null || selectedTeams.isEmpty()) {
            return false;
        }
        
        // Check if user has selected the team involved in this event
        String eventTeam = event.getTeam();
        return selectedTeams.contains(eventTeam);
    }
    
    public void broadcastMatchesList() {
        // This will be used to send available matches to new users
        // Implementation will be added when we integrate with the main handler
    }
} 