package com.gsss.hrapproval;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static com.gsss.hrapproval.LeaveStateMachine.State.*;
import static com.gsss.hrapproval.LeaveStateMachine.Event.*;

class LeaveStateMachineTest {

    // Test 1: HOD approval
    @Test
    void hodApproval() {
        assertEquals(
            HOD_APPROVED,
            LeaveStateMachine.transition(
                SUBMITTED, HOD_APPROVE)
        );
    }

    // Test 2: HR approval
    @Test
    void hrApproval() {
        assertEquals(
            HR_APPROVED,
            LeaveStateMachine.transition(
                HOD_APPROVED, HR_APPROVE)
        );
    }

    // Test 3: Principal approval
    @Test
    void principalApproval() {
        assertEquals(
            PRINCIPAL_APPROVED,
            LeaveStateMachine.transition(
                HR_APPROVED, PRINCIPAL_APPROVE)
        );
    }

    // Test 4: Main HR final approval
    @Test
    void mainHrApproval() {
        assertEquals(
            APPROVED,
            LeaveStateMachine.transition(
                PRINCIPAL_APPROVED, MAIN_HR_APPROVE)
        );
    }

    // Test 5: HOD rejection
    @Test
    void hodRejection() {
        assertEquals(
            REJECTED,
            LeaveStateMachine.transition(
                SUBMITTED, HOD_REJECT)
        );
    }

    // Test 6: HR rejection
    @Test
    void hrRejection() {
        assertEquals(
            REJECTED,
            LeaveStateMachine.transition(
                HOD_APPROVED, HR_REJECT)
        );
    }

    // Test 7: Principal rejection
    @Test
    void principalRejection() {
        assertEquals(
            REJECTED,
            LeaveStateMachine.transition(
                HR_APPROVED, PRINCIPAL_REJECT)
        );
    }

    // Test 8: Main HR rejection
    @Test
    void mainHrRejection() {
        assertEquals(
            REJECTED,
            LeaveStateMachine.transition(
                PRINCIPAL_APPROVED, MAIN_HR_REJECT)
        );
    }

    // Test 9: HOD approval cannot be skipped
    @Test
    void cannotSkipHod() {
        assertEquals(
            INVALID,
            LeaveStateMachine.transition(
                SUBMITTED, HR_APPROVE)
        );
    }

    // Test 10: HR approval cannot be skipped
    @Test
    void cannotSkipHr() {
        assertEquals(
            INVALID,
            LeaveStateMachine.transition(
                HOD_APPROVED, PRINCIPAL_APPROVE)
        );
    }

    // Test 11: Principal approval cannot be skipped
    @Test
    void cannotSkipPrincipal() {
        assertEquals(
            INVALID,
            LeaveStateMachine.transition(
                HR_APPROVED, MAIN_HR_APPROVE)
        );
    }

    // Test 12: Rejected leave cannot be approved
    @Test
    void cannotApproveRejectedLeave() {
        assertEquals(
            INVALID,
            LeaveStateMachine.transition(
                REJECTED, MAIN_HR_APPROVE)
        );
    }

    // Test 13: Approved leave cannot be approved again
    @Test
    void cannotApproveTwice() {
        assertEquals(
            INVALID,
            LeaveStateMachine.transition(
                APPROVED, MAIN_HR_APPROVE)
        );
    }

    // Test 14: Complete approval workflow
    @Test
    void completeApprovalWorkflow() {

        var state = SUBMITTED;

        state = LeaveStateMachine.transition(
            state, HOD_APPROVE);

        state = LeaveStateMachine.transition(
            state, HR_APPROVE);

        state = LeaveStateMachine.transition(
            state, PRINCIPAL_APPROVE);

        state = LeaveStateMachine.transition(
            state, MAIN_HR_APPROVE);

        assertEquals(APPROVED, state);
    }

    // Test 15: Verify initial state
    @Test
    void verifyInitialState() {
        assertEquals(
            SUBMITTED,
            LeaveStateMachine.INITIAL_STATE
        );
    }

    // Test 16: Verify final accepting state
    @Test
    void verifyFinalState() {
        assertTrue(
            LeaveStateMachine.isFinalState(APPROVED)
        );
    }

    // Test 17: Rejected is not an accepting state
    @Test
    void rejectedIsNotFinalAcceptingState() {
        assertFalse(
            LeaveStateMachine.isFinalState(REJECTED)
        );
    }

    // Test 18: Invalid state is a dead state
    @Test
    void invalidStateIsDeadState() {

        for (LeaveStateMachine.Event event :
                LeaveStateMachine.Event.values()) {

            assertEquals(
                INVALID,
                LeaveStateMachine.transition(
                    INVALID, event)
            );
        }
    }

    // Test 19: Transition function is total
    @Test
    void transitionFunctionIsTotal() {

        for (LeaveStateMachine.State state :
                LeaveStateMachine.State.values()) {

            for (LeaveStateMachine.Event event :
                    LeaveStateMachine.Event.values()) {

                assertNotNull(
                    LeaveStateMachine.transition(
                        state, event)
                );
            }
        }
    }
}