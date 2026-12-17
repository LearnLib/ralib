package de.learnlib.ralib.equivalence.wmethod;


import java.util.LinkedHashMap;
import java.util.Map;

import org.testng.annotations.Test;

import de.learnlib.ralib.TestUtil;
import de.learnlib.ralib.automata.xml.RegisterAutomatonImporter;
import de.learnlib.ralib.data.Constants;
import de.learnlib.ralib.data.DataType;
import de.learnlib.ralib.equivalence.IOWpEquivalenceOracle;
import de.learnlib.ralib.sul.SimulatorSUL;
import de.learnlib.ralib.theory.Theory;
import de.learnlib.ralib.tools.theories.IntegerEqualityTheory;
import de.learnlib.ralib.words.ParameterizedSymbol;

public class RobustnessTest {
	private static final int WP_K = 1;
	private static final String SPEC_DIR = "/de/learnlib/ralib/automata/xml/specifications";

	private void testWpOnSpecModel(String model) {
		RegisterAutomatonImporter loader = TestUtil.getLoader(SPEC_DIR + "/" + model);

	        ParameterizedSymbol[] inputs = loader.getInputs().toArray(
	                new ParameterizedSymbol[]{});

	        final Constants consts = loader.getConstants();


	        final Map<DataType, Theory> teachers = new LinkedHashMap<>();
	        loader.getDataTypes().stream().forEach((t) -> {
	            IntegerEqualityTheory theory = new IntegerEqualityTheory(t);
	            theory.setUseSuffixOpt(true);
	            teachers.put(t, theory);
	        });
	        IOWpEquivalenceOracle wpEq = new IOWpEquivalenceOracle(new SimulatorSUL(loader.getRegisterAutomaton(), teachers, consts), WP_K, teachers, consts, inputs);
		wpEq.findCounterExample(loader.getRegisterAutomaton(), null);

	}

	@Test
	public void testWpAbpOutput() {
		testWpOnSpecModel("abp.output.xml");
	}

	@Test
	public void testWpAbpReceiver() {
		testWpOnSpecModel("abp_receiver.xml");
	}

	@Test
	public void testWpBiometricPassport() {
		testWpOnSpecModel("biometric_passport.xml");
	}

	@Test(enabled = false)
	public void testWpChannelFrame() {
		testWpOnSpecModel("channelframe.xml");
	}

	@Test
	public void testWpFifo3() {
		testWpOnSpecModel("fifo3.xml");
	}

	@Test(enabled = false)
	public void testWpKeyGen() {
		testWpOnSpecModel("keygen.xml");
	}

	@Test(enabled = false)
	public void testWpLogin() {
		testWpOnSpecModel("login.xml");
	}

	@Test
	public void testWpSip() {
		testWpOnSpecModel("sip.xml");
	}
}
