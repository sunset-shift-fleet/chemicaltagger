package uk.ac.cam.ch.wwmm.chemicaltagger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import nu.xom.Document;
import nu.xom.Element;

import org.junit.Test;

import uk.ac.cam.ch.wwmm.oscar.document.Token;

/**
 * Characterization tests recording current behaviour of several classes.
 */
public class CharacterizationTest {

	private static List<String> surfaces(List<Token> tokens) {
		List<String> out = new ArrayList<String>();
		for (Token t : tokens) {
			out.add(t.getSurface());
		}
		return out;
	}

	// ---- Rule ----

	@Test
	public void ruleDefaultIsCaseInsensitive() {
		Rule rule = new Rule("NAME", "abc");
		assertEquals("NAME", rule.getName());
		assertTrue(rule.getPattern().matcher("ABC").matches());
	}

	@Test
	public void ruleCaseSensitive() {
		Rule rule = new Rule("NAME", "abc", false);
		assertFalse(rule.getPattern().matcher("ABC").matches());
		assertTrue(rule.getPattern().matcher("abc").matches());
	}

	// ---- Utils ----

	@Test
	public void makeNCName() {
		assertEquals("emptyName", Utils.makeNCName(null));
		assertEquals("emptyName", Utils.makeNCName("   "));
		assertEquals("_1abc", Utils.makeNCName("1abc"));
		assertEquals("a_b_c", Utils.makeNCName(" a b!c "));
		assertEquals("_x", Utils.makeNCName("_x"));
	}

	@Test
	public void containsNumber() {
		assertTrue(Utils.containsNumber("abc1"));
		assertFalse(Utils.containsNumber("abc"));
		assertFalse(Utils.containsNumber(""));
	}

	@Test
	public void cleanHTMLTextExponent() {
		assertEquals("10^16 cells", Utils.cleanHTMLText("10<sup>16</sup> cells"));
	}

	@Test
	public void getInputStreamMissingResourceThrows() {
		try {
			Utils.getInputStream(Utils.class, "doesNotExist.txt");
			throw new AssertionError("expected IOException");
		} catch (IOException e) {
			assertEquals("File not found: doesNotExist.txt (using context uk.ac.cam.ch.wwmm.chemicaltagger.Utils)",
					e.getMessage());
		}
	}

	@Test
	public void tokensToSpaceDelimitedStr() {
		List<Token> tokens = new WhiteSpaceTokeniser().tokenise("  a  bb ccc ");
		assertEquals("a bb ccc", Utils.tokensToSpaceDelimitedStr(tokens));
	}

	@Test
	public void terminalElementNavigation() {
		Element root = new Element("root");
		Element a = new Element("a");
		Element b = new Element("b");
		Element a1 = new Element("a1");
		a.appendChild(a1);
		root.appendChild(a);
		root.appendChild(b);
		assertEquals(b, Utils.getNextTerminalElement(a1));
		assertEquals(a1, Utils.getPreviousTerminalElement(b));
		assertEquals(a, Utils.getPreviousSiblingOrParentsSibling(b));
		assertNull(Utils.getNextTerminalElement(root));
		assertNull(Utils.getPreviousTerminalElement(a1));
	}

	@Test
	public void loadsTagsFromFileContainsKnownTags() {
		java.util.Set<String> tags = Utils.loadsTagsFromFile(Utils.class);
		assertFalse(tags.isEmpty());
	}

	// ---- WhiteSpaceTokeniser ----

	@Test
	public void whiteSpaceTokeniserOffsets() {
		List<Token> tokens = new WhiteSpaceTokeniser().tokenise(" ab  cd");
		assertEquals(Arrays.asList("ab", "cd"), surfaces(tokens));
		assertEquals(1, tokens.get(0).getStart());
		assertEquals(3, tokens.get(0).getEnd());
		assertEquals(5, tokens.get(1).getStart());
		assertEquals(1, tokens.get(1).getIndex());
		assertTrue(new WhiteSpaceTokeniser().tokenise("   ").isEmpty());
	}

	// ---- Formatter ----

	@Test
	public void normaliseText() {
		assertEquals("a-b c", Formatter.normaliseText("a\u2013b \n c"));
		assertEquals("palladium(II) sulfate", Formatter.normaliseText("palladium (II) sulphate"));
		assertEquals("\u00B5g", Formatter.normaliseText("\u03BCg"));
		assertEquals("foo (II)", Formatter.normaliseText("foo (II)"));
	}

	@Test
	public void subTokenise() {
		List<Token> tokens = new WhiteSpaceTokeniser().tokenise("4.5kg pH7 50oC 5%-wt (II)");
		List<Token> result = Formatter.subTokeniseTokens(tokens);
		assertEquals(Arrays.asList("4.5", "kg", "pH", "7", "50", "oC", "5", "%", "-", "wt", "(", "II", ")"),
				surfaces(result));
		assertEquals(12, result.get(12).getIndex());
	}

	// ---- POSContainer ----

	@Test
	public void posContainerTupleString() {
		POSContainer c = new POSContainer();
		c.setWordTokenList(new WhiteSpaceTokeniser().tokenise("add the acid"));
		c.setCombinedTagsList(Arrays.asList("VB", "", "NN"));
		assertEquals("VB add NN acid", c.getTokenTagTupleAsString());
		assertTrue(c.getPrioritiseOscar());
		assertNull(c.getSpectrumElementList());
		c.setSpectrumList(Arrays.asList(new Element("x"), new Element("y")));
		assertEquals(2, c.getSpectrumElementList().getChildElements().size());
	}

	// ---- Full pipeline ----

	@Test
	public void sentenceParserFromTaggedString() {
		ChemistrySentenceParser parser = new ChemistrySentenceParser("DT The NN mixture VBD was VBN stirred STOP .");
		parser.parseTags();
		assertNotNull(parser.getParseTree());
		Document doc = parser.makeXMLDocument(false);
		assertEquals("Document", doc.getRootElement().getLocalName());
		assertTrue(doc.toXML().contains("The"));
	}

	@Test
	public void runChemicalTaggerProducesDocument() {
		Document doc = Utils.runChemicalTagger("The mixture was stirred for 2 hours .");
		assertEquals("Document", doc.getRootElement().getLocalName());
		String xml = doc.toXML();
		assertTrue(xml.contains("stirred"));
		assertTrue(xml.contains("hours"));
	}
}
