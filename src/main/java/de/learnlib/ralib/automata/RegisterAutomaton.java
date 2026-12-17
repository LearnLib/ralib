/*
 * Copyright (C) 2014-2015 The LearnLib Contributors
 * This file is part of LearnLib, http://www.learnlib.de/.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.learnlib.ralib.automata;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import de.learnlib.ralib.automata.output.OutputTransition;
import de.learnlib.ralib.data.Constants;
import de.learnlib.ralib.data.ParameterValuation;
import de.learnlib.ralib.data.RegisterValuation;
import de.learnlib.ralib.data.SymbolicDataValue.Register;
import de.learnlib.ralib.words.PSymbolInstance;
import de.learnlib.ralib.words.ParameterizedSymbol;
import net.automatalib.automaton.DeterministicAutomaton;
import net.automatalib.word.Word;

/**
 *
 * @author falk
 */
public abstract class RegisterAutomaton
        implements DeterministicAutomaton<RALocation, ParameterizedSymbol, Transition> {

    private final RegisterValuation initialRegisters;

    public RegisterAutomaton(RegisterValuation initialRegisters) {
        this.initialRegisters = initialRegisters;
    }

    public RegisterAutomaton() {
        this(new RegisterValuation());
    }


    /**
     * Checks if a data word is accepted by an automaton.
     *
     * @param dw a data word
     * @return true if dw is accepted
     */
    public abstract boolean accepts(Word<PSymbolInstance> dw);

    public abstract RALocation getLocation(Word<PSymbolInstance> dw);

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (RALocation loc : getStates()) {
            sb.append(loc).append(loc.equals(getInitialState()) ? " (initial)" : "").append(":\n");
            for (Transition t : loc.getOut()) {
                sb.append("  ").append(t).append("\n");
            }
            sb.append("\n");
        }
        sb.append("Init:").append(initialRegisters).append("\n");
        return sb.toString();
    }

    /**
     * @return the initialRegisters
     */
    public RegisterValuation getInitialRegisters() {
        return initialRegisters;
    }

    public List<Transition> getTransitions() {
        List<Transition> tList = new ArrayList<>();
        for (RALocation loc : getStates()) {
            tList.addAll(loc.getOut());
        }
        return tList;
    }

    public List<Transition> getInputTransitions() {
        List<Transition> tList = new ArrayList<>();
        for (RALocation loc : getStates()) {
            for (Transition t : loc.getOut()) {
                if (!(t instanceof OutputTransition)) {
                    tList.add(t);
                }
            }
        }
        return tList;
    }

    public Collection<RALocation> getInputStates() {
        Set<RALocation> ret = new LinkedHashSet<>();
        for (Transition t : getInputTransitions()) {
            ret.add(t.getSource());
        }
        return ret;
    }

    public Collection<Register> getRegisters() {
        Set<Register> regs = new LinkedHashSet<>();
        for (Transition t : getTransitions()) {
            regs.addAll(t.getAssignment().getAssignment().keySet());
        }
        return regs;
    }

    public RARun getRun(Word<PSymbolInstance> word, Constants constants) {
        int n = word.length();
        RALocation[] locs = new RALocation[n+1];
        RegisterValuation[] vals = new RegisterValuation[n+1];
        PSymbolInstance[] symbols = new PSymbolInstance[n];
        Transition[] transitions = new Transition[n];

        locs[0] = getInitialState();
        vals[0] = new RegisterValuation();

        for (int i = 0; i < n; i++) {
            symbols[i] = word.getSymbol(i);
            ParameterValuation pars = ParameterValuation.fromPSymbolInstance(symbols[i]);

            Collection<Transition> candidates = locs[i].getOut(symbols[i].getBaseSymbol());
            if (candidates == null) {
                return null;
            }

            boolean found = false;

            for (Transition t : candidates) {
                if (t.isEnabled(vals[i], pars, constants)) {
                    transitions[i] = t;
                    vals[i+1] = t.execute(vals[i], pars, constants);
                    locs[i+1] = t.getDestination();
                    found = true;
                    break;
                }
            }

            if (!found) {
                return null;
            }
        }

        return new RARun(locs, vals, symbols, transitions);
    }

}
