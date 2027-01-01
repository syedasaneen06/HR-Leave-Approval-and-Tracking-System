package com.gsss.hrapproval;

public class ResponsibilityStateMachine {

    public enum State {
        PENDING,
        ACCEPTED,
        REJECTED,
        INVALID
    }

    public enum Event {
        ACCEPT,
        REJECT,
        REASSIGN
    }

    // TOC: DFA transition function
    public static State transition(
            State currentState, Event event) {

        return switch (currentState) {

            case PENDING -> switch (event) {
                case ACCEPT -> State.ACCEPTED;
                case REJECT -> State.REJECTED;
                default -> State.INVALID;
            };

            case REJECTED -> switch (event) {
                case REASSIGN -> State.PENDING;
                default -> State.INVALID;
            };

            case ACCEPTED, INVALID -> State.INVALID;
        };
    }
}