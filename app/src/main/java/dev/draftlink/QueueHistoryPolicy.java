package dev.draftlink;

final class QueueHistoryPolicy {
    static boolean shouldReturn(boolean valorant,String phase,boolean pending){
        return pending || (!phase.isEmpty() && !phase.equals(valorant?"queue":"Matchmaking"));
    }
    private QueueHistoryPolicy(){}
}
