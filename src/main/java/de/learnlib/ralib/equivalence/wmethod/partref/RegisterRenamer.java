package de.learnlib.ralib.equivalence.wmethod.partref;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.learnlib.ralib.data.Mapping;
import de.learnlib.ralib.data.SymbolicDataValue.Register;
import de.learnlib.ralib.equivalence.wmethod.partref.automata.Location;
import de.learnlib.ralib.equivalence.wmethod.partref.constraints.Constraint;

public class RegisterRenamer {

    private final Map<Location, Map<Register, Register>> renaming;

    public RegisterRenamer(Set<Location> locs) {
        renaming = new LinkedHashMap<>();
        int offset = 0;
        for (Location loc : locs) {
            Map<Register, Register> remap = remapRegs(loc, offset);
            renaming.put(loc, remap);
            offset = offset + maxRegId(loc);
        }
    }

    private static Map<Register, Register> remapRegs(Location loc, int offset) {
        Map<Register, Register> remap = new LinkedHashMap<>();
        for (Register rOld : loc.getRegisters()) {
            Register rNew = new Register(rOld.getDataType(), rOld.getId() + offset);
            remap.put(rOld, rNew);
        }
        return remap;
    }

    private static int maxRegId(Location loc) {
        int max = 0;
        for (Register r : loc.getRegisters()) {
            max = Integer.max(max, r.getId());
        }
        return max;
    }

    public SymbolicState remap(SymbolicState s) {
        Constraint cOld = s.getConstraints();
        Constraint cNew = cOld.remap(getRemapping(s.getLocation()));
        return new SymbolicState(s.getLocation(), cNew);
    }

    public Set<SymbolicState> remap(Set<SymbolicState> states) {
        Set<SymbolicState> ret = new LinkedHashSet<>();
        for (SymbolicState s : states) {
            ret.add(remap(s));
        }
        return ret;
    }

    public List<Set<SymbolicState>> remap(List<Set<SymbolicState>> stateSets) {
        List<Set<SymbolicState>> ret = new ArrayList<>();
        for (Set<SymbolicState> states : stateSets) {
            ret.add(remap(states));
        }
        return ret;
    }

    public SymbolicState unmap(SymbolicState s) {
        Constraint cOld = s.getConstraints();
        Constraint cNew = cOld.remap(getUnmapping(s.getLocation()));
        return new SymbolicState(s.getLocation(), cNew);
    }

    public Set<SymbolicState> unmap(Set<SymbolicState> states) {
        Set<SymbolicState> ret = new LinkedHashSet<>();
        for (SymbolicState s : states) {
            ret.add(unmap(s));
        }
        return ret;
    }

    public List<Set<SymbolicState>> unmap(List<Set<SymbolicState>> stateSets) {
        List<Set<SymbolicState>> ret = new ArrayList<>();
        for (Set<SymbolicState> states : stateSets) {
            ret.add(unmap(states));
        }
        return ret;
    }

    private Mapping<Register, Register> getRemapping(Location loc) {
        Mapping<Register, Register> remapping = new Mapping<>();
        for (Map.Entry<Register, Register> e : renaming.get(loc).entrySet()) {
            remapping.put(e.getKey(), e.getValue());
        }
        return remapping;
    }

    private Mapping<Register, Register> getUnmapping(Location loc) {
        Mapping<Register, Register> remapping = new Mapping<>();
        for (Map.Entry<Register, Register> e : renaming.get(loc).entrySet()) {
            remapping.put(e.getValue(), e.getKey());
        }
        return remapping;
    }
}
