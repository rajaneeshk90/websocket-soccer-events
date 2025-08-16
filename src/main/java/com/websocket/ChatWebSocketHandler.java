package com.websocket;

import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.List;

/**
 * Spring WebSocket Chat Handler
 * 
 * This replaces our JSR 356 ChatWebSocket with Spring's WebSocketHandler.
 * Spring Boot automatically manages the WebSocket lifecycle and calls these methods.
 * 
 * Key differences from JSR 356:
 * - Extends TextWebSocketHandler instead of using @ServerEndpoint
 * - Spring manages the WebSocket lifecycle
 * - No need for static variables - Spring handles instance management
 * - More reliable and easier to configure
 */
public class ChatWebSocketHandler extends TextWebSocketHandler {
    
    // Store all active WebSocket sessions
    private final Set<WebSocketSession> sessions = new CopyOnWriteArraySet<>();
    private final AtomicInteger userCount = new AtomicInteger(0);
    
    // Soccer events system
    private final SoccerEventBroadcaster soccerBroadcaster = new SoccerEventBroadcaster();
    private final SoccerEventGenerator soccerEventGenerator;
    
    public ChatWebSocketHandler() {
        this.soccerEventGenerator = new SoccerEventGenerator(soccerBroadcaster);
        // Start generating soccer events
        this.soccerEventGenerator.startEventGeneration();
    }
    
    /**
     * Called when a new WebSocket connection is established
     * 
     * WHO CALLS THIS: Spring Boot WebSocket framework
     * WHEN: After a client successfully connects to ws://localhost:8080/chat
     * WHAT: Spring passes the WebSocketSession object
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        soccerBroadcaster.addSession(session);
        int count = userCount.incrementAndGet();

        // ✅ ADD CUSTOM ATTRIBUTES TO THE SESSION
        // Note: userId will be set by client's USER_ID message
        session.getAttributes().put("connectedAt", System.currentTimeMillis());
        session.getAttributes().put("clientIP", session.getRemoteAddress().getAddress().getHostAddress());
        session.getAttributes().put("userAgent", session.getRemoteAddress().getHostName());
        session.getAttributes().put("status", "online");
        session.getAttributes().put("selectedTeams", ""); // Initialize empty team selection

        System.out.println("New connection established: " + session.getId());
        System.out.println("Session attributes: " + session.getAttributes());
        System.out.println("Client IP: " + session.getAttributes().get("clientIP"));
        System.out.println("User ID: " + session.getAttributes().get("userId"));
        
        // Send available matches to the new user
        sendAvailableMatches(session);
        
        // Send welcome message to the new user
        String welcomeMessage = "Welcome to Soccer Events! Select teams to receive live updates.";
        session.sendMessage(new TextMessage(welcomeMessage));
        
        // Broadcast to all users that someone joined
        broadcastMessage("A new user joined. Total users: " + count);
        
        System.out.println("New connection established. Total users: " + count);
    }
    
    /**
     * Called when a client sends a message
     * 
     * WHO CALLS THIS: Spring Boot WebSocket framework
     * WHEN: Client sends a message via websocket.send("Hello")
     * WHAT: Spring passes the message text and the WebSocketSession
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        
        // ✅ HANDLE USER_ID MESSAGE FROM CLIENT
        if (payload.startsWith("USER_ID:")) {
            String clientUserId = payload.substring(8); // Remove "USER_ID:" prefix
            session.getAttributes().put("userId", clientUserId);
            System.out.println("Client set user ID: " + clientUserId);
            return; // Don't broadcast USER_ID messages
        }
        

        
        // ✅ HANDLE TEAM SELECTION/DESELECTION
        if (payload.startsWith("SELECT_TEAM:")) {
            String team = payload.substring(12); // Remove "SELECT_TEAM:" prefix
            addTeamToSelection(session, team);
            return;
        }
        
        if (payload.startsWith("DESELECT_TEAM:")) {
            String team = payload.substring(14); // Remove "DESELECT_TEAM:" prefix
            removeTeamFromSelection(session, team);
            return;
        }
        
        if (payload.equals("GET_MATCHES")) {
            sendAvailableMatches(session);
            return;
        }
        
        // ✅ ACCESS EXISTING ATTRIBUTES
        String userId = (String) session.getAttributes().get("userId");
        String clientIP = (String) session.getAttributes().get("clientIP");
        
        // ✅ ADD/UPDATE ATTRIBUTES
        Integer messageCount = (Integer) session.getAttributes().get("messageCount");
        if (messageCount == null) {
            messageCount = 0;
        }
        session.getAttributes().put("messageCount", messageCount + 1);
        session.getAttributes().put("lastMessageTime", System.currentTimeMillis());
        
        System.out.println("Received message from " + userId + " (" + clientIP + "): " + payload);
        System.out.println("User's message count: " + session.getAttributes().get("messageCount"));
        
        // Broadcast the message to all connected clients
        broadcastMessage("User " + userId + ": " + payload);
    }
    
    /**
     * Called when a WebSocket connection is closed
     * 
     * WHO CALLS THIS: Spring Boot WebSocket framework
     * WHEN: Client disconnects (browser closes, network issues, etc.)
     * WHAT: Spring passes the WebSocketSession and close status
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        soccerBroadcaster.removeSession(session);
        int count = userCount.decrementAndGet();
        
        // Broadcast to remaining users that someone left
        broadcastMessage("A user left. Total users: " + count);
        
        System.out.println("Connection closed. Total users: " + count);
    }
    
    /**
     * Called when an error occurs in the WebSocket connection
     * 
     * WHO CALLS THIS: Spring Boot WebSocket framework
     * WHEN: Network errors, protocol errors, or other WebSocket issues
     * WHAT: Spring passes the WebSocketSession and the error details
     */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        System.err.println("WebSocket transport error: " + exception.getMessage());
        sessions.remove(session);
        userCount.decrementAndGet();
    }
    
    /**
     * Helper method to broadcast a message to ALL connected clients
     * 
     * WHY THIS WORKS: Spring manages all WebSocket sessions
     * - All sessions are stored in our sessions collection
     * - Spring ensures thread safety
     * - This enables real-time broadcasting across all connections
     */
    private void broadcastMessage(String message) {
        TextMessage textMessage = new TextMessage(message);
        
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(textMessage);
                } catch (IOException e) {
                    System.err.println("Error sending message to session: " + e.getMessage());
                }
            }
        }
    }
    
    /**
     * Send available matches to a specific user
     */
    private void sendAvailableMatches(WebSocketSession session) {
        try {
            List<String> matches = soccerEventGenerator.getMatches();
            String matchesMessage = "AVAILABLE_MATCHES:" + String.join("|", matches);
            session.sendMessage(new TextMessage(matchesMessage));
        } catch (IOException e) {
            System.err.println("Error sending matches to session: " + e.getMessage());
        }
    }
    
    /**
     * Add a team to user's selection
     */
    private void addTeamToSelection(WebSocketSession session, String team) {
        String currentTeams = (String) session.getAttributes().get("selectedTeams");
        if (currentTeams == null || currentTeams.isEmpty()) {
            currentTeams = team;
        } else {
            currentTeams += "," + team;
        }
        session.getAttributes().put("selectedTeams", currentTeams);
        
        try {
            session.sendMessage(new TextMessage("TEAM_ADDED:" + team));
            System.out.println("User added team: " + team + " for session: " + session.getId());
        } catch (IOException e) {
            System.err.println("Error sending team added confirmation: " + e.getMessage());
        }
    }
    
    /**
     * Remove a team from user's selection
     */
    private void removeTeamFromSelection(WebSocketSession session, String team) {
        String currentTeams = (String) session.getAttributes().get("selectedTeams");
        if (currentTeams != null && currentTeams.contains(team)) {
            String[] teams = currentTeams.split(",");
            StringBuilder newTeams = new StringBuilder();
            
            for (String t : teams) {
                if (!t.equals(team)) {
                    if (newTeams.length() > 0) {
                        newTeams.append(",");
                    }
                    newTeams.append(t);
                }
            }
            
            session.getAttributes().put("selectedTeams", newTeams.toString());
            
            try {
                session.sendMessage(new TextMessage("TEAM_REMOVED:" + team));
                System.out.println("User removed team: " + team + " for session: " + session.getId());
            } catch (IOException e) {
                System.err.println("Error sending team removed confirmation: " + e.getMessage());
            }
        }
    }
} 