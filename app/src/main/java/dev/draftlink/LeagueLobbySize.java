package dev.draftlink;

/** Maximum premade size for the queues shown in the League lobby. */
final class LeagueLobbySize {
    static int capacity(int queue){return queue==420?2:5;}
    private LeagueLobbySize(){}
}
