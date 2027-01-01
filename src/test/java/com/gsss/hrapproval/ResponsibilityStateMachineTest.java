package com.gsss.hrapproval;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResponsibilityStateMachineTest {

    @Test
    void facultyCanAccept() {
        assertEquals(
            ResponsibilityStateMachine.State.ACCEPTED,
            ResponsibilityStateMachine.transition(
                ResponsibilityStateMachine.State.PENDING,
                ResponsibilityStateMachine.Event.ACCEPT)
        );
    }

    @Test
    void facultyCanReject() {
        assertEquals(
            ResponsibilityStateMachine.State.REJECTED,
            ResponsibilityStateMachine.transition(
                ResponsibilityStateMachine.State.PENDING,
                ResponsibilityStateMachine.Event.REJECT)
        );
    }

    @Test
    void facultyCanReassign() {
        assertEquals(
            ResponsibilityStateMachine.State.PENDING,
            ResponsibilityStateMachine.transition(
                ResponsibilityStateMachine.State.REJECTED,
                ResponsibilityStateMachine.Event.REASSIGN)
        );
    }

    @Test
    void acceptedResponsibilityCannotBeReassigned() {
        assertEquals(
            ResponsibilityStateMachine.State.INVALID,
            ResponsibilityStateMachine.transition(
                ResponsibilityStateMachine.State.ACCEPTED,
                ResponsibilityStateMachine.Event.REASSIGN)
        );
    }

    @Test
    void rejectedResponsibilityCannotBeAcceptedDirectly() {
        assertEquals(
            ResponsibilityStateMachine.State.INVALID,
            ResponsibilityStateMachine.transition(
                ResponsibilityStateMachine.State.REJECTED,
                ResponsibilityStateMachine.Event.ACCEPT)
        );
    }
}