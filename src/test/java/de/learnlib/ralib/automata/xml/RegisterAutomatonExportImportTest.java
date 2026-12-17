package de.learnlib.ralib.automata.xml;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;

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
		new RegisterAutomatonExporter().write(MapAutomatonExample.AUTOMATON, new Constants(), bos);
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

	@Test
	public void testExportFifo3() throws IOException {
		RegisterAutomatonImporter loader = TestUtil.getLoader("/de/learnlib/ralib/automata/xml/fifo3_export.xml");
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		new RegisterAutomatonExporter().write(loader.getRegisterAutomaton(), loader.getConstants(), bos);
		String actualXml = bos.toString();
		String expectedXml = new String(RegisterAutomatonExportImportTest.class.getResourceAsStream("/de/learnlib/ralib/automata/xml/fifo3_export.xml").readAllBytes(), StandardCharsets.UTF_8);
		Assert.assertEquals(actualXml.strip(), expectedXml.strip());
	}

	@Test
	public void testExportExplicitAssignmentsFifo3() throws IOException {
		RegisterAutomatonImporter loader = TestUtil.getLoader("/de/learnlib/ralib/automata/xml/fifo3_exportexplicitassignments.xml");
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		new RegisterAutomatonExporter(true).write(loader.getRegisterAutomaton(), loader.getConstants(), bos);
		String actualXml = bos.toString();
		String expectedXml = new String(RegisterAutomatonExportImportTest.class.getResourceAsStream("/de/learnlib/ralib/automata/xml/fifo3_exportexplicitassignments.xml").readAllBytes(), StandardCharsets.UTF_8);
		Assert.assertEquals(actualXml.strip(), expectedXml.strip());
	}

	private void testExportImportXmlModel(String xmlPath) {
		RegisterAutomatonImporter loader = TestUtil.getLoader(xmlPath);
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		new RegisterAutomatonExporter().write(loader.getRegisterAutomaton(), loader.getConstants(), bos);
		ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
		RegisterAutomatonImporter importer = new RegisterAutomatonImporter(bis);
		assertMatches(importer, loader.getRegisterAutomaton(), loader.getConstants());
	}

	private void assertMatches(RegisterAutomatonImporter result, RegisterAutomaton expectedRa, Constants expectedConsts) {
		Function<RegisterAutomaton, Integer> numAssignments = ra ->  ra.getTransitions().stream().mapToInt(t -> t.getAssignment().getAssignment().size()).sum();
		RegisterAutomaton actualRa = result.getRegisterAutomaton();
		Constants consts = result.getConstants();
		Assert.assertEquals(actualRa.getTransitions().size(), expectedRa.getTransitions().size(), "Wrong number of transitions");
		Assert.assertEquals(numAssignments.apply(actualRa), numAssignments.apply(expectedRa), "Wrong number of assignments");
		Assert.assertEquals(actualRa.getInputStates().size(), expectedRa.getInputStates().size(), "Wrong number of input locations");
		Assert.assertEquals(consts.entrySet(), expectedConsts.entrySet());

	}
}
