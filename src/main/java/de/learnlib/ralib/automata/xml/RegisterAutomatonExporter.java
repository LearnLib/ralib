/*
 * Copyright (C) 2014-2025 The LearnLib Contributors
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
package de.learnlib.ralib.automata.xml;

import java.io.OutputStream;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map.Entry;
import java.util.Set;
import jakarta.xml.bind.JAXB;

import de.learnlib.ralib.automata.Assignment;
import de.learnlib.ralib.automata.RALocation;
import de.learnlib.ralib.automata.Transition;
import de.learnlib.ralib.automata.output.OutputMapping;
import de.learnlib.ralib.automata.output.OutputTransition;
import de.learnlib.ralib.data.Constants;
import de.learnlib.ralib.data.DataType;
import de.learnlib.ralib.data.DataValue;
import de.learnlib.ralib.data.SymbolicDataValue;
import de.learnlib.ralib.data.SymbolicDataValue.Constant;
import de.learnlib.ralib.data.SymbolicDataValue.Parameter;
import de.learnlib.ralib.data.SymbolicDataValue.Register;
import de.learnlib.ralib.data.util.SymbolicDataValueGenerator.ParameterGenerator;
import de.learnlib.ralib.words.InputSymbol;
import de.learnlib.ralib.words.OutputSymbol;
import de.learnlib.ralib.words.ParameterizedSymbol;
import gov.nasa.jpf.constraints.api.Expression;

/**
 *
 * @author falk
 */
public class RegisterAutomatonExporter {

    private static final ObjectFactory factory = new ObjectFactory();
    /**
     * Include all the assignments in the exported RA, including those which simply maintain the value of registers.
     */
	private boolean explicitAssignments;

	public RegisterAutomatonExporter() {
		this(false);
	}

    public RegisterAutomatonExporter(boolean explicitAssignments) {
    	this.explicitAssignments = explicitAssignments;
    }

    public void write(de.learnlib.ralib.automata.RegisterAutomaton ra, Constants c, OutputStream os) {

        RegisterAutomaton ret = factory.createRegisterAutomaton();

        Set<InputSymbol>  inputs  = new LinkedHashSet<>();
        Set<OutputSymbol> outputs = new LinkedHashSet<>();
        for (Transition t : ra.getTransitions()) {
            ParameterizedSymbol ps = t.getLabel();
            if (ps instanceof InputSymbol inputSymbol) {
                inputs.add(inputSymbol);
            } else {
                outputs.add((OutputSymbol) ps);
            }
        }

        RegisterAutomaton.Alphabet acts = factory.createRegisterAutomatonAlphabet();
        acts.setInputs(exportInputs(inputs));
        acts.setOutputs(exportOutputs(outputs));
        ret.setAlphabet(acts);
        ret.setConstants(exportConstants(c));
        ret.setLocations(exportLocations(ra, ra.getStates()));
        ret.setTransitions(exportTransitions(ra.getTransitions()));
        ret.setGlobals(exportRegisters(ra.getRegisters()));

        marschall(ret, os);
    }


    private void marschall(RegisterAutomaton ra, OutputStream os) {
        JAXB.marshal(ra, os);
    }

    private RegisterAutomaton.Constants exportConstants(Constants consts) {
        RegisterAutomaton.Constants ret = factory.createRegisterAutomatonConstants();
        for (Entry<Constant, DataValue> e : consts) {
            RegisterAutomaton.Constants.Constant c = factory.createRegisterAutomatonConstantsConstant();
            c.setName(e.getKey().toString());
            c.setType(e.getKey().getDataType().getName());
            c.setValue(e.getValue().getValue().toString());
            ret.getConstant().add(c);
        }
        return ret;
    }

    private RegisterAutomaton.Globals exportRegisters(Collection<Register> reg) {
        RegisterAutomaton.Globals ret = factory.createRegisterAutomatonGlobals();
        for (Register r : reg) {
            RegisterAutomaton.Globals.Variable v = factory.createRegisterAutomatonGlobalsVariable();
            v.setName(r.toString());
            v.setType(r.getDataType().getName());
            v.setValue("0");
            ret.getVariable().add(v);
        }
        return ret;
    }

    private RegisterAutomaton.Alphabet.Inputs exportInputs(Collection<InputSymbol> is) {
        RegisterAutomaton.Alphabet.Inputs ret = factory.createRegisterAutomatonAlphabetInputs();
        for (InputSymbol input : is) {
            RegisterAutomaton.Alphabet.Inputs.Symbol s = factory.createRegisterAutomatonAlphabetInputsSymbol();
            s.setName(input.getName());
            int idx = 1;
            for (DataType t : input.getPtypes()) {
                RegisterAutomaton.Alphabet.Inputs.Symbol.Param param =
                        factory.createRegisterAutomatonAlphabetInputsSymbolParam();
                param.setName("p" + idx++);
                param.setType(t.getName());
                s.getParam().add(param);
            }
            ret.getSymbol().add(s);
        }
        return ret;
    }

    private RegisterAutomaton.Alphabet.Outputs exportOutputs(Collection<OutputSymbol> os) {
        RegisterAutomaton.Alphabet.Outputs ret = factory.createRegisterAutomatonAlphabetOutputs();
        for (OutputSymbol output : os) {
            RegisterAutomaton.Alphabet.Outputs.Symbol s = factory.createRegisterAutomatonAlphabetOutputsSymbol();
            s.setName(output.getName());
            int idx = 1;
            for (DataType t : output.getPtypes()) {
                RegisterAutomaton.Alphabet.Outputs.Symbol.Param param =
                        factory.createRegisterAutomatonAlphabetOutputsSymbolParam();
                param.setName("p" + idx++);
                param.setType(t.getName());
                s.getParam().add(param);
            }
            ret.getSymbol().add(s);
        }
        return ret;
    }

    private RegisterAutomaton.Locations exportLocations(
            de.learnlib.ralib.automata.RegisterAutomaton ra, Collection<RALocation> locs) {

        RegisterAutomaton.Locations ret = factory.createRegisterAutomatonLocations();
        for (RALocation loc : locs) {
            RegisterAutomaton.Locations.Location l =
                    factory.createRegisterAutomatonLocationsLocation();

            l.setName(loc.getName());
            if (ra.getInitialState().equals(loc)) {
                l.setInitial("true");
            }
            ret.getLocation().add(l);
        }
        return ret;
    }

    private RegisterAutomaton.Transitions exportTransitions(Collection<Transition> trans) {
        RegisterAutomaton.Transitions ret =
                factory.createRegisterAutomatonTransitions();

        for (Transition t : trans) {
            if (t instanceof OutputTransition outputTransition) {
                ret.getTransition().add( exportOutputTransition(outputTransition));
            }
            else {
                ret.getTransition().add(exportInputTransition(t));
            }
        }
        return ret;
    }

    private RegisterAutomaton.Transitions.Transition exportInputTransition(Transition t) {
        RegisterAutomaton.Transitions.Transition ret =
                factory.createRegisterAutomatonTransitionsTransition();

        ret.setFrom(t.getSource().getName());
        ret.setTo(t.getDestination().getName());
        ret.setSymbol(t.getLabel().getName());
        ret.setAssignments(exportAssignments(t.getAssignment()));
        String g = exportGuard(t.getGuard());
        if (g != null && g.length() > 0) {
            ret.setGuard(g);
        }
        return ret;
    }

    private RegisterAutomaton.Transitions.Transition exportOutputTransition(
            OutputTransition t) {
        RegisterAutomaton.Transitions.Transition ret =
                factory.createRegisterAutomatonTransitionsTransition();

        ret.setFrom(t.getSource().getName());
        ret.setTo(t.getDestination().getName());
        ret.setSymbol(t.getLabel().getName());

        RegisterAutomaton.Transitions.Transition.Assignments assign =
                exportAssignments(t.getAssignment());

        String params = "";
        OutputMapping outMap = t.getOutput();
        ParameterGenerator pgen = new ParameterGenerator();
        int idx=1;
        for (DataType type : t.getLabel().getPtypes()) {
            Parameter p = pgen.next(type);
            if (outMap.getFreshParameters().contains(p)) {

                // find out register that stores parameter
                boolean found = false;
                for (RegisterAutomaton.Transitions.Transition.Assignments.Assign a : assign.getAssign()) {
                    if (a.getValue().equals(p.toString())) {
                        found = true;
                        params += a.getTo() + ",";
                        a.setValue("__fresh__");
                    }
                }

                if (!found) {
                    throw new IllegalStateException("Exporter does not support fresh values that are not stored.");
                }
            }
            else {
                SymbolicDataValue out = outMap.getOutput().get(p);
                // to assign an output parameter a register value we have to use assignments, as output is performed after assignments,
                // at which point the register value might have been lost/overwritten

                if (out instanceof Register) {
                    String pName = "p" + idx;
                    RegisterAutomaton.Transitions.Transition.Assignments.Assign a =
                            factory.createRegisterAutomatonTransitionsTransitionAssignmentsAssign();

                    a.setTo(pName);
                    a.setValue(out.toString());
                    assign.getAssign().add(a);
                    params += pName + ",";
                } else {
                    params += out.toString() + ",";
                }
            }
            idx++;
        }

        if (params.length() > 0) {
            params = params.substring(0, params.length() -1);
            ret.setParams(params);
        }

        ret.setAssignments(assign);

        return ret;
    }

    private String exportGuard(Expression<Boolean> guard) {
        String g = guard.toString();
        if (!g.contains("=") && !g.contains("<") && !g.contains(">")) {
            return null;
        }
        String serializedGuard = ExpressionSerializer.serialize(guard);
        return serializedGuard;
    }

    private RegisterAutomaton.Transitions.Transition.Assignments exportAssignments(Assignment as) {
        RegisterAutomaton.Transitions.Transition.Assignments ret =
                factory.createRegisterAutomatonTransitionsTransitionAssignments();
        for (Entry<Register, ? extends SymbolicDataValue> e : as.getAssignment()) {
            RegisterAutomaton.Transitions.Transition.Assignments.Assign a =
                    factory.createRegisterAutomatonTransitionsTransitionAssignmentsAssign();
            if (explicitAssignments || !e.getKey().equals(e.getValue())) {
                a.setTo(e.getKey().toString());
                a.setValue(e.getValue().toString());
                ret.getAssign().add(a);
            }
        }
        return ret;
    }
}
