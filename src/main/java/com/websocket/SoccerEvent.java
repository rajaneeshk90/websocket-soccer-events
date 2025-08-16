package com.websocket;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a soccer match event
 */
public class SoccerEvent {
    private String matchId;
    private String homeTeam;
    private String awayTeam;
    private String eventType;
    private String description;
    private String team;
    private String player;
    private LocalDateTime timestamp;
    
    public SoccerEvent(String matchId, String homeTeam, String awayTeam, String eventType, 
                      String description, String team, String player) {
        this.matchId = matchId;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.eventType = eventType;
        this.description = description;
        this.team = team;
        this.player = player;
        this.timestamp = LocalDateTime.now();
    }
    
    public String toJson() {
        return String.format(
            "{\"matchId\":\"%s\",\"homeTeam\":\"%s\",\"awayTeam\":\"%s\",\"eventType\":\"%s\"," +
            "\"description\":\"%s\",\"team\":\"%s\",\"player\":\"%s\",\"timestamp\":\"%s\"}",
            matchId, homeTeam, awayTeam, eventType, description, team, player,
            timestamp.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        );
    }
    
    public String getTeam() {
        return team;
    }
    
    public String getEventType() {
        return eventType;
    }
    
    public String getDescription() {
        return description;
    }
    
    public String getMatchId() {
        return matchId;
    }
    
    public String getHomeTeam() {
        return homeTeam;
    }
    
    public String getAwayTeam() {
        return awayTeam;
    }
    
    public String getPlayer() {
        return player;
    }
    
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
} 