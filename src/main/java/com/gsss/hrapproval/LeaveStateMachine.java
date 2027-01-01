package com.gsss.hrapproval;

public class LeaveStateMachine {

    public enum State {
        SUBMITTED,
        HOD_APPROVED,
        HR_APPROVED,
        PRINCIPAL_APPROVED,
        APPROVED,
        REJECTED,
        INVALID
    }

    public enum Event {
        HOD_APPROVE,
        HOD_REJECT,
        HR_APPROVE,
        HR_REJECT,
        PRINCIPAL_APPROVE,
        PRINCIPAL_REJECT,
        MAIN_HR_APPROVE,
        MAIN_HR_REJECT
    }

    public static final State INITIAL_STATE =
            State.SUBMITTED;

    public static boolean isFinalState(State state) {
        return state == State.APPROVED;
    }

    public static State transition(
            State currentState, Event event) {

        return switch (currentState) {

            case SUBMITTED -> switch (event) {
                case HOD_APPROVE -> State.HOD_APPROVED;
                case HOD_REJECT -> State.REJECTED;
                default -> State.INVALID;
            };

            case HOD_APPROVED -> switch (event) {
                case HR_APPROVE -> State.HR_APPROVED;
                case HR_REJECT -> State.REJECTED;
                default -> State.INVALID;
            };

            case HR_APPROVED -> switch (event) {
                case PRINCIPAL_APPROVE ->
                    State.PRINCIPAL_APPROVED;
                case PRINCIPAL_REJECT ->
                    State.REJECTED;
                default -> State.INVALID;
            };

            case PRINCIPAL_APPROVED -> switch (event) {
                case MAIN_HR_APPROVE -> State.APPROVED;
                case MAIN_HR_REJECT -> State.REJECTED;
                default -> State.INVALID;
            };

            case APPROVED, REJECTED, INVALID ->
                State.INVALID;
        };
    }
}
