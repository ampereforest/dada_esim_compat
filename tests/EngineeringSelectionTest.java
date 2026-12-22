package org.sourceowned.n3.runtime.v2;

import org.sourceowned.n3.runtime.v2.core.Model;
import org.sourceowned.n3.runtime.v2.dada.DadaBoardAdapter.Submission;
import org.sourceowned.n3.runtime.v2.dada.DadaCommands;

/** Covers transition admission and the two supported hardware mux selectors. */
public final class EngineeringSelectionTest {
    static final class Owner implements EngineeringSelection.Owner {
        Model.FullMap map;
        Submission detachResult = Submission.ACCEPTED;
        Submission modemResult = Submission.ACCEPTED;
        int modemCalls;
        int modemDestination = -1;
        String phase;
        Owner(Model.Choice initial) { map = Model.FullMap.forChoice(initial); }
        public Model.FullMap map() { return map; }
        public boolean pending() { return false; }
        public boolean authorized() { return true; }
        public boolean safe() { return true; }
        public void persist(String phase, int destination, String token) { this.phase = phase; }
        public Submission modem(int destination) {
            modemCalls++;
            modemDestination = destination;
            if (modemResult == Submission.ACCEPTED) {
                map = Model.FullMap.forChoice(destination == 0 ? Model.Choice.PHYSICAL_SIM_2 : Model.Choice.ESIM);
            }
            return modemResult;
        }
        public Submission submitMap(Model.FullMap destination) {
            if (detachResult == Submission.ACCEPTED) map = destination;
            return detachResult;
        }
        public boolean verify(int destination) {
            return map.choice.ordinal() == destination;
        }
    }

    private static EngineeringSelection.Result select(Owner owner, int destination) {
        return new EngineeringSelection().confirm(
                new ConsentTokens.Request(10000, destination, owner.map.toString(), 0), "test", owner);
    }

    public static void main(String[] args) {
        Owner physical = new Owner(Model.Choice.PHYSICAL_SIM_2);
        assert select(physical, 2).status.equals("COMMITTED");
        assert physical.modemDestination == 1;
        assert physical.map.choice == Model.Choice.DUAL_ESIM;

        Owner blocked = new Owner(Model.Choice.DUAL_ESIM);
        blocked.detachResult = Submission.AMBIGUOUS;
        assert select(blocked, 0).status.equals("PENDING_DUAL_DETACH_READBACK");
        assert blocked.modemCalls == 0;
        assert blocked.phase.equals("READBACK_PENDING");

        Owner partial = new Owner(Model.Choice.DUAL_ESIM);
        partial.modemResult = Submission.NOT_STARTED;
        EngineeringSelection.Result result = select(partial, 0);
        assert result.admitted;
        assert partial.phase.equals("AMBIGUOUS");
        assert partial.map.choice == Model.Choice.ESIM;

        Owner dual = new Owner(Model.Choice.DUAL_ESIM);
        assert select(dual, 1).status.equals("COMMITTED");
        assert dual.modemCalls == 0;
        assert DadaCommands.modem(Model.Choice.DUAL_ESIM).get(3).equals("1");
        assert DadaCommands.modem(Model.Choice.PHYSICAL_SIM_2).get(3).equals("2");
        System.out.println("4 owner transition scenarios passed");
    }
}
