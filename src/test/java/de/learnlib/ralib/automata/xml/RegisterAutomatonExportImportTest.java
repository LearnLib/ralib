package de.learnlib.ralib.automata.xml;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import org.testng.Assert;
import org.testng.annotations.Test;

import de.learnlib.ralib.RaLibTestSuite;
import de.learnlib.ralib.TestUtil;
import de.learnlib.ralib.automata.RegisterAutomaton;
import de.learnlib.ralib.data.Constants;
import de.learnlib.ralib.example.keygen.MapAutomatonExample;

/**
 * Tests that {@link RegisterAutomatonExporter} and {@link RegisterAutomatonImporter} understand each other.
 */

public class RegisterAutomatonExportImportTest extends RaLibTestSuite {

	@Test
	public void testExportImportMapAutomaton() {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		RegisterAutomatonExporter.write(MapAutomatonExample.AUTOMATON, new Constants(), bos);
		ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
		RegisterAutomatonImporter importer = new RegisterAutomatonImporter(bis);
		assertMatches(importer, MapAutomatonExample.AUTOMATON, new Constants());
	}

	public void testExportImportAbpOutput() {
		testExportImportXmlModel("/de/learnlib/ralib/automata/xml/abp.output.xml");
	}

	@Test
	public void testExportImportFifo7() {
		testExportImportXmlModel("/de/learnlib/ralib/automata/xml/fifo7.xml");
	}

	@Test
	public void testExportImportSip() {
		testExportImportXmlModel("/de/learnlib/ralib/automata/xml/sip.xml");
	}

	@Test
	public void testExportImportDtls() {
		testExportImportXmlModel("/de/learnlib/ralib/automata/xml/dtls/scandium-server.xml");
	}

	private void testExportImportXmlModel(String xmlPath) {
		RegisterAutomatonImporter loader = TestUtil.getLoader(xmlPath);
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		RegisterAutomatonExporter.write(loader.getRegisterAutomaton(), loader.getConstants(), bos);
		ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
		RegisterAutomatonImporter importer = new RegisterAutomatonImporter(bis);
		assertMatches(importer, loader.getRegisterAutomaton(), loader.getConstants());
	}

	private void assertMatches(RegisterAutomatonImporter result, RegisterAutomaton expectedRa, Constants expectedConsts) {
		RegisterAutomaton actualRa = result.getRegisterAutomaton();
		Constants consts = result.getConstants();
		Assert.assertEquals(actualRa.getTransitions().size(), expectedRa.getTransitions().size(), "Wrong number of transitions");
		Assert.assertEquals(actualRa.getInputStates().size(), expectedRa.getInputStates().size(), "Wrong number of input locations");
		Assert.assertEquals(consts.entrySet(), expectedConsts.entrySet());

	}
}
