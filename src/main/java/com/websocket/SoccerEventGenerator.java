package com.websocket;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Generates synthetic soccer events for demonstration purposes
 */
public class SoccerEventGenerator {
    
    // EPL Teams with short names (20 teams for 10 unique matches)
    private static final String[] TEAMS = {
        "MCI", "LIV", "CHE", "ARS", "TOT", 
        "MUN", "NEW", "AST", "WHU", "BHA",
        "CRY", "FUL", "BRE", "WOL", "BUR",
        "SHE", "NFO", "LUT", "EVE", "BOU"
    };
    
    // Event types
    private static final String[] EVENT_TYPES = {
        "GOAL", "YELLOW_CARD", "RED_CARD", "FOUL", "SUBSTITUTE", "BIG_CHANCE", "BIG_MISS"
    };
    
            // Sample players for each team
        private static final Map<String, String[]> TEAM_PLAYERS = new HashMap<>();
        
        static {
            TEAM_PLAYERS.put("MCI", new String[]{"Haaland", "De Bruyne", "Foden", "Rodri", "Silva"});
            TEAM_PLAYERS.put("LIV", new String[]{"Salah", "Nunez", "Diaz", "Mac Allister", "Alexander-Arnold"});
            TEAM_PLAYERS.put("CHE", new String[]{"Jackson", "Palmer", "Sterling", "Enzo", "Mudryk"});
            TEAM_PLAYERS.put("ARS", new String[]{"Saka", "Odegaard", "Martinelli", "Rice", "Jesus"});
            TEAM_PLAYERS.put("TOT", new String[]{"Son", "Kane", "Kulusevski", "Maddison", "Richarlison"});
            TEAM_PLAYERS.put("MUN", new String[]{"Rashford", "Hojlund", "Garnacho", "Bruno", "Mount"});
            TEAM_PLAYERS.put("NEW", new String[]{"Isak", "Wilson", "Gordon", "Almiron", "Barnes"});
            TEAM_PLAYERS.put("AST", new String[]{"Watkins", "Bailey", "McGinn", "Luiz", "Tielemans"});
            TEAM_PLAYERS.put("WHU", new String[]{"Bowen", "Antonio", "Paqueta", "Ward-Prowse", "Kudus"});
            TEAM_PLAYERS.put("BHA", new String[]{"Ferguson", "Mitoma", "March", "Gross", "Adingra"});
            TEAM_PLAYERS.put("CRY", new String[]{"Eze", "Olise", "Mateta", "Ayew", "Schlupp"});
            TEAM_PLAYERS.put("FUL", new String[]{"Jimenez", "Willian", "Pereira", "Palhinha", "Iwobi"});
            TEAM_PLAYERS.put("BRE", new String[]{"Mbeumo", "Wissa", "Toney", "Jensen", "Norgaard"});
            TEAM_PLAYERS.put("WOL", new String[]{"Neto", "Cunha", "Sarabia", "Lemina", "Dawson"});
            TEAM_PLAYERS.put("BUR", new String[]{"Foster", "Amdouni", "Benson", "Brownhill", "Beyer"});
            TEAM_PLAYERS.put("SHE", new String[]{"McBurnie", "Archer", "Bogle", "Souza", "Norwood"});
            TEAM_PLAYERS.put("NFO", new String[]{"Awoniyi", "Gibbs-White", "Elanga", "Mangala", "Yates"});
            TEAM_PLAYERS.put("LUT", new String[]{"Morris", "Brown", "Ogbene", "Mpanzu", "Clark"});
            TEAM_PLAYERS.put("EVE", new String[]{"Calvert-Lewin", "Doucoure", "McNeil", "Onana", "Tarkowski"});
            TEAM_PLAYERS.put("BOU", new String[]{"Solanke", "Billing", "Christie", "Cook", "Senesi"});
        }
    
    private final List<String> matches = new ArrayList<>();
    private final Random random = new Random();
    private final SoccerEventBroadcaster broadcaster;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    
    public SoccerEventGenerator(SoccerEventBroadcaster broadcaster) {
        this.broadcaster = broadcaster;
        generateMatches();
    }
    
    private void generateMatches() {
        // Create 10 matches with different team combinations
        for (int i = 0; i < 10; i++) {
            String homeTeam = TEAMS[i];
            String awayTeam = TEAMS[(i + 5) % TEAMS.length]; // Avoid same team
            matches.add(homeTeam + " vs " + awayTeam);
        }
    }
    
    public void startEventGeneration() {
        // Generate events every 3-4 seconds
        scheduler.scheduleAtFixedRate(this::generateRandomEvent, 2, 3 + random.nextInt(2), TimeUnit.SECONDS);
    }
    
    public void stopEventGeneration() {
        scheduler.shutdown();
    }
    
    private void generateRandomEvent() {
        // Pick a random match
        String match = matches.get(random.nextInt(matches.size()));
        String[] teams = match.split(" vs ");
        String homeTeam = teams[0];
        String awayTeam = teams[1];
        
        // Pick a random event type
        String eventType = EVENT_TYPES[random.nextInt(EVENT_TYPES.length)];
        
        // Pick a random team for the event
        String eventTeam = random.nextBoolean() ? homeTeam : awayTeam;
        
        // Generate event description and player
        String player = getRandomPlayer(eventTeam);
        String description = generateEventDescription(eventType, eventTeam, player);
        
        // Create the event
        SoccerEvent event = new SoccerEvent(
            "match_" + homeTeam + "_" + awayTeam,
            homeTeam, awayTeam, eventType, description, eventTeam, player
        );
        
        // Broadcast the event
        broadcaster.broadcastEvent(event);
        
        System.out.println("Generated event: " + eventType + " - " + description);
    }
    
    private String generateEventDescription(String eventType, String team, String player) {
        switch (eventType) {
            case "GOAL":
                return team + " scores a goal! " + player + " with the finish!";
            case "YELLOW_CARD":
                return team + " player " + player + " receives a yellow card";
            case "RED_CARD":
                return team + " player " + player + " receives a red card and is sent off!";
            case "FOUL":
                return team + " player " + player + " commits a foul";
            case "SUBSTITUTE":
                return team + " makes a substitution: " + player + " comes on";
            case "BIG_CHANCE":
                return team + " creates a big scoring chance! " + player + " with the opportunity";
            case "BIG_MISS":
                return team + " misses a big scoring opportunity! " + player + " should have scored";
            default:
                return team + " event occurs involving " + player;
        }
    }
    
    private String getRandomPlayer(String team) {
        String[] players = TEAM_PLAYERS.get(team);
        return players[random.nextInt(players.length)];
    }
    
    public List<String> getMatches() {
        return new ArrayList<>(matches);
    }
} 